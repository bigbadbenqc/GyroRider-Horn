package com.unihorn.kotlin

import android.content.Intent
import android.service.quicksettings.TileService
import androidx.core.content.ContextCompat

/**
 * Tuile des réglages rapides : un appui klaxonne sans ouvrir l'appli.
 * Passe par le service de télécommande, qui applique le verrouillage du gros bouton.
 */
class HornTileService : TileService() {

    override fun onClick() {
        super.onClick()
        ContextCompat.startForegroundService(
            this,
            Intent(this, HornMediaService::class.java).setAction(HornMediaService.ACTION_HONK)
        )
    }
}
