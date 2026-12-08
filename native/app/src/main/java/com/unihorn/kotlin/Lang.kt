package com.unihorn.kotlin

import android.content.Context

/** Langue de l'interface (FR par défaut, EN comme dans la version web). */
object Lang {
    var en: Boolean = false

    fun load(context: Context) {
        en = context.getSharedPreferences("horn_lang", Context.MODE_PRIVATE).getBoolean("en", false)
    }

    fun save(context: Context, value: Boolean) {
        en = value
        context.getSharedPreferences("horn_lang", Context.MODE_PRIVATE).edit().putBoolean("en", value).apply()
    }

    /** Traduit un texte français (la clé) selon la langue choisie. */
    fun tr(fr: String): String = if (en) EN[fr] ?: fr else fr

    private val EN: Map<String, String> = mapOf(
        "Son importé pour le bouton" to "Imported sound for button",
        "Import impossible." to "Import failed.",
        "Photo de fond appliquée." to "Background photo applied.",
        "Import de la photo impossible." to "Photo import failed.",
        "Réglages" to "Settings",
        "VERROUILLÉ" to "LOCKED",
        "KLAXON" to "HORN",
        "Bouton verrouillé" to "Button locked",
        "Bouton déverrouillé" to "Button unlocked",
        "Son" to "Sound",
        "Sons du bouton, import, volume" to "Button sounds, import, volume",
        "Klaxon" to "Horn",
        "Boucle, verrouillage" to "Loop, lock",
        "Télécommande Bluetooth" to "Bluetooth remote",
        "Association et klaxon écran éteint" to "Pairing and screen-off horn",
        "Apparence" to "Appearance",
        "Fond, couleurs, transparence" to "Background, colours, transparency",
        "Infos" to "Info",
        "Version et aide" to "Version and help",
        "Volume :" to "Volume:",
        "Sons des boutons" to "Button sounds",
        "Bouton" to "Button",
        " · gros bouton" to " · big button",
        "son importé" to "imported sound",
        "son par défaut" to "default sound",
        "Importer" to "Import",
        "Son par défaut rétabli." to "Default sound restored.",
        "Défaut" to "Default",
        "Gros bouton" to "Big button",
        "Vibration" to "Vibration",
        "Flash de l'écran" to "Screen flash",
        "Boucle" to "Loop",
        "Verrouillage" to "Lock",
        "Garder l'écran allumé" to "Keep screen on",
        "Secouer pour klaxonner" to "Shake to honk",
        "Verrouillage : le grand bouton ne klaxonne plus tant qu'il est verrouillé. " to "Lock: the big button no longer honks while locked. ",
        "Secouer : deux secousses déclenchent le klaxon." to "Shake: two shakes trigger the horn.",
        "Accessibilité : activée (secours)" to "Accessibility: on (backup)",
        "Accessibilité : non utilisée (la session média suffit)" to "Accessibility: not used (media session is enough)",
        "aucun bouton appris" to "no button learned",
        "appuie sur une touche…" to "press a key…",
        "Annuler" to "Cancel",
        "Apprendre" to "Learn",
        "Effacer" to "Clear",
        "Ajouter un bouton" to "Add a button",
        "Guide de la télécommande" to "Remote guide",
        "Jumeler la télécommande" to "Pair the remote",
        "Dans les réglages Bluetooth du téléphone, associe la télécommande." to "In the phone's Bluetooth settings, pair the remote.",
        "Apprendre un bouton" to "Learn a button",
        "Touche « Apprendre », puis appuie sur le bouton de la télécommande." to "Tap “Learn”, then press the remote's button.",
        "Tester le klaxon" to "Test the horn",
        "Appuie sur le bouton appris pour vérifier le son." to "Press the learned button to check the sound.",
        "Écran éteint" to "Screen off",
        "Le klaxon par télécommande marche écran éteint grâce à la session média de l'appli." to "Remote honking works with the screen off thanks to the app's media session.",
        "Thème" to "Theme",
        "Sombre" to "Dark",
        "Clair" to "Light",
        "Fond" to "Background",
        "Ajouter une image" to "Add an image",
        "Photo retirée." to "Photo removed.",
        "Retirer la photo" to "Remove photo",
        "Opacité des bulles :" to "Bubble opacity:",
        "Assombrir le fond :" to "Darken background:",
        "Pairing, learning, screen off" to "Pairing, learning, screen off",
        "Jumeler, apprendre, écran éteint" to "Pair, learn, screen off",
        "Version" to "Version",
        "Klaxon pour monoroue électrique. Une grande touche, jusqu'à 16 boutons " to "Horn for electric unicycles. One big button, up to 16 buttons ",
        "avec une télécommande Bluetooth." to "with a Bluetooth remote.",
        "Étape" to "Step",
        "sur 4" to "of 4",
        "Bienvenue dans GyroRider Horn" to "Welcome to GyroRider Horn",
        "Un klaxon personnalisable pour ta monoroue, simple à utiliser." to "A customisable horn for your unicycle, simple to use.",
        "Monte le volume" to "Turn up the volume",
        "Règle le volume du téléphone au maximum, puis ajuste le curseur de l'application " to "Set the phone volume to maximum, then adjust the app slider ",
        "selon le bruit autour de toi." to "to the noise around you.",
        "Volume de l'application :" to "App volume:",
        "Associe ta télécommande" to "Pair your remote",
        "Jumelle une télécommande Bluetooth dans les réglages du téléphone, fixe-la à ton gant " to "Pair a Bluetooth remote in the phone settings, fix it to your glove ",
        "ou à ta veste, puis associe son bouton dans Réglages › Télécommande Bluetooth." to "or jacket, then assign its button under Settings › Bluetooth remote.",
        "Protège la batterie" to "Protect the battery",
        "Active « Garder l'écran allumé » pour que l'appli reste prête. L'économiseur de batterie " to "Turn on “Keep screen on” so the app stays ready. Battery saver ",
        "peut toutefois l'interrompre." to "can still interrupt it.",
        "Roule en sécurité" to "Ride safely",
        "Ne touche pas au téléphone en roulant. Verrouille le bouton pour éviter les klaxons " to "Don't touch the phone while riding. Lock the button to avoid accidental honks ",
        "par accident et respecte le code de la route." to "and follow the traffic rules.",
        "Commencer" to "Start",
        "Terminer" to "Finish",
        "Suivant" to "Next",
        "Retour" to "Back",
        "Passer" to "Skip",
        "Klaxon par défaut" to "Default horn",
        "Verrouiller le bouton" to "Lock button",
        "Déverrouiller le bouton" to "Unlock button",
    )
}
