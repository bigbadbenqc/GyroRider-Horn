package com.unihorn.app;

import android.content.Context;
import android.webkit.JavascriptInterface;

/**
 * Pont entre la page web et le service natif : la page envoie le son choisi
 * (0, 1 ou 2) et le service le joue quand Play est pressé écran éteint.
 */
public class HornNativeBridge {
    private final Context context;

    public HornNativeBridge(Context context) {
        this.context = context.getApplicationContext();
    }

    @JavascriptInterface
    public void setSound(int index) {
        context.getSharedPreferences("horn", Context.MODE_PRIVATE)
                .edit().putInt("sound", index).apply();
    }
}
