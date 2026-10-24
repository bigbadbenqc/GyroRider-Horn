"""Prépare le projet Android généré par Capacitor.

Ajoute les permissions dont UniHorn a besoin (GPS, vibration, écran allumé)
et remplace l'icône de lancement par icon.png.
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
    "ACCESS_FINE_LOCATION",
    "ACCESS_COARSE_LOCATION",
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

# Icône : on retire l'icône adaptative du modèle et on utilise les PNG classiques
shutil.rmtree(os.path.join(RES, "mipmap-anydpi-v26"), ignore_errors=True)
for folder in glob.glob(os.path.join(RES, "mipmap-*dpi")):
    for name in ("ic_launcher.png", "ic_launcher_round.png"):
        shutil.copyfile("icon.png", os.path.join(folder, name))
print("Icône remplacée par icon.png")
