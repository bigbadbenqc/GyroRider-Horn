package com.unihorn.app;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.content.SharedPreferences;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

/**
 * Service d'accessibilité : reçoit les touches de la télécommande Bluetooth,
 * même quand une autre app (navigation, etc.) est au premier plan et écran éteint.
 *
 * Même principe que l'app Key Mapper : l'utilisateur active le service une fois
 * dans les réglages d'accessibilité, puis apprend le bouton voulu dans l'app.
 *
 * Quand l'app est visible, le service ne fait rien : la page web gère alors les
 * touches (pour éviter un double klaxon). Les touches de volume ne peuvent pas
 * être apprises : Android les réserve.
 */
public class HornAccessService extends AccessibilityService {
    private static final String PREFS = "horn";
    private static final String K_LEARNED = "learned";
    private static final String K_LEARNING = "learning";

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** Code Android du bouton appris, ou -1. */
    static int learnedKey(Context c) {
        return prefs(c).getInt(K_LEARNED, -1);
    }

    static boolean isLearning(Context c) {
        return prefs(c).getBoolean(K_LEARNING, false);
    }

    static void startLearn(Context c) {
        prefs(c).edit().putBoolean(K_LEARNING, true).apply();
    }

    static void cancelLearn(Context c) {
        prefs(c).edit().putBoolean(K_LEARNING, false).apply();
    }

    static void clearLearned(Context c) {
        prefs(c).edit().remove(K_LEARNED).putBoolean(K_LEARNING, false).apply();
    }

    private static boolean isVolume(int code) {
        return code == KeyEvent.KEYCODE_VOLUME_UP
                || code == KeyEvent.KEYCODE_VOLUME_DOWN
                || code == KeyEvent.KEYCODE_VOLUME_MUTE;
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        // Le filtre des touches doit être actif, sinon onKeyEvent n'est jamais appelé.
        // Il est normalement défini par res/xml/horn_accessibility.xml ; on le force ici.
        android.accessibilityservice.AccessibilityServiceInfo info = getServiceInfo();
        boolean before = info != null && (info.flags & android.accessibilityservice.AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS) != 0;
        if (info != null) {
            info.flags |= android.accessibilityservice.AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS;
            setServiceInfo(info);
        }
        HornMediaService.log("accessibilité active (filtre touches avant=" + before + ")");
    }

    @Override
    public boolean onKeyEvent(KeyEvent event) {
        int code = event.getKeyCode();

        // Diagnostic : toute touche reçue par le service (répétitions ignorées)
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
            HornMediaService.log("accessibilité reçoit : " + KeyEvent.keyCodeToString(code)
                    + (isLearning(this) ? " (apprentissage)" : ""));
        }

        if (isLearning(this)) {
            if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
                if (isVolume(code)) {
                    HornMediaService.log("volume ignoré (réservé à Android)");
                    return false;
                }
                prefs(this).edit().putInt(K_LEARNED, code).putBoolean(K_LEARNING, false).apply();
                HornMediaService.log("bouton appris : " + KeyEvent.keyCodeToString(code));
            }
            return false;
        }

        int learned = learnedKey(this);
        if (learned < 0 || code != learned) return false;

        // Toujours klaxonner ici (la page web n'est pas associée à ce bouton par défaut).
        // Sinon la touche part vers la musique.
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
            HornMediaService.log("accessibilité : " + KeyEvent.keyCodeToString(code) + " -> klaxon");
            HornMediaService.requestHonk(this);
        }
        return true; // le bouton appris ne va pas aussi à la session média
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Non utilisé : on ne demande que les touches.
    }

    @Override
    public void onInterrupt() {
        // Non utilisé.
    }
}
