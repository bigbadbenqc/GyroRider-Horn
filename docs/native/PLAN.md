# GyroRider Horn — réécriture native Kotlin

Branche : `native-kotlin` (créée depuis `main`). `main` reste l'application web actuelle, intacte.

## Objectifs

- Application Android native en Kotlin (Jetpack Compose).
- Parité complète avec la version actuelle, puis corrections des bugs connus.
- Le klaxon joue avec la gestion du focus audio d'Android : la musique (Spotify) baisse pendant le klaxon.
- Garder l'identité visuelle de la maquette (thème clair par défaut, 8 fonds, transparence réglable).

## Liste de parité (à cocher pendant le développement)

- [x] Écran principal : grand bouton klaxon, verrouillage du bouton
- [x] Son par défaut : klaxon de vélo, variantes grave et aiguë
- [x] Import d'un son par bouton (fichier audio), retour au son par défaut
- [x] Son du gros bouton : choix entre les boutons 1 à 16
- [x] Volume réglable (0 à 100 %)
- [x] Télécommande Bluetooth : 3 boutons par défaut, « Ajouter un bouton » jusqu'à 16
- [x] Apprentissage des boutons de la télécommande (un bouton par son)
- [x] Mode boucle (un appui démarre, un autre arrête)
- [x] Service d'accessibilité pour klaxonner écran éteint (une activation dans les réglages Android)
- [x] Session média : les boutons de la télécommande répondent même appli fermée
- [x] Vibration, flash, déclenchement par secousse
- [x] Écran allumé pendant l'utilisation
- [x] Apparence : thème clair/sombre, 8 fonds, image personnelle, transparence, assombrir le fond
- [x] Infos : guide de la télécommande, premier démarrage en quatre étapes, « Rouler en sécurité »
- [x] Français et anglais (bouton EN/FR sur l'accueil)
- [x] Journal de diagnostic : retiré, absent de l'interface de la version web

## État

- Testé sur téléphone : klaxon avec focus audio, import de son, télécommande (apprentissage, 3 boutons, écran éteint) — OK.
- Parité fonctionnelle codée (branche `native-kotlin`, build vert). À tester sur téléphone : écran principal, apparence, vibration, flash, secousse, écran allumé, langue EN, premier démarrage.
- Fusion vers `main` : pas encore demandée ni approuvée.

## Architecture prévue

- `app/` : module Android (Kotlin, Compose, minSdk 26, targetSdk 36)
- Son : `MediaPlayer` ou `SoundPool` avec `AudioFocusRequest` (`AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK`) ; le focus est relâché à la fin du son
- Préférences : DataStore
- Télécommande : `MediaSessionCompat` + `AccessibilityService` (comme la version actuelle)
- Pont avec l'ancienne version : aucun ; la nouvelle appli est autonome

## Étapes

1. Squelette Gradle/Compose qui compile, CI dédiée (`native-kotlin` seulement)
2. Son : lecture par défaut, import, focus audio, volume
3. Écran principal et réglages de base
4. Télécommande : apprentissage, 16 boutons, session média, service d'accessibilité
5. Apparence, infos, langues
6. Vibration, flash, secousse, écran allumé
7. Tests sur téléphone, puis comparaison avec la version web

## Vérifications

- Tests sur un vrai téléphone Android à chaque étape (le Bluetooth et le service d'accessibilité ne se testent pas ailleurs)
- Une pull request vers `main` seulement quand la parité est complète et testée
