package com.unihorn.kotlin

import android.content.ComponentName
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.Context
import android.net.Uri
import com.unihorn.shared.BatterySaver
import com.unihorn.shared.SettingsBackup
import com.unihorn.shared.ui.Bubble
import com.unihorn.shared.ui.SwitchRow
import com.unihorn.shared.ui.Palette
import android.content.SharedPreferences
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.Toast
import android.os.Handler
import android.os.Looper
import android.media.MediaRecorder
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import java.io.File
import androidx.compose.ui.text.style.TextOverflow
import android.content.pm.ActivityInfo
import android.provider.DocumentsContract
import android.provider.Settings
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import kotlinx.coroutines.delay
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import kotlin.math.sqrt

private val GUIDE_TITLES = listOf(
    "Jumeler la télécommande",
    "Apprendre un bouton",
    "Tester le klaxon",
    "Écran éteint",
)

private val GUIDE_TEXTS = listOf(
    "Dans les réglages Bluetooth du téléphone, associe la télécommande.",
    "Touche « Apprendre », puis appuie sur le bouton de la télécommande.",
    "Appuie sur le bouton appris pour vérifier le son.",
    "La télécommande à 3 boutons marche écran éteint. Une manette demande d'activer l'accès d'accessibilité : voir la page Télécommande.",
)

/** Sons intégrés de la bibliothèque (même ordre que HornSound.builtinRes). */
private val LIBRARY = listOf("Standard", "Grave", "Aigu", "Air", "Cloche", "Sifflet", "Camion", "Train", "Vélo")

private fun soundLabel(horn: HornSound, slot: Int): String =
    if (horn.hasCustom(slot)) horn.soundName(slot).ifEmpty { Lang.tr("son importé") }
    else Lang.tr(LIBRARY[horn.builtin(slot)])

/** Choix d'un son de la bibliothèque, trois par ligne ; le choix actuel est plein. */
@Composable
private fun SoundChoices(current: Int, onPick: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        LIBRARY.chunked(3).forEachIndexed { row, names ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                names.forEachIndexed { col, name ->
                    val index = row * 3 + col
                    val label = Lang.tr(name)
                    if (index == current) {
                        Button(
                            onClick = { onPick(index) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                        ) { Text(label, style = MaterialTheme.typography.labelLarge) }
                    } else {
                        OutlinedButton(
                            onClick = { onPick(index) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                        ) { Text(label, style = MaterialTheme.typography.labelLarge) }
                    }
                }
            }
        }
    }
}

private enum class Page { HOME, SETTINGS, PREFS, SON, SON_BOUTON, KLAXON, TELE, GUIDE, ACCES, APPARENCE, INFOS }

/** Fichiers de préférences sauvegardés par Horn. */
private val HORN_PREFS = listOf("horn", "horn_appearance", "horn_remote")

class MainActivity : ComponentActivity() {
    private lateinit var horn: HornSound
    private lateinit var remote: RemoteMap
    private lateinit var look: AppearanceStore

    /** Bouton en attente d'apprentissage affiché à l'écran (-1 = aucun). */
    private val learningState = mutableIntStateOf(-1)

    /** Incrémenté dès que les touches changent (y compris apprises par le service d'accessibilité). */
    private val remoteTick = mutableIntStateOf(0)

    /** Incrémenté à chaque changement d'apparence, pour refaire le thème. */
    private val lookTick = mutableIntStateOf(0)

    /** Page affichée, partagée entre l'activité et l'écran (la photo de fond ne reste que sur l'accueil). */
    private val pageState = mutableStateOf(Page.HOME)

    /** Vrai pendant un klaxon : sert au flash d'écran. */
    private val honking = mutableStateOf(false)

    /** Détecteur de secousse, actif seulement si l'option est cochée et l'écran visible. */
    private lateinit var shakeDetector: ShakeDetector

    /** Référence forte : SharedPreferences ne garde que des références faibles. */
    private val remotePrefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        learningState.intValue = remote.learningSlot
        remoteTick.intValue++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        horn = HornSound(this)
        horn.warm(horn.bigSlot)
        if (horn.portraitLock) requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        if (horn.keepLinkAwake && keepLinkAllowed()) horn.startKeepLink()
        remote = RemoteMap(this)
        look = AppearanceStore(this)
        Lang.load(this)
        learningState.intValue = remote.learningSlot
        horn.onPlayingChanged = { honking.value = it }
        shakeDetector = ShakeDetector(this) {
            if (!horn.locked) horn.press(horn.bigSlot)
        }
        getSharedPreferences("horn_remote", MODE_PRIVATE)
            .registerOnSharedPreferenceChangeListener(remotePrefsListener)
        HornMediaService.start(this)
        setContent {
            lookTick.intValue
            val palette = look.current()
            val bitmap = remember(lookTick.intValue) { look.bitmap() }
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !look.dark
                controller.isAppearanceLightNavigationBars = !look.dark
            }
            MaterialTheme(colorScheme = schemeFor(palette, look.dark)) {
                Box(modifier = Modifier.fillMaxSize().background(palette.bg)) {
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier.fillMaxSize()
                                .background(Color.Black.copy(alpha = look.dim / 100f))
                        )
                    }
                    Screen(onAppearanceChanged = { lookTick.intValue++ })
                    var introShown by remember { mutableStateOf(true) }
                    LaunchedEffect(Unit) {
                        delay(1400)
                        introShown = false
                    }
                    AnimatedVisibility(
                        visible = introShown,
                        modifier = Modifier.fillMaxSize(),
                        exit = fadeOut(animationSpec = tween(450))
                    ) {
                        IntroLogo()
                    }
                    if (honking.value && horn.flash) {
                        Box(
                            modifier = Modifier.fillMaxSize()
                                .background(palette.primary.copy(alpha = 0.55f))
                        )
                    }
                }
            }
        }
    }

    /**
     * Touches de la télécommande quand l'appli est au premier plan. Si le service d'accessibilité
     * est actif, il reçoit déjà la touche avant nous et la consomme.
     */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_UP && event.keyCode !in RemoteMap.RESERVED &&
            remote.slotFor(event.keyCode) != null
        ) {
            horn.keyUp()
            return true
        }
        if (event.action != KeyEvent.ACTION_DOWN || event.repeatCount > 0) {
            return super.dispatchKeyEvent(event)
        }
        if (event.keyCode in RemoteMap.RESERVED) return super.dispatchKeyEvent(event)

        val learning = remote.learningSlot
        if (learning >= 0) {
            remote.learn(learning, event.keyCode)
            remote.learningSlot = -1
            learningState.intValue = -1
            return true
        }
        val slot = remote.slotFor(event.keyCode) ?: return super.dispatchKeyEvent(event)
        horn.keyDown(slot)
        return true
    }

    override fun onResume() {
        super.onResume()
        applyKeepAwake(horn.keepAwake)
        if (horn.shake) shakeDetector.start()
    }

    /** Le lien audio éveillé est coupé en mode économie de batterie. */
    private fun keepLinkAllowed(): Boolean = !BatterySaver.isActive(this, horn.batterySaver)

    private val exportSettings = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) exportHornSettings(uri) }

    private val importSettings = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) importHornSettings(uri) }

    private fun exportHornSettings(uri: Uri) {
        try {
            val json = SettingsBackup.exportJson(this, HORN_PREFS)
            contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
            Toast.makeText(this, Lang.tr("Réglages exportés."), Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(this, Lang.tr("Export impossible."), Toast.LENGTH_SHORT).show()
        }
    }

    private fun importHornSettings(uri: Uri) {
        try {
            val json = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: error("Fichier vide")
            SettingsBackup.importJson(this, json, HORN_PREFS)
            Toast.makeText(this, Lang.tr("Réglages importés."), Toast.LENGTH_SHORT).show()
            recreate()
        } catch (_: Exception) {
            Toast.makeText(this, Lang.tr("Fichier de réglages invalide."), Toast.LENGTH_SHORT).show()
        }
    }

    private fun applyKeepAwake(on: Boolean) {
        if (on) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    override fun onPause() {
        shakeDetector.stop()
        super.onPause()
    }

    override fun onStop() {
        super.onStop()
        horn.stop()
    }

    private val recordingSlotState = mutableStateOf(-1)
    private var recorder: MediaRecorder? = null
    private var pendingRecordSlot = -1
    private val recordHandler = Handler(Looper.getMainLooper())
    private val recordStop = Runnable { stopRecording() }

    /** Démarre l'enregistrement (5 s max) dans un fichier temporaire. */
    @Suppress("DEPRECATION")
    private fun startRecording(slot: Int): Boolean {
        if (recorder != null) return false
        val tmp = File(cacheDir, "rec_tmp.m4a")
        val rec = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(this) else MediaRecorder()
        return try {
            rec.setAudioSource(MediaRecorder.AudioSource.MIC)
            rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            rec.setAudioSamplingRate(44100)
            rec.setAudioChannels(1)
            rec.setOutputFile(tmp.absolutePath)
            rec.prepare()
            rec.start()
            recorder = rec
            recordingSlotState.value = slot
            recordHandler.postDelayed(recordStop, 5000L)
            true
        } catch (_: Exception) {
            rec.release()
            false
        }
    }

    /** Arrête l'enregistrement et garde le son si l'enregistrement est valide. */
    private fun stopRecording() {
        recordHandler.removeCallbacks(recordStop)
        val rec = recorder ?: return
        val slot = recordingSlotState.value
        recorder = null
        recordingSlotState.value = -1
        var ok = true
        try {
            rec.stop()
        } catch (_: Exception) {
            ok = false
        }
        rec.release()
        val tmp = File(cacheDir, "rec_tmp.m4a")
        if (ok && slot >= 0 && tmp.exists() && tmp.length() > 0) {
            horn.saveRecording(slot, tmp)
        }
        tmp.delete()
    }

    override fun onDestroy() {
        stopRecording()
        horn.releaseAll()
        getSharedPreferences("horn_remote", MODE_PRIVATE)
            .unregisterOnSharedPreferenceChangeListener(remotePrefsListener)
        super.onDestroy()
    }

    private fun accessibilityEnabled(): Boolean {
        val enabled = Settings.Secure.getString(
            contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabled.contains(ComponentName(this, HornAccessService::class.java).flattenToString())
    }

    private fun versionName(): String = try {
        packageManager.getPackageInfo(packageName, 0).versionName ?: "?"
    } catch (e: Exception) {
        "?"
    }

    @Composable
    private fun Screen(onAppearanceChanged: () -> Unit) {
        // Lire la valeur rend cet écran sensible aux changements de la télécommande.
        remoteTick.intValue
        var page by pageState
        var status by remember { mutableStateOf("") }
        var selected by remember { mutableIntStateOf(0) }
        var soundTick by remember { mutableIntStateOf(0) }
        val recSlot = recordingSlotState.value
        val micPermission = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            status = when {
                !granted -> Lang.tr("Permission micro refusée.")
                startRecording(pendingRecordSlot) -> Lang.tr("Enregistrement en cours… (5 s max)")
                else -> Lang.tr("Enregistrement impossible.")
            }
        }
        var volume by remember { mutableFloatStateOf(horn.volume) }
        var count by remember { mutableIntStateOf(remote.visibleCount) }
        var locked by remember { mutableStateOf(horn.locked) }
        val voiceLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            val words = if (result.resultCode == android.app.Activity.RESULT_OK) {
                result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS).orEmpty()
            } else {
                emptyList()
            }
            val text = words.joinToString(" ").lowercase()
            when {
                text.contains("déverrouill") || text.contains("deverrouill") || text.contains("unlock") -> {
                    locked = false
                    horn.locked = false
                }
                text.contains("verrouill") || text.contains("lock") -> {
                    locked = true
                    horn.locked = true
                    horn.stop()
                }
                text.contains("klaxon") || text.contains("honk") || text.contains("horn") -> {
                    if (!locked) horn.press(horn.bigSlot)
                }
                else -> Toast.makeText(this@MainActivity, Lang.tr("Commande non reconnue"), Toast.LENGTH_SHORT).show()
            }
        }
        var loop by remember { mutableStateOf(horn.loop) }
        var dark by remember { mutableStateOf(look.dark) }
        var opacity by remember { mutableFloatStateOf(look.opacity.toFloat()) }
        var dim by remember { mutableFloatStateOf(look.dim.toFloat()) }
        var vibration by remember { mutableStateOf(horn.vibration) }
        var flash by remember { mutableStateOf(horn.flash) }
        var shake by remember { mutableStateOf(horn.shake) }
        var keepLink by remember { mutableStateOf(horn.keepLinkAwake) }
        var keepPad by remember { mutableStateOf(horn.keepPadAwake) }
        var batterySaver by remember { mutableStateOf(horn.batterySaver) }
        var keepAwake by remember { mutableStateOf(horn.keepAwake) }
        var onboarded by remember { mutableStateOf(!horn.showIntro) }
        var showIntro by remember { mutableStateOf(horn.showIntro) }
        var portrait by remember { mutableStateOf(horn.portraitLock) }

        val palette = look.current()
        val alpha = look.opacity / 100f

        BackHandler(enabled = page != Page.HOME) {
            page = when (page) {
                Page.SETTINGS -> Page.HOME
                Page.GUIDE -> Page.TELE
                Page.SON_BOUTON -> Page.SON
                else -> Page.SETTINGS
            }
        }

        val picker = rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                status = if (horn.importSound(selected, uri)) {
                    Lang.tr("Son importé pour le bouton") + " ${selected + 1}."
                } else {
                    Lang.tr("Import impossible.")
                }
                soundTick++
            }
        }
        // Ouvre directement le dossier Images (EXTRA_INITIAL_URI) ; sans effet si Android ne le supporte pas.
        val imagePicker = rememberLauncherForActivityResult(
            object : ActivityResultContracts.OpenDocument() {
                override fun createIntent(context: Context, input: Array<String>): Intent =
                    super.createIntent(context, input).apply {
                        putExtra(
                            DocumentsContract.EXTRA_INITIAL_URI,
                            Uri.parse("content://com.android.externalstorage.documents/document/primary:Pictures")
                        )
                    }
            }
        ) { uri ->
            if (uri != null) {
                if (look.importImage(this@MainActivity, uri)) {
                    status = ""
                    onAppearanceChanged()
                } else {
                    status = Lang.tr("Import de la photo impossible.")
                }
            }
        }

        if (!onboarded) {
            Column(
                modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                OnboardingPage(horn, palette, alpha, onKeepAwake = { keepAwake = it; horn.keepAwake = it; applyKeepAwake(it) }) {
                    horn.showIntro = false
                    onboarded = true
                }
            }
            return
        }

        Column(
            modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            when (page) {
                Page.HOME -> {
                    val bright = lerp(palette.primary, Color.White, 0.45f)
                    val deep = lerp(palette.primary, Color.Black, 0.2f)
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(28.dp),
                        color = palette.surface.copy(alpha = alpha),
                        border = BorderStroke(1.dp, palette.line)
                    ) {
                        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier.size(38.dp).clip(CircleShape)
                                        .background(palette.surface).border(1.dp, palette.line, CircleShape)
                                        .semantics { contentDescription = "GyroRider Horn" },
                                    contentAlignment = Alignment.Center
                                ) { LogoIcon(size = 22.dp, color = palette.primary) }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    "GyroRider Horn",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    ),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = palette.surface2,
                                    border = BorderStroke(1.dp, palette.line),
                                    modifier = Modifier.clickable {
                                        Lang.save(this@MainActivity, !Lang.en)
                                        onAppearanceChanged()
                                    }
                                ) {
                                    Text(
                                        if (Lang.en) "FR" else "EN",
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier.size(44.dp).clip(CircleShape)
                                        .background(palette.surface2).border(1.dp, palette.line, CircleShape)
                                        .clickable { page = Page.SETTINGS }
                                        .semantics { contentDescription = Lang.tr("Réglages") },
                                    contentAlignment = Alignment.Center
                                ) { GearIcon(size = 20.dp, color = palette.fg) }
                            }
                            Column(
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Column(
                                    modifier = Modifier.size(270.dp).clip(CircleShape)
                                        .drawBehind {
                                            drawCircle(
                                                brush = Brush.radialGradient(
                                                    if (locked) listOf(palette.surface2, palette.line, palette.muted)
                                                    else listOf(bright, palette.primary, deep),
                                                    center = center,
                                                    radius = size.minDimension / 2f
                                                )
                                            )
                                            // Anneau pendant le klaxon : on voit que le son part, même musique forte.
                                            if (honking.value) {
                                                drawCircle(
                                                    color = palette.primary.copy(alpha = 0.55f),
                                                    radius = size.minDimension / 2f + 12.dp.toPx(),
                                                    style = Stroke(width = 6.dp.toPx())
                                                )
                                            }
                                        }
                                        .clickable(enabled = !locked) { horn.press(horn.bigSlot) },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    MegaphoneIcon(size = 60.dp, color = palette.fg)
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        if (horn.hasCustom(horn.bigSlot) && horn.soundName(horn.bigSlot).isNotEmpty())
                                            horn.soundName(horn.bigSlot)
                                        else Lang.tr("Klaxon par défaut"),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.fg,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 24.dp)
                                    )
                                }
                                Spacer(Modifier.height(28.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = palette.surface2,
                                    border = BorderStroke(1.dp, palette.line),
                                    modifier = Modifier.clickable {
                                        locked = !locked
                                        horn.locked = locked
                                        if (locked) horn.stop()
                                    }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp)
                                    ) {
                                        LockIcon(size = 20.dp, color = palette.fg)
                                        Text(
                                            if (locked) Lang.tr("Déverrouiller le bouton")
                                            else Lang.tr("Verrouiller le bouton"),
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                }
                                Spacer(Modifier.height(14.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = palette.surface2,
                                    border = BorderStroke(1.dp, palette.line),
                                    modifier = Modifier.clickable {
                                        try {
                                            voiceLauncher.launch(
                                                Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                                    putExtra(
                                                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                                    )
                                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (Lang.en) "en-US" else "fr-CA")
                                                    putExtra(RecognizerIntent.EXTRA_PROMPT, Lang.tr("Dis « klaxon » ou « verrouiller »"))
                                                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                                                }
                                            )
                                        } catch (_: Exception) {
                                            Toast.makeText(this@MainActivity, Lang.tr("Reconnaissance vocale indisponible"), Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                ) {
                                    Text(
                                        Lang.tr("Commande vocale"),
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Page.SETTINGS -> {
                    var backupOpen by remember { mutableStateOf(false) }
                    Header(Lang.tr("Réglages")) { page = Page.HOME }
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                    Bubble(palette, alpha, onClick = { page = Page.PREFS }) {
                        RowTitle(Lang.tr("Préférences"), Lang.tr("Introduction, orientation, batterie"), palette) { GearIcon(size = 22.dp, color = palette.primary) }
                    }
                    Bubble(palette, alpha, onClick = { page = Page.SON }) {
                        RowTitle(Lang.tr("Son"), Lang.tr("Sons du bouton, import, volume"), palette) { Pictogram(2, 22.dp, palette.primary) }
                    }
                    Bubble(palette, alpha, onClick = { page = Page.KLAXON }) {
                        RowTitle(Lang.tr("Klaxon"), Lang.tr("Boucle, verrouillage"), palette) { MegaphoneIcon(size = 22.dp, color = palette.primary) }
                    }
                    Bubble(palette, alpha, onClick = { page = Page.TELE }) {
                        RowTitle(Lang.tr("Télécommande Bluetooth"), Lang.tr("Association et klaxon écran éteint"), palette) { Pictogram(3, 22.dp, palette.primary) }
                    }
                    Bubble(palette, alpha, onClick = { page = Page.APPARENCE }) {
                        RowTitle(Lang.tr("Apparence"), Lang.tr("Fond, couleurs, transparence"), palette) { Pictogram(6, 22.dp, palette.primary) }
                    }
                    Box {
                        Bubble(palette, alpha, onClick = { backupOpen = true }) {
                            RowTitle(Lang.tr("Sauvegarde"), Lang.tr("Exporter ou importer tes réglages"), palette) { Pictogram(5, 22.dp, palette.primary) }
                        }
                        DropdownMenu(expanded = backupOpen, onDismissRequest = { backupOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(Lang.tr("Exporter les réglages")) },
                                onClick = {
                                    backupOpen = false
                                    exportSettings.launch("gyrorider-horn-reglages.json")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(Lang.tr("Importer les réglages")) },
                                onClick = {
                                    backupOpen = false
                                    importSettings.launch(arrayOf("application/json", "text/plain"))
                                }
                            )
                        }
                    }
                    Bubble(palette, alpha, onClick = { page = Page.INFOS }) {
                        RowTitle(Lang.tr("Infos"), Lang.tr("Version et aide"), palette) { Pictogram(8, 22.dp, palette.primary) }
                    }
                    }
                }

                Page.PREFS -> {
                    Header(Lang.tr("Préférences")) { page = Page.SETTINGS }
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Bubble(palette, alpha) {
                            SwitchRow(Lang.tr("Introduction au démarrage"), showIntro, palette) {
                                showIntro = it
                                horn.showIntro = it
                            }
                            SwitchRow(Lang.tr("Figer en vertical"), portrait, palette) {
                                portrait = it
                                horn.portraitLock = it
                                requestedOrientation = if (it) ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                            }
                            SwitchRow(Lang.tr("Économie de batterie"), batterySaver, palette) {
                                batterySaver = it
                                horn.batterySaver = it
                                if (it) horn.stopKeepLink() else if (keepLink) horn.startKeepLink()
                            }
                            SwitchRow(Lang.tr("Garder la manette éveillée"), keepPad, palette) {
                                keepPad = it
                                horn.keepPadAwake = it
                            }
                            Text(
                                Lang.tr("Coupe le maintien du lien audio éveillé, qui consomme de la batterie."),
                                color = palette.muted,
                                fontSize = 12.sp
                            )
                            TextButton(onClick = {
                                horn.showIntro = true
                                showIntro = true
                                onboarded = false
                            }) { Text(Lang.tr("Revoir l'introduction")) }
                        }
                    }
                }

                Page.SON -> {
                    Header(Lang.tr("Son")) { page = Page.SETTINGS }
                    Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Bubble(palette, alpha) {
                            Text(Lang.tr("Volume :") + " ${(volume * 100).toInt()} %")
                            Slider(
                                value = volume,
                                onValueChange = {
                                    volume = it
                                    horn.volume = it
                                }
                            )
                        }
                        Label(Lang.tr("Boutons de la télécommande"), palette)
                        Text(
                            Lang.tr("Touche un bouton pour ouvrir ses réglages : son, gros bouton, import et enregistrement."),
                            color = palette.muted,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                        )
                        // Lire soundTick rend la liste sensible aux imports et réinitialisations.
                        soundTick
                        for (slot in 0 until count) {
                            Bubble(palette, alpha, onClick = {
                                selected = slot
                                page = Page.SON_BOUTON
                            }) {
                                Text(
                                    Lang.tr("Bouton") + " ${slot + 1}" +
                                        if (horn.bigSlot == slot) Lang.tr(" · gros bouton") else "",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(Lang.tr("Principal") + " : " + soundLabel(horn, slot), color = palette.muted)
                            }
                        }
                        if (status.isNotEmpty()) Text(status, modifier = Modifier.padding(top = 8.dp))
                    }
                }

                Page.SON_BOUTON -> {
                    val slot = selected
                    Header(Lang.tr("Bouton") + " ${slot + 1}") { page = Page.SON }
                    Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        soundTick
                        val imported = horn.hasCustom(slot)
                        Label(Lang.tr("Son principal"), palette)
                        Bubble(palette, alpha) {
                            Text(Lang.tr("Son actuel") + " : " + soundLabel(horn, slot), fontWeight = FontWeight.Bold)
                            Text(
                                Lang.tr("Appui court : le son joue. Maintenir : il se répète."),
                                color = palette.muted
                            )
                        }
                        Label(Lang.tr("Bibliothèque"), palette)
                        Bubble(palette, alpha) {
                            Text(
                                Lang.tr(if (imported) "Choisir un son de la bibliothèque le remplace." else "Choisis un son de la bibliothèque."),
                                color = palette.muted
                            )
                            SoundChoices(if (imported) -1 else horn.builtin(slot)) { index ->
                                horn.resetSound(slot)
                                horn.setBuiltin(slot, index)
                                horn.honk(slot)
                                soundTick++
                            }
                        }
                        Label(Lang.tr("Mes sons"), palette)
                        Bubble(palette, alpha) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    onClick = {
                                        selected = slot
                                        picker.launch(arrayOf("audio/*"))
                                    }
                                ) { Text(Lang.tr("Importer un fichier")) }
                                OutlinedButton(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    onClick = {
                                        if (recSlot == slot) {
                                            stopRecording()
                                            soundTick++
                                        } else if (ContextCompat.checkSelfPermission(
                                                this@MainActivity, Manifest.permission.RECORD_AUDIO
                                            ) == PackageManager.PERMISSION_GRANTED
                                        ) {
                                            if (!startRecording(slot)) status = Lang.tr("Enregistrement impossible.")
                                        } else {
                                            pendingRecordSlot = slot
                                            micPermission.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                ) { Text(Lang.tr(if (recSlot == slot) "Arrêter" else "Enregistrer (5 s)")) }
                                OutlinedButton(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    onClick = { horn.honk(slot) }
                                ) { Text(Lang.tr("Écouter")) }
                                if (imported) {
                                    OutlinedButton(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        onClick = {
                                            horn.resetSound(slot)
                                            soundTick++
                                        }
                                    ) { Text(Lang.tr("Rétablir le son intégré")) }
                                }
                            }
                        }
                        Label(Lang.tr("Gros bouton"), palette)
                        Bubble(palette, alpha) {
                            Text(
                                Lang.tr("Le gros bouton de l'accueil joue le son principal de ce bouton."),
                                color = palette.muted
                            )
                            if (horn.bigSlot == slot) {
                                Text(Lang.tr("Actif : ce bouton est le gros bouton."), fontWeight = FontWeight.Bold)
                            } else {
                                OutlinedButton(
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    onClick = {
                                        horn.bigSlot = slot
                                        soundTick++
                                    }
                                ) { Text(Lang.tr("Utiliser pour le gros bouton")) }
                            }
                        }
                        if (status.isNotEmpty()) Text(status, modifier = Modifier.padding(top = 8.dp))
                    }
                }

                Page.KLAXON -> {
                    Header(Lang.tr("Klaxon")) { page = Page.SETTINGS }
                    Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Bubble(palette, alpha) {
                            Text(Lang.tr("Klaxons aujourd'hui") + " : ${horn.honksToday}")
                            Text(Lang.tr("Klaxons au total") + " : ${horn.honksTotal}", color = palette.muted)
                        }
                        Bubble(palette, alpha) {
                            SwitchRow(Lang.tr("Vibration"), vibration, palette) {
                                vibration = it
                                horn.vibration = it
                            }
                            ToggleHelp(Lang.tr("Le téléphone vibre brièvement à chaque klaxon."), palette)
                            SwitchRow(Lang.tr("Flash de l'écran"), flash, palette) {
                                flash = it
                                horn.flash = it
                            }
                            ToggleHelp(Lang.tr("L'écran clignote à chaque klaxon."), palette)
                            SwitchRow(Lang.tr("Boucle"), loop, palette) {
                                loop = it
                                horn.loop = it
                                horn.stop()
                            }
                            ToggleHelp(Lang.tr("Un appui lance le klaxon en boucle, un autre appui l'arrête."), palette)
                            SwitchRow(Lang.tr("Verrouillage"), locked, palette) {
                                locked = it
                                horn.locked = it
                                if (it) horn.stop()
                            }
                            ToggleHelp(Lang.tr("Le gros bouton ne klaxonne plus, ce qui évite les appuis accidentels."), palette)
                            SwitchRow(Lang.tr("Garder l'écran allumé"), keepAwake, palette) {
                                keepAwake = it
                                horn.keepAwake = it
                                applyKeepAwake(it)
                            }
                            ToggleHelp(Lang.tr("L'écran reste allumé pendant l'utilisation. Consomme plus de batterie."), palette)
                            SwitchRow(Lang.tr("Garder le lien audio éveillé"), keepLink, palette) {
                                keepLink = it
                                horn.keepLinkAwake = it
                                if (it && keepLinkAllowed()) horn.startKeepLink() else horn.stopKeepLink()
                            }
                            ToggleHelp(Lang.tr("Garde l'enceinte Bluetooth éveillée pour que le premier son ne soit pas coupé. Consomme un peu de batterie."), palette)
                            SwitchRow(Lang.tr("Secouer pour klaxonner"), shake, palette) {
                                shake = it
                                horn.shake = it
                                if (it) shakeDetector.start() else shakeDetector.stop()
                            }
                            ToggleHelp(Lang.tr("Secouer deux fois le téléphone klaxonne."), palette)
                        }
                        Text(
                            Lang.tr("Verrouillage : le grand bouton ne klaxonne plus tant qu'il est verrouillé. ") +
                                Lang.tr("Secouer : deux secousses déclenchent le klaxon."),
                            color = palette.muted,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                        )
                    }
                }

                Page.GUIDE -> {
                    Header(Lang.tr("Guide de la télécommande")) { page = Page.TELE }
                    Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (step in 1..4) {
                            Bubble(palette, alpha) {
                                Text(Lang.tr(GUIDE_TITLES[step - 1]), style = MaterialTheme.typography.titleSmall)
                                StepIllustration(step, palette)
                                Text(Lang.tr(GUIDE_TEXTS[step - 1]), color = palette.muted)
                            }
                        }
                    }
                }

                Page.ACCES -> {
                    Header(Lang.tr("Activer l'écran éteint")) { page = Page.TELE }
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Bubble(palette, alpha) {
                            Text(
                                Lang.tr("Une manette Bluetooth (par exemple Xbox) n'envoie pas de touches média. Pour qu'elle klaxonne écran éteint, GyroRider Horn doit être autorisée dans l'accessibilité d'Android. Comme l'app n'est pas installée depuis le Play Store, Android bloque d'abord cet accès : il faut l'autoriser à la main."),
                                color = palette.muted
                            )
                        }
                        Label(Lang.tr("Étapes"), palette)
                        Bubble(palette, alpha) {
                            Text(Lang.tr("1. Ouvre les réglages d'accessibilité et touche « GyroRider Horn ». Android affiche un refus : c'est normal."))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ActivationFigure(1, palette, Modifier.weight(1f))
                                ActivationFigure(2, palette, Modifier.weight(1f))
                            }
                            Text(Lang.tr("2. Ouvre les infos de l'appli (Paramètres › Applications › GyroRider Horn), touche les trois points et choisis « Autoriser les paramètres restreints »."))
                            ActivationFigure(3, palette, Modifier.fillMaxWidth())
                            Text(Lang.tr("3. Reviens dans l'accessibilité, touche « GyroRider Horn », mets l'interrupteur sur Activé et touche Autoriser."))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ActivationFigure(4, palette, Modifier.weight(1f))
                                ActivationFigure(5, palette, Modifier.weight(1f))
                            }
                            Text(Lang.tr("4. Pour vérifier, éteins l'écran et appuie sur un bouton de la manette."))
                            ActivationFigure(6, palette, Modifier.fillMaxWidth())
                        }
                        Label(Lang.tr("Pour arrêter"), palette)
                        Bubble(palette, alpha) {
                            Text(
                                Lang.tr("Remets l'interrupteur de GyroRider Horn sur Désactivé dans les réglages d'accessibilité."),
                                color = palette.muted
                            )
                        }
                        Button(
                            onClick = { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                            modifier = Modifier.padding(top = 4.dp)
                        ) { Text(Lang.tr("Ouvrir les réglages d'accessibilité")) }
                    }
                }

                Page.TELE -> {
                    Header(Lang.tr("Télécommande Bluetooth")) { page = Page.SETTINGS }
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Label(Lang.tr("Guide"), palette)
                        Bubble(palette, alpha, onClick = { page = Page.GUIDE }) {
                            RowTitle(Lang.tr("Guide de la télécommande"), Lang.tr("Jumeler, apprendre, écran éteint"), palette) { Pictogram(1, 22.dp, palette.primary) }
                        }
                        // TEMPORAIRE : journal de test des touches reçues par l'accessibilité
                        Label("TEST : touches reçues", palette)
                        Bubble(palette, alpha) {
                            if (AccessKeyLog.lines.isEmpty()) {
                                Text("Aucune touche reçue. Appuie sur le remote.", color = palette.muted)
                            } else {
                                SelectionContainer {
                                    Column {
                                        AccessKeyLog.lines.forEach { Text(it) }
                                    }
                                }
                                OutlinedButton(onClick = {
                                    val clip = this@MainActivity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clip.setPrimaryClip(ClipData.newPlainText("touches", AccessKeyLog.lines.joinToString("\n")))
                                }) { Text("Copier") }
                            }
                            OutlinedButton(onClick = { AccessKeyLog.lines.clear() }) { Text("Effacer") }
                        }
                        // TEMPORAIRE : choix du son du double clic (Bouton 2), à retirer après les tests
                        Label("TEMPORAIRE : son du double clic", palette)
                        Bubble(palette, alpha) {
                            var current by remember { mutableStateOf(horn.builtin(1)) }
                            Text("Son actuel : ${current + 1} / ${HornSound.BUILTIN_COUNT}")
                            (0 until HornSound.BUILTIN_COUNT).chunked(3).forEach { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    row.forEach { i ->
                                        OutlinedButton(onClick = {
                                            horn.setBuiltin(1, i)
                                            current = i
                                            horn.honk(1)
                                        }) { Text("${i + 1}") }
                                    }
                                }
                            }
                        }
                        Label(Lang.tr("Écran éteint"), palette)
                        Bubble(palette, alpha, onClick = { page = Page.ACCES }) {
                            RowTitle(
                                Lang.tr("Activer l'écran éteint"),
                                if (accessibilityEnabled()) Lang.tr("Service d'accessibilité : activé")
                                else Lang.tr("Service d'accessibilité : désactivé (nécessaire pour une manette)"),
                                palette
                            ) { Pictogram(7, 22.dp, palette.primary) }
                        }
                        Label(Lang.tr("Boutons"), palette)
                        for (slot in 0 until count) {
                            val key = remote.keyFor(slot)
                            val label = if (key < 0) Lang.tr("aucun bouton appris")
                            else KeyEvent.keyCodeToString(key).removePrefix("KEYCODE_")
                            val waiting = learningState.intValue == slot
                            Bubble(palette, alpha) {
                                Text(
                                    Lang.tr("Bouton") + " ${slot + 1}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(if (waiting) Lang.tr("appuie sur une touche…") else label, color = palette.muted)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        onClick = {
                                            val next = if (waiting) -1 else slot
                                            remote.learningSlot = next
                                            learningState.intValue = next
                                        }
                                    ) { Text(if (waiting) Lang.tr("Annuler") else Lang.tr("Apprendre")) }
                                    TextButton(
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        onClick = { remote.clear(slot) }
                                    ) { Text(Lang.tr("Effacer")) }
                                }
                            }
                        }
                        if (count < RemoteMap.MAX) {
                            OutlinedButton(
                                modifier = Modifier.padding(top = 8.dp),
                                onClick = {
                                    count = (count + 1).coerceAtMost(RemoteMap.MAX)
                                    remote.visibleCount = count
                                }
                            ) { Text(Lang.tr("Ajouter un bouton")) }
                        }
                    }
                }

                Page.APPARENCE -> {
                    Header(Lang.tr("Apparence")) { page = Page.SETTINGS }
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Label(Lang.tr("Arrière-plan"), palette)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ThemeButton(Lang.tr("Sombre"), selected = dark, modifier = Modifier.weight(1f)) {
                                dark = true
                                look.dark = true
                                onAppearanceChanged()
                            }
                            ThemeButton(Lang.tr("Clair"), selected = !dark, modifier = Modifier.weight(1f)) {
                                dark = false
                                look.dark = false
                                onAppearanceChanged()
                            }
                        }
                        Label(Lang.tr("Couleur des bulles"), palette)
                        Presets.names.chunked(4).forEach { rowNames ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                rowNames.forEach { name ->
                                    val p = Presets.palette(if (name == "auto") look.preset else name)
                                    val chosen = look.presetChoice == name
                                    Box(
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(p.bg)
                                            .clickable {
                                                look.presetChoice = name
                                                onAppearanceChanged()
                                            }
                                            .then(
                                                if (chosen) Modifier.border(2.dp, palette.primary, RoundedCornerShape(16.dp))
                                                else Modifier.border(1.dp, palette.line, RoundedCornerShape(16.dp))
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (name == "auto") {
                                            Text(Lang.tr("Auto"), color = p.fg, style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                            }
                        }
                        OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = {
                            imagePicker.launch(arrayOf("image/*"))
                        }) { Text(Lang.tr("Ajouter une image")) }
                        if (look.hasImage()) {
                            TextButton(onClick = {
                                look.removeImage()
                                status = Lang.tr("Photo retirée.")
                                onAppearanceChanged()
                            }) { Text(Lang.tr("Retirer la photo")) }
                        }
                        if (status.isNotEmpty()) Text(status, color = palette.muted)
                        Bubble(palette, alpha) {
                            Text(Lang.tr("Opacité des bulles :") + " ${opacity.toInt()} %")
                            Slider(
                                value = opacity,
                                valueRange = 60f..100f,
                                onValueChange = {
                                    opacity = it
                                    look.opacity = it.toInt()
                                    onAppearanceChanged()
                                }
                            )
                            Text(Lang.tr("Assombrir le fond :") + " ${dim.toInt()} %")
                            Slider(
                                value = dim,
                                valueRange = 0f..80f,
                                onValueChange = {
                                    dim = it
                                    look.dim = it.toInt()
                                    onAppearanceChanged()
                                }
                            )
                        }
                    }
                }

                Page.INFOS -> {
                    Header(Lang.tr("Infos")) { page = Page.SETTINGS }
                    Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Label(Lang.tr("Installation"), palette)
                        Text(
                            Lang.tr("Prêt à rouler en quatre étapes"),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                        )
                        Text(
                            Lang.tr("Un téléphone, du volume, et c'est parti."),
                            color = palette.muted,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                        )
                        InfoCard(1, Lang.tr("Fixe le téléphone"),
                            Lang.tr("Place-le dans un support solide ou une poche zippée. Il ne doit jamais bouger pendant que tu roules."),
                            palette, alpha)
                        InfoCard(2, Lang.tr("Monte le volume"),
                            Lang.tr("Règle le volume du téléphone au maximum, puis ajuste le curseur de l'application ") +
                                Lang.tr("selon le bruit autour de toi."), palette, alpha)
                        InfoCard(3, Lang.tr("Associe ta télécommande"),
                            Lang.tr("Jumelle une télécommande Bluetooth dans les réglages du téléphone, fixe-la à ton gant ") +
                                Lang.tr("ou à ta veste, puis associe son bouton dans Réglages › Télécommande Bluetooth."), palette, alpha)
                        InfoCard(4, Lang.tr("Protège la batterie"),
                            Lang.tr("Active « Garder l'écran allumé » dans Réglages. L'économiseur de batterie peut l'interrompre."),
                            palette, alpha)
                        Bubble(palette, alpha) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Pictogram(5, 22.dp, palette.primary)
                                Text(Lang.tr("Roule en sécurité"), style = MaterialTheme.typography.titleSmall)
                            }
                            Text(
                                Lang.tr("Ne touche pas au téléphone en roulant. Verrouille le bouton pour éviter les klaxons ") +
                                    Lang.tr("par accident et respecte le code de la route."),
                                color = palette.muted
                            )
                        }
                        Bubble(palette, alpha) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Pictogram(6, 22.dp, palette.primary)
                                Text(Lang.tr("Gratuit, sans compte"), style = MaterialTheme.typography.titleSmall)
                            }
                            Text(
                                Lang.tr("Aucune donnée n'est envoyée. Ton son importé et tes réglages restent sur ton téléphone."),
                                color = palette.muted
                            )
                        }
                        Bubble(palette, alpha) {
                            Text("GyroRider Horn", style = MaterialTheme.typography.titleSmall)
                            Text(Lang.tr("Version") + " ${versionName()}", color = palette.muted)
                            Text(
                                Lang.tr("Klaxon pour monoroue électrique. Une grande touche, jusqu'à 16 boutons ") +
                                    Lang.tr("avec une télécommande Bluetooth."),
                                color = palette.muted
                            )
                        }
                    }
                }
            }
        }
    }

    companion object {
        private val VOLUME_KEYS = setOf(
            KeyEvent.KEYCODE_VOLUME_UP,
            KeyEvent.KEYCODE_VOLUME_DOWN,
            KeyEvent.KEYCODE_VOLUME_MUTE
        )
    }
}

@Composable
private fun Header(title: String, onBack: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.padding(bottom = 12.dp)
    ) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
    }
}

@Composable
private fun ToggleHelp(text: String, palette: Palette) {
    Text(
        text,
        color = palette.muted,
        fontSize = 12.sp,
        modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 6.dp)
    )
}

@Composable
private fun Label(text: String, palette: Palette) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelLarge,
        color = palette.muted,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp)
    )
}

@Composable
private fun RowTitle(title: String, subtitle: String, palette: Palette, icon: (@Composable () -> Unit)? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier.size(44.dp).clip(CircleShape).background(palette.primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) { icon() }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, color = palette.muted)
        }
        Text("›", style = MaterialTheme.typography.titleLarge, color = palette.muted)
    }
}

@Composable
private fun ThemeButton(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    if (selected) {
        Button(onClick = onClick, modifier = modifier) { Text(label) }
    } else {
        OutlinedButton(onClick = onClick, modifier = modifier) { Text(label) }
    }
}

/** Détecte deux secousses rapprochées du téléphone (même logique que la version web). */
private class ShakeDetector(context: Context, private val onDoubleShake: () -> Unit) : SensorEventListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private var running = false
    private var hits = 0
    private var lastHit = 0L

    fun start() {
        if (running || accelerometer == null) return
        sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME)
        running = true
    }

    fun stop() {
        if (!running) return
        sensorManager.unregisterListener(this)
        running = false
        hits = 0
    }

    override fun onSensorChanged(event: SensorEvent) {
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val gForce = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
        if (gForce < SHAKE_G) return
        val now = System.currentTimeMillis()
        if (now - lastHit < SHAKE_DEBOUNCE_MS) return
        hits = if (now - lastHit < SHAKE_WINDOW_MS) hits + 1 else 1
        lastHit = now
        if (hits >= 2) {
            hits = 0
            onDoubleShake()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private companion object {
        const val SHAKE_G = 2.7f
        const val SHAKE_DEBOUNCE_MS = 150L
        const val SHAKE_WINDOW_MS = 1200L
    }
}

@Composable
private fun GuideStep(
    number: Int,
    title: String,
    text: String,
    palette: Palette,
    alpha: Float,
    icon: Int = intArrayOf(3, 7, 2, 1)[(number - 1).coerceIn(0, 3)]
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = palette.surface.copy(alpha = alpha),
        border = BorderStroke(1.dp, palette.line)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier.size(44.dp).clip(CircleShape).background(palette.primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) { Pictogram(icon, 22.dp, palette.primary) }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(text, color = palette.muted)
            }
            Text(
                "0$number",
                style = MaterialTheme.typography.labelLarge,
                color = palette.muted
            )
        }
    }
}

/** Une ligne de liste avec une puce (utilisée dans l'introduction). */
@Composable
private fun FeatureLine(text: String, palette: Palette) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(palette.primary))
        Text(text)
    }
}

/** Premier démarrage : bienvenue, volume, télécommande, batterie et sécurité. */
@Composable
private fun OnboardingPage(
    horn: HornSound,
    palette: Palette,
    alpha: Float,
    onKeepAwake: (Boolean) -> Unit,
    onDone: () -> Unit
) {
    var step by remember { mutableIntStateOf(1) }
    var volume by remember { mutableFloatStateOf(horn.volume) }
    var keepAwake by remember { mutableStateOf(horn.keepAwake) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 24.dp)) {
            for (i in 1..4) {
                Box(
                    modifier = Modifier
                        .size(if (i == step) 28.dp else 6.dp, 6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (i == step) palette.primary else palette.line)
                )
            }
        }
        if (step >= 2) {
            Label(Lang.tr("Étape") + " $step " + Lang.tr("sur 4"), palette)
        }
        when (step) {
            1 -> {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier.size(96.dp).clip(RoundedCornerShape(24.dp))
                            .background(palette.surface),
                        contentAlignment = Alignment.Center
                    ) { LogoIcon(size = 52.dp, color = palette.primary) }
                    Text(
                        Lang.tr("Bienvenue dans GyroRider Horn"),
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        Lang.tr("Un klaxon personnalisable pour ta monoroue, simple à utiliser."),
                        color = palette.muted,
                        textAlign = TextAlign.Center
                    )
                }
                Bubble(palette, alpha) {
                    FeatureLine(Lang.tr("Un gros bouton pour klaxonner"), palette)
                    FeatureLine(Lang.tr("Jusqu'à 16 boutons avec une télécommande"), palette)
                    FeatureLine(Lang.tr("Verrouillage pour éviter les klaxons accidentels"), palette)
                }
            }
            2 -> {
                Text(Lang.tr("Monte le volume"), style = MaterialTheme.typography.headlineSmall)
                Text(
                    Lang.tr("Règle le volume du téléphone au maximum, puis ajuste le curseur de l'application ") +
                        Lang.tr("selon le bruit autour de toi."),
                    color = palette.muted
                )
                Bubble(palette, alpha) {
                    Text(Lang.tr("Volume de l'application :") + " ${(volume * 100).toInt()} %")
                    Slider(
                        value = volume,
                        onValueChange = {
                            volume = it
                            horn.volume = it
                        }
                    )
                    OutlinedButton(onClick = { horn.press(horn.bigSlot) }) { Text(Lang.tr("Tester le klaxon")) }
                }
            }
            3 -> {
                Text(Lang.tr("Associe ta télécommande"), style = MaterialTheme.typography.headlineSmall)
                Text(
                    Lang.tr("Jumelle une télécommande Bluetooth dans les réglages du téléphone, fixe-la à ton gant ") +
                        Lang.tr("ou à ta veste, puis associe son bouton dans Réglages › Télécommande Bluetooth."),
                    color = palette.muted
                )
                GuideStep(1, Lang.tr("Jumeler la télécommande"), Lang.tr("Dans les réglages Bluetooth du téléphone, associe la télécommande."), palette, alpha)
                GuideStep(2, Lang.tr("Apprendre un bouton"), Lang.tr("Touche « Apprendre », puis appuie sur le bouton de la télécommande."), palette, alpha)
                GuideStep(3, Lang.tr("Tester le klaxon"), Lang.tr("Appuie sur le bouton appris pour vérifier le son."), palette, alpha)
                GuideStep(4, Lang.tr("Écran éteint"), Lang.tr("Le klaxon par télécommande marche écran éteint grâce à la session média de l'appli."), palette, alpha)
            }
            4 -> {
                Text(Lang.tr("Protège la batterie"), style = MaterialTheme.typography.headlineSmall)
                Text(
                    Lang.tr("Active « Garder l'écran allumé » pour que l'appli reste prête. L'économiseur de batterie ") +
                        Lang.tr("peut toutefois l'interrompre."),
                    color = palette.muted
                )
                Bubble(palette, alpha) {
                    SwitchRow(Lang.tr("Garder l'écran allumé"), keepAwake, palette) {
                        keepAwake = it
                        onKeepAwake(it)
                    }
                }
                Bubble(palette, alpha) {
                    Text(Lang.tr("Roule en sécurité"), style = MaterialTheme.typography.titleSmall)
                    Text(
                        Lang.tr("Ne touche pas au téléphone en roulant. Verrouille le bouton pour éviter les klaxons ") +
                            Lang.tr("par accident et respecte le code de la route."),
                        color = palette.muted
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = { if (step < 4) step++ else onDone() }
        ) { Text(if (step == 1) Lang.tr("Commencer") else if (step == 4) Lang.tr("Terminer") else Lang.tr("Suivant")) }
        if (step > 1) {
            TextButton(modifier = Modifier.fillMaxWidth(), onClick = { step-- }) { Text(Lang.tr("Retour")) }
        }
        if (step == 1) {
            TextButton(modifier = Modifier.fillMaxWidth(), onClick = onDone) { Text(Lang.tr("Passer")) }
        }
    }
}

/** Icône Gyro Rider Horn : haut-parleur et ondes, comme dans la maquette (viewBox 64). */
@Composable
private fun LogoIcon(size: androidx.compose.ui.unit.Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        val k = this.size.width / 64f
        val speaker = Path().apply {
            moveTo(10 * k, 26 * k)
            lineTo(10 * k, 38 * k)
            lineTo(18 * k, 38 * k)
            lineTo(32 * k, 48 * k)
            lineTo(32 * k, 16 * k)
            lineTo(18 * k, 26 * k)
            close()
        }
        val wave1 = Path().apply {
            moveTo(40 * k, 24 * k)
            cubicTo(46 * k, 26 * k, 46 * k, 38 * k, 40 * k, 40 * k)
        }
        val wave2 = Path().apply {
            moveTo(48 * k, 17 * k)
            cubicTo(60 * k, 22 * k, 60 * k, 42 * k, 48 * k, 47 * k)
        }
        drawPath(speaker, color = color.copy(alpha = 0.15f))
        val stroke = Stroke(width = 3.2f * k, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawPath(speaker, color = color, style = stroke)
        drawPath(wave1, color = color, style = stroke)
        drawPath(wave2, color = color, style = stroke)
    }
}

/** Animation de départ : fond clair et logo seul, sans carte. */
@Composable
private fun IntroLogo() {
    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xFFF4F5F7)),
        contentAlignment = Alignment.Center
    ) {
        LogoIcon(size = 200.dp, color = Color(0xFFF5A524))
    }
}

/** Carte d'une étape d'installation : pictogramme, titre et texte (comme la version web). */
@Composable
private fun InfoCard(number: Int, title: String, text: String, palette: Palette, alpha: Float) {
    Bubble(palette, alpha) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier.size(44.dp).clip(CircleShape).background(palette.primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) { Pictogram(number, 22.dp, palette.primary) }
            Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text("0$number", color = palette.muted)
        }
        Text(text, color = palette.muted)
    }
}
