# UniHorn

**Un klaxon personnalisable et un compteur GPS pour monoroue électrique.** UniHorn est une application web légère, pensée pour fonctionner sur téléphone et installable sur l’écran d’accueil.

<p align="center">
  <a href="https://bigbadbenqc.github.io/unihorn/"><strong>Ouvrir UniHorn</strong></a>
  ·
  <a href="https://github.com/bigbadbenqc/unihorn/releases/latest"><strong>Télécharger la dernière version</strong></a>
  ·
  <a href="https://github.com/bigbadbenqc/unihorn/actions"><strong>Builds Android</strong></a>
</p>

> **État du projet :** préversion publique en préparation. Le workflow Android génère un APK de test et crée automatiquement une préversion GitHub lorsqu’un tag `v*` est poussé. Cet APK est signé avec une clé de développement et n’est pas destiné à Google Play.

## Fonctionnalités

- **Klaxon personnalisable** — un son de klaxon de vélo est fourni par défaut; importe un fichier audio pour le remplacer, ou rétablis le son par défaut dans les réglages. Maintiens le grand bouton pour jouer le son.
- **Commandes pratiques** — compatibilité avec certaines télécommandes Bluetooth qui se comportent comme un clavier, verrouillage du klaxon, vibration, flash et déclenchement par secousse (optionnel).
- **Compteur GPS** — vitesse en km/h ou mph, vitesse maximale, moyenne pendant le déplacement, distance et durée.
- **Graphique de session** — fais glisser l’écran Compteur vers la gauche pour afficher l’évolution de la vitesse et les statistiques colorées; glisse vers la droite pour revenir.
- **Écran allumé** — option pour demander au navigateur de garder l’écran actif lorsque l’appareil le prend en charge.
- **Interface bilingue** — français et anglais.
- **Installation simple** — application web en un seul fichier principal, sans compte à créer.

## Télécharger et démarrer

### Android — APK

1. Ouvre la page [Releases / Téléchargements](https://github.com/bigbadbenqc/unihorn/releases/latest).
2. Si une version est publiée, télécharge le fichier APK joint à cette version.
3. Ouvre le fichier sur ton téléphone Android et suis les indications du système pour installer l’application.

**Aucune préversion publiée?** Consulte les [exécutions Android](https://github.com/bigbadbenqc/unihorn/actions) : ouvre une exécution réussie et télécharge l’artefact APK. Pour créer une préversion téléchargeable, pousse un tag de version, par exemple `v0.1.0`; le workflow construit l’APK et le joint automatiquement à une préversion GitHub. L’APK actuel est un paquet de test signé avec une clé de développement, pas un paquet prêt pour Google Play.

### Web — installation sur téléphone

1. Ouvre [UniHorn Web](https://bigbadbenqc.github.io/unihorn/) dans un navigateur récent.
2. Autorise l’accès à la localisation lorsque tu veux utiliser le compteur GPS.
3. Dans le menu du navigateur, choisis **Ajouter à l’écran d’accueil**.

Le compteur GPS nécessite généralement une connexion HTTPS et une autorisation de localisation. Les fonctions de mouvement et d’écran toujours allumé dépendent du navigateur et du modèle de téléphone.

## Utilisation

1. Fixe solidement le téléphone dans un support adapté avant de rouler.
2. Ouvre **Réglages** et, si tu veux un autre son que le klaxon de vélo par défaut, importe le tien.
3. Teste le son, le volume et le verrouillage à l’arrêt.
4. Ouvre **Compteur** et accorde la permission de localisation pour démarrer les mesures.
5. Fais glisser vers la gauche pour voir le graphique de la session; vers la droite pour revenir au compteur.

## Confidentialité

- Le GPS est utilisé localement pour calculer les mesures de la session.
- Le son importé et les préférences sont conservés sur l’appareil via les mécanismes de stockage du navigateur.
- Le projet ne nécessite pas de compte utilisateur ni de serveur applicatif pour les fonctions principales.

Les permissions de localisation, de mouvement et de maintien de l’écran actif sont contrôlées par le navigateur ou Android. Leur disponibilité varie selon l’appareil.

## Sécurité

- Configure et teste UniHorn **à l’arrêt**, avant de partir.
- Ne tiens pas le téléphone et ne manipule pas l’écran pendant que tu roules.
- Utilise un support solide et garde la route sous surveillance.
- Le déclenchement par secousse peut produire des activations involontaires; laisse cette option désactivée si elle ne convient pas à ton usage.
- Les mesures GPS sont indicatives et peuvent être imprécises à l’intérieur, dans les rues encaissées ou lorsque le signal est faible.

UniHorn est un outil complémentaire et ne remplace pas les commandes, l’équipement de sécurité ni les règles de circulation applicables.

## Développement

Le fichier principal de l’application est `index.html`. Le dossier Android et les scripts de construction sont utilisés pour produire le paquet mobile.

- [Code source](https://github.com/bigbadbenqc/unihorn)
- [Historique des changements](https://github.com/bigbadbenqc/unihorn/commits/main)
- [Journal des versions (CHANGELOG)](https://github.com/bigbadbenqc/unihorn/blob/main/CHANGELOG.md)
- [Signaler un problème](https://github.com/bigbadbenqc/unihorn/issues)
- [Releases et notes de version](https://github.com/bigbadbenqc/unihorn/releases)
- [Actions / builds](https://github.com/bigbadbenqc/unihorn/actions)

## Licence

Aucune licence open source n’est indiquée pour le moment. Le code est consultable sur GitHub, mais cela ne signifie pas automatiquement qu’il est autorisé de le redistribuer ou de le réutiliser. Une licence doit être choisie par le propriétaire du projet avant d’annoncer une réutilisation libre.

---

*UniHorn — un klaxon personnel et des statistiques de trajet, dans une interface simple conçue pour téléphone.*
