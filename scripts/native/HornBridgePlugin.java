package com.unihorn.app;

import android.Manifest;
import android.content.Intent;
import android.os.Build;
import android.util.Base64;

import com.getcapacitor.JSObject;
import com.getcapacitor.PermissionState;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;

import java.io.File;
import java.io.FileOutputStream;

/** Pont JavaScript → service de klaxon en arrière-plan. Méthodes : enable({key,sound,volume,title,text}), disable(). */
@CapacitorPlugin(
        name = "HornBridge",
        permissions = @Permission(strings = {Manifest.permission.POST_NOTIFICATIONS}, alias = "notifications")
)
public class HornBridgePlugin extends Plugin {

    private boolean needsPermission() {
        return Build.VERSION.SDK_INT >= 33 && getPermissionState("notifications") != PermissionState.GRANTED;
    }

    @PluginMethod
    public void enable(PluginCall call) {
        if (needsPermission()) {
            requestPermissionForAlias("notifications", call, "permissionResult");
            return;
        }
        start(call);
    }

    @PermissionCallback
    private void permissionResult(PluginCall call) {
        if (needsPermission()) {
            JSObject r = new JSObject();
            r.put("enabled", false);
            call.resolve(r);
            return;
        }
        start(call);
    }

    private void start(PluginCall call) {
        try {
            String b64 = call.getString("sound", "");
            if (b64 != null && !b64.isEmpty()) {
                File f = new File(getContext().getFilesDir(), "horn.snd");
                try (FileOutputStream o = new FileOutputStream(f)) {
                    o.write(Base64.decode(b64, Base64.DEFAULT));
                }
            }
            Intent i = new Intent(getContext(), HornService.class).setAction(HornService.ACTION_START);
            i.putExtra("key", call.getString("key", ""));
            i.putExtra("volume", call.getFloat("volume", 0.8f));
            i.putExtra("title", call.getString("title", "GyroRider Horn"));
            i.putExtra("text", call.getString("text", ""));
            if (Build.VERSION.SDK_INT >= 26) getContext().startForegroundService(i);
            else getContext().startService(i);
            JSObject r = new JSObject();
            r.put("enabled", true);
            call.resolve(r);
        } catch (Exception e) {
            call.reject("Activation impossible");
        }
    }

    @PluginMethod
    public void disable(PluginCall call) {
        try {
            getContext().startService(new Intent(getContext(), HornService.class).setAction(HornService.ACTION_STOP));
        } catch (Exception ignored) {
        }
        call.resolve();
    }
}
