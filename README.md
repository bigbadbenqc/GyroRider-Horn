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

## Fonctionnalités

- **Klaxon personnalisable** — un son de klaxon de vélo est fourni par défaut, avec deux variantes (grave et aiguë). Importe un fichier audio pour remplacer le son de chaque bouton, et choisis le son du grand bouton dans les réglages. Appuie sur le grand bouton pour klaxonner.
- **Télécommande Bluetooth (Android)** — trois boutons par défaut, puis « Ajouter un bouton » jusqu’à 16 ; chacun avec son propre son. Pour klaxonner écran éteint, il faut activer le service d’accessibilité une fois. Les boutons de volume ne peuvent pas être utilisés : Android les garde pour le volume du téléphone.
- **Commandes pratiques** — verrouillage du klaxon, vibration, flash et déclenchement par secousse (optionnel).
- **Apparence personnalisable** — choisis une couleur d’arrière-plan, ajoute ta propre image et règle la transparence de l’interface.
- **Écran allumé** — option pour demander au navigateur de garder l’écran actif lorsque l’appareil le prend en charge.
- **Interface bilingue** — français et anglais.
- **Installation simple** — application web en un seul fichier principal, sans compte à créer.

## Vidéo de démonstration

<video src="docs/demo/horn-demo.mp4" controls muted playsinline width="260"></video>

Si la vidéo ne s’affiche pas, [ouvre-la directement](docs/demo/horn-demo.mp4).

## Captures de l’application

<img src="docs/maquette/app/horn-main.png" width="200" alt="horn-main"> 
<img src="docs/maquette/app/horn-sound.png" width="200" alt="horn-sound"> 
<img src="docs/maquette/app/horn-remote.png" width="200" alt="horn-remote"> 
<img src="docs/maquette/app/horn-appearance.png" width="200" alt="horn-appearance"> 
<img src="docs/maquette/app/horn-info.png" width="200" alt="horn-info"> 

## Télécharger et démarrer

### Android — APK

1. Ouvre la page [Releases / Téléchargements](https://github.com/bigbadbenqc/GyroRider-Horn/releases/latest).
2. Si une version est publiée, télécharge le fichier APK joint à cette version.
3. Ouvre le fichier sur ton téléphone Android et suis les indications du système pour installer l’application.

**Aucune préversion publiée?** Consulte les [exécutions Android](https://github.com/bigbadbenqc/GyroRider-Horn/actions) : ouvre une exécution réussie et télécharge l’artefact APK. Pour créer une préversion téléchargeable, pousse un tag de version, par exemple `v0.1.0`; le workflow construit l’APK et le joint automatiquement à une préversion GitHub. L’APK actuel est un paquet de test signé avec une clé de développement, pas un paquet prêt pour Google Play.

### Web — installation sur téléphone

1. Ouvre [GyroRider Horn Web](https://bigbadbenqc.github.io/GyroRider-Horn/) dans un navigateur récent.
2. Dans le menu du navigateur, choisis **Ajouter à l’écran d’accueil**.

Le déclenchement par secousse et l’écran toujours allumé nécessitent généralement une connexion HTTPS et dépendent du navigateur et du modèle de téléphone. Le klaxon avec l’écran éteint et la télécommande n’existent que dans l’APK Android.

## Utilisation

1. Fixe solidement le téléphone dans un support adapté avant de rouler.
2. Ouvre **Réglages** et, si tu veux un autre son que le klaxon de vélo par défaut, importe le tien.
3. Teste le son, le volume et le verrouillage à l’arrêt.
4. Jumelle une télécommande Bluetooth dans les réglages du téléphone. Dans **Réglages > Télécommande Bluetooth**, suis le guide pas à pas pour apprendre jusqu’à trois boutons.
5. Active **Bouton verrouillé** pour éviter un klaxon accidentel pendant que tu roules.

## Confidentialité

- Le son importé et les préférences sont conservés sur l’appareil via les mécanismes de stockage du navigateur.
- Le projet ne nécessite pas de compte utilisateur ni de serveur applicatif pour les fonctions principales.
- Le service d’accessibilité Android, utilisé uniquement pour les touches de la télécommande, ne lit pas le contenu de l’écran : il reçoit seulement les touches apprises.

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

## Auteur et licence

Créé au Québec par **Benoît Dumont**. Projet déclaré sous licence Apache 2.0.

---

*GyroRider Horn — un klaxon personnel, dans une interface simple conçue pour téléphone.*
