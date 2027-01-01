package com.swechhanote.app.cloud

import android.content.Context
import com.chittilekkalu.app.model.ChittiColor
import com.chittilekkalu.app.model.ChittiItem
import com.chittilekkalu.app.model.EmiItem
import com.chittilekkalu.app.model.TeluguCalendarHelper
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.firestoreSettings
import com.swechhanote.app.expense.ExpenseTransaction
import com.swechhanote.app.model.CalculationItem
import com.swechhanote.app.model.CloudUserState
import com.swechhanote.app.model.NoteCardColor
import com.swechhanote.app.model.NotePoint
import com.swechhanote.app.model.SmartNote
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.json.JSONArray
import java.util.UUID

class CloudSyncManager(private val context: Context) {

    private val prefs = context.getSharedPreferences("swechha_cloud_prefs", Context.MODE_PRIVATE)
    val deviceId: String = prefs.getString("device_id", null) ?: UUID.randomUUID().toString().also {
        prefs.edit().putString("device_id", it).apply()
    }

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private var auth: FirebaseAuth? = null
    private var db: FirebaseFirestore? = null
    private var notesListener: ListenerRegistration? = null
    private var chittisListener: ListenerRegistration? = null
    private var emisListener: ListenerRegistration? = null
    private var expensesListener: ListenerRegistration? = null

    private val _userState = MutableStateFlow(CloudUserState())
    val userState: StateFlow<CloudUserState> = _userState.asStateFlow()

    val isFirebaseReady: Boolean
        get() = auth != null && db != null

    init {
        initFirebaseSafely()
    }

    private fun initFirebaseSafely() {
        try {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
            if (FirebaseApp.getApps(context).isNotEmpty()) {
                auth = FirebaseAuth.getInstance()
                db = FirebaseFirestore.getInstance().apply {
                    try {
                        firestoreSettings = firestoreSettings {
                            setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                        }
                    } catch (_: Exception) {
                    }
                }
                refreshAuthState()
            }
        } catch (_: Exception) {
            _userState.value = CloudUserState(isSignedIn = false, errorMessage = "Firebase సెటప్ సిద్ధంగా లేదు")
        }
    }

    fun refreshAuthState() {
        val user = auth?.currentUser
        _userState.value = _userState.value.copy(
            isSignedIn = user != null,
            uid = user?.uid,
            email = user?.email,
            errorMessage = null
        )
    }

    fun hasCompletedInitialSeed(uid: String, collection: String): Boolean =
        prefs.getBoolean("seeded_${uid}_$collection", false)

    fun markInitialSeedCompleted(uid: String, collection: String) {
        prefs.edit().putBoolean("seeded_${uid}_$collection", true).apply()
    }

    suspend fun signInWithEmail(email: String, password: String): Result<String> {
        val firebaseAuth = auth ?: return Result.failure(IllegalStateException("Firebase కనెక్ట్ కాలేదు"))
        return try {
            _userState.value = _userState.value.copy(isSyncing = true, errorMessage = null)
            val res = firebaseAuth.signInWithEmailAndPassword(email.trim(), password).await()
            val user = res.user ?: throw IllegalStateException("లాగిన్ విఫలమైంది")
            _userState.value = CloudUserState(
                isSignedIn = true,
                uid = user.uid,
                email = user.email,
                isSyncing = false,
                lastSyncedAtMillis = System.currentTimeMillis()
            )
            Result.success("✅ క్లౌడ్ లాగిన్ విజయవంతం: ${user.email}")
        } catch (e: Exception) {
            val msg = friendlyAuthError(e.message)
            _userState.value = _userState.value.copy(isSyncing = false, errorMessage = msg)
            Result.failure(RuntimeException(msg))
        }
    }

    suspend fun signUpWithEmail(email: String, password: String): Result<String> {
        val firebaseAuth = auth ?: return Result.failure(IllegalStateException("Firebase కనెక్ట్ కాలేదు"))
        return try {
            _userState.value = _userState.value.copy(isSyncing = true, errorMessage = null)
            val res = firebaseAuth.createUserWithEmailAndPassword(email.trim(), password).await()
            val user = res.user ?: throw IllegalStateException("అకౌంట్ క్రియేట్ కాలేదు")
            _userState.value = CloudUserState(
                isSignedIn = true,
                uid = user.uid,
                email = user.email,
                isSyncing = false,
                lastSyncedAtMillis = System.currentTimeMillis()
            )
            Result.success("🎉 కొత్త క్లౌడ్ అకౌంట్ సిద్ధమైంది: ${user.email}")
        } catch (e: Exception) {
            val msg = friendlyAuthError(e.message)
            _userState.value = _userState.value.copy(isSyncing = false, errorMessage = msg)
            Result.failure(RuntimeException(msg))
        }
    }

    suspend fun sendPasswordReset(email: String): Result<String> {
        val firebaseAuth = auth ?: return Result.failure(IllegalStateException("Firebase కనెక్ట్ కాలేదు"))
        return try {
            firebaseAuth.sendPasswordResetEmail(email.trim()).await()
            Result.success("📧 పాస్‌వర్డ్ రీసెట్ లింక్ మీ ఈమెయిల్‌కు పంపబడింది!")
        } catch (e: Exception) {
            Result.failure(RuntimeException(friendlyAuthError(e.message)))
        }
    }

    fun signOut() {
        stopRealtimeSync()
        auth?.signOut()
        _userState.value = CloudUserState(isSignedIn = false)
    }

    fun startRealtimeSyncAllTabs(
        onNotesUpdated: (List<SmartNote>, List<SmartNote>) -> Unit,
        onChittisUpdated: (List<ChittiItem>) -> Unit,
        onEmisUpdated: (List<EmiItem>) -> Unit,
        onExpensesUpdated: (List<ExpenseTransaction>) -> Unit
    ) {
        stopRealtimeSync()
        val uid = auth?.currentUser?.uid ?: return
        val firestore = db ?: return
        val userDoc = firestore.collection("users").document(uid)

        _userState.value = _userState.value.copy(isSyncing = true)
        var isFirstNotes = true

        // Tab 1: AI Notes
        notesListener = userDoc.collection("notes").addSnapshotListener { snap, err ->
            if (err != null || snap == null) return@addSnapshotListener
            val all = snap.documents.mapNotNull { docToNote(it) }.sortedByDescending { it.updatedAtMillis }
            val foreign = if (isFirstNotes) emptyList() else {
                snap.documentChanges
                    .filter { it.type != DocumentChange.Type.REMOVED }
                    .mapNotNull { docToNote(it.document) }
                    .filter { it.updatedByDeviceId.isNotBlank() && it.updatedByDeviceId != deviceId }
            }
            isFirstNotes = false
            markSynced()
            onNotesUpdated(all, foreign)
        }

        // Tab 2A: Chitti Lekkalu
        chittisListener = userDoc.collection("chittis").addSnapshotListener { snap, err ->
            if (err != null || snap == null) return@addSnapshotListener
            val list = snap.documents.mapNotNull { docToChitti(it) }.sortedByDescending { it.createdAt }
            markSynced()
            onChittisUpdated(list)
        }

        // Tab 2B: EMIs
        emisListener = userDoc.collection("emis").addSnapshotListener { snap, err ->
            if (err != null || snap == null) return@addSnapshotListener
            val list = snap.documents.mapNotNull { docToEmi(it) }.sortedByDescending { it.createdAt }
            markSynced()
            onEmisUpdated(list)
        }

        // Tab 3: SMS Auto-Expenses & Khata
        expensesListener = userDoc.collection("expenses").addSnapshotListener { snap, err ->
            if (err != null || snap == null) return@addSnapshotListener
            val list = snap.documents.mapNotNull { docToExpense(it) }.sortedByDescending { it.timestampMillis }
            markSynced()
            onExpensesUpdated(list)
        }
    }

    private fun markSynced() {
        _userState.value = _userState.value.copy(
            isSyncing = false,
            lastSyncedAtMillis = System.currentTimeMillis(),
            errorMessage = null
        )
    }

    fun stopRealtimeSync() {
        notesListener?.remove(); notesListener = null
        chittisListener?.remove(); chittisListener = null
        emisListener?.remove(); emisListener = null
        expensesListener?.remove(); expensesListener = null
    }

    // ---------- TAB 1: NOTES CRUD ----------
    suspend fun uploadNote(note: SmartNote) {
        val uid = auth?.currentUser?.uid ?: return
        val firestore = db ?: return
        try {
            firestore.collection("users").document(uid).collection("notes")
                .document(note.id).set(noteToMap(note, uid)).await()
            markSynced()
        } catch (_: Exception) {
        }
    }

    suspend fun deleteNoteFromCloud(noteId: String) {
        val uid = auth?.currentUser?.uid ?: return
        val firestore = db ?: return
        try {
            firestore.collection("users").document(uid).collection("notes")
                .document(noteId).delete().await()
            markSynced()
        } catch (_: Exception) {
        }
    }

    suspend fun fetchAllCloudNotesOnce(): List<SmartNote>? {
        val uid = auth?.currentUser?.uid ?: return null
        val firestore = db ?: return null
        return try {
            firestore.collection("users").document(uid).collection("notes").get().await()
                .documents.mapNotNull { docToNote(it) }.sortedByDescending { it.updatedAtMillis }
        } catch (_: Exception) { null }
    }

    // ---------- TAB 2A: CHITTIS CRUD ----------
    suspend fun uploadChitti(item: ChittiItem) {
        val uid = auth?.currentUser?.uid ?: return
        val firestore = db ?: return
        try {
            firestore.collection("users").document(uid).collection("chittis")
                .document(item.id).set(chittiToMap(item, uid)).await()
            markSynced()
        } catch (_: Exception) {
        }
    }

    suspend fun deleteChittiFromCloud(id: String) {
        val uid = auth?.currentUser?.uid ?: return
        val firestore = db ?: return
        try {
            firestore.collection("users").document(uid).collection("chittis")
                .document(id).delete().await()
            markSynced()
        } catch (_: Exception) {
        }
    }

    suspend fun fetchAllChittisOnce(): List<ChittiItem>? {
        val uid = auth?.currentUser?.uid ?: return null
        val firestore = db ?: return null
        return try {
            firestore.collection("users").document(uid).collection("chittis").get().await()
                .documents.mapNotNull { docToChitti(it) }.sortedByDescending { it.createdAt }
        } catch (_: Exception) { null }
    }

    // ---------- TAB 2B: EMIS CRUD ----------
    suspend fun uploadEmi(item: EmiItem) {
        val uid = auth?.currentUser?.uid ?: return
        val firestore = db ?: return
        try {
            firestore.collection("users").document(uid).collection("emis")
                .document(item.id).set(emiToMap(item, uid)).await()
            markSynced()
        } catch (_: Exception) {
        }
    }

    suspend fun deleteEmiFromCloud(id: String) {
        val uid = auth?.currentUser?.uid ?: return
        val firestore = db ?: return
        try {
            firestore.collection("users").document(uid).collection("emis")
                .document(id).delete().await()
            markSynced()
        } catch (_: Exception) {
        }
    }

    suspend fun fetchAllEmisOnce(): List<EmiItem>? {
        val uid = auth?.currentUser?.uid ?: return null
        val firestore = db ?: return null
        return try {
            firestore.collection("users").document(uid).collection("emis").get().await()
                .documents.mapNotNull { docToEmi(it) }.sortedByDescending { it.createdAt }
        } catch (_: Exception) { null }
    }

    // ---------- TAB 3: EXPENSES CRUD ----------
    suspend fun uploadExpense(tx: ExpenseTransaction) {
        val uid = auth?.currentUser?.uid ?: return
        val firestore = db ?: return
        try {
            firestore.collection("users").document(uid).collection("expenses")
                .document(tx.id).set(expenseToMap(tx, uid)).await()
            markSynced()
        } catch (_: Exception) {
        }
    }

    suspend fun deleteExpenseFromCloud(id: String) {
        val uid = auth?.currentUser?.uid ?: return
        val firestore = db ?: return
        try {
            firestore.collection("users").document(uid).collection("expenses")
                .document(id).delete().await()
            markSynced()
        } catch (_: Exception) {
        }
    }

    suspend fun fetchAllExpensesOnce(): List<ExpenseTransaction>? {
        val uid = auth?.currentUser?.uid ?: return null
        val firestore = db ?: return null
        return try {
            firestore.collection("users").document(uid).collection("expenses").get().await()
                .documents.mapNotNull { docToExpense(it) }.sortedByDescending { it.timestampMillis }
        } catch (_: Exception) { null }
    }

    // ---------- MAPPERS ----------
    private fun noteToMap(note: SmartNote, uid: String): Map<String, Any> = mapOf(
        "id" to note.id.take(80),
        "uid" to uid,
        "title" to note.title.ifBlank { "స్వేచ్ఛ నోట్" }.take(200),
        "category" to note.category.ifBlank { "రోజువారీ" }.take(60),
        "categoryEmoji" to note.categoryEmoji.ifBlank { "✨" }.take(16),
        "briefDescription" to note.briefDescription.take(2000),
        "pointsJson" to json.encodeToString(note.points).take(16000),
        "calculationsJson" to json.encodeToString(note.calculations).take(16000),
        "calculationExpression" to note.calculationExpression.take(500),
        "rawTranscript" to note.rawTranscript.take(10000),
        "cardColor" to note.cardColor.name,
        "createdAtMillis" to note.createdAtMillis,
        "updatedAtMillis" to maxOf(note.createdAtMillis, note.updatedAtMillis),
        "updatedByDevice" to note.updatedByDevice.ifBlank { "నా ఫోన్" }.take(100),
        "updatedByDeviceId" to note.updatedByDeviceId.ifBlank { deviceId }.take(100),
        "reminderAtMillis" to (note.reminderAtMillis ?: 0L),
        "reminderLabel" to note.reminderLabel.take(300),
        "reminderRepeatMinutes" to (if (note.reminderRepeatMinutes in listOf(0, 1, 15, 60, 1440)) note.reminderRepeatMinutes else 0),
        "poweredByGemini" to note.poweredByGemini
    )

    private fun docToNote(doc: DocumentSnapshot): SmartNote? = try {
        val id = doc.getString("id") ?: doc.id
        val createdAt = doc.getLong("createdAtMillis") ?: System.currentTimeMillis()
        val remMillis = doc.getLong("reminderAtMillis") ?: 0L
        val points = try { json.decodeFromString<List<NotePoint>>(doc.getString("pointsJson") ?: "[]") } catch (_: Exception) { emptyList() }
        val calcs = try { json.decodeFromString<List<CalculationItem>>(doc.getString("calculationsJson") ?: "[]") } catch (_: Exception) { emptyList() }
        val color = NoteCardColor.entries.firstOrNull { it.name == doc.getString("cardColor") } ?: NoteCardColor.YELLOW
        SmartNote(
            id = id,
            title = doc.getString("title") ?: "స్వేచ్ఛ నోట్",
            category = doc.getString("category") ?: "రోజువారీ",
            categoryEmoji = doc.getString("categoryEmoji") ?: "✨",
            briefDescription = doc.getString("briefDescription") ?: "",
            points = points,
            calculations = calcs,
            calculationExpression = doc.getString("calculationExpression") ?: "",
            rawTranscript = doc.getString("rawTranscript") ?: "",
            cardColor = color,
            createdAtMillis = createdAt,
            updatedAtMillis = doc.getLong("updatedAtMillis") ?: createdAt,
            updatedByDevice = doc.getString("updatedByDevice") ?: "నా ఫోన్",
            updatedByDeviceId = doc.getString("updatedByDeviceId") ?: "",
            reminderAtMillis = if (remMillis > 0L) remMillis else null,
            reminderLabel = doc.getString("reminderLabel") ?: "",
            reminderRepeatMinutes = (doc.getLong("reminderRepeatMinutes") ?: 0L).toInt(),
            poweredByGemini = doc.getBoolean("poweredByGemini") ?: false
        )
    } catch (_: Exception) { null }

    private fun chittiToMap(c: ChittiItem, uid: String): Map<String, Any> {
        val varArr = JSONArray().apply { c.variableMonthlyAmounts.forEach { put(it) } }
        return mapOf(
            "id" to c.id.take(80),
            "uid" to uid,
            "name" to c.name.ifBlank { "నా చిట్టి" }.take(160),
            "colorKey" to c.colorKey.take(30),
            "totalAmount" to c.totalAmount.coerceAtLeast(1.0),
            "totalMonths" to c.totalMonths.coerceIn(1, 240),
            "isLifted" to c.isLifted,
            "liftedMonth" to c.liftedMonth.coerceIn(0, 240),
            "payoutAmount" to c.payoutAmount.coerceAtLeast(0.0),
            "isFixedPreLift" to c.isFixedPreLift,
            "preLiftAmount" to c.preLiftAmount.coerceAtLeast(0.0),
            "postLiftFixedAmount" to c.postLiftFixedAmount.coerceAtLeast(0.0),
            "fixedStartsFromLiftedMonth" to c.fixedStartsFromLiftedMonth,
            "variableMonthlyAmountsJson" to varArr.toString().take(16000),
            "startMonth" to c.startMonth.coerceIn(1, 12),
            "startYear" to c.startYear.coerceIn(2000, 2100),
            "dueDay" to c.dueDay.coerceIn(1, 31),
            "reminderEnabled" to c.reminderEnabled,
            "notes" to c.notes.take(2000),
            "createdAt" to c.createdAt.coerceAtLeast(1L)
        )
    }

    private fun docToChitti(doc: DocumentSnapshot): ChittiItem? = try {
        val varJson = doc.getString("variableMonthlyAmountsJson") ?: "[]"
        val arr = JSONArray(varJson)
        val vars = mutableListOf<Double>()
        for (i in 0 until arr.length()) vars.add(arr.optDouble(i, 4000.0))
        ChittiItem(
            id = doc.getString("id") ?: doc.id,
            name = doc.getString("name") ?: "నా చిట్టి",
            colorKey = doc.getString("colorKey") ?: ChittiColor.EMERALD.key,
            totalAmount = doc.getDouble("totalAmount") ?: 100000.0,
            totalMonths = (doc.getLong("totalMonths") ?: 20L).toInt(),
            isLifted = doc.getBoolean("isLifted") ?: false,
            liftedMonth = (doc.getLong("liftedMonth") ?: 0L).toInt(),
            payoutAmount = doc.getDouble("payoutAmount") ?: 0.0,
            isFixedPreLift = doc.getBoolean("isFixedPreLift") ?: true,
            preLiftAmount = doc.getDouble("preLiftAmount") ?: 4000.0,
            postLiftFixedAmount = doc.getDouble("postLiftFixedAmount") ?: 5500.0,
            fixedStartsFromLiftedMonth = doc.getBoolean("fixedStartsFromLiftedMonth") ?: true,
            variableMonthlyAmounts = vars,
            startMonth = (doc.getLong("startMonth") ?: TeluguCalendarHelper.currentMonth().toLong()).toInt(),
            startYear = (doc.getLong("startYear") ?: TeluguCalendarHelper.currentYear().toLong()).toInt(),
            dueDay = (doc.getLong("dueDay") ?: 10L).toInt(),
            reminderEnabled = doc.getBoolean("reminderEnabled") ?: true,
            notes = doc.getString("notes") ?: "",
            createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()
        )
    } catch (_: Exception) { null }

    private fun emiToMap(e: EmiItem, uid: String): Map<String, Any> = mapOf(
        "id" to e.id.take(80),
        "uid" to uid,
        "name" to e.name.ifBlank { "నా లోన్" }.take(160),
        "colorKey" to e.colorKey.take(30),
        "loanAmount" to e.loanAmount.coerceAtLeast(1.0),
        "annualInterestRate" to e.annualInterestRate.coerceIn(0.0, 100.0),
        "tenureMonths" to e.tenureMonths.coerceIn(1, 600),
        "startMonth" to e.startMonth.coerceIn(1, 12),
        "startYear" to e.startYear.coerceIn(2000, 2100),
        "dueDay" to e.dueDay.coerceIn(1, 31),
        "reminderEnabled" to e.reminderEnabled,
        "notes" to e.notes.take(2000),
        "createdAt" to e.createdAt.coerceAtLeast(1L)
    )

    private fun docToEmi(doc: DocumentSnapshot): EmiItem? = try {
        EmiItem(
            id = doc.getString("id") ?: doc.id,
            name = doc.getString("name") ?: "నా లోన్",
            colorKey = doc.getString("colorKey") ?: ChittiColor.ROYAL_BLUE.key,
            loanAmount = doc.getDouble("loanAmount") ?: 300000.0,
            annualInterestRate = doc.getDouble("annualInterestRate") ?: 12.0,
            tenureMonths = (doc.getLong("tenureMonths") ?: 36L).toInt(),
            startMonth = (doc.getLong("startMonth") ?: TeluguCalendarHelper.currentMonth().toLong()).toInt(),
            startYear = (doc.getLong("startYear") ?: TeluguCalendarHelper.currentYear().toLong()).toInt(),
            dueDay = (doc.getLong("dueDay") ?: 5L).toInt(),
            reminderEnabled = doc.getBoolean("reminderEnabled") ?: true,
            notes = doc.getString("notes") ?: "",
            createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()
        )
    } catch (_: Exception) { null }

    private fun expenseToMap(tx: ExpenseTransaction, uid: String): Map<String, Any> = mapOf(
        "id" to tx.id.take(80),
        "uid" to uid,
        "merchant" to tx.merchant.ifBlank { "పేమెంట్" }.take(160),
        "amount" to tx.amount.coerceAtLeast(0.01),
        "isDebit" to tx.isDebit,
        "paymentMode" to tx.paymentMode.take(40),
        "category" to tx.category.take(60),
        "categoryEmoji" to tx.categoryEmoji.take(16),
        "fromSms" to tx.fromSms,
        "note" to tx.note.take(500),
        "timestampMillis" to tx.timestampMillis.coerceAtLeast(1L),
        "updatedByUser" to tx.updatedByUser.ifBlank { "నా ఫోన్" }.take(100),
        "updatedByDeviceId" to tx.updatedByDeviceId.ifBlank { deviceId }.take(100)
    )

    private fun docToExpense(doc: DocumentSnapshot): ExpenseTransaction? = try {
        ExpenseTransaction(
            id = doc.getString("id") ?: doc.id,
            merchant = doc.getString("merchant") ?: "పేమెంట్",
            amount = doc.getDouble("amount") ?: 0.0,
            isDebit = doc.getBoolean("isDebit") ?: true,
            paymentMode = doc.getString("paymentMode") ?: "UPI",
            category = doc.getString("category") ?: "చెల్లింపు",
            categoryEmoji = doc.getString("categoryEmoji") ?: "💸",
            fromSms = doc.getBoolean("fromSms") ?: false,
            note = doc.getString("note") ?: "",
            timestampMillis = doc.getLong("timestampMillis") ?: System.currentTimeMillis(),
            updatedByUser = doc.getString("updatedByUser") ?: "నా ఫోన్",
            updatedByDeviceId = doc.getString("updatedByDeviceId") ?: ""
        )
    } catch (_: Exception) { null }

    private fun friendlyAuthError(raw: String?): String {
        val m = raw.orEmpty()
        return when {
            m.contains("INVALID_LOGIN_CREDENTIALS", true) || m.contains("password is invalid", true) ->
                "ఈమెయిల్ లేదా పాస్‌వర్డ్ తప్పుగా ఉంది"
            m.contains("EMAIL_EXISTS", true) || m.contains("already in use", true) ->
                "ఈ ఈమెయిల్ ఇప్పటికే ఉంది — దయచేసి లాగిన్ చేయండి"
            m.contains("WEAK_PASSWORD", true) ->
                "పాస్‌వర్డ్ కనీసం 6 అక్షరాలు ఉండాలి"
            m.contains("INVALID_EMAIL", true) || m.contains("badly formatted", true) ->
                "సరైన ఈమెయిల్ ఐడీ నమోదు చేయండి"
            m.contains("network", true) ->
                "ఇంటర్నెట్ కనెక్షన్ చెక్ చేయండి"
            else -> m.ifBlank { "లాగిన్ సమస్య — మళ్ళీ ప్రయత్నించండి" }
        }
    }
}