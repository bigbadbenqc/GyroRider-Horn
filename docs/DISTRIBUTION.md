# Distribution des APK — GyroRider Horn

Guide pour publier des APK prêts à télécharger (site web personnel, GitHub Releases) avec une signature vérifiable.

## 1. Deux types de versions

| Déclencheur | Résultat |
|---|---|
| Push sur `main` | Préversion `latest` : APK de **test**, signé debug sauf si les secrets de signature existent |
| Tag `v*` (ex. `v1.0`) | Publication GitHub avec `GyroRider-Horn.apk`, `.sha256`, `.certificat.txt` et attestation de provenance. **Version de production** si les secrets de signature sont configurés, sinon marquée préversion/TEST |

Pour publier : `git tag v1.0 && git push origin v1.0`.

## 2. Créer la clé de signature (une seule fois)

```bash
keytool -genkeypair -v -keystore gyrorider-horn-release.jks -alias gyrorider-horn \
  -keyalg RSA -keysize 4096 -validity 10000
base64 -w0 gyrorider-horn-release.jks > keystore.b64     # macOS : base64 -i fichier -o keystore.b64
```

- **Sauvegarde le fichier `.jks` et ses mots de passe hors de GitHub** (gestionnaire de mots de passe + copie hors ligne). Si tu perds la clé, plus aucune mise à jour ne pourra s’installer par-dessus les versions existantes.
- Ne commit jamais le `.jks` (il est dans `.gitignore`).

## 3. Secrets GitHub à créer

Dépôt → Settings → Secrets and variables → Actions → *New repository secret* :

| Secret | Contenu |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | contenu de `keystore.b64` |
| `ANDROID_KEYSTORE_PASSWORD` | mot de passe du keystore |
| `ANDROID_KEY_ALIAS` | alias (ex. `gyrorider-horn`) |
| `ANDROID_KEY_PASSWORD` | mot de passe de la clé |

Sans ces quatre secrets, le workflow produit un APK debug et l’indique dans les notes de version.

## 4. Publier sur ton site web

1. Télécharge `GyroRider-Horn.apk` et `GyroRider-Horn.apk.sha256` depuis la page Releases (ou lie directement vers `https://github.com/bigbadbenqc/GyroRider-Horn/releases/latest/download/GyroRider-Horn.apk`).
2. Sur ta page de téléchargement, affiche : le nom, la **version**, la **taille**, l’**empreinte SHA-256**, un lien vers la politique de confidentialité et vers `SECURITY.md`.
3. Sers l’APK en **HTTPS** uniquement, avec `Content-Type: application/vnd.android.package-archive` et `Content-Disposition: attachment`.
4. Explique l’installation : télécharger, autoriser « Installer des applications inconnues » pour le navigateur, ouvrir le fichier. Android affichera un avertissement normal pour les applications hors Google Play.
5. À chaque nouvelle version, mets à jour le lien, la version et l’empreinte ensemble.

## 5. Avant de publier (liste de contrôle)

- [ ] Secrets de signature configurés et release signée (le fichier `.certificat.txt` ne dit pas « Android Debug »)
- [ ] `versionName`/`versionCode` augmentés pour les mises à jour
- [ ] Empreinte SHA-256 vérifiée après téléchargement
- [ ] Politique de confidentialité et conditions d’utilisation à jour ([LEGAL.md](LEGAL.md))
- [ ] Installation d’essai sur un vrai téléphone Android
