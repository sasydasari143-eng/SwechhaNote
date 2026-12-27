package com.chittilekkalu.app.ui

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chittilekkalu.app.logic.ChittiCalculator
import com.chittilekkalu.app.logic.EmiCalculator
import com.chittilekkalu.app.model.ChittiColor
import com.chittilekkalu.app.model.ChittiItem
import com.chittilekkalu.app.model.EmiItem
import com.chittilekkalu.app.notifications.ReminderScheduler

private data class UpcomingAlertItem(
    val id: String,
    val title: String,
    val typeBadge: String,
    val dueDay: Int,
    val nextDueLabel: String,
    val amount: Double,
    val reminderEnabled: Boolean,
    val color: Color,
    val isEmi: Boolean
)

@Composable
fun AlertsTab(
    chittis: List<ChittiItem>,
    emis: List<EmiItem>,
    onOpenChitti: (ChittiItem) -> Unit,
    onOpenEmi: (EmiItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasPerm by remember { mutableStateOf(ReminderScheduler.hasNotificationPermission(context)) }
    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPerm = granted
        if (granted) ReminderScheduler.rescheduleAll(context)
    }

    val upcoming = remember(chittis, emis) {
        val list = mutableListOf<UpcomingAlertItem>()
        chittis.forEach { ch ->
            val r = ChittiCalculator.calculate(ch)
            if (r.monthsRemaining > 0) {
                list.add(
                    UpcomingAlertItem(
                        id = "ch_${ch.id}",
                        title = ch.name,
                        typeBadge = "చిట్టి",
                        dueDay = ch.dueDay,
                        nextDueLabel = r.nextDueDateLabel,
                        amount = r.nextDueAmount,
                        reminderEnabled = ch.reminderEnabled,
                        color = ChittiColor.fromKey(ch.colorKey).startColor,
                        isEmi = false
                    )
                )
            }
        }
        emis.forEach { emi ->
            val r = EmiCalculator.calculate(emi)
            if (r.monthsRemaining > 0) {
                list.add(
                    UpcomingAlertItem(
                        id = "emi_${emi.id}",
                        title = emi.name,
                        typeBadge = "EMI",
                        dueDay = emi.dueDay,
                        nextDueLabel = r.nextDueDateLabel,
                        amount = r.monthlyEmi,
                        reminderEnabled = emi.reminderEnabled,
                        color = ChittiColor.fromKey(emi.colorKey).startColor,
                        isEmi = true
                    )
                )
            }
        }
        list.sortedBy { it.dueDay }
    }

    val totalMonthlyOutflow = remember(upcoming) { upcoming.sumOf { it.amount } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        // Notification Permission Status Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = if (hasPerm) SoftGreenBg else SoftAmberBg)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = if (hasPerm) Color(0xFF0A6847) else Color(0xFF9A5B00)
                        )
                        Text(
                            text = if (hasPerm) "నోటిఫికేషన్ అలర్ట్స్ ఆన్‌లో ఉన్నాయి ✅" else "నోటిఫికేషన్ పర్మిషన్ అవసరం ⚠️",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = if (hasPerm) Color(0xFF0A6847) else Color(0xFF9A5B00)
                        )
                    }
                    Text(
                        text = if (hasPerm) {
                            "ప్రతి చిట్టి & EMI కట్టే తేదీకి 1 రోజు ముందు మరియు కట్టే రోజు ఉదయం 9:00 గం. ఫోన్‌లో అలర్ట్ వస్తుంది."
                        } else {
                            "చిట్టి & EMI తేదీల రిమైండర్ నోటిఫికేషన్లు రావాలంటే కింద బటన్ నొక్కి అనుమతి (Allow) ఇవ్వండి."
                        },
                        fontSize = 12.sp,
                        color = Color(0xFF2B3E37),
                        lineHeight = 18.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!hasPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            Button(
                                onClick = { permLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("అనుమతి ఇవ్వండి (Allow)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    val first = upcoming.firstOrNull()
                                    val title = if (first != null) {
                                        "🔔 ${first.typeBadge} రిమైండర్ (${first.dueDay}వ తేదీ)"
                                    } else {
                                        "🔔 చిట్టి లెక్కలు — టెస్ట్ అలర్ట్"
                                    }
                                    val body = if (first != null) {
                                        "${first.title} — ${ChittiCalculator.formatRupees(first.amount)} చెల్లించాల్సి ఉంది!"
                                    } else {
                                        "మీ చిట్టి & EMI రిమైండర్లు సరిగ్గా పని చేస్తున్నాయి!"
                                    }
                                    ReminderScheduler.showNotificationNow(context, 9999, title, body)
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("🔔 టెస్ట్ అలర్ట్ పంపండి", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = PrimaryGreen)
                            }
                        }
                    }
                }
            }
        }

        // Combined monthly outflow summary
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF13251F))) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("నెలకు మొత్తం చెల్లింపులు (చిట్టీలు + EMIలు)", color = Color.White.copy(alpha = 0.78f), fontSize = 11.sp)
                        Text(
                            ChittiCalculator.formatRupees(totalMonthlyOutflow),
                            color = Color(0xFF6EE7B7),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp
                        )
                    }
                    Text("${upcoming.size} యాక్టివ్", color = Color(0xFFFDE68A), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        if (upcoming.isEmpty()) {
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = CardWhite)) {
                    Text(
                        "ప్రస్తుతం రాబోయే చెల్లింపులేవీ లేవు. చిట్టి లేదా EMI యాడ్ చేయండి.",
                        modifier = Modifier.padding(18.dp),
                        fontSize = 13.sp,
                        color = Color(0xFF536B63)
                    )
                }
            }
        } else {
            items(upcoming, key = { it.id }) { alert ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (alert.isEmi) {
                                emis.firstOrNull { "emi_${it.id}" == alert.id }?.let(onOpenEmi)
                            } else {
                                chittis.firstOrNull { "ch_${it.id}" == alert.id }?.let(onOpenChitti)
                            }
                        },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(alert.color),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("${alert.dueDay}వ", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(alert.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Surface(
                                    color = if (alert.isEmi) SoftBlueBg else SoftGreenBg,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        alert.typeBadge,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (alert.isEmi) Color(0xFF1D4ED8) else Color(0xFF0A6847),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                "తదుపరి: ${alert.nextDueLabel} • ${if (alert.reminderEnabled) "🔔 అలర్ట్ ఆన్" else "🔕 ఆఫ్"}",
                                fontSize = 11.5.sp,
                                color = Color(0xFF536B63)
                            )
                        }
                        Text(
                            ChittiCalculator.formatRupees(alert.amount),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = alert.color
                        )
                    }
                }
            }
        }
    }
}
