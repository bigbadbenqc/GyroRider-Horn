package com.unihorn.app;

import android.webkit.JavascriptInterface;

/** Pont de diagnostic : la page web lit le journal des touches du service natif. */
public class HornNativeBridge {
    @JavascriptInterface
    public String getLog() {
        return HornMediaService.getLog();
    }

    @JavascriptInterface
    public void clearLog() {
        HornMediaService.clearLog();
    }
}
