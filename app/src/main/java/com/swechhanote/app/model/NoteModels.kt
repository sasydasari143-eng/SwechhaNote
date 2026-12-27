package com.swechhanote.app.model

import com.swechhanote.app.ui.i18n.AppLanguage

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class SwechhaThemeMode(val labelTe: String, val subtitleTe: String) {
    VIBRANT_PASTEL("రంగుల పాస్టెల్", "ఫ్రెష్ పాస్టెల్ రంగుల కార్డ్స్"),
    DARK_NEON("డార్క్ నియాన్", "మెరిసే నియాన్ బోర్డర్లు • డార్క్ మోడ్"),
    CLEAN_DIARY("క్లీన్ స్మార్ట్ డైరీ", "తెల్లని క్లీన్ పేజీ & కలర్ ట్యాగ్స్")
}

@Serializable
enum class NoteCardColor(val labelTe: String) {
    YELLOW("పసుపు"),
    BLUE("నీలం"),
    GREEN("ఆకుపచ్చ"),
    PURPLE("ఊదా"),
    PEACH("పీచ్"),
    PINK("గులాబీ")
}

@Serializable
enum class PointColor {
    PURPLE, BLUE, GREEN, ORANGE, PINK, TEAL
}

@Serializable
data class NotePoint(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val tag: String = "పాయింట్",
    val color: PointColor = PointColor.BLUE,
    val isDone: Boolean = false
)

@Serializable
data class CalculationItem(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val amount: Double
)

@Serializable
data class SmartNote(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val category: String = "రోజువారీ",
    val categoryEmoji: String = "✨",
    val briefDescription: String,
    val points: List<NotePoint> = emptyList(),
    val calculations: List<CalculationItem> = emptyList(),
    val calculationExpression: String = "",
    val rawTranscript: String = "",
    val cardColor: NoteCardColor = NoteCardColor.YELLOW,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = createdAtMillis,
    val updatedByDevice: String = "నా ఫోన్",
    val updatedByDeviceId: String = "",
    val reminderAtMillis: Long? = null,
    val reminderLabel: String = "",
    val reminderRepeatMinutes: Int = 0, // 0=Once, 1=Every 1m, 15=Every 15m, 60=Hourly, 1440=Daily
    val poweredByGemini: Boolean = false
) {
    val totalAmount: Double
        get() = calculations.sumOf { it.amount }

    val hasCalculations: Boolean
        get() = calculations.isNotEmpty()

    val hasActiveReminder: Boolean
        get() = reminderAtMillis != null && (reminderAtMillis > System.currentTimeMillis() || reminderRepeatMinutes > 0)

    fun repeatBadgeTe(): String = when (reminderRepeatMinutes) {
        1 -> "ప్రతి 1 ని."
        15 -> "ప్రతి 15 ని."
        60 -> "ప్రతి 1 గంట"
        1440 -> "ప్రతిరోజూ"
        else -> ""
    }
}

data class AppSettings(
    val themeMode: SwechhaThemeMode = SwechhaThemeMode.VIBRANT_PASTEL,
    val geminiApiKey: String = "",
    val geminiModel: String = "gemini-2.5-flash",
    val voiceLanguage: String = "te-IN",
    val hapticsEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val deviceNickname: String = "",
    val hasSetUserName: Boolean = false,
    val appLanguage: AppLanguage = AppLanguage.TELUGU
)

data class CloudUserState(
    val isSignedIn: Boolean = false,
    val uid: String? = null,
    val email: String? = null,
    val isSyncing: Boolean = false,
    val lastSyncedAtMillis: Long? = null,
    val errorMessage: String? = null
)

data class AppUpdateInfo(
    val latestVersion: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val htmlUrl: String
)