"""Prépare le projet Android généré par Capacitor.

Ajoute les permissions dont GyroRider Horn a besoin (vibration, écran allumé),
verrouille l'orientation en portrait et remplace l'icône de lancement par icon.png.
Lancé depuis la racine du dépôt, après `npx cap add android`.
"""
import glob
import os
import shutil

MAIN = os.path.join("android", "app", "src", "main")
MANIFEST = os.path.join(MAIN, "AndroidManifest.xml")
RES = os.path.join(MAIN, "res")

# Permissions
PERMISSIONS = [
    "VIBRATE",
    "WAKE_LOCK",
]
with open(MANIFEST, encoding="utf-8") as f:
    manifest = f.read()

marker = '<uses-permission android:name="android.permission.INTERNET" />'
if marker not in manifest:
    raise SystemExit("Permission INTERNET introuvable dans AndroidManifest.xml")

extra = "".join(
    '\n    <uses-permission android:name="android.permission.%s" />' % p
    for p in PERMISSIONS
    if p not in manifest
)
manifest = manifest.replace(marker, marker + extra)
with open(MANIFEST, "w", encoding="utf-8") as f:
    f.write(manifest)
print("Permissions ajoutées :", ", ".join(PERMISSIONS))

# Orientation : portrait uniquement, jamais en paysage
with open(MANIFEST, encoding="utf-8") as f:
    manifest = f.read()
if "android:screenOrientation" not in manifest:
    if "<activity" not in manifest:
        raise SystemExit("Balise <activity> introuvable dans AndroidManifest.xml")
    manifest = manifest.replace("<activity", '<activity\n            android:screenOrientation="portrait"', 1)
    with open(MANIFEST, "w", encoding="utf-8") as f:
        f.write(manifest)
print("Orientation verrouillée en portrait")

# Icône : on retire l'icône adaptative du modèle et on utilise les PNG classiques
shutil.rmtree(os.path.join(RES, "mipmap-anydpi-v26"), ignore_errors=True)
for folder in glob.glob(os.path.join(RES, "mipmap-*dpi")):
    for name in ("ic_launcher.png", "ic_launcher_round.png"):
        shutil.copyfile("icon.png", os.path.join(folder, name))
print("Icône remplacée par icon.png")

# Écran de démarrage : logo actuel sur fond bleu doux (le modèle Capacitor affiche sinon son image par défaut)
import re as _re
drawable = os.path.join(RES, "drawable")
os.makedirs(drawable, exist_ok=True)
shutil.copyfile(os.path.join("scripts", "splash_icon.png"), os.path.join(drawable, "splash_icon.png"))
styles_path = os.path.join(RES, "values", "styles.xml")
with open(styles_path, encoding="utf-8") as f:
    styles = f.read()
launch = '''<style name="AppTheme.NoActionBarLaunch" parent="Theme.SplashScreen">
        <item name="windowSplashScreenBackground">#eaf3fb</item>
        <item name="windowSplashScreenAnimatedIcon">@drawable/splash_icon</item>
        <item name="postSplashScreenTheme">@style/AppTheme.NoActionBar</item>
    </style>'''
styles, n = _re.subn(r'<style name="AppTheme\.NoActionBarLaunch"[^>]*>.*?</style>', launch, styles, flags=_re.S)
if n != 1:
    raise SystemExit("Style AppTheme.NoActionBarLaunch introuvable dans styles.xml")
with open(styles_path, "w", encoding="utf-8") as f:
    f.write(styles)
print("Écran de démarrage remplacé par le logo actuel")

# Signature de production (optionnelle) : la clé vient uniquement de l'environnement (secrets GitHub Actions).
# Sans clé, l'APK reste signé avec la clé debug et le workflow l'indique clairement comme APK de TEST.
gradle_path = os.path.join("android", "app", "build.gradle")
with open(gradle_path, encoding="utf-8") as f:
    gradle = f.read()
if os.environ.get("KEYSTORE_FILE") and "signingConfigs.release" not in gradle:
    signing = '''    signingConfigs {
        release {
            storeFile file(System.getenv("KEYSTORE_FILE"))
            storePassword System.getenv("KEYSTORE_PASSWORD")
            keyAlias System.getenv("KEY_ALIAS")
            keyPassword System.getenv("KEY_PASSWORD")
        }
    }
    buildTypes {'''
    if "    buildTypes {" not in gradle or "        release {" not in gradle:
        raise SystemExit("Bloc buildTypes/release introuvable dans build.gradle")
    gradle = gradle.replace("    buildTypes {", signing, 1)
    gradle = gradle.replace("        release {", "        release {\n            signingConfig signingConfigs.release", 1)
    with open(gradle_path, "w", encoding="utf-8") as f:
        f.write(gradle)
    print("Signature de production configurée")
# Sécurité : pas de sauvegarde automatique Android ni de trafic HTTP en clair
with open(MANIFEST, encoding="utf-8") as f:
    manifest = f.read()
if 'android:allowBackup="true"' in manifest:
    manifest = manifest.replace('android:allowBackup="true"', 'android:allowBackup="false"\n        android:usesCleartextTraffic="false"', 1)
    with open(MANIFEST, "w", encoding="utf-8") as f:
        f.write(manifest)
    print("Sauvegarde automatique et trafic en clair désactivés")
# Version de l'application : 1.0
if os.path.exists(gradle_path):
    with open(gradle_path, encoding="utf-8") as f:
        gradle = f.read()
    gradle = __import__("re").sub(r'versionName\s+"[^"]*"', 'versionName "1.0"', gradle, count=1)
    with open(gradle_path, "w", encoding="utf-8") as f:
        f.write(gradle)
    print("versionName = 1.0")

# Klaxon en arrière-plan (Bluetooth, écran éteint) : plugin Capacitor + service média
java_dir = os.path.join(MAIN, "java", "com", "unihorn", "app")
for name in ("HornBridgePlugin.java", "HornService.java"):
    shutil.copyfile(os.path.join("scripts", "android", name), os.path.join(java_dir, name))
act_path = os.path.join(java_dir, "MainActivity.java")
with open(act_path, encoding="utf-8") as f:
    act = f.read()
if "HornBridgePlugin" not in act:
    if "super.onCreate" not in act:
        # MainActivity vide du modèle Capacitor : on la remplace
        act = """package com.unihorn.app;

import android.os.Bundle;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(HornBridgePlugin.class);
        super.onCreate(savedInstanceState);
    }
}
"""
    else:
        act = act.replace("super.onCreate", "registerPlugin(HornBridgePlugin.class);\n        super.onCreate", 1)
    with open(act_path, "w", encoding="utf-8") as f:
        f.write(act)
with open(MANIFEST, encoding="utf-8") as f:
    manifest = f.read()
for perm in ("FOREGROUND_SERVICE", "FOREGROUND_SERVICE_MEDIA_PLAYBACK", "POST_NOTIFICATIONS"):
    tag = '<uses-permission android:name="android.permission.%s" />' % perm
    if tag not in manifest:
        manifest = manifest.replace("</manifest>", "    " + tag + "\n</manifest>", 1)
if "HornService" not in manifest:
    manifest = manifest.replace(
        "</application>",
        '    <service android:name=".HornService" android:exported="false" android:foregroundServiceType="mediaPlayback" />\n    </application>', 1)
with open(MANIFEST, "w", encoding="utf-8") as f:
    f.write(manifest)
print("Service klaxon en arrière-plan ajouté")
