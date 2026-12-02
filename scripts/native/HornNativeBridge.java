package com.unihorn.app;

import android.content.Context;
import android.util.Base64;
import android.webkit.JavascriptInterface;

import java.io.File;
import java.io.FileOutputStream;

/**
 * Pont entre la page web et le service natif.
 * - Journal de diagnostic (getLog / clearLog).
 * - Son importé : la page envoie le fichier en base64, le service le joue écran éteint.
 *   Chaîne vide = retour au klaxon par défaut.
 */
public class HornNativeBridge {
    private final Context context;

    public HornNativeBridge(Context context) {
        this.context = context.getApplicationContext();
    }

    @JavascriptInterface
    public String getLog() {
        return HornMediaService.getLog();
    }

    @JavascriptInterface
    public void clearLog() {
        HornMediaService.clearLog();
    }

    @JavascriptInterface
    public boolean setCustomSound(String base64) {
        File f = HornMediaService.customFile(context);
        try {
            if (base64 == null || base64.isEmpty()) {
                if (f.exists()) f.delete();
                return true;
            }
            byte[] data = Base64.decode(base64, Base64.DEFAULT);
            try (FileOutputStream out = new FileOutputStream(f)) {
                out.write(data);
            }
            HornMediaService.log("son importé reçu (" + data.length + " octets)");
            return true;
        } catch (Exception e) {
            HornMediaService.log("erreur son importé : " + e.getMessage());
            return false;
        }
    }
}
