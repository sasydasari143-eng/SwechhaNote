package com.swechhanote.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.chittilekkalu.app.data.ChittiRepository
import com.chittilekkalu.app.data.EmiRepository
import com.chittilekkalu.app.model.ChittiItem
import com.chittilekkalu.app.model.EmiItem
import com.chittilekkalu.app.notifications.ReminderScheduler as ChittiReminderScheduler
import com.swechhanote.app.ai.GeminiNoteAnalyzer
import com.swechhanote.app.cloud.CloudSyncManager
import com.swechhanote.app.cloud.CloudSyncWorker
import com.swechhanote.app.data.SwechhaRepository
import com.swechhanote.app.expense.ExpenseRepository
import com.swechhanote.app.expense.ExpenseTransaction
import com.swechhanote.app.expense.SmsExpenseParser
import com.swechhanote.app.haptics.HapticHelper
import com.swechhanote.app.model.AppSettings
import com.swechhanote.app.model.AppUpdateInfo
import com.swechhanote.app.model.CalculationItem
import com.swechhanote.app.model.CloudUserState
import com.swechhanote.app.model.NoteCardColor
import com.swechhanote.app.model.NotePoint
import com.swechhanote.app.model.PointColor
import com.swechhanote.app.model.SmartNote
import com.swechhanote.app.model.SwechhaThemeMode
import com.swechhanote.app.reminder.NotificationChannels
import com.swechhanote.app.reminder.ReminderScheduler
import com.swechhanote.app.ui.i18n.AppLanguage
import com.swechhanote.app.update.AutoUpdateManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SwechhaViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    val repository = SwechhaRepository(appContext)
    val chittiRepo = ChittiRepository(appContext)
    val emiRepo = EmiRepository(appContext)
    val expenseRepo = ExpenseRepository(appContext)
    val haptics = HapticHelper(appContext)
    val cloudSync = CloudSyncManager(appContext)
    private val analyzer = GeminiNoteAnalyzer()

    val notes: StateFlow<List<SmartNote>> = repository.notes
    val settings: StateFlow<AppSettings> = repository.settings
    val cloudUser: StateFlow<CloudUserState> = cloudSync.userState
    val expenses: StateFlow<List<ExpenseTransaction>> = expenseRepo.expenses

    private val _chittis = MutableStateFlow(chittiRepo.loadAll())
    val chittis: StateFlow<List<ChittiItem>> = _chittis.asStateFlow()

    private val _emis = MutableStateFlow(emiRepo.loadAll())
    val emis: StateFlow<List<EmiItem>> = _emis.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("అన్నీ")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _isAnalyzing = MutableStateFlow(false)
    val isAnalyzing: StateFlow<Boolean> = _isAnalyzing.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _apiTestStatus = MutableStateFlow<String?>(null)
    val apiTestStatus: StateFlow<String?> = _apiTestStatus.asStateFlow()

    private val _isTestingApi = MutableStateFlow(false)
    val isTestingApi: StateFlow<Boolean> = _isTestingApi.asStateFlow()

    // GitHub Auto-Update states
    private val _availableUpdate = MutableStateFlow<AppUpdateInfo?>(null)
    val availableUpdate: StateFlow<AppUpdateInfo?> = _availableUpdate.asStateFlow()

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()

    private val _updateStatusMsg = MutableStateFlow<String?>(null)
    val updateStatusMsg: StateFlow<String?> = _updateStatusMsg.asStateFlow()

    private val _downloadProgress = MutableStateFlow<Float?>(null)
    val downloadProgress: StateFlow<Float?> = _downloadProgress.asStateFlow()

    init {
        NotificationChannels.ensureCreated(appContext)
        ChittiReminderScheduler.ensureChannel(appContext)
        haptics.enabled = settings.value.hapticsEnabled
        ReminderScheduler.syncAllReminders(appContext, notes.value)
        ChittiReminderScheduler.rescheduleAll(appContext)

        if (cloudSync.userState.value.isSignedIn) {
            beginCloudSyncSession()
        }
        // Silent background update check on startup
        checkForAppUpdate(silent = true)
    }

    private fun currentUserName(): String =
        settings.value.deviceNickname.trim().ifBlank { "నా ఫోన్" }

    // ================= 3-TAB CLOUD SYNC =================
    private fun beginCloudSyncSession() {
        val uid = cloudSync.userState.value.uid ?: return
        CloudSyncWorker.schedule(appContext)
        cloudSync.startRealtimeSyncAllTabs(
            onNotesUpdated = { cloudNotes, foreignUpdates ->
                viewModelScope.launch {
                    val localBefore = notes.value
                    if (cloudNotes.isEmpty() && localBefore.isNotEmpty() && !cloudSync.hasCompletedInitialSeed(uid, "notes")) {
                        cloudSync.markInitialSeedCompleted(uid, "notes")
                        localBefore.forEach { n ->
                            cloudSync.uploadNote(
                                n.copy(
                                    updatedByDevice = currentUserName(),
                                    updatedByDeviceId = cloudSync.deviceId
                                )
                            )
                        }
                    } else {
                        cloudSync.markInitialSeedCompleted(uid, "notes")
                        repository.replaceAllFromCloud(cloudNotes)
                        ReminderScheduler.syncAllReminders(appContext, cloudNotes)
                        if (settings.value.notificationsEnabled && foreignUpdates.isNotEmpty()) {
                            foreignUpdates.forEach { updatedNote ->
                                ReminderScheduler.showCloudSyncNotification(appContext, updatedNote)
                            }
                            _toastMessage.value = "☁️ 👤 ${foreignUpdates.first().updatedByDevice} అప్‌డేట్: ${foreignUpdates.first().title}"
                        }
                    }
                }
            },
            onChittisUpdated = { cloudChittis ->
                viewModelScope.launch {
                    if (cloudChittis.isEmpty() && _chittis.value.isNotEmpty() && !cloudSync.hasCompletedInitialSeed(uid, "chittis")) {
                        cloudSync.markInitialSeedCompleted(uid, "chittis")
                        _chittis.value.forEach { cloudSync.uploadChitti(it) }
                    } else {
                        cloudSync.markInitialSeedCompleted(uid, "chittis")
                        chittiRepo.saveAll(cloudChittis)
                        _chittis.value = cloudChittis
                        ChittiReminderScheduler.rescheduleAll(appContext)
                    }
                }
            },
            onEmisUpdated = { cloudEmis ->
                viewModelScope.launch {
                    if (cloudEmis.isEmpty() && _emis.value.isNotEmpty() && !cloudSync.hasCompletedInitialSeed(uid, "emis")) {
                        cloudSync.markInitialSeedCompleted(uid, "emis")
                        _emis.value.forEach { cloudSync.uploadEmi(it) }
                    } else {
                        cloudSync.markInitialSeedCompleted(uid, "emis")
                        emiRepo.saveAll(cloudEmis)
                        _emis.value = cloudEmis
                        ChittiReminderScheduler.rescheduleAll(appContext)
                    }
                }
            },
            onExpensesUpdated = { cloudExpenses ->
                viewModelScope.launch {
                    if (cloudExpenses.isEmpty() && expenses.value.isNotEmpty() && !cloudSync.hasCompletedInitialSeed(uid, "expenses")) {
                        cloudSync.markInitialSeedCompleted(uid, "expenses")
                        expenses.value.forEach { cloudSync.uploadExpense(it) }
                    } else {
                        cloudSync.markInitialSeedCompleted(uid, "expenses")
                        expenseRepo.replaceAllFromCloud(cloudExpenses)
                    }
                }
            }
        )
    }

    fun signInCloud(email: String, password: String, onSuccess: () -> Unit = {}) {
        haptics.lightTap()
        viewModelScope.launch {
            val res = cloudSync.signInWithEmail(email, password)
            res.fold(
                onSuccess = { msg ->
                    haptics.success()
                    _toastMessage.value = msg
                    beginCloudSyncSession()
                    onSuccess()
                },
                onFailure = { _toastMessage.value = "❌ ${it.message}" }
            )
        }
    }

    fun signUpCloud(email: String, password: String, onSuccess: () -> Unit = {}) {
        haptics.lightTap()
        viewModelScope.launch {
            val res = cloudSync.signUpWithEmail(email, password)
            res.fold(
                onSuccess = { msg ->
                    haptics.success()
                    _toastMessage.value = msg
                    cloudSync.userState.value.uid?.let { newUid ->
                        cloudSync.markInitialSeedCompleted(newUid, "notes")
                        cloudSync.markInitialSeedCompleted(newUid, "chittis")
                        cloudSync.markInitialSeedCompleted(newUid, "emis")
                        cloudSync.markInitialSeedCompleted(newUid, "expenses")
                    }
                    notes.value.forEach { cloudSync.uploadNote(it.copy(updatedByDevice = currentUserName(), updatedByDeviceId = cloudSync.deviceId)) }
                    _chittis.value.forEach { cloudSync.uploadChitti(it) }
                    _emis.value.forEach { cloudSync.uploadEmi(it) }
                    expenses.value.forEach { cloudSync.uploadExpense(it) }
                    beginCloudSyncSession()
                    onSuccess()
                },
                onFailure = { _toastMessage.value = "❌ ${it.message}" }
            )
        }
    }

    fun resetCloudPassword(email: String) {
        haptics.lightTap()
        viewModelScope.launch {
            val res = cloudSync.sendPasswordReset(email)
            _toastMessage.value = res.fold(onSuccess = { it }, onFailure = { "❌ ${it.message}" })
        }
    }

    fun signOutCloud() {
        haptics.lightTap()
        cloudSync.signOut()
        CloudSyncWorker.cancel(appContext)
        _toastMessage.value = "🚪 క్లౌడ్ లాగ్ అవుట్ పూర్తయింది"
    }

    fun manualCloudSyncNow() {
        if (!cloudSync.userState.value.isSignedIn) {
            _toastMessage.value = "☁️ ముందుగా ఈమెయిల్‌తో లాగిన్ అవ్వండి"
            return
        }
        haptics.lightTap()
        viewModelScope.launch {
            val n = cloudSync.fetchAllCloudNotesOnce()
            val c = cloudSync.fetchAllChittisOnce()
            val e = cloudSync.fetchAllEmisOnce()
            val ex = cloudSync.fetchAllExpensesOnce()
            if (n != null) {
                repository.replaceAllFromCloud(n)
                ReminderScheduler.syncAllReminders(appContext, n)
            }
            if (c != null) {
                chittiRepo.saveAll(c)
                _chittis.value = c
            }
            if (e != null) {
                emiRepo.saveAll(e)
                _emis.value = e
            }
            if (ex != null) {
                expenseRepo.replaceAllFromCloud(ex)
            }
            ChittiReminderScheduler.rescheduleAll(appContext)
            haptics.success()
            _toastMessage.value = "☁️ 3 ట్యాబ్స్ సింక్ పూర్తయింది!"
        }
    }

    // ================= TAB 2: CHITTI & EMI CRUD (CLOUD SYNCED) =================
    fun upsertChitti(item: ChittiItem) {
        haptics.success()
        val updated = chittiRepo.upsert(item)
        _chittis.value = updated
        ChittiReminderScheduler.rescheduleAll(appContext)
        if (cloudSync.userState.value.isSignedIn) {
            viewModelScope.launch { cloudSync.uploadChitti(item) }
        }
    }

    fun deleteChitti(id: String) {
        haptics.delete()
        val updated = chittiRepo.delete(id)
        _chittis.value = updated
        ChittiReminderScheduler.rescheduleAll(appContext)
        if (cloudSync.userState.value.isSignedIn) {
            viewModelScope.launch { cloudSync.deleteChittiFromCloud(id) }
        }
    }

    fun upsertEmi(item: EmiItem) {
        haptics.success()
        val updated = emiRepo.upsert(item)
        _emis.value = updated
        ChittiReminderScheduler.rescheduleAll(appContext)
        if (cloudSync.userState.value.isSignedIn) {
            viewModelScope.launch { cloudSync.uploadEmi(item) }
        }
    }

    fun deleteEmi(id: String) {
        haptics.delete()
        val updated = emiRepo.delete(id)
        _emis.value = updated
        ChittiReminderScheduler.rescheduleAll(appContext)
        if (cloudSync.userState.value.isSignedIn) {
            viewModelScope.launch { cloudSync.deleteEmiFromCloud(id) }
        }
    }

    // ================= TAB 3: SMS AUTO-EXPENSES & KHATA (CLOUD SYNCED) =================
    fun scanSmsExpenses(silent: Boolean = false) {
        if (!SmsExpenseParser.hasSmsPermission(appContext)) return
        if (!silent) haptics.lightTap()
        viewModelScope.launch {
            val scanned = withContext(Dispatchers.IO) {
                SmsExpenseParser.scanRecentBankSms(
                    context = appContext,
                    daysBack = 30,
                    userName = currentUserName(),
                    deviceId = cloudSync.deviceId
                )
            }
            val added = expenseRepo.mergeBatch(scanned)
            if (cloudSync.userState.value.isSignedIn) {
                added.forEach { cloudSync.uploadExpense(it) }
            }
            if (!silent || added.isNotEmpty()) {
                haptics.success()
                _toastMessage.value = if (added.isNotEmpty()) {
                    "📩 ${added.size} కొత్త బ్యాంక్/UPI పేమెంట్లు SMS నుండి యాడ్ అయ్యాయి!"
                } else {
                    "📩 SMS స్కాన్ పూర్తయింది (${scanned.size} బ్యాంక్ పేమెంట్లు)"
                }
            }
        }
    }
    fun importPastedOrSharedSms(rawText: String): Boolean {
        val parsed = SmsExpenseParser.parsePastedOrSharedText(
            rawText = rawText,
            userName = currentUserName(),
            deviceId = cloudSync.deviceId
        )
        if (parsed.isEmpty()) {
            _toastMessage.value = "⚠️ ఈ మెసేజ్‌లో బ్యాంక్ / UPI మొత్తం (₹) గుర్తించబడలేదు"
            return false
        }
        haptics.success()
        viewModelScope.launch {
            val added = expenseRepo.mergeBatch(parsed)
            if (cloudSync.userState.value.isSignedIn) {
                parsed.forEach { cloudSync.uploadExpense(it) }
            }
            _toastMessage.value = if (added.isNotEmpty()) {
                "📩 ${added.size} పేమెంట్(లు) ఆటోమేటిక్‌గా ఖర్చులో యాడ్ & సింక్ అయ్యాయి!"
            } else {
                "📩 ఈ పేమెంట్ ఇప్పటికే ఖర్చుల లిస్ట్‌లో ఉంది"
            }
        }
        return true
    }

    fun markUserNamePromptSeen() {
        val updated = settings.value.copy(hasSetUserName = true)
        repository.updateSettings(updated)
    }

    fun addManualExpense(
        merchant: String,
        amount: Double,
        isDebit: Boolean,
        category: String,
        categoryEmoji: String,
        paymentMode: String,
        note: String
    ) {
        haptics.success()
        val tx = ExpenseTransaction(
            merchant = merchant.trim(),
            amount = amount,
            isDebit = isDebit,
            paymentMode = paymentMode,
            category = category,
            categoryEmoji = categoryEmoji,
            fromSms = false,
            note = note.trim(),
            timestampMillis = System.currentTimeMillis(),
            updatedByUser = currentUserName(),
            updatedByDeviceId = cloudSync.deviceId
        )
        viewModelScope.launch {
            expenseRepo.addOrUpdate(tx)
            if (cloudSync.userState.value.isSignedIn) {
                cloudSync.uploadExpense(tx)
            }
            _toastMessage.value = "✅ ఖాతాలో సేవ్ & క్లౌడ్ సింక్ అయింది!"
        }
    }

    fun deleteExpense(id: String) {
        haptics.delete()
        viewModelScope.launch {
            expenseRepo.delete(id)
            if (cloudSync.userState.value.isSignedIn) {
                cloudSync.deleteExpenseFromCloud(id)
            }
        }
    }

    // ================= USER NAME, LANGUAGE & GITHUB AUTO-UPDATE =================
    fun saveUserDisplayName(name: String) {
        val clean = name.trim()
        if (clean.isBlank()) return
        haptics.success()
        val updated = settings.value.copy(deviceNickname = clean, hasSetUserName = true)
        repository.updateSettings(updated)
        _toastMessage.value = "👤 పేరు సేవ్ అయింది: $clean"
    }

    fun setAppLanguage(lang: AppLanguage) {
        haptics.lightTap()
        val updated = settings.value.copy(appLanguage = lang)
        repository.updateSettings(updated)
    }

    fun checkForAppUpdate(silent: Boolean = false) {
        if (!silent) haptics.lightTap()
        viewModelScope.launch {
            _isCheckingUpdate.value = true
            if (!silent) _updateStatusMsg.value = "🔄 GitHub లో కొత్త వెర్షన్ చెక్ చేస్తోంది..."
            val res = AutoUpdateManager.checkForUpdate()
            _isCheckingUpdate.value = false
            res.fold(
                onSuccess = { info ->
                    if (info != null) {
                        _availableUpdate.value = info
                        _updateStatusMsg.value = "🚀 కొత్త వెర్షన్ v${info.latestVersion} సిద్ధంగా ఉంది!"
                    } else if (!silent) {
                        _updateStatusMsg.value = "✅ మీ యాప్ లేటెస్ట్ వెర్షన్ (v${BuildConfig.VERSION_NAME}) లో ఉంది!"
                    }
                },
                onFailure = { err ->
                    if (!silent) _updateStatusMsg.value = "⚠️ అప్‌డేట్ చెక్ కాలేదు: ${err.message}"
                }
            )
        }
    }

    fun dismissUpdateDialog() {
        _availableUpdate.value = null
        _downloadProgress.value = null
    }

    fun downloadAndInstallUpdate(info: AppUpdateInfo) {
        if (info.apkDownloadUrl.isBlank()) {
            _toastMessage.value = "GitHub Release లో APK దొరకలేదు"
            return
        }
        if (!AutoUpdateManager.canInstallApks(appContext)) {
            _toastMessage.value = "⚙️ అప్‌డేట్ ఇన్‌స్టాల్ కోసం 'Install unknown apps' అనుమతిని ఆన్ చేయండి"
            try {
                AutoUpdateManager.openInstallPermissionSettings(appContext)
            } catch (e: Exception) {
                _toastMessage.value = "ఇన్‌స్టాల్ అనుమతి సెట్టింగ్స్ ఓపెన్ కాలేదు: ${e.message}"
            }
            return
        }
        haptics.lightTap()
        viewModelScope.launch {
            _downloadProgress.value = 0.02f
            val res = AutoUpdateManager.downloadApk(appContext, info.apkDownloadUrl) { p ->
                _downloadProgress.value = p
            }
            res.fold(
                onSuccess = { file ->
                    _downloadProgress.value = null
                    haptics.success()
                    try {
                        AutoUpdateManager.installApk(appContext, file)
                    } catch (e: Exception) {
                        _toastMessage.value = "ఇన్‌స్టాల్ అనుమతి అవసరం: ${e.message}"
                    }
                },
                onFailure = { err ->
                    _downloadProgress.value = null
                    _toastMessage.value = "❌ డౌన్‌లోడ్ విఫలమైంది: ${err.message}"
                }
            )
        }
    }

    // ================= TAB 1: NOTES & CLOCK ALARMS =================
    fun updateSearchQuery(query: String) { _searchQuery.value = query }
    fun selectCategory(category: String) { haptics.lightTap(); _selectedCategory.value = category }

    fun setThemeMode(mode: SwechhaThemeMode) {
        haptics.themeSwitch()
        viewModelScope.launch { repository.updateTheme(mode) }
    }

    fun cycleTheme() {
        val entries = SwechhaThemeMode.entries
        val next = entries[(settings.value.themeMode.ordinal + 1) % entries.size]
        setThemeMode(next)
        _toastMessage.value = "🎨 థీమ్ మారింది: ${next.labelTe}"
    }

    fun saveSettings(updated: AppSettings) {
        haptics.enabled = updated.hapticsEnabled
        haptics.success()
        repository.updateSettings(updated)
        viewModelScope.launch { repository.updateTheme(updated.themeMode) }
        _toastMessage.value = "✅ సెట్టింగ్స్ సేవ్ అయ్యాయి!"
    }

    fun testGeminiApi(apiKey: String, model: String) {
        haptics.lightTap()
        viewModelScope.launch {
            _isTestingApi.value = true
            _apiTestStatus.value = "🔄 Google AI తో కనెక్ట్ అవుతోంది..."
            val res = analyzer.testApiConnection(apiKey, model)
            _apiTestStatus.value = res.fold(
                onSuccess = { haptics.success(); it },
                onFailure = { "❌ లోపం: ${it.message}" }
            )
            _isTestingApi.value = false
        }
    }

    fun clearApiTestStatus() { _apiTestStatus.value = null }
    fun clearToast() { _toastMessage.value = null }
    fun showToast(msg: String) { _toastMessage.value = msg }

    fun saveManualNote(
        title: String,
        body: String,
        category: String,
        cardColor: NoteCardColor,
        onSaved: (SmartNote) -> Unit
    ) {
        haptics.success()
        val now = System.currentTimeMillis()
        val lines = body.lines().map { it.trim() }.filter { it.isNotBlank() }
        val palette = PointColor.entries
        val points = lines.mapIndexed { idx, line ->
            NotePoint(text = line, tag = "పాయింట్", color = palette[idx % palette.size])
        }
        val emoji = when (category) {
            "షాపింగ్" -> "🛒"
            "ఆఫీస్" -> "💼"
            "లెక్కలు" -> "🧮"
            "పనులు" -> "✅"
            "వ్యక్తిగతం" -> "📝"
            else -> "✍️"
        }
        val note = SmartNote(
            title = title.ifBlank { "కొత్త నోట్" },
            category = category,
            categoryEmoji = emoji,
            briefDescription = body.ifBlank { title },
            points = points,
            rawTranscript = body,
            cardColor = cardColor,
            createdAtMillis = now,
            updatedAtMillis = now,
            updatedByDevice = currentUserName(),
            updatedByDeviceId = cloudSync.deviceId,
            poweredByGemini = false
        )
        viewModelScope.launch {
            repository.addNote(note)
            if (cloudSync.userState.value.isSignedIn) {
                cloudSync.uploadNote(note)
            }
            _toastMessage.value = "✅ నోట్ సేవ్ & క్లౌడ్ సింక్ అయింది!"
            onSaved(note)
        }
    }

    fun analyzeAndSaveVoiceNote(transcript: String, onSaved: (SmartNote) -> Unit) {
        val text = transcript.trim()
        if (text.isBlank()) {
            _toastMessage.value = "దయచేసి ఏదైనా మాట్లాడండి లేదా టైప్ చేయండి"
            return
        }
        haptics.micStop()
        viewModelScope.launch {
            _isAnalyzing.value = true
            val cfg = settings.value
            val outcome = analyzer.analyzeTranscript(
                transcript = text,
                apiKey = cfg.geminiApiKey,
                modelName = cfg.geminiModel,
                deviceName = currentUserName(),
                deviceId = cloudSync.deviceId
            )
            repository.addNote(outcome.note)
            if (outcome.note.hasActiveReminder) {
                ReminderScheduler.scheduleReminder(appContext, outcome.note)
            }
            if (cloudSync.userState.value.isSignedIn) {
                cloudSync.uploadNote(outcome.note)
            }
            _isAnalyzing.value = false
            haptics.success()
            _toastMessage.value = outcome.statusMessage
            onSaved(outcome.note)
        }
    }

    private fun saveAndSyncUpdatedNote(updated: SmartNote) {
        val stamped = updated.copy(
            updatedAtMillis = System.currentTimeMillis(),
            updatedByDevice = currentUserName(),
            updatedByDeviceId = cloudSync.deviceId
        )
        viewModelScope.launch {
            repository.updateNote(stamped)
            if (stamped.hasActiveReminder) {
                ReminderScheduler.scheduleReminder(appContext, stamped)
            } else {
                ReminderScheduler.cancelReminder(appContext, stamped.id)
            }
            if (cloudSync.userState.value.isSignedIn) {
                cloudSync.uploadNote(stamped)
            }
        }
    }

    fun updateNoteBriefAndTitle(
        note: SmartNote,
        newTitle: String,
        newBrief: String,
        onDone: () -> Unit = {}
    ) {
        val cleanTitle = newTitle.trim().ifBlank { note.title }
        val cleanBrief = newBrief.trim()
        if (cleanBrief.isBlank()) {
            haptics.success()
            saveAndSyncUpdatedNote(note.copy(title = cleanTitle, briefDescription = cleanBrief))
            _toastMessage.value = "✅ నోట్ అప్‌డేట్ & క్లౌడ్ సింక్ అయింది!"
            onDone()
            return
        }
        viewModelScope.launch {
            _isAnalyzing.value = true
            val cfg = settings.value
            val outcome = analyzer.analyzeTranscript(
                transcript = cleanBrief,
                apiKey = cfg.geminiApiKey,
                modelName = cfg.geminiModel,
                deviceName = currentUserName(),
                deviceId = cloudSync.deviceId
            )
            val palette = PointColor.entries
            val regeneratedPoints = outcome.note.points.ifEmpty {
                cleanBrief
                    .split(Regex("[\n.!?।]+"))
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .mapIndexed { idx, line ->
                        NotePoint(text = line, tag = "పాయింట్", color = palette[idx % palette.size])
                    }
            }
            val updatedCalcs = if (outcome.note.calculations.isNotEmpty()) {
                outcome.note.calculations
            } else {
                note.calculations
            }
            val updatedExpr = if (outcome.note.calculations.isNotEmpty()) {
                outcome.note.calculationExpression
            } else {
                note.calculationExpression
            }
            val updated = note.copy(
                title = cleanTitle,
                briefDescription = cleanBrief,
                points = regeneratedPoints,
                calculations = updatedCalcs,
                calculationExpression = updatedExpr,
                rawTranscript = cleanBrief,
                poweredByGemini = outcome.usedGemini || note.poweredByGemini
            )
            saveAndSyncUpdatedNote(updated)
            _isAnalyzing.value = false
            haptics.success()
            _toastMessage.value = "✅ సారాంశం & కలర్ పాయింట్లు అప్‌డేట్ అయ్యాయి!"
            onDone()
        }
    }

    fun addManualPointToNote(note: SmartNote, pointText: String, tag: String = "పాయింట్") {
        val clean = pointText.trim()
        if (clean.isBlank()) return
        haptics.success()
        val palette = PointColor.entries
        val nextColor = palette[note.points.size % palette.size]
        val newPt = NotePoint(text = clean, tag = tag.ifBlank { "పాయింట్" }, color = nextColor)
        saveAndSyncUpdatedNote(note.copy(points = note.points + newPt))
        _toastMessage.value = "✅ కొత్త పాయింట్ జతచేయబడింది!"
    }
    fun togglePointDone(note: SmartNote, pointId: String) {
        haptics.lightTap()
        val updatedPoints = note.points.map { if (it.id == pointId) it.copy(isDone = !it.isDone) else it }
        saveAndSyncUpdatedNote(note.copy(points = updatedPoints))
    }

    fun changeNoteColor(note: SmartNote, color: NoteCardColor) {
        haptics.lightTap()
        saveAndSyncUpdatedNote(note.copy(cardColor = color))
    }

    fun setNoteReminder(note: SmartNote, triggerAtMillis: Long?, repeatMinutes: Int = 0, label: String = note.title) {
        haptics.success()
        saveAndSyncUpdatedNote(
            note.copy(
                reminderAtMillis = triggerAtMillis,
                reminderRepeatMinutes = if (triggerAtMillis != null) repeatMinutes else 0,
                reminderLabel = if (triggerAtMillis != null) label else ""
            )
        )
        _toastMessage.value = if (triggerAtMillis != null) {
            val rep = when (repeatMinutes) {
                1 -> " (ప్రతి 1 ని.)"
                15 -> " (ప్రతి 15 ని.)"
                60 -> " (ప్రతి 1 గంట)"
                1440 -> " (ప్రతిరోజూ)"
                else -> ""
            }
            "⏰ అలారం సెట్ అయింది$rep! అన్ని ఫోన్లలో సింక్ అవుతుంది"
        } else {
            "🔕 అలారం తొలగించబడింది"
        }
    }

    fun addCalculationItem(note: SmartNote, label: String, amount: Double) {
        haptics.success()
        val updatedCalcs = note.calculations + CalculationItem(label = label.trim(), amount = amount)
        val expr = updatedCalcs.joinToString(" + ") { GeminiNoteAnalyzer.formatAmount(it.amount) } +
            " = ${GeminiNoteAnalyzer.formatAmount(updatedCalcs.sumOf { it.amount })}"
        saveAndSyncUpdatedNote(note.copy(calculations = updatedCalcs, calculationExpression = expr))
    }

    fun removeCalculationItem(note: SmartNote, itemId: String) {
        haptics.delete()
        val updatedCalcs = note.calculations.filterNot { it.id == itemId }
        val expr = if (updatedCalcs.isEmpty()) "" else {
            updatedCalcs.joinToString(" + ") { GeminiNoteAnalyzer.formatAmount(it.amount) } +
                " = ${GeminiNoteAnalyzer.formatAmount(updatedCalcs.sumOf { it.amount })}"
        }
        saveAndSyncUpdatedNote(note.copy(calculations = updatedCalcs, calculationExpression = expr))
    }

    fun deleteNote(noteId: String) {
        haptics.delete()
        ReminderScheduler.cancelReminder(appContext, noteId)
        viewModelScope.launch {
            repository.deleteNote(noteId)
            if (cloudSync.userState.value.isSignedIn) {
                cloudSync.deleteNoteFromCloud(noteId)
            }
            _toastMessage.value = "🗑️ నోట్ తొలగించబడింది"
        }
    }

    override fun onCleared() {
        super.onCleared()
        cloudSync.stopRealtimeSync()
    }
}