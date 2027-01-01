package com.swechhanote.app.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.swechhanote.app.MainActivity
import com.swechhanote.app.R
import com.swechhanote.app.ai.GeminiNoteAnalyzer
import com.swechhanote.app.data.SwechhaRepository
import com.swechhanote.app.model.SmartNote
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object NotificationChannels {
    const val CHANNEL_REMINDERS = "swechha_reminders_v1"
    const val CHANNEL_SYNC = "swechha_cloud_sync_v1"

    fun ensureCreated(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val reminderChannel = NotificationChannel(
            CHANNEL_REMINDERS,
            "స్వేచ్ఛ నోట్ అలారమ్‌లు & రిమైండర్లు",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "నోట్స్ & కుటుంబ రిమైండర్ అలారమ్‌లు"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 350, 180, 350)
        }

        val syncChannel = NotificationChannel(
            CHANNEL_SYNC,
            "క్లౌడ్ సింక్ అప్‌డేట్లు",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "వేరే ఫోన్ నుండి కొత్త నోట్ లేదా లిస్ట్ సింక్ అయినప్పుడు నోటిఫికేషన్"
            enableVibration(true)
        }

        manager.createNotificationChannel(reminderChannel)
        manager.createNotificationChannel(syncChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }
}

object ReminderScheduler {

    const val EXTRA_NOTE_ID = "rem_note_id"
    const val EXTRA_TITLE = "rem_title"
    const val EXTRA_BODY = "rem_body"
    const val EXTRA_USER = "rem_user"
    const val EXTRA_REPEAT_MIN = "rem_repeat_min"

    fun scheduleReminder(context: Context, note: SmartNote) {
        val rawTrigger = note.reminderAtMillis ?: run {
            cancelReminder(context, note.id)
            return
        }
        val now = System.currentTimeMillis()
        val repeatMin = note.reminderRepeatMinutes

        val nextTrigger = if (rawTrigger > now) {
            rawTrigger
        } else if (repeatMin > 0) {
            val intervalMs = repeatMin * 60_000L
            val passed = now - rawTrigger
            val steps = (passed / intervalMs) + 1
            rawTrigger + steps * intervalMs
        } else {
            cancelReminder(context, note.id)
            return
        }

        NotificationChannels.ensureCreated(context)
        val bodyBuilder = StringBuilder()
        if (note.reminderLabel.isNotBlank()) {
            bodyBuilder.append(note.reminderLabel)
        } else {
            bodyBuilder.append(note.briefDescription)
        }
        if (note.hasCalculations) {
            bodyBuilder.append(" • 🧮 మొత్తం: ₹${GeminiNoteAnalyzer.formatAmount(note.totalAmount)}")
        }

        scheduleExactInternal(
            context = context,
            noteId = note.id,
            triggerAtMillis = nextTrigger,
            title = "${note.categoryEmoji} ${note.title}",
            body = bodyBuilder.toString(),
            userName = note.updatedByDevice,
            repeatMinutes = repeatMin
        )
    }

    fun scheduleExactInternal(
        context: Context,
        noteId: String,
        triggerAtMillis: Long,
        title: String,
        body: String,
        userName: String,
        repeatMinutes: Int
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildPendingIntent(context, noteId, title, body, userName, repeatMinutes)

        try {
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    fun cancelReminder(context: Context, noteId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildPendingIntent(context, noteId, "", "", "", 0)
        alarmManager.cancel(pendingIntent)
        try {
            NotificationManagerCompat.from(context).cancel(noteId.hashCode())
        } catch (_: Exception) {
        }
    }

    fun syncAllReminders(context: Context, notes: List<SmartNote>) {
        notes.forEach { note ->
            if (note.hasActiveReminder) {
                scheduleReminder(context, note)
            } else {
                cancelReminder(context, note.id)
            }
        }
    }

    private fun buildPendingIntent(
        context: Context,
        noteId: String,
        title: String,
        body: String,
        userName: String,
        repeatMinutes: Int
    ): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            putExtra(EXTRA_NOTE_ID, noteId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_USER, userName)
            putExtra(EXTRA_REPEAT_MIN, repeatMinutes)
        }
        return PendingIntent.getBroadcast(
            context,
            noteId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun showReminderNotification(
        context: Context,
        noteId: String,
        title: String,
        body: String,
        userName: String,
        repeatMinutes: Int
    ) {
        if (!NotificationChannels.hasNotificationPermission(context)) return
        NotificationChannels.ensureCreated(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_NOTE_ID, noteId)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            noteId.hashCode() + 7,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val repeatTag = when (repeatMinutes) {
            1 -> " • 🔁 ప్రతి 1 ని."
            15 -> " • 🔁 ప్రతి 15 ని."
            60 -> " • 🔁 ప్రతి 1 గంట"
            1440 -> " • 🔁 ప్రతిరోజూ"
            else -> ""
        }
        val subText = buildString {
            append("⏰ అలారం")
            if (userName.isNotBlank()) append(" • 👤 $userName")
            append(repeatTag)
        }

        val builder = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title.ifBlank { "⏰ స్వేచ్ఛ నోట్ అలారం" })
            .setContentText(body)
            .setSubText(subText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(contentPendingIntent)

        // Add one-tap "Stop Repeat" button on repeating alarms
        if (repeatMinutes > 0) {
            val stopIntent = Intent(context, StopRepeatAlarmReceiver::class.java).apply {
                putExtra(EXTRA_NOTE_ID, noteId)
            }
            val stopPendingIntent = PendingIntent.getBroadcast(
                context,
                noteId.hashCode() + 55,
                stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "⏹️ రిపీట్ ఆపు", stopPendingIntent)
        }

        try {
            NotificationManagerCompat.from(context).notify(noteId.hashCode(), builder.build())
        } catch (_: SecurityException) {
        }
    }

    fun showCloudSyncNotification(context: Context, note: SmartNote) {
        if (!NotificationChannels.hasNotificationPermission(context)) return
        NotificationChannels.ensureCreated(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_NOTE_ID, note.id)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            note.id.hashCode() + 31,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val summary = buildString {
            append(note.briefDescription)
            if (note.hasCalculations) {
                append("\n🧮 మొత్తం: ₹${GeminiNoteAnalyzer.formatAmount(note.totalAmount)}")
            }
            if (note.hasActiveReminder) {
                val rep = note.repeatBadgeTe()
                append(if (rep.isNotBlank()) "\n⏰ అలారం ($rep) ఈ ఫోన్‌లోనూ సెట్ అయింది!" else "\n⏰ ఈ ఫోన్‌లోనూ అలారం సెట్ అయింది!")
            }
        }

        val sender = note.updatedByDevice.ifBlank { "మరో ఫోన్" }
        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_SYNC)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("☁️ 👤 $sender అప్‌డేట్ చేశారు: ${note.title}")
            .setContentText(note.briefDescription)
            .setStyle(NotificationCompat.BigTextStyle().bigText(summary))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(note.id.hashCode() + 99, notification)
        } catch (_: SecurityException) {
        }
    }
}

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val noteId = intent.getStringExtra(ReminderScheduler.EXTRA_NOTE_ID) ?: return
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "⏰ స్వేచ్ఛ నోట్ అలారం"
        val body = intent.getStringExtra(ReminderScheduler.EXTRA_BODY) ?: "మీ రిమైండర్ సమయం అయింది!"
        val userName = intent.getStringExtra(ReminderScheduler.EXTRA_USER) ?: ""
        val repeatMin = intent.getIntExtra(ReminderScheduler.EXTRA_REPEAT_MIN, 0)

        ReminderScheduler.showReminderNotification(context, noteId, title, body, userName, repeatMin)

        // Automatically schedule next repeating alarm occurrence
        if (repeatMin > 0) {
            val nextAt = System.currentTimeMillis() + repeatMin * 60_000L
            ReminderScheduler.scheduleExactInternal(
                context = context,
                noteId = noteId,
                triggerAtMillis = nextAt,
                title = title,
                body = body,
                userName = userName,
                repeatMinutes = repeatMin
            )
        }
    }
}

class StopRepeatAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val noteId = intent.getStringExtra(ReminderScheduler.EXTRA_NOTE_ID) ?: return
        ReminderScheduler.cancelReminder(context, noteId)
        val repo = SwechhaRepository(context)
        val target = repo.loadNotesSync().firstOrNull { it.id == noteId } ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                repo.updateNote(target.copy(reminderAtMillis = null, reminderRepeatMinutes = 0))
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            val repo = SwechhaRepository(context)
            val notes = repo.loadNotesSync()
            ReminderScheduler.syncAllReminders(context, notes)
        }
    }
}