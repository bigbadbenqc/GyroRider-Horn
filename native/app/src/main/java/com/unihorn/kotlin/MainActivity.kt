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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    private lateinit var horn: HornSound
    private lateinit var remote: RemoteMap
    private lateinit var look: AppearanceStore

    /** Bouton en attente d'apprentissage affiché à l'écran (-1 = aucun). */
    private val learningState = mutableIntStateOf(-1)

    /** Incrémenté dès que les touches changent (y compris apprises par le service d'accessibilité). */
    private val remoteTick = mutableIntStateOf(0)

    /** Incrémenté à chaque changement d'apparence, pour refaire le thème. */
    private val lookTick = mutableIntStateOf(0)

    /** Référence forte : SharedPreferences ne garde que des références faibles. */
    private val remotePrefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        learningState.intValue = remote.learningSlot
        remoteTick.intValue++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        horn = HornSound(this)
        remote = RemoteMap(this)
        look = AppearanceStore(this)
        learningState.intValue = remote.learningSlot
        getSharedPreferences("horn_remote", MODE_PRIVATE)
            .registerOnSharedPreferenceChangeListener(remotePrefsListener)
        HornMediaService.start(this)
        setContent {
            lookTick.intValue
            val palette = Presets.palette(look.preset)
            val bitmap = remember(lookTick.intValue) { look.bitmap() }
            MaterialTheme(colorScheme = schemeFor(palette)) {
                Box(modifier = Modifier.fillMaxSize().background(palette.bg)) {
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier.fillMaxSize()
                                .background(Color.Black.copy(alpha = look.dim / 100f))
                        )
                    }
                    Surface(
                        modifier = Modifier.fillMaxSize().padding(top = 24.dp),
                        color = palette.surface.copy(alpha = look.opacity / 100f),
                        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                    ) {
                        Screen(onAppearanceChanged = { lookTick.intValue++ })
                    }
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
        horn.press(slot)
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
    private fun Screen(onAppearanceChanged: () -> Unit) {
        // Lire la valeur rend cet écran sensible aux changements de la télécommande.
        remoteTick.intValue
        var selected by remember { mutableIntStateOf(0) }
        var status by remember { mutableStateOf("") }
        var volume by remember { mutableFloatStateOf(horn.volume) }
        var count by remember { mutableIntStateOf(remote.visibleCount) }
        var soundVersion by remember { mutableIntStateOf(0) }
        var locked by remember { mutableStateOf(horn.locked) }
        var loop by remember { mutableStateOf(horn.loop) }
        var opacity by remember { mutableFloatStateOf(look.opacity.toFloat()) }
        var dim by remember { mutableFloatStateOf(look.dim.toFloat()) }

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
        val imagePicker = rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                if (look.importImage(this, uri)) {
                    status = "Photo de fond appliquée."
                    onAppearanceChanged()
                } else {
                    status = "Import de la photo impossible."
                }
            }
        }
        val compact = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 4.dp)
        val palette = Presets.palette(look.preset)

        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Bouton choisi : ${selected + 1} · ${if (horn.hasCustom(selected)) "son importé" else "son par défaut"}")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(contentPadding = compact, onClick = { picker.launch(arrayOf("audio/*")) }) {
                    Text("Importer un son")
                }
                OutlinedButton(contentPadding = compact, onClick = {
                    horn.resetSound(selected)
                    status = "Son par défaut rétabli."
                    soundVersion++
                }) { Text("Son par défaut") }
            }
            if (status.isNotEmpty()) Text(status)

            Text("Volume : ${(volume * 100).toInt()} %")
            Slider(
                value = volume,
                onValueChange = {
                    volume = it
                    horn.volume = it
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            )

            Button(enabled = !locked, onClick = { horn.press(horn.bigSlot) }) {
                Text(if (locked) "VERROUILLÉ" else "KLAXON")
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Verrouiller le bouton")
                Switch(checked = locked, onCheckedChange = {
                    locked = it
                    horn.locked = it
                    if (it) horn.stop()
                })
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Jouer en boucle")
                Switch(checked = loop, onCheckedChange = {
                    loop = it
                    horn.loop = it
                    horn.stop()
                })
            }
            Text("Son du gros bouton : bouton ${horn.bigSlot + 1}")
            OutlinedButton(contentPadding = compact, onClick = { horn.bigSlot = selected }) {
                Text("Utiliser le bouton choisi")
            }

            Text("Télécommande Bluetooth")
            val accessOn = accessibilityEnabled()
            Text(
                if (accessOn) "Accessibilité : activée (secours)"
                else "Accessibilité : non utilisée (la session média suffit)"
            )
            for (slot in 0 until count) {
                val key = remote.keyFor(slot)
                val label = if (key < 0) "aucun bouton appris"
                else KeyEvent.keyCodeToString(key).removePrefix("KEYCODE_")
                val waiting = learningState.intValue == slot
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Bouton ${slot + 1} : " + if (waiting) "appuie sur une touche…" else label
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(contentPadding = compact, onClick = { selected = slot }) {
                            Text(if (selected == slot) "Son ✓" else "Son")
                        }
                        Button(contentPadding = compact, onClick = {
                            selected = slot
                            val next = if (waiting) -1 else slot
                            remote.learningSlot = next
                            learningState.intValue = next
                        }) { Text(if (waiting) "Annuler" else "Apprendre") }
                        TextButton(contentPadding = compact, onClick = {
                            remote.clear(slot)
                            soundVersion++
                        }) { Text("Effacer") }
                    }
                }
            }
            if (count < RemoteMap.MAX) {
                OutlinedButton(contentPadding = compact, onClick = {
                    count = (count + 1).coerceAtMost(RemoteMap.MAX)
                    remote.visibleCount = count
                }) { Text("Ajouter un bouton") }
            }

            Text("Apparence", modifier = Modifier.padding(top = 16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Presets.names.forEach { name ->
                    val p = Presets.palette(name)
                    val chosen = look.preset == name
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(p.bg)
                            .clickable {
                                look.preset = name
                                onAppearanceChanged()
                            }
                            .padding(if (chosen) 0.dp else 0.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (chosen) 18.dp else 14.dp)
                                .clip(CircleShape)
                                .background(p.primary)
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(contentPadding = compact, onClick = {
                    imagePicker.launch(arrayOf("image/*"))
                }) { Text("Ma photo de fond") }
                OutlinedButton(contentPadding = compact, onClick = {
                    look.removeImage()
                    status = "Photo retirée."
                    onAppearanceChanged()
                }) { Text("Retirer") }
            }
            Text("Transparence de l'interface : ${opacity.toInt()} %")
            Slider(
                value = opacity,
                valueRange = 35f..100f,
                onValueChange = {
                    opacity = it
                    look.opacity = it.toInt()
                    onAppearanceChanged()
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            )
            Text("Assombrir le fond : ${dim.toInt()} %")
            Slider(
                value = dim,
                valueRange = 0f..80f,
                onValueChange = {
                    dim = it
                    look.dim = it.toInt()
                    onAppearanceChanged()
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            )
            Text(palette.fg.toString().let { "" })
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
