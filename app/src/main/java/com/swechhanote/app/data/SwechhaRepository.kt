package com.swechhanote.app.data

import android.content.Context
import com.swechhanote.app.model.AppSettings
import com.swechhanote.app.model.CalculationItem
import com.swechhanote.app.model.NoteCardColor
import com.swechhanote.app.model.NotePoint
import com.swechhanote.app.model.PointColor
import com.swechhanote.app.model.SmartNote
import com.swechhanote.app.model.SwechhaThemeMode
import com.swechhanote.app.ui.i18n.AppLanguage
import com.swechhanote.app.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class SwechhaRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val notesFile = File(context.filesDir, NOTES_FILE_NAME)

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    private val _notes = MutableStateFlow<List<SmartNote>>(emptyList())
    val notes: StateFlow<List<SmartNote>> = _notes.asStateFlow()

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    init {
        _notes.value = loadNotesSync()
    }

    fun loadNotesSync(): List<SmartNote> {
        return try {
            if (!notesFile.exists()) {
                val seeded = defaultSampleNotes()
                saveNotesSync(seeded)
                seeded
            } else {
                val content = notesFile.readText(Charsets.UTF_8)
                if (content.isBlank()) emptyList()
                else json.decodeFromString<List<SmartNote>>(content)
                    .sortedByDescending { it.updatedAtMillis }
            }
        } catch (_: Exception) {
            defaultSampleNotes()
        }
    }

    private fun saveNotesSync(list: List<SmartNote>) {
        try {
            notesFile.writeText(json.encodeToString(list), Charsets.UTF_8)
        } catch (_: Exception) {
        }
    }

    suspend fun addNote(note: SmartNote) {
        val updated = (listOf(note) + _notes.value.filterNot { it.id == note.id })
            .sortedByDescending { it.updatedAtMillis }
        _notes.value = updated
        withContext(Dispatchers.IO) { saveNotesSync(updated) }
        WidgetUpdater.updateAll(context)
    }

    suspend fun updateNote(note: SmartNote) {
        val updated = _notes.value.map { if (it.id == note.id) note else it }
            .sortedByDescending { it.updatedAtMillis }
        _notes.value = updated
        withContext(Dispatchers.IO) { saveNotesSync(updated) }
        WidgetUpdater.updateAll(context)
    }

    suspend fun deleteNote(noteId: String) {
        val updated = _notes.value.filterNot { it.id == noteId }
        _notes.value = updated
        withContext(Dispatchers.IO) { saveNotesSync(updated) }
        WidgetUpdater.updateAll(context)
    }

    suspend fun replaceAllFromCloud(cloudNotes: List<SmartNote>) {
        val sorted = cloudNotes.sortedByDescending { it.updatedAtMillis }
        _notes.value = sorted
        withContext(Dispatchers.IO) { saveNotesSync(sorted) }
        WidgetUpdater.updateAll(context)
    }

    suspend fun updateTheme(mode: SwechhaThemeMode) {
        val updated = _settings.value.copy(themeMode = mode)
        _settings.value = updated
        prefs.edit().putString(KEY_THEME, mode.name).apply()
        WidgetUpdater.updateAll(context)
    }

    fun updateSettings(newSettings: AppSettings) {
        _settings.value = newSettings
        prefs.edit()
            .putString(KEY_THEME, newSettings.themeMode.name)
            .putString(KEY_GEMINI_API_KEY, newSettings.geminiApiKey.trim())
            .putString(KEY_GEMINI_MODEL, newSettings.geminiModel.trim().ifBlank { "gemini-2.5-flash" })
            .putString(KEY_VOICE_LANG, newSettings.voiceLanguage)
            .putBoolean(KEY_HAPTICS, newSettings.hapticsEnabled)
            .putBoolean(KEY_NOTIFICATIONS, newSettings.notificationsEnabled)
            .putString(KEY_DEVICE_NICKNAME, newSettings.deviceNickname.trim())
            .putBoolean(KEY_HAS_SET_NAME, newSettings.hasSetUserName || newSettings.deviceNickname.isNotBlank())
            .putString(KEY_APP_LANG, newSettings.appLanguage.name)
            .apply()
    }

    fun loadSettings(): AppSettings {
        val themeName = prefs.getString(KEY_THEME, SwechhaThemeMode.VIBRANT_PASTEL.name)
        val mode = SwechhaThemeMode.entries.firstOrNull { it.name == themeName }
            ?: SwechhaThemeMode.VIBRANT_PASTEL
        val langName = prefs.getString(KEY_APP_LANG, AppLanguage.TELUGU.name)
        val lang = AppLanguage.entries.firstOrNull { it.name == langName } ?: AppLanguage.TELUGU

        return AppSettings(
            themeMode = mode,
            geminiApiKey = prefs.getString(KEY_GEMINI_API_KEY, "") ?: "",
            geminiModel = prefs.getString(KEY_GEMINI_MODEL, "gemini-2.5-flash") ?: "gemini-2.5-flash",
            voiceLanguage = prefs.getString(KEY_VOICE_LANG, "te-IN") ?: "te-IN",
            hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
            notificationsEnabled = prefs.getBoolean(KEY_NOTIFICATIONS, true),
            deviceNickname = prefs.getString(KEY_DEVICE_NICKNAME, "") ?: "",
            hasSetUserName = prefs.getBoolean(KEY_HAS_SET_NAME, false),
            appLanguage = lang
        )
    }

    companion object {
        private const val PREFS_NAME = "swechha_note_prefs"
        private const val NOTES_FILE_NAME = "swechha_notes_db.json"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_GEMINI_API_KEY = "gemini_api_key"
        private const val KEY_GEMINI_MODEL = "gemini_model"
        private const val KEY_VOICE_LANG = "voice_language"
        private const val KEY_HAPTICS = "haptics_enabled"
        private const val KEY_NOTIFICATIONS = "notifications_enabled"
        private const val KEY_DEVICE_NICKNAME = "device_nickname"
        private const val KEY_HAS_SET_NAME = "has_set_user_name"
        private const val KEY_APP_LANG = "app_language"

        fun defaultSampleNotes(): List<SmartNote> {
            val now = System.currentTimeMillis()
            return listOf(
                SmartNote(
                    title = "సరుకుల లిస్ట్ & పనులు",
                    category = "షాపింగ్",
                    categoryEmoji = "🛒",
                    briefDescription = "ఈరోజు మార్కెట్ మరియు పెట్రోల్ ఖర్చులతో పాటు, సాయంత్రం రవికి కాల్ చేయడం మరియు రేపటి బైక్ సర్వీసింగ్ పనులు నమోదు చేయబడ్డాయి.",
                    points = listOf(
                        NotePoint(text = "పాలు, కూరగాయలు & పెట్రోల్ ఖర్చులు", tag = "ఖర్చు", color = PointColor.PURPLE),
                        NotePoint(text = "సాయంత్రం 6:00 కి రవికి ఫోన్ చేయాలి", tag = "కాల్", color = PointColor.BLUE),
                        NotePoint(text = "రేపు ఉదయం బైక్ సర్వీసింగ్ ఇవ్వాలి", tag = "పని", color = PointColor.GREEN)
                    ),
                    calculations = listOf(
                        CalculationItem(label = "పాలు", amount = 60.0),
                        CalculationItem(label = "కూరగాయలు", amount = 240.0),
                        CalculationItem(label = "పెట్రోల్", amount = 500.0)
                    ),
                    calculationExpression = "60 + 240 + 500 = 800",
                    rawTranscript = "ఈరోజు మార్కెట్‌లో పాలు 60 రూపాయలు, కూరగాయలు 240, పెట్రోల్ 500 ఖర్చయింది. సాయంత్రం 6 గంటలకు రవికి కాల్ చేయాలి, రేపు ఉదయం బైక్ సర్వీసింగ్ ఇవ్వాలి.",
                    cardColor = NoteCardColor.YELLOW,
                    createdAtMillis = now - 10 * 60_000L,
                    updatedAtMillis = now - 10 * 60_000L,
                    updatedByDevice = "డెమో",
                    poweredByGemini = false
                ),
                SmartNote(
                    title = "ఆఫీస్ మీటింగ్ ప్లాన్",
                    category = "ఆఫీస్",
                    categoryEmoji = "💼",
                    briefDescription = "కొత్త ఆండ్రాయిడ్ యాప్ డిజైన్ రివ్యూ, శుక్రవారం క్లయింట్ డెమో మరియు టీమ్ అప్‌డేట్ వివరాలు.",
                    points = listOf(
                        NotePoint(text = "స్వేచ్ఛ నోట్ UI డిజైన్ ఫైనలైజ్ చేయాలి", tag = "డిజైన్", color = PointColor.BLUE),
                        NotePoint(text = "శుక్రవారం 4 PM కి క్లయింట్ డెమో", tag = "మీటింగ్", color = PointColor.ORANGE),
                        NotePoint(text = "టీమ్‌తో API ఇంటిగ్రేషన్ చెక్ చేయాలి", tag = "టెక్", color = PointColor.TEAL)
                    ),
                    calculations = emptyList(),
                    rawTranscript = "ఆఫీస్ మీటింగ్‌లో కొత్త యాప్ డిజైన్ ఫైనలైజ్ చేయాలి. శుక్రవారం సాయంత్రం 4 గంటలకు డెమో ఉంది.",
                    cardColor = NoteCardColor.BLUE,
                    createdAtMillis = now - 3 * 3600_000L,
                    updatedAtMillis = now - 3 * 3600_000L,
                    updatedByDevice = "డెమో",
                    poweredByGemini = false
                ),
                SmartNote(
                    title = "ఈ నెల ఇంటి ఖర్చులు",
                    category = "లెక్కలు",
                    categoryEmoji = "🏠",
                    briefDescription = "ఈ నెల కరెంట్ బిల్లు, ఇంటర్నెట్ వైఫై మరియు ఇంటి రెంట్ వివరాలు ఆటోమేటిక్‌గా లెక్కించబడ్డాయి.",
                    points = listOf(
                        NotePoint(text = "కరెంట్ బిల్లు ఆన్‌లైన్‌లో చెల్లించాలి", tag = "బిల్లు", color = PointColor.ORANGE),
                        NotePoint(text = "వైఫై రీఛార్జ్ ఈ వారంలో పూర్తి చేయాలి", tag = "ఇంటర్నెట్", color = PointColor.PURPLE),
                        NotePoint(text = "ఇంటి రెంట్ 5వ తేదీ లోపు ట్రాన్స్‌ఫర్ చేయాలి", tag = "రెంట్", color = PointColor.GREEN)
                    ),
                    calculations = listOf(
                        CalculationItem(label = "కరెంట్ బిల్లు", amount = 1800.0),
                        CalculationItem(label = "వైఫై రీఛార్జ్", amount = 700.0),
                        CalculationItem(label = "ఇంటి రెంట్", amount = 12000.0)
                    ),
                    calculationExpression = "1800 + 700 + 12000 = 14500",
                    rawTranscript = "ఈ నెల కరెంట్ బిల్లు 1800, వైఫై 700, ఇంటి రెంట్ 12000 రూపాయలు ఖర్చు అవుతుంది.",
                    cardColor = NoteCardColor.GREEN,
                    createdAtMillis = now - 8 * 3600_000L,
                    updatedAtMillis = now - 8 * 3600_000L,
                    updatedByDevice = "డెమో",
                    poweredByGemini = false
                )
            )
        }
    }
}