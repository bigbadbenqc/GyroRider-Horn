package com.unihorn.app;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.KeyEvent;

import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getBridge() != null) {
            getBridge().getWebView().addJavascriptInterface(new HornNativeBridge(this), "HornNative");
        }
        Intent service = new Intent(this, HornMediaService.class);
        if (Build.VERSION.SDK_INT >= 26) {
            startForegroundService(service);
        } else {
            startService(service);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        HornMediaService.appVisible = true;
    }

    @Override
    public void onPause() {
        super.onPause();
        HornMediaService.appVisible = false;
    }

    /** Bouton Retour d'Android : la page revient d'un écran en arrière ; l'app ne se ferme que sur l'accueil. */
    @Override
    public void onBackPressed() {
        if (getBridge() == null || getBridge().getWebView() == null) {
            super.onBackPressed();
            return;
        }
        getBridge().getWebView().evaluateJavascript(
                "(window.__backHandled ? window.__backHandled() : false)",
                new android.webkit.ValueCallback<String>() {
                    @Override
                    public void onReceiveValue(String value) {
                        if (!"true".equals(value)) MainActivity.super.onBackPressed();
                    }
                });
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        HornMediaService.log("activité " + KeyEvent.keyCodeToString(event.getKeyCode()) + " action=" + event.getAction() + " rep=" + event.getRepeatCount());
        return super.dispatchKeyEvent(event);
    }
}
