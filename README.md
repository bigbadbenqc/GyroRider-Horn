# UniHorn

Klaxon pour monoroue électrique, avec compteur GPS et guide d'installation.

- **Klaxon** : tu importes ton propre son, puis tu maintiens le gros bouton pour klaxonner. Le klaxon peut aussi être déclenché par une télécommande Bluetooth qui agit comme un clavier (jumelle-la dans les réglages du téléphone, puis associe son bouton dans l'application).
- **Compteur** : vitesse, vitesse max, moyenne en roulant, distance et durée, mesurées par le GPS du téléphone. Un mode simulation permet de l'essayer sans GPS.
- **Installation** : guide en quatre étapes.

L'application est un seul fichier, `index.html`, sans dépendance à installer. Aucune donnée n'est envoyée : la position GPS et le son importé restent sur le téléphone.

## Essayer sur un téléphone

1. Dans ce dépôt, ouvre **Settings > Pages** et publie la branche `main`.
2. Ouvre l'adresse HTTPS obtenue sur ton téléphone (le GPS exige HTTPS).
3. Ajoute la page à l'écran d'accueil.

## Construire l'APK (Android)

GitHub construit l'APK tout seul, sans rien installer sur ton ordinateur.

1. Dans le dépôt, ouvre l'onglet **Actions**, puis **Construire l'APK**.
2. Clique sur **Run workflow** (le build se lance aussi à chaque changement sur `main`).
3. Attends quelques minutes, ouvre l'exécution terminée et télécharge **UniHorn-apk** en bas de la page (c'est un .zip qui contient `UniHorn.apk`).
4. Sur le téléphone, ouvre `UniHorn.apk` et autorise l'installation depuis cette source si Android le demande.

L'APK est signé avec une clé de test : il convient pour essayer l'application, pas pour la publier sur Google Play.

Le dossier `android/` n'est pas dans le dépôt : il est recréé à chaque build par Capacitor (`capacitor.config.json`), puis `scripts/android_setup.py` ajoute les permissions (GPS, vibration, écran allumé) et l'icône.

L'icône (`icon.png`) vient du logo fourni par le propriétaire du projet.
