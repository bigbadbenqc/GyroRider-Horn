package com.unihorn.kotlin

import android.content.ComponentName
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    private lateinit var horn: HornSound
    private lateinit var remote: RemoteMap

    /** Bouton en attente d'apprentissage affiché à l'écran (-1 = aucun). */
    private val learningState = mutableIntStateOf(-1)

    /** Incrémenté dès que les touches changent (y compris apprises par le service d'accessibilité). */
    private val remoteTick = mutableIntStateOf(0)

    /** Référence forte : SharedPreferences ne garde que des références faibles. */
    private val remotePrefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        learningState.intValue = remote.learningSlot
        remoteTick.intValue++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        horn = HornSound(this)
        remote = RemoteMap(this)
        HornMediaService.start(this)
        learningState.intValue = remote.learningSlot
        getSharedPreferences("horn_remote", MODE_PRIVATE)
            .registerOnSharedPreferenceChangeListener(remotePrefsListener)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Screen()
                }
            }
        }
    }

    /**
     * Touches de la télécommande quand l'appli est au premier plan. Si le service d'accessibilité
     * est actif, il reçoit déjà la touche avant nous et la consomme.
     */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action != KeyEvent.ACTION_DOWN || event.repeatCount > 0) {
            return super.dispatchKeyEvent(event)
        }
        if (event.keyCode in VOLUME_KEYS) return super.dispatchKeyEvent(event)

        val learning = remote.learningSlot
        if (learning >= 0) {
            remote.learn(learning, event.keyCode)
            remote.learningSlot = -1
            learningState.intValue = -1
            return true
        }
        val slot = remote.slotFor(event.keyCode) ?: return super.dispatchKeyEvent(event)
        horn.honk(slot)
        return true
    }

    override fun onStop() {
        super.onStop()
        horn.stop()
    }

    override fun onDestroy() {
        getSharedPreferences("horn_remote", MODE_PRIVATE)
            .unregisterOnSharedPreferenceChangeListener(remotePrefsListener)
        super.onDestroy()
    }

    private fun accessibilityEnabled(): Boolean {
        val enabled = Settings.Secure.getString(
            contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabled.contains(ComponentName(this, HornAccessService::class.java).flattenToString())
    }

    @Composable
    private fun Screen() {
        // Lire la valeur rend cet écran sensible aux changements de la télécommande.
        remoteTick.intValue
        var selected by remember { mutableIntStateOf(0) }
        var status by remember { mutableStateOf("") }
        var volume by remember { mutableFloatStateOf(horn.volume) }
        var count by remember { mutableIntStateOf(remote.visibleCount) }
        var soundVersion by remember { mutableIntStateOf(0) }

        val picker = rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                status = if (horn.importSound(selected, uri)) {
                    "Son importé pour le bouton ${selected + 1}."
                } else {
                    "Import impossible."
                }
                soundVersion++
            }
        }

        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Bouton choisi : ${selected + 1}", modifier = Modifier.padding(top = 8.dp))
            Text(
                if (horn.hasCustom(selected)) "Son : importé" else "Son : par défaut",
                modifier = Modifier.padding(top = 4.dp)
            )
            Row(
                modifier = Modifier.padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(onClick = { picker.launch(arrayOf("audio/*")) }) { Text("Importer un son") }
                OutlinedButton(onClick = {
                    horn.resetSound(selected)
                    status = "Son par défaut rétabli."
                    soundVersion++
                }) { Text("Son par défaut") }
            }
            Text(status, modifier = Modifier.padding(top = 8.dp))

            Text("Volume : ${(volume * 100).toInt()} %", modifier = Modifier.padding(top = 24.dp))
            Slider(
                value = volume,
                onValueChange = {
                    volume = it
                    horn.volume = it
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)
            )

            Button(
                modifier = Modifier.padding(top = 24.dp),
                onClick = { horn.honk(horn.bigSlot) }
            ) { Text("KLAXON") }
            Text("Son du gros bouton : bouton ${horn.bigSlot + 1}", modifier = Modifier.padding(top = 8.dp))
            OutlinedButton(onClick = { horn.bigSlot = selected }) { Text("Utiliser le bouton choisi") }

            Text("Télécommande Bluetooth", modifier = Modifier.padding(top = 32.dp))
            val accessOn = accessibilityEnabled()
            Text(
                if (accessOn) "Accessibilité : activée (écran éteint possible)"
                else "Accessibilité : désactivée (nécessaire pour écran éteint)",
                modifier = Modifier.padding(top = 4.dp)
            )
            if (!accessOn) {
                OutlinedButton(
                    modifier = Modifier.padding(top = 4.dp),
                    onClick = { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                ) { Text("Ouvrir les réglages d'accessibilité") }
            }

            for (slot in 0 until count) {
                val key = remote.keyFor(slot)
                val label = if (key < 0) "Aucun bouton appris"
                else KeyEvent.keyCodeToString(key).removePrefix("KEYCODE_")
                val waiting = learningState.intValue == slot
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Bouton ${slot + 1}")
                        Text(if (waiting) "Appuie sur une touche de la télécommande…" else label)
                    }
                    OutlinedButton(onClick = { selected = slot }) {
                        Text(if (selected == slot) "Son ✓" else "Son")
                    }
                    Button(onClick = {
                        selected = slot
                        val next = if (waiting) -1 else slot
                        remote.learningSlot = next
                        learningState.intValue = next
                    }) { Text(if (waiting) "Annuler" else "Apprendre") }
                    OutlinedButton(onClick = { remote.clear(slot); soundVersion++ }) { Text("Effacer") }
                }
            }
            if (count < RemoteMap.MAX) {
                OutlinedButton(
                    modifier = Modifier.padding(top = 16.dp),
                    onClick = {
                        count = (count + 1).coerceAtMost(RemoteMap.MAX)
                        remote.visibleCount = count
                    }
                ) { Text("Ajouter un bouton") }
            }
        }
    }

    companion object {
        private val VOLUME_KEYS = setOf(
            KeyEvent.KEYCODE_VOLUME_UP,
            KeyEvent.KEYCODE_VOLUME_DOWN,
            KeyEvent.KEYCODE_VOLUME_MUTE
        )
    }
}
