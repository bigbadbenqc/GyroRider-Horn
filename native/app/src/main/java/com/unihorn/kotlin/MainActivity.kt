package com.unihorn.kotlin

import android.os.Bundle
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        horn = HornSound(this)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    var selected by remember { mutableIntStateOf(0) }
                    var status by remember { mutableStateOf("") }
                    var volume by remember { mutableFloatStateOf(horn.volume) }
                    // Version du son du bouton : change après un import ou une remise à zéro.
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
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Bouton choisi : ${selected + 1}")
                        Text(
                            if (horn.hasCustom(selected)) "Son : importé" else "Son : par défaut",
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        Row(
                            modifier = Modifier.padding(top = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            listOf(0, 1, 2).forEach { slot ->
                                Button(onClick = { selected = slot; soundVersion++ }) { Text("${slot + 1}") }
                            }
                        }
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

                        Text(
                            "Volume : ${(volume * 100).toInt()} %",
                            modifier = Modifier.padding(top = 24.dp)
                        )
                        Slider(
                            value = volume,
                            onValueChange = {
                                volume = it
                                horn.volume = it
                            },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)
                        )

                        Button(
                            modifier = Modifier.padding(top = 32.dp),
                            onClick = { horn.honk(selected) }
                        ) { Text("KLAXON") }
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        horn.stop()
    }
}
