"""Ajoute le service de lecture média natif au projet Android généré par Capacitor.

La touche Play d'une télécommande Bluetooth déclenche alors le klaxon natif,
même écran éteint. Lancé depuis la racine du dépôt, après `npx cap add android`
et après scripts/android_setup.py.
"""
import base64
import os
import re
import shutil

BASE = os.path.join("android", "app", "src", "main")
JAVA_DIR = os.path.join(BASE, "java", "com", "unihorn", "app")
RAW_DIR = os.path.join(BASE, "res", "raw")
MANIFEST = os.path.join(BASE, "AndroidManifest.xml")
GRADLE = os.path.join("android", "app", "build.gradle")
NATIVE = os.path.join("scripts", "native")
HTML = "index.html"  # contient le klaxon de vélo par défaut (DEFAULT_SOUND_B64)

os.makedirs(JAVA_DIR, exist_ok=True)
os.makedirs(RAW_DIR, exist_ok=True)

# Code Java
for name in ("HornMediaService.java", "HornAccessService.java", "HornNativeBridge.java", "MainActivity.java"):
    shutil.copy(os.path.join(NATIVE, name), JAVA_DIR)
print("Fichiers Java copiés")

# Configuration du service d'accessibilité (touches de la télécommande)
XML_DIR = os.path.join(BASE, "res", "xml")
VALUES_DIR = os.path.join(BASE, "res", "values")
os.makedirs(XML_DIR, exist_ok=True)
os.makedirs(VALUES_DIR, exist_ok=True)
with open(os.path.join(XML_DIR, "horn_accessibility.xml"), "w", encoding="utf-8") as f:
    f.write(
        '<?xml version="1.0" encoding="utf-8"?>\n'
        '<accessibility-service xmlns:android="http://schemas.android.com/apk/res/android"\n'
        '    android:accessibilityFlags="flagRequestFilterKeyEvents"\n'
        '    android:canRetrieveWindowContent="false"\n'
        '    android:isAccessibilityTool="true"\n'
        '    android:canRequestFilterKeyEvents="true"\n'
        '    android:accessibilityFeedbackType="feedbackGeneric"\n'
        '    android:description="@string/horn_a11y_desc" />\n'
    )
with open(os.path.join(VALUES_DIR, "horn_a11y.xml"), "w", encoding="utf-8") as f:
    f.write(
        '<?xml version="1.0" encoding="utf-8"?>\n'
        '<resources>\n'
        '    <string name="horn_a11y_desc">Reçoit les touches de la télécommande Bluetooth pour klaxonner écran éteint.</string>\n'
        '</resources>\n'
    )
print("Configuration d'accessibilité écrite")

# Sons natifs des boutons 2 et 3 (versions grave et aiguë du klaxon)
for name in ("horn_grave.mp3", "horn_aigu.mp3"):
    shutil.copy(os.path.join(NATIVE, "sounds", name), os.path.join(RAW_DIR, name))
print("Sons grave et aigu copiés")

# Son natif : le klaxon de vélo par défaut, extrait de index.html (ressource brute)
with open(HTML, encoding="utf-8") as f:
    html = f.read()
m = re.search(r"DEFAULT_SOUND_B64 = '([A-Za-z0-9+/=]+)'", html)
if not m:
    raise SystemExit("Klaxon par défaut introuvable dans index.html")
with open(os.path.join(RAW_DIR, "horn_default.mp3"), "wb") as f:
    f.write(base64.b64decode(m.group(1)))
print("Son natif copié")

# Permissions et service dans le manifeste
with open(MANIFEST, encoding="utf-8") as f:
    manifest = f.read()
if "HornAccessService" not in manifest:
    access = (
        '        <service\n'
        '            android:name=".HornAccessService"\n'
        '            android:exported="true"\n'
        '            android:label="GyroRider Horn"\n'
        '            android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE">\n'
        '            <intent-filter>\n'
        '                <action android:name="android.accessibilityservice.AccessibilityService" />\n'
        '            </intent-filter>\n'
        '            <meta-data\n'
        '                android:name="android.accessibilityservice"\n'
        '                android:resource="@xml/horn_accessibility" />\n'
        '        </service>\n    '
    )
    if "</application>" not in manifest:
        raise SystemExit("Balise </application> introuvable dans AndroidManifest.xml")
    manifest = manifest.replace("</application>", access + "</application>", 1)
    with open(MANIFEST, "w", encoding="utf-8") as f:
        f.write(manifest)
    print("Service d'accessibilité ajouté au manifeste")
    with open(MANIFEST, encoding="utf-8") as f:
        manifest = f.read()

if "HornMediaService" not in manifest:
    perms = (
        '    <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />\n'
        '    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK" />\n'
    )
    if "<application" not in manifest or "</application>" not in manifest:
        raise SystemExit("Balises <application> introuvables dans AndroidManifest.xml")
    manifest = manifest.replace("<application", perms + "    <application", 1)
    service = (
        '        <service\n'
        '            android:name=".HornMediaService"\n'
        '            android:exported="false"\n'
        '            android:foregroundServiceType="mediaPlayback" />\n    '
    )
    manifest = manifest.replace("</application>", service + "</application>", 1)
    with open(MANIFEST, "w", encoding="utf-8") as f:
        f.write(manifest)
    print("Manifeste mis à jour")

# Dépendance média (MediaSessionCompat)
with open(GRADLE, encoding="utf-8") as f:
    gradle = f.read()
if "androidx.media:media" not in gradle:
    if "dependencies {" not in gradle:
        raise SystemExit("Bloc dependencies introuvable dans build.gradle")
    gradle = gradle.replace(
        "dependencies {",
        'dependencies {\n    implementation "androidx.media:media:1.7.0"',
        1,
    )
    with open(GRADLE, "w", encoding="utf-8") as f:
        f.write(gradle)
    print("Dépendance androidx.media ajoutée")
