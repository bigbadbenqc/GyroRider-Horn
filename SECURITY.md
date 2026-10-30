# Politique de sécurité — GyroRider Horn

## Signaler une vulnérabilité

Merci de **ne pas** ouvrir de ticket public pour une faille de sécurité.

1. Utilise le signalement privé de GitHub : onglet **Security → Report a vulnerability** du dépôt
   <https://github.com/bigbadbenqc/GyroRider-Horn/security/advisories/new>.
2. Ou écris à **bigbadbenqc@gmail.com** avec l’objet « Sécurité GyroRider Horn », la version concernée et les étapes pour reproduire.

Tu recevras un accusé de réception sous 7 jours. Les correctifs sont publiés dans une nouvelle version et mentionnés dans les notes de version. Il n’y a pas de programme de prime.

## Versions prises en charge

| Version | Support |
|---|---|
| 1.0 (dernière publiée) | Correctifs de sécurité |
| Versions antérieures | Non prises en charge |

## Ce que fait l’application (et ne fait pas)

- Aucun compte, aucune publicité, aucun outil d’analyse ou de pistage, aucun serveur propre à l’application.
- Données manipulées : tes préférences (langue, volume, options, apparence) et le son de klaxon que tu importes, stockés localement (stockage de l’app et IndexedDB) ; les capteurs de mouvement ne sont lus que si tu actives « Secouer pour klaxonner ».
- Android : sauvegarde automatique désactivée (`allowBackup=false`) et trafic HTTP en clair interdit (`usesCleartextTraffic=false`).
- Les services tiers contactés sont uniquement Google Fonts (polices) ; voir la [politique de confidentialité](docs/privacy-policy.html).

## Permissions Android

| Permission | Pourquoi |
|---|---|
| Vibration (VIBRATE) | faire vibrer le téléphone pendant le klaxon si l’option est activée. |
| Maintien de l’écran allumé (WAKE_LOCK) | empêcher la mise en veille si tu actives l’option. |
| Internet (INTERNET) | charger les polices Google Fonts ; aucune donnée de l’app n’est envoyée. |

## Vérifier l’intégrité d’un APK téléchargé

Chaque version publiée contient trois fichiers : `GyroRider-Horn.apk`, `GyroRider-Horn.apk.sha256` (empreinte) et `GyroRider-Horn.apk.certificat.txt` (certificat de signature).

```bash
# 1. Empreinte SHA-256 : doit correspondre à celle du fichier .sha256
sha256sum -c GyroRider-Horn.apk.sha256          # Linux / macOS (shasum -a 256 -c sous macOS)
certutil -hashfile GyroRider-Horn.apk SHA256    # Windows (compare avec le contenu du .sha256)

# 2. Signature de l’APK (outil Android « apksigner »)
apksigner verify --print-certs -v GyroRider-Horn.apk

# 3. Provenance de la compilation (GitHub CLI) : prouve que l’APK vient de ce dépôt et de ce workflow
gh attestation verify GyroRider-Horn.apk --repo bigbadbenqc/GyroRider-Horn
```

Une version marquée **préversion / TEST** est signée avec la clé *debug* d’Android : elle convient aux essais, pas à une diffusion publique. Les versions de production sont signées avec la clé du propriétaire (voir [docs/DISTRIBUTION.md](docs/DISTRIBUTION.md)). Télécharge toujours l’APK depuis le site officiel ou la page Releases du dépôt.

## Pour les contributeurs

- Ne jamais committer de clé de signature (`*.jks`, `*.keystore`), de mot de passe ou de jeton : ils sont ignorés par `.gitignore` et fournis uniquement par les secrets GitHub Actions.
- Garder les dépendances à jour (`npm audit`, mises à jour Capacitor).
