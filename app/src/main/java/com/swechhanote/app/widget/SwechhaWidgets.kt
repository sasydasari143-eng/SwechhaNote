package com.swechhanote.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.swechhanote.app.MainActivity
import com.swechhanote.app.ai.GeminiNoteAnalyzer
import com.swechhanote.app.data.SwechhaRepository
import com.swechhanote.app.expense.ExpenseRepository
import com.swechhanote.app.model.SwechhaThemeMode
import java.util.Calendar

object WidgetUpdater {
    suspend fun updateAll(context: Context) {
        try {
            val manager = GlanceAppWidgetManager(context)
            manager.getGlanceIds(QuickMicWidget::class.java).forEach {
                QuickMicWidget().update(context, it)
            }
            manager.getGlanceIds(ExpenseSummaryWidget::class.java).forEach {
                ExpenseSummaryWidget().update(context, it)
            }
            manager.getGlanceIds(SmartNoteWidget::class.java).forEach {
                SmartNoteWidget().update(context, it)
            }
        } catch (_: Exception) {
            // Safe guard if no widgets are pinned yet
        }
    }
}

private fun voiceLaunchIntent(context: Context): Intent =
    Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(MainActivity.EXTRA_START_VOICE, true)
    }

private fun openAppIntent(context: Context, noteId: String? = null): Intent =
    Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        if (noteId != null) putExtra(MainActivity.EXTRA_OPEN_NOTE_ID, noteId)
    }

// =========================================================
// WIDGET 1: Quick AI Mic (2x2)
// =========================================================
class QuickMicWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val settings = SwechhaRepository(context).loadSettings()
        val isDark = settings.themeMode == SwechhaThemeMode.DARK_NEON
        provideContent {
            QuickMicWidgetContent(context, isDark)
        }
    }
}

@Composable
private fun QuickMicWidgetContent(context: Context, isDark: Boolean) {
    val bg = if (isDark) Color(0xFF0F172A) else Color(0xFFFDFBF7)
    val titleColor = if (isDark) Color(0xFF22D3EE) else Color(0xFF4F46E5)
    val subColor = if (isDark) Color(0xFFE2E8F0) else Color(0xFF1E293B)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(ColorProvider(bg))
            .clickable(actionStartActivity(voiceLaunchIntent(context)))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "✨ స్వేచ్ఛ నోట్",
            style = TextStyle(
                color = ColorProvider(titleColor),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        )
        Spacer(modifier = GlanceModifier.height(8.dp))
        Box(
            modifier = GlanceModifier
                .size(54.dp)
                .cornerRadius(27.dp)
                .background(ColorProvider(Color(0xFF6366F1))),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "✍️",
                style = TextStyle(fontSize = 24.sp)
            )
        }
        Spacer(modifier = GlanceModifier.height(8.dp))
        Text(
            text = "కొత్త నోట్ రాయండి",
            style = TextStyle(
                color = ColorProvider(subColor),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        )
    }
}

class QuickMicWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuickMicWidget()
}

// =========================================================
// WIDGET 2: Today's Expense Calculator (2x2)
// =========================================================
class ExpenseSummaryWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val startOfToday = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val endOfToday = startOfToday + 24L * 3600_000L
        val todayDebits = ExpenseRepository(context).loadSync()
            .filter { it.isDebit && it.timestampMillis in startOfToday until endOfToday }
        val total = todayDebits.sumOf { it.amount }
        val txCount = todayDebits.size
        provideContent {
            ExpenseSummaryContent(context, total, txCount)
        }
    }
}

@Composable
private fun ExpenseSummaryContent(context: Context, total: Double, itemCount: Int) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(ColorProvider(Color(0xFFFEF08A)))
            .clickable(actionStartActivity(openAppIntent(context)))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "💳 ఈరోజు ఖర్చు",
            style = TextStyle(
                color = ColorProvider(Color(0xFF422006)),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        )
        Spacer(modifier = GlanceModifier.height(8.dp))
        Text(
            text = "₹${GeminiNoteAnalyzer.formatAmount(total)}",
            style = TextStyle(
                color = ColorProvider(Color(0xFF1E293B)),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
        )
        Spacer(modifier = GlanceModifier.height(6.dp))
        Text(
            text = "$itemCount చెల్లింపులు ఈరోజు",
            style = TextStyle(
                color = ColorProvider(Color(0xFF713F12)),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        )
    }
}

class ExpenseSummaryWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ExpenseSummaryWidget()
}

// =========================================================
// WIDGET 3: Smart Colorful Note + Calculator (4x2)
// =========================================================
class SmartNoteWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = SwechhaRepository(context)
        val settings = repo.loadSettings()
        val latest = repo.loadNotesSync().firstOrNull()
        val isDark = settings.themeMode == SwechhaThemeMode.DARK_NEON
        provideContent {
            SmartNoteWidgetContent(context, latest, isDark)
        }
    }
}

@Composable
private fun SmartNoteWidgetContent(
    context: Context,
    latest: com.swechhanote.app.model.SmartNote?,
    isDark: Boolean
) {
    val bg = if (isDark) Color(0xFF0F172A) else Color(0xFFFFFFFF)
    val titleColor = if (isDark) Color(0xFF22D3EE) else Color(0xFF0F172A)
    val ptBg1 = if (isDark) Color(0xFF122738) else Color(0xFFE0F2FE)
    val ptText1 = if (isDark) Color(0xFFA5F3FC) else Color(0xFF075985)
    val ptBg2 = if (isDark) Color(0xFF0F2920) else Color(0xFFDCFCE7)
    val ptText2 = if (isDark) Color(0xFF6EE7B7) else Color(0xFF166534)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(ColorProvider(bg))
            .clickable(actionStartActivity(openAppIntent(context, latest?.id)))
            .padding(14.dp)
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${latest?.categoryEmoji ?: "✨"} ${latest?.title ?: "స్వేచ్ఛ నోట్"}",
                style = TextStyle(
                    color = ColorProvider(titleColor),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                ),
                modifier = GlanceModifier.defaultWeight()
            )
            Box(
                modifier = GlanceModifier
                    .size(34.dp)
                    .cornerRadius(17.dp)
                    .background(ColorProvider(Color(0xFFEC4899)))
                    .clickable(actionStartActivity(voiceLaunchIntent(context))),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "✍️", style = TextStyle(fontSize = 15.sp))
            }
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        val points = latest?.points.orEmpty().take(2)
        if (points.isEmpty()) {
            Text(
                text = "కొత్త నోట్ రాయడానికి ✍️ నొక్కండి",
                style = TextStyle(color = ColorProvider(ptText1), fontSize = 12.sp)
            )
        } else {
            points.forEachIndexed { idx, pt ->
                val pBg = if (idx == 0) ptBg1 else ptBg2
                val pTx = if (idx == 0) ptText1 else ptText2
                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .cornerRadius(10.dp)
                        .background(ColorProvider(pBg))
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "• ${pt.text}",
                        style = TextStyle(color = ColorProvider(pTx), fontSize = 11.sp, fontWeight = FontWeight.Medium),
                        maxLines = 1
                    )
                }
                if (idx == 0) Spacer(modifier = GlanceModifier.height(5.dp))
            }
        }

        Spacer(modifier = GlanceModifier.defaultWeight())

        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val footText = if (latest?.hasCalculations == true) {
                "🧮 మొత్తం: ₹${GeminiNoteAnalyzer.formatAmount(latest.totalAmount)}"
            } else {
                "✨ ${latest?.points?.size ?: 0} కలర్ పాయింట్లు"
            }
            Text(
                text = footText,
                style = TextStyle(
                    color = ColorProvider(if (isDark) Color(0xFFFBBF24) else Color(0xFF059669)),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                ),
                modifier = GlanceModifier.defaultWeight()
            )
            Spacer(modifier = GlanceModifier.width(8.dp))
            Text(
                text = "+ కొత్త నోట్",
                style = TextStyle(
                    color = ColorProvider(Color(0xFF6366F1)),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                ),
                modifier = GlanceModifier.clickable(actionStartActivity(voiceLaunchIntent(context)))
            )
        }
    }
}

class SmartNoteWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SmartNoteWidget()
}