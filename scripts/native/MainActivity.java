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
    public boolean dispatchKeyEvent(KeyEvent event) {
        HornMediaService.log("activité " + KeyEvent.keyCodeToString(event.getKeyCode()) + " action=" + event.getAction() + " rep=" + event.getRepeatCount());
        return super.dispatchKeyEvent(event);
    }
}
