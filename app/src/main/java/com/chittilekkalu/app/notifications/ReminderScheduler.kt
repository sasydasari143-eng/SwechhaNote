package com.chittilekkalu.app.notifications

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
import com.chittilekkalu.app.data.ChittiRepository
import com.chittilekkalu.app.data.EmiRepository
import com.chittilekkalu.app.logic.ChittiCalculator
import com.chittilekkalu.app.logic.EmiCalculator
import java.util.Calendar

object ReminderScheduler {
    const val CHANNEL_ID = "chitti_emi_reminders"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_NOTIF_ID = "extra_notif_id"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "చిట్టి & EMI రిమైండర్లు",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "చిట్టి మరియు EMI చెల్లింపు తేదీల నోటిఫికేషన్ అలర్ట్స్"
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun rescheduleAll(context: Context) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // Schedule Chitti reminders
        val chittis = ChittiRepository(context).loadAll()
        for (ch in chittis) {
            val baseCode = ("chitti_" + ch.id).hashCode() and 0x0FFFFFFF
            cancelAlarm(context, alarmManager, baseCode)
            cancelAlarm(context, alarmManager, baseCode + 1)

            val res = ChittiCalculator.calculate(ch)
            if (ch.reminderEnabled && res.monthsRemaining > 0) {
                val amtStr = ChittiCalculator.formatRupees(res.nextDueAmount)
                // Due day 9:00 AM
                scheduleMonthlyAlarm(
                    context = context,
                    alarmManager = alarmManager,
                    requestCode = baseCode,
                    dueDay = ch.dueDay,
                    daysBefore = 0,
                    title = "🔔 ఈరోజు చిట్టి కట్టే తేదీ! (${ch.dueDay}వ తేదీ)",
                    body = "${ch.name} — ఈ నెల $amtStr చెల్లించాల్సి ఉంది."
                )
                // 1 day before 9:00 AM
                scheduleMonthlyAlarm(
                    context = context,
                    alarmManager = alarmManager,
                    requestCode = baseCode + 1,
                    dueDay = ch.dueDay,
                    daysBefore = 1,
                    title = "⏰ రేపు చిట్టి చెల్లింపు తేదీ! (${ch.dueDay}వ తేదీ)",
                    body = "${ch.name} కోసం $amtStr సిద్ధంగా ఉంచుకోండి."
                )
            }
        }

        // Schedule EMI reminders
        val emis = EmiRepository(context).loadAll()
        for (emi in emis) {
            val baseCode = ("emi_" + emi.id).hashCode() and 0x0FFFFFFF
            cancelAlarm(context, alarmManager, baseCode)
            cancelAlarm(context, alarmManager, baseCode + 1)

            val res = EmiCalculator.calculate(emi)
            if (emi.reminderEnabled && res.monthsRemaining > 0) {
                val amtStr = ChittiCalculator.formatRupees(res.monthlyEmi)
                scheduleMonthlyAlarm(
                    context = context,
                    alarmManager = alarmManager,
                    requestCode = baseCode,
                    dueDay = emi.dueDay,
                    daysBefore = 0,
                    title = "🏦 ఈరోజు EMI చెల్లింపు తేదీ! (${emi.dueDay}వ తేదీ)",
                    body = "${emi.name} — EMI $amtStr చెల్లించాల్సి ఉంది."
                )
                scheduleMonthlyAlarm(
                    context = context,
                    alarmManager = alarmManager,
                    requestCode = baseCode + 1,
                    dueDay = emi.dueDay,
                    daysBefore = 1,
                    title = "⏰ రేపు EMI చెల్లింపు తేదీ! (${emi.dueDay}వ తేదీ)",
                    body = "${emi.name} EMI $amtStr కోసం బ్యాంక్ బ్యాలెన్స్ చెక్ చేసుకోండి."
                )
            }
        }
    }

    private fun scheduleMonthlyAlarm(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int,
        dueDay: Int,
        daysBefore: Int,
        title: String,
        body: String
    ) {
        val now = Calendar.getInstance()
        var monthOffset = 0
        var cal: Calendar
        do {
            cal = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 9)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.MONTH, monthOffset)
                val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
                set(Calendar.DAY_OF_MONTH, dueDay.coerceIn(1, maxDay))
                add(Calendar.DAY_OF_MONTH, -daysBefore)
            }
            monthOffset++
        } while (!cal.after(now))

        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_NOTIF_ID, requestCode)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pending)
        } catch (_: SecurityException) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pending)
        }
    }

    private fun cancelAlarm(context: Context, alarmManager: AlarmManager, requestCode: Int) {
        val intent = Intent(context, ReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) {
            alarmManager.cancel(pending)
        }
    }

    fun showNotificationNow(context: Context, id: Int, title: String, body: String) {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context,
            id,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPending)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (_: SecurityException) {
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "చిట్టి / EMI రిమైండర్"
        val body = intent.getStringExtra(ReminderScheduler.EXTRA_BODY) ?: "మీ చెల్లింపు తేదీని తనిఖీ చేయండి."
        val id = intent.getIntExtra(ReminderScheduler.EXTRA_NOTIF_ID, 1001)
        ReminderScheduler.showNotificationNow(context, id, title, body)
        // Reschedule for next month
        ReminderScheduler.rescheduleAll(context)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            ReminderScheduler.rescheduleAll(context)
        }
    }
}
