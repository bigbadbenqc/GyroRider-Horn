package com.unihorn.app;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.content.SharedPreferences;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

/**
 * Service d'accessibilité : reçoit les touches de la télécommande Bluetooth,
 * même quand une autre app est au premier plan et écran éteint.
 *
 * Jusqu'à trois boutons appris, un par son (bouton 1, 2, 3).
 * L'utilisateur active le service une fois dans les réglages d'accessibilité,
 * puis apprend chaque bouton depuis l'app. Les touches de volume ne peuvent pas
 * être apprises : Android les réserve.
 */
public class HornAccessService extends AccessibilityService {
    static final int SLOTS = 3;
    private static final String PREFS = "horn";
    private static final String K_LEARNING_SLOT = "learning_slot";

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** Clé de préférence du bouton appris : « learned » pour le bouton 1 (ancienne version). */
    private static String keyName(int slot) {
        return slot == 0 ? "learned" : "learned" + slot;
    }

    /** Code Android du bouton appris pour ce son, ou -1. */
    static int learnedKey(Context c, int slot) {
        return prefs(c).getInt(keyName(slot), -1);
    }

    /** Son (0..2) dont le bouton est en attente d'apprentissage, ou -1. */
    static int learningSlot(Context c) {
        return prefs(c).getInt(K_LEARNING_SLOT, -1);
    }

    static boolean isLearning(Context c) {
        return learningSlot(c) >= 0;
    }

    static void startLearn(Context c, int slot) {
        prefs(c).edit().putInt(K_LEARNING_SLOT, slot).apply();
    }

    static void cancelLearn(Context c) {
        prefs(c).edit().putInt(K_LEARNING_SLOT, -1).apply();
    }

    static void clearLearned(Context c, int slot) {
        prefs(c).edit().remove(keyName(slot)).apply();
    }

    /** Son (0..2) associé à ce code de touche, ou -1. */
    static int slotForKey(Context c, int code) {
        if (code < 0) return -1;
        for (int i = 0; i < SLOTS; i++) {
            if (learnedKey(c, i) == code) return i;
        }
        return -1;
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
        boolean down = event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0;

        // Diagnostic : toute touche reçue par le service (répétitions ignorées)
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
            HornMediaService.log("accessibilité reçoit : " + KeyEvent.keyCodeToString(code)
                    + (isLearning(this) ? " (apprentissage)" : ""));
        }

        int learning = learningSlot(this);
        if (learning >= 0) {
            if (down) {
                if (isVolume(code)) {
                    HornMediaService.log("volume ignoré (réservé à Android)");
                    return false;
                }
                prefs(this).edit().putInt(keyName(learning), code).putInt(K_LEARNING_SLOT, -1).apply();
                HornMediaService.log("bouton " + (learning + 1) + " appris : " + KeyEvent.keyCodeToString(code));
            }
            return false;
        }

        int slot = slotForKey(this, code);
        if (slot < 0) return false;

        if (down) {
            HornMediaService.log("accessibilité : " + KeyEvent.keyCodeToString(code) + " -> klaxon " + (slot + 1));
            HornMediaService.requestHonk(this, slot);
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
