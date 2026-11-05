# GyroRider Horn

**Un klaxon personnalisable pour monoroue électrique.** GyroRider Horn est une application web légère, pensée pour fonctionner sur téléphone et installable sur l’écran d’accueil.

> **Besoin d’un compteur de vitesse GPS ?** Il vit maintenant dans sa propre application : [**GyroRider Speed**](https://github.com/bigbadbenqc/GyroRider-Speed). GyroRider Horn se concentre sur le klaxon.

<p align="center">
  <a href="https://bigbadbenqc.github.io/GyroRider-Horn/"><strong>Ouvrir GyroRider Horn</strong></a>
  ·
  <a href="https://github.com/bigbadbenqc/GyroRider-Horn/releases/latest"><strong>Télécharger la dernière version</strong></a>
  ·
  <a href="https://github.com/bigbadbenqc/GyroRider-Horn/actions"><strong>Builds Android</strong></a>
</p>

> **État du projet :** préversion publique en préparation. Le workflow Android génère un APK de test et crée automatiquement une préversion GitHub lorsqu’un tag `v*` est poussé. Cet APK est signé avec une clé de développement et n’est pas destiné à Google Play.

## Captures d’écran

<table>
<tr><td align="center"><img src="docs/screenshots/01-klaxon.png" width="200" alt="Gros bouton klaxon"><br><sub>Gros bouton klaxon</sub></td><td align="center"><img src="docs/screenshots/02-reglages.png" width="200" alt="Réglages"><br><sub>Réglages</sub></td><td align="center"><img src="docs/screenshots/03-apparence-rose.png" width="200" alt="Apparence : rose"><br><sub>Apparence : rose</sub></td></tr>
<tr><td align="center"><img src="docs/screenshots/04-klaxon-menthe.png" width="200" alt="Apparence : menthe"><br><sub>Apparence : menthe</sub></td><td align="center"><img src="docs/screenshots/05-installation.png" width="200" alt="Installation"><br><sub>Installation</sub></td><td align="center"><img src="docs/screenshots/06-espanol.png" width="200" alt="En espagnol"><br><sub>En espagnol</sub></td></tr>
</table>

<sub>Captures prises avec des données de démonstration.</sub>

## Fonctionnalités

- **Klaxon personnalisable** — un son de klaxon de vélo est fourni par défaut; importe un fichier audio pour le remplacer, ou rétablis le son par défaut dans les réglages. Maintiens le grand bouton pour jouer le son.
- **Commandes pratiques** — compatibilité avec certaines télécommandes Bluetooth qui se comportent comme un clavier, verrouillage du klaxon, vibration, flash et déclenchement par secousse (optionnel).
- **Apparence personnalisable** — choisis une couleur d’arrière-plan, ajoute ta propre image et règle la transparence de l’interface.
- **Écran allumé** — option pour demander au navigateur de garder l’écran actif lorsque l’appareil le prend en charge.
- **Interface trilingue** — français, anglais et espagnol.
- **Installation simple** — application web en un seul fichier principal, sans compte à créer.

## Télécharger et démarrer

### Android — APK

1. Ouvre la page [Releases / Téléchargements](https://github.com/bigbadbenqc/GyroRider-Horn/releases/latest).
2. Si une version est publiée, télécharge le fichier APK joint à cette version.
3. Ouvre le fichier sur ton téléphone Android et suis les indications du système pour installer l’application.

**Aucune préversion publiée?** Consulte les [exécutions Android](https://github.com/bigbadbenqc/GyroRider-Horn/actions) : ouvre une exécution réussie et télécharge l’artefact APK. Pour créer une préversion téléchargeable, pousse un tag de version, par exemple `v0.1.0`; le workflow construit l’APK et le joint automatiquement à une préversion GitHub. L’APK actuel est un paquet de test signé avec une clé de développement, pas un paquet prêt pour Google Play.

### Web — installation sur téléphone

1. Ouvre [GyroRider Horn Web](https://bigbadbenqc.github.io/GyroRider-Horn/) dans un navigateur récent.
2. Dans le menu du navigateur, choisis **Ajouter à l’écran d’accueil**.

Le déclenchement par secousse et l’écran toujours allumé nécessitent généralement une connexion HTTPS et dépendent du navigateur et du modèle de téléphone.

## Utilisation

1. Fixe solidement le téléphone dans un support adapté avant de rouler.
2. Ouvre **Réglages** et, si tu veux un autre son que le klaxon de vélo par défaut, importe le tien.
3. Teste le son, le volume et le verrouillage à l’arrêt.
4. Jumelle une télécommande Bluetooth dans les réglages du téléphone, puis associe son bouton dans **Réglages**.
5. Active **Bouton verrouillé** pour éviter un klaxon accidentel pendant que tu roules.

## Confidentialité

- Le son importé et les préférences sont conservés sur l’appareil via les mécanismes de stockage du navigateur.
- Le projet ne nécessite pas de compte utilisateur ni de serveur applicatif pour les fonctions principales.

Les permissions de mouvement et de maintien de l’écran actif sont contrôlées par le navigateur ou Android. Leur disponibilité varie selon l’appareil. GyroRider Horn ne demande pas l’accès à ta position.

## Sécurité

- Configure et teste GyroRider Horn **à l’arrêt**, avant de partir.
- Ne tiens pas le téléphone et ne manipule pas l’écran pendant que tu roules.
- Utilise un support solide et garde la route sous surveillance.
- Le déclenchement par secousse peut produire des activations involontaires; laisse cette option désactivée si elle ne convient pas à ton usage.

GyroRider Horn est un outil complémentaire et ne remplace pas les commandes, l’équipement de sécurité ni les règles de circulation applicables.

## Développement

Le fichier principal de l’application est `index.html`. Le dossier Android et les scripts de construction sont utilisés pour produire le paquet mobile.

- [Code source](https://github.com/bigbadbenqc/GyroRider-Horn)
- [Historique des changements](https://github.com/bigbadbenqc/GyroRider-Horn/commits/main)
- [Journal des versions (CHANGELOG)](https://github.com/bigbadbenqc/GyroRider-Horn/blob/main/CHANGELOG.md)
- [Signaler un problème](https://github.com/bigbadbenqc/GyroRider-Horn/issues)
- [Releases et notes de version](https://github.com/bigbadbenqc/GyroRider-Horn/releases)
- [Actions / builds](https://github.com/bigbadbenqc/GyroRider-Horn/actions)

## Sécurité, légal et téléchargement

- **Version actuelle : 1.0** (affichée en bas de l’application, sur tous les onglets).
- **APK prêts à télécharger :** [dernière version](https://github.com/bigbadbenqc/GyroRider-Horn/releases/latest) — `GyroRider-Horn.apk`, empreinte `.sha256` et certificat de signature joints à chaque version.
- **Vérifier un APK :** [SECURITY.md](SECURITY.md) (SHA-256, `apksigner`, attestation de provenance GitHub).
- **Publier sur un site web / signer en production :** [docs/DISTRIBUTION.md](docs/DISTRIBUTION.md).
- **Mentions légales et conditions d’utilisation :** [docs/LEGAL.md](docs/LEGAL.md).
- **Confidentialité (français, English, español) :** [docs/privacy-policy.html](docs/privacy-policy.html).

## Licence

Aucune licence open source n’est indiquée pour le moment. Le code est consultable sur GitHub, mais cela ne signifie pas automatiquement qu’il est autorisé de le redistribuer ou de le réutiliser. Une licence doit être choisie par le propriétaire du projet avant d’annoncer une réutilisation libre.

---

*GyroRider Horn — un klaxon personnel, dans une interface simple conçue pour téléphone.*
