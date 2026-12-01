"""Ajoute le service de lecture média natif au projet Android généré par Capacitor.

La touche Play d'une télécommande Bluetooth déclenche alors le klaxon natif,
même écran éteint. Lancé depuis la racine du dépôt, après `npx cap add android`
et après scripts/android_setup.py.
"""
import os
import shutil

BASE = os.path.join("android", "app", "src", "main")
JAVA_DIR = os.path.join(BASE, "java", "com", "unihorn", "app")
RAW_DIR = os.path.join(BASE, "res", "raw")
MANIFEST = os.path.join(BASE, "AndroidManifest.xml")
GRADLE = os.path.join("android", "app", "build.gradle")
NATIVE = os.path.join("scripts", "native")
SOUND = os.path.join("sounds", "horn2-klaxon-electrique.wav")

os.makedirs(JAVA_DIR, exist_ok=True)
os.makedirs(RAW_DIR, exist_ok=True)

# Code Java
shutil.copy(os.path.join(NATIVE, "HornMediaService.java"), JAVA_DIR)
shutil.copy(os.path.join(NATIVE, "MainActivity.java"), JAVA_DIR)
print("Fichiers Java copiés")

# Son natif (ressource brute, nom sans majuscules)
shutil.copy(SOUND, os.path.join(RAW_DIR, "horn_native.wav"))
print("Son natif copié")

# Permissions et service dans le manifeste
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
