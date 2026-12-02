package com.unihorn.app;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
import android.util.Base64;
import android.view.KeyEvent;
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

    /** Mode boucle : un appui démarre la boucle, un autre l'arrête. */
    @JavascriptInterface
    public void setLoop(boolean on) {
        HornAccessService.prefs(context).edit().putBoolean("loop", on).apply();
    }

    /** Heure (ms) du dernier klaxon natif, ou 0. */
    @JavascriptInterface
    public long lastHonk() {
        return HornMediaService.lastHonkMs;
    }

    /** Le service d'accessibilité est-il activé dans les réglages Android ? */
    @JavascriptInterface
    public boolean accessibilityEnabled() {
        String enabled = Settings.Secure.getString(context.getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (enabled == null) return false;
        return enabled.contains(new ComponentName(context, HornAccessService.class).flattenToString());
    }

    /** Ouvre les réglages d'accessibilité pour activer le service. */
    @JavascriptInterface
    public void openAccessibilitySettings() {
        context.startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    /** Commence à attendre le prochain bouton à apprendre. */
    @JavascriptInterface
    public void startLearn() {
        HornMediaService.log("apprentissage du bouton demandé");
        HornAccessService.startLearn(context);
    }

    /** Annule l'attente d'un bouton. */
    @JavascriptInterface
    public void cancelLearn() {
        HornAccessService.cancelLearn(context);
    }

    @JavascriptInterface
    public boolean isLearning() {
        return HornAccessService.isLearning(context);
    }

    /** Nom Android du bouton appris (ex. KEYCODE_MEDIA_PLAY), ou chaîne vide. */
    @JavascriptInterface
    public String getLearned() {
        int k = HornAccessService.learnedKey(context);
        return k < 0 ? "" : KeyEvent.keyCodeToString(k);
    }

    @JavascriptInterface
    public void clearLearned() {
        HornAccessService.clearLearned(context);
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
