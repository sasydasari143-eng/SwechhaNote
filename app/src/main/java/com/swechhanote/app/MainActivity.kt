package com.swechhanote.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.app.Activity
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.swechhanote.app.ai.GeminiNoteAnalyzer
import com.swechhanote.app.model.SmartNote
import com.swechhanote.app.reminder.NotificationChannels
import com.swechhanote.app.ui.components.AppUpdatePopupDialog
import com.swechhanote.app.ui.components.UserNamePromptDialog
import com.swechhanote.app.ui.i18n.AppLanguage
import com.swechhanote.app.ui.i18n.LocalAppStrings
import com.swechhanote.app.ui.i18n.stringsFor
import com.swechhanote.app.ui.screens.ChittiTabScreen
import com.swechhanote.app.ui.screens.CloudLoginScreen
import com.swechhanote.app.ui.screens.ExpensesTabScreen
import com.swechhanote.app.ui.screens.HomeScreen
import com.swechhanote.app.ui.screens.ManualNoteScreen
import com.swechhanote.app.ui.screens.NoteDetailScreen
import com.swechhanote.app.ui.screens.SettingsScreen
import com.swechhanote.app.ui.screens.VoiceRecordingScreen
import com.swechhanote.app.ui.theme.LocalSwechhaPalette
import com.swechhanote.app.ui.theme.SwechhaNoteTheme
import kotlinx.coroutines.delay

private sealed interface SwechhaRoute {
    data object MainTabs : SwechhaRoute
    data object Voice : SwechhaRoute
    data object ManualNote : SwechhaRoute
    data class Detail(val noteId: String) : SwechhaRoute
    data object Settings : SwechhaRoute
    data object CloudLogin : SwechhaRoute
}

class MainActivity : ComponentActivity() {

    private val viewModel: SwechhaViewModel by viewModels()
    private val pendingStartVoice = mutableStateOf(false)
    private val pendingOpenNoteId = mutableStateOf<String?>(null)
    private val pendingSharedText = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationChannels.ensureCreated(this)
        handleWidgetIntent(intent)

        setContent {
            SwechhaNoteApp(
                viewModel = viewModel,
                startVoiceSignal = pendingStartVoice.value,
                openNoteIdSignal = pendingOpenNoteId.value,
                sharedTextSignal = pendingSharedText.value,
                onConsumeSignals = {
                    pendingStartVoice.value = false
                    pendingOpenNoteId.value = null
                    pendingSharedText.value = null
                }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleWidgetIntent(intent)
    }

    private fun handleWidgetIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_START_VOICE, false) == true) {
            pendingStartVoice.value = true
        }
        val openId = intent?.getStringExtra(EXTRA_OPEN_NOTE_ID)
        if (!openId.isNullOrBlank()) {
            pendingOpenNoteId.value = openId
        }
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val shared = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!shared.isNullOrBlank()) pendingSharedText.value = shared
        }
    }

    companion object {
        const val EXTRA_START_VOICE = "extra_start_voice"
        const val EXTRA_OPEN_NOTE_ID = "extra_open_note_id"
    }
}

@Composable
private fun SwechhaNoteApp(
    viewModel: SwechhaViewModel,
    startVoiceSignal: Boolean,
    openNoteIdSignal: String?,
    sharedTextSignal: String?,
    onConsumeSignals: () -> Unit
) {
    val context = LocalContext.current
    val notes by viewModel.notes.collectAsState()
    val chittis by viewModel.chittis.collectAsState()
    val emis by viewModel.emis.collectAsState()
    val expenses by viewModel.expenses.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val cloudUser by viewModel.cloudUser.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val isAnalyzing by viewModel.isAnalyzing.collectAsState()
    val toastMessage by viewModel.toastMessage.collectAsState()
    val apiTestStatus by viewModel.apiTestStatus.collectAsState()
    val isTestingApi by viewModel.isTestingApi.collectAsState()

    val availableUpdate by viewModel.availableUpdate.collectAsState()
    val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsState()
    val updateStatusMsg by viewModel.updateStatusMsg.collectAsState()
    val downloadProgress by viewModel.downloadProgress.collectAsState()

    val isListening by viewModel.voiceRecorder.isListening.collectAsState()
    val isAudioMode by viewModel.voiceRecorder.isAudioMode.collectAsState()
    val transcript by viewModel.voiceRecorder.transcript.collectAsState()
    val rmsLevel by viewModel.voiceRecorder.rmsLevel.collectAsState()
    val voiceError by viewModel.voiceRecorder.errorMessage.collectAsState()

    var currentRoute by remember { mutableStateOf<SwechhaRoute>(SwechhaRoute.MainTabs) }
    var activeBottomTab by remember { mutableIntStateOf(0) } // 0=AI Notes, 1=Chitti&EMI, 2=SMS Expenses
    var activeVoiceLang by remember(settings.voiceLanguage) { mutableStateOf(settings.voiceLanguage) }
    var showNameDialog by remember { mutableStateOf(!settings.hasSetUserName && settings.deviceNickname.isBlank()) }

    val googleVoiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotEmpty()) {
                viewModel.haptics.success()
                viewModel.voiceRecorder.appendExternalSpeech(spoken)
            }
        }
    }

    var lastBackPressTime by remember { mutableStateOf(0L) }

    // Fix Android Back Button: always navigate back cleanly instead of closing the app!
    BackHandler(enabled = true) {
        when {
            currentRoute == SwechhaRoute.Voice -> {
                viewModel.haptics.lightTap()
                viewModel.voiceRecorder.stopListening()
                currentRoute = SwechhaRoute.MainTabs
            }
            currentRoute != SwechhaRoute.MainTabs -> {
                viewModel.haptics.lightTap()
                currentRoute = SwechhaRoute.MainTabs
            }
            activeBottomTab != 0 -> {
                viewModel.haptics.lightTap()
                activeBottomTab = 0
            }
            else -> {
                val now = System.currentTimeMillis()
                if (now - lastBackPressTime < 2200L) {
                    (context as? Activity)?.finish()
                } else {
                    lastBackPressTime = now
                    viewModel.showToast("మళ్ళీ బ్యాక్ నొక్కితే యాప్ క్లోజ్ అవుతుంది")
                }
            }
        }
    }
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.haptics.micStart()
            viewModel.voiceRecorder.startContinuousRecording(activeVoiceLang, nonStopAudioMode = false)
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.haptics.success()
            viewModel.showToast("🔔 నోటిఫికేషన్లు & రిమైండర్లు అలో చేయబడ్డాయి!")
        }
    }

    fun requestNotifPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationChannels.hasNotificationPermission(context)
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val startupPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms[Manifest.permission.READ_SMS] == true) {
            viewModel.haptics.success()
            viewModel.scanSmsExpenses(silent = false)
        }
    }

    fun requestSmsPermissionsNow() {
        startupPermissionsLauncher.launch(
            arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS)
        )
    }

    LaunchedEffect(Unit) {
        val needed = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationChannels.hasNotificationPermission(context)
        ) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.READ_SMS)
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.RECEIVE_SMS)
        }
        if (needed.isNotEmpty()) {
            startupPermissionsLauncher.launch(needed.toTypedArray())
        } else {
            viewModel.scanSmsExpenses(silent = true)
        }
    }

    fun openVoiceScreen() {
        viewModel.haptics.micStart()
        viewModel.voiceRecorder.clear()
        currentRoute = SwechhaRoute.Voice
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            viewModel.voiceRecorder.startContinuousRecording(activeVoiceLang, nonStopAudioMode = false)
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(startVoiceSignal, openNoteIdSignal, sharedTextSignal) {
        if (!sharedTextSignal.isNullOrBlank()) {
            val ok = viewModel.importPastedOrSharedSms(sharedTextSignal)
            if (ok) {
                activeBottomTab = 2
                currentRoute = SwechhaRoute.MainTabs
            }
            onConsumeSignals()
            return@LaunchedEffect
        }
        if (startVoiceSignal) {
            openVoiceScreen()
            onConsumeSignals()
        } else if (!openNoteIdSignal.isNullOrBlank()) {
            currentRoute = SwechhaRoute.Detail(openNoteIdSignal)
            onConsumeSignals()
        }
    }

    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(3200L)
            viewModel.clearToast()
        }
    }

    CompositionLocalProvider(LocalAppStrings provides stringsFor(settings.appLanguage)) {
        SwechhaNoteTheme(mode = settings.themeMode) {
            val palette = LocalSwechhaPalette.current
            Box(modifier = Modifier.fillMaxSize()) {
                AnimatedContent(targetState = currentRoute, label = "routeTransition") { route ->
                    when (route) {
                        SwechhaRoute.MainTabs -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Box(modifier = Modifier.weight(1f)) {
                                    when (activeBottomTab) {
                                        0 -> HomeScreen(
                                            notes = notes,
                                            settings = settings,
                                            cloudUser = cloudUser,
                                            searchQuery = searchQuery,
                                            selectedCategory = selectedCategory,
                                            onSearchChange = viewModel::updateSearchQuery,
                                            onCategorySelect = viewModel::selectCategory,
                                            onCycleTheme = viewModel::cycleTheme,
                                            onOpenCloudLogin = {
                                                viewModel.haptics.lightTap()
                                                currentRoute = SwechhaRoute.CloudLogin
                                            },
                                            onOpenSettings = {
                                                viewModel.haptics.lightTap()
                                                viewModel.clearApiTestStatus()
                                                currentRoute = SwechhaRoute.Settings
                                            },
                                            onOpenNote = { note ->
                                                viewModel.haptics.cardTap()
                                                currentRoute = SwechhaRoute.Detail(note.id)
                                            },
                                            onStartVoice = { openVoiceScreen() },
                                            onStartManualNote = {
                                                viewModel.haptics.lightTap()
                                                currentRoute = SwechhaRoute.ManualNote
                                            }
                                        )

                                        1 -> ChittiTabScreen(
                                            chittis = chittis,
                                            emis = emis,
                                            onUpsertChitti = viewModel::upsertChitti,
                                            onDeleteChitti = viewModel::deleteChitti,
                                            onUpsertEmi = viewModel::upsertEmi,
                                            onDeleteEmi = viewModel::deleteEmi
                                        )

                                        else -> ExpensesTabScreen(
                                            expenses = expenses,
                                            cloudUser = cloudUser,
                                            userName = settings.deviceNickname,
                                            onRequestSmsPermission = { requestSmsPermissionsNow() },
                                            onScanSmsNow = { viewModel.scanSmsExpenses(silent = false) },
                                            onAddManualExpense = viewModel::addManualExpense,
                                            onDeleteExpense = viewModel::deleteExpense,
                                            onOpenSettings = {
                                                viewModel.haptics.lightTap()
                                                currentRoute = SwechhaRoute.Settings
                                            }
                                        )
                                    }
                                }

                                // 3-Tab Bottom Navigation Bar (All 3 Tabs Sync to Cloud!)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(palette.surface)
                                        .border(1.dp, palette.surfaceBorder)
                                        .navigationBarsPadding()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val isEn = settings.appLanguage == AppLanguage.ENGLISH
                                    BottomTabBtn(
                                        emoji = "📝",
                                        label = if (isEn) "AI Notes" else "AI నోట్స్",
                                        selected = activeBottomTab == 0,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        viewModel.haptics.lightTap()
                                        activeBottomTab = 0
                                    }
                                    BottomTabBtn(
                                        emoji = "💰",
                                        label = if (isEn) "Chitti & EMI" else "చిట్టి & EMI",
                                        selected = activeBottomTab == 1,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        viewModel.haptics.lightTap()
                                        activeBottomTab = 1
                                    }
                                    BottomTabBtn(
                                        emoji = "💳",
                                        label = if (isEn) "Expenses" else "ఖర్చులు",
                                        selected = activeBottomTab == 2,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        viewModel.haptics.lightTap()
                                        activeBottomTab = 2
                                    }
                                }
                            }
                        }

                        SwechhaRoute.Voice -> {
                            VoiceRecordingScreen(
                                isListening = isListening,
                                isAudioMode = isAudioMode,
                                transcript = transcript,
                                rmsLevel = rmsLevel,
                                errorMessage = voiceError,
                                isAnalyzing = isAnalyzing,
                                hasGeminiApiKey = settings.geminiApiKey.isNotBlank(),
                                voiceLanguage = activeVoiceLang,
                                onSwitchAudioMode = { useAudio ->
                                    viewModel.haptics.lightTap()
                                    viewModel.voiceRecorder.startContinuousRecording(activeVoiceLang, nonStopAudioMode = useAudio)
                                },
                                onLanguageChange = { lang ->
                                    viewModel.haptics.lightTap()
                                    activeVoiceLang = lang
                                    viewModel.voiceRecorder.startContinuousRecording(lang, nonStopAudioMode = isAudioMode)
                                },
                                onTranscriptEdit = { viewModel.voiceRecorder.setManualTranscript(it) },
                                onReleaseMicForGboard = {
                                    viewModel.voiceRecorder.stopListening()
                                    viewModel.showToast("⌨️ Gboard మైక్ సిద్ధంగా ఉంది — ఇప్పుడు మాట్లాడండి!")
                                },
                                onOpenGoogleVoiceDialog = {
                                    viewModel.haptics.micStart()
                                    viewModel.voiceRecorder.stopListening()
                                    val voiceIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, activeVoiceLang)
                                        putExtra(RecognizerIntent.EXTRA_PROMPT, "తెలుగులో లేదా ఇంగ్లీష్‌లో మాట్లాడండి...")
                                    }
                                    try {
                                        googleVoiceLauncher.launch(voiceIntent)
                                    } catch (_: Exception) {
                                        viewModel.showToast("ఈ ఫోన్‌లో Google Voice అందుబాటులో లేదు")
                                    }
                                },
                                onStopAndAnalyze = {
                                    val audioFile = viewModel.voiceRecorder.stopAllAndGetAudioFile()
                                    if (isAudioMode && audioFile != null) {
                                        viewModel.analyzeAudioFileAndSave(audioFile) { savedNote ->
                                            currentRoute = SwechhaRoute.Detail(savedNote.id)
                                        }
                                    } else {
                                        val finalTranscript = viewModel.voiceRecorder.transcript.value
                                        viewModel.analyzeAndSaveVoiceNote(finalTranscript) { savedNote ->
                                            currentRoute = SwechhaRoute.Detail(savedNote.id)
                                        }
                                    }
                                },
                                onClose = {
                                    viewModel.haptics.lightTap()
                                    viewModel.voiceRecorder.stopListening()
                                    currentRoute = SwechhaRoute.MainTabs
                                }
                            )
                        }

                        SwechhaRoute.ManualNote -> {
                            ManualNoteScreen(
                                isAnalyzing = isAnalyzing,
                                onSaveManual = { t, b, cat, col ->
                                    viewModel.saveManualNote(t, b, cat, col) { saved ->
                                        currentRoute = SwechhaRoute.Detail(saved.id)
                                    }
                                },
                                onAnalyzeWithAi = { fullText ->
                                    viewModel.analyzeAndSaveVoiceNote(fullText) { saved ->
                                        currentRoute = SwechhaRoute.Detail(saved.id)
                                    }
                                },
                                onBack = {
                                    viewModel.haptics.lightTap()
                                    currentRoute = SwechhaRoute.MainTabs
                                }
                            )
                        }

                        is SwechhaRoute.Detail -> {
                            val note = notes.firstOrNull { it.id == route.noteId }
                            if (note == null) {
                                LaunchedEffect(Unit) { currentRoute = SwechhaRoute.MainTabs }
                            } else {
                                NoteDetailScreen(
                                    note = note,
                                    themeMode = settings.themeMode,
                                    onBack = {
                                        viewModel.haptics.lightTap()
                                        currentRoute = SwechhaRoute.MainTabs
                                    },
                                    onUpdateBriefAndTitle = { newT, newB -> viewModel.updateNoteBriefAndTitle(note, newT, newB) },
                                onAddManualPoint = { ptTxt, tag -> viewModel.addManualPointToNote(note, ptTxt, tag) },
                                onTogglePoint = { ptId -> viewModel.togglePointDone(note, ptId) },
                                    onChangeCardColor = { c -> viewModel.changeNoteColor(note, c) },
                                    onSetReminder = { millis, repeatMin ->
                                        if (millis != null) requestNotifPermissionIfNeeded()
                                        viewModel.setNoteReminder(note, millis, repeatMin)
                                    },
                                    onAddCalcItem = { l, a -> viewModel.addCalculationItem(note, l, a) },
                                    onRemoveCalcItem = { id -> viewModel.removeCalculationItem(note, id) },
                                    onShare = {
                                        viewModel.haptics.lightTap()
                                        shareNote(context, note)
                                    },
                                    onDelete = {
                                        viewModel.deleteNote(note.id)
                                        currentRoute = SwechhaRoute.MainTabs
                                    }
                                )
                            }
                        }

                        SwechhaRoute.Settings -> {
                            SettingsScreen(
                                settings = settings,
                                cloudUser = cloudUser,
                                apiTestStatus = apiTestStatus,
                                isTestingApi = isTestingApi,
                                isCheckingUpdate = isCheckingUpdate,
                                updateStatusMsg = updateStatusMsg,
                                onOpenCloudLogin = {
                                    viewModel.haptics.lightTap()
                                    currentRoute = SwechhaRoute.CloudLogin
                                },
                                onRequestNotificationPermission = { requestNotifPermissionIfNeeded() },
                                onSelectLanguageImmediately = viewModel::setAppLanguage,
                                onSelectThemeImmediately = viewModel::setThemeMode,
                                onTestApi = viewModel::testGeminiApi,
                                onCheckForUpdate = { viewModel.checkForAppUpdate(silent = false) },
                                onSave = viewModel::saveSettings,
                                onBack = {
                                    viewModel.haptics.lightTap()
                                    currentRoute = SwechhaRoute.MainTabs
                                }
                            )
                        }

                        SwechhaRoute.CloudLogin -> {
                            CloudLoginScreen(
                                cloudUser = cloudUser,
                                onSignIn = { e, p ->
                                    viewModel.signInCloud(e, p) { currentRoute = SwechhaRoute.MainTabs }
                                },
                                onSignUp = { e, p ->
                                    viewModel.signUpCloud(e, p) { currentRoute = SwechhaRoute.MainTabs }
                                },
                                onResetPassword = viewModel::resetCloudPassword,
                                onSyncNow = viewModel::manualCloudSyncNow,
                                onSignOut = viewModel::signOutCloud,
                                onBack = {
                                    viewModel.haptics.lightTap()
                                    currentRoute = SwechhaRoute.MainTabs
                                }
                            )
                        }
                    }
                }

                // 1-time Friendly User Name Prompt
                if (showNameDialog) {
                    UserNamePromptDialog(
                        initialName = settings.deviceNickname,
                        onDismiss = { viewModel.markUserNamePromptSeen(); showNameDialog = false },
                        onSave = { name ->
                            viewModel.saveUserDisplayName(name)
                            showNameDialog = false
                        }
                    )
                }

                // GitHub Releases Auto-Update Popup
                availableUpdate?.let { info ->
                    AppUpdatePopupDialog(
                        updateInfo = info,
                        downloadProgress = downloadProgress,
                        onDownloadAndInstall = { viewModel.downloadAndInstallUpdate(info) },
                        onDismiss = viewModel::dismissUpdateDialog
                    )
                }

                if (toastMessage != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 92.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xEE0F172A))
                            .padding(horizontal = 16.dp, vertical = 11.dp)
                    ) {
                        Text(
                            text = toastMessage ?: "",
                            color = Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomTabBtn(
    emoji: String,
    label: String,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val palette = LocalSwechhaPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .then(
                if (selected) Modifier.background(Brush.linearGradient(palette.micGradient))
                else Modifier.background(palette.background)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(emoji, fontSize = 16.sp)
        Text(
            text = label,
            color = if (selected) Color.White else palette.textSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}

private fun shareNote(context: android.content.Context, note: SmartNote) {
    val sb = StringBuilder()
    sb.appendLine("${note.categoryEmoji} ${note.title}")
    sb.appendLine()
    sb.appendLine("📝 సారాంశం: ${note.briefDescription}")
    if (note.points.isNotEmpty()) {
        sb.appendLine()
        sb.appendLine("✨ ముఖ్య పాయింట్లు:")
        note.points.forEach { sb.appendLine("• [${it.tag}] ${it.text}") }
    }
    if (note.hasCalculations) {
        sb.appendLine()
        sb.appendLine("🧮 లెక్కలు:")
        note.calculations.forEach {
            sb.appendLine("- ${it.label}: ₹${GeminiNoteAnalyzer.formatAmount(it.amount)}")
        }
        sb.appendLine("మొత్తం (Total): ₹${GeminiNoteAnalyzer.formatAmount(note.totalAmount)}")
    }
    sb.appendLine("\n— స్వేచ్ఛ నోట్ (Swechha Note)")

    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, note.title)
        putExtra(Intent.EXTRA_TEXT, sb.toString())
    }
    context.startActivity(Intent.createChooser(sendIntent, "నోట్ షేర్ చేయండి"))
}