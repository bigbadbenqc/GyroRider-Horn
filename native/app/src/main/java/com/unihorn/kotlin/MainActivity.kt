package com.unihorn.kotlin

import android.os.Bundle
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

    /** Bouton en attente d'apprentissage d'une touche de la télécommande, ou null. */
    private val learningSlot = mutableStateOf<Int?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        horn = HornSound(this)
        remote = RemoteMap(this)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Screen()
                }
            }
        }
    }

    /** Touches de la télécommande, reçues quand l'appli est au premier plan. */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action != KeyEvent.ACTION_DOWN || event.repeatCount > 0) {
            return super.dispatchKeyEvent(event)
        }
        // Les boutons de volume restent réservés au volume du téléphone.
        if (event.keyCode in VOLUME_KEYS) return super.dispatchKeyEvent(event)

        val learning = learningSlot.value
        if (learning != null) {
            remote.learn(learning, event.keyCode)
            learningSlot.value = null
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

    @Suppress("FunctionName")
    @androidx.compose.runtime.Composable
    private fun Screen() {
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
            Text("Bouton du son : ${selected + 1}")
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
                onClick = { horn.honk(selected) }
            ) { Text("KLAXON") }

            Text("Télécommande Bluetooth", modifier = Modifier.padding(top = 32.dp))
            for (slot in 0 until count) {
                val key = remote.keyFor(slot)
                val label = if (key < 0) "Aucun bouton appris"
                else KeyEvent.keyCodeToString(key).removePrefix("KEYCODE_")
                val waiting = learningSlot.value == slot
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Bouton ${slot + 1}")
                        Text(if (waiting) "Appuie sur une touche de la télécommande…" else label)
                    }
                    Button(onClick = {
                        selected = slot
                        learningSlot.value = if (waiting) null else slot
                    }) { Text(if (waiting) "Annuler" else "Apprendre") }
                    OutlinedButton(onClick = { remote.clear(slot) }) { Text("Effacer") }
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
            // Recompose après un apprentissage ou un import.
            if (soundVersion < 0) Text("")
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
