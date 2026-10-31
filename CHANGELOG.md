# Historique des versions

Les changements notables de GyroRider Horn sont consignés dans ce fichier.

## 1.0 (suite)
- Menu de navigation remis en haut ; bouton de langue en un clic (FR → EN → ES).
- Son importé joué en entier (il se relance tant que le bouton est tenu, puis se termine).
- Bouton klaxon flottant sur toutes les pages ; touche associée active sur toutes les pages.
- Option « Klaxon écran éteint (Bluetooth) » : service Android + session média (boutons média/volume de la télécommande).

## 1.0

- Interface en **français, anglais et espagnol** (sélecteur de langue dans l’en-tête).
- Navigation fixe en bas de l’écran et en-tête compact : plus de contenu coupé en haut de l’écran.
- **Version 1.0 affichée en bas de l’application**, sur tous les onglets.
- Écran de démarrage Android avec le logo actuel.
- APK : sauvegarde automatique et trafic HTTP en clair désactivés ; signature de production possible via secrets GitHub, empreinte SHA-256 et attestation de provenance jointes aux versions.
- Nouveaux documents : SECURITY.md, docs/DISTRIBUTION.md, docs/LEGAL.md, politique de confidentialité trilingue.

## Avant 1.0 — préversions

- **Nouveau nom :** l’application s’appelle désormais GyroRider Horn (et le compteur GPS, GyroRider Speed).

- **Séparation des projets :** le compteur GPS et le graphique de session ont été retirés de GyroRider Horn et vivent désormais dans l’application GyroRider Speed. GyroRider Horn se concentre sur le klaxon (onglets Klaxon, Réglages et Infos).
- GyroRider Horn ne demande plus l’autorisation de localisation, ni sur le Web ni dans l’APK Android.
- Ajout d’une icône à l’onglet Klaxon.
- Son de klaxon de vélo inclus par défaut; le nom du son n’est plus affiché sur le grand bouton, seulement dans les réglages.
- Grand bouton de klaxon toujours rond, quelle que soit la taille de l’écran.
- Harmonisation de l’interface en bleu pâle, sans accents verts.
- Logo agrandi et bouton de klaxon mieux centré.
- Explication de l’option « Bouton verrouillé » dans les préférences.
- Présentation du projet, liens de téléchargement et création automatique d’une préversion Android à partir d’un tag de version.

> Les modifications ci-dessus sont en préparation et n’ont pas encore été validées sur un appareil Android réel. Les APK générés par le workflow actuel sont des versions de test signées avec une clé de développement.
