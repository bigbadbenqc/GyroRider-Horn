package com.unihorn.kotlin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Bouton choisi : ${selected + 1}")
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            listOf(0, 1, 2).forEach { slot ->
                                Button(onClick = { selected = slot }) { Text("${slot + 1}") }
                            }
                        }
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
