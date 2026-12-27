package com.chittilekkalu.app.ui

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Remove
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
import com.chittilekkalu.app.model.TeluguCalendarHelper
import com.chittilekkalu.app.notifications.ReminderScheduler

@Composable
fun DateAndReminderCard(
    title: String,
    startMonth: Int,
    onStartMonthChange: (Int) -> Unit,
    startYear: Int,
    onStartYearChange: (Int) -> Unit,
    dueDay: Int,
    onDueDayChange: (Int) -> Unit,
    reminderEnabled: Boolean,
    onReminderEnabledChange: (Boolean) -> Unit,
    accentColor: Color,
    paidMonths: Int,
    remainingMonths: Int,
    endLabel: String,
    nextDueLabel: String
) {
    val context = LocalContext.current
    var monthMenuOpen by remember { mutableStateOf(false) }
    var yearMenuOpen by remember { mutableStateOf(false) }
    val curYear = TeluguCalendarHelper.currentYear()
    val years = remember { ((curYear - 8)..(curYear + 3)).toList() }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onReminderEnabledChange(granted)
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = accentColor)

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // Start Month dropdown
                Box(modifier = Modifier.weight(1.1f)) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { monthMenuOpen = true },
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF5F9F7),
                        border = BorderStroke(1.2.dp, Color(0xFFCFE0D9))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("ప్రారంభ నెల", fontSize = 10.sp, color = Color(0xFF5A7068))
                                Text(TeluguCalendarHelper.monthName(startMonth), fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                            }
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                    }
                    DropdownMenu(expanded = monthMenuOpen, onDismissRequest = { monthMenuOpen = false }) {
                        TeluguCalendarHelper.fullMonths.forEachIndexed { idx, mName ->
                            DropdownMenuItem(
                                text = { Text(mName, fontWeight = if (idx + 1 == startMonth) FontWeight.Bold else FontWeight.Normal) },
                                onClick = {
                                    onStartMonthChange(idx + 1)
                                    monthMenuOpen = false
                                }
                            )
                        }
                    }
                }

                // Start Year dropdown
                Box(modifier = Modifier.weight(0.9f)) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { yearMenuOpen = true },
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF5F9F7),
                        border = BorderStroke(1.2.dp, Color(0xFFCFE0D9))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("సంవత్సరం", fontSize = 10.sp, color = Color(0xFF5A7068))
                                Text("$startYear", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                            }
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                    }
                    DropdownMenu(expanded = yearMenuOpen, onDismissRequest = { yearMenuOpen = false }) {
                        years.forEach { yr ->
                            DropdownMenuItem(
                                text = { Text("$yr", fontWeight = if (yr == startYear) FontWeight.Bold else FontWeight.Normal) },
                                onClick = {
                                    onStartYearChange(yr)
                                    yearMenuOpen = false
                                }
                            )
                        }
                    }
                }
            }

            // Monthly Due Day Stepper (1..28)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFF5F9F7))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("ప్రతి నెల చెల్లింపు తేదీ", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("ప్రతి నెల ${dueDay}వ తేదీన కట్టాలి", fontSize = 11.sp, color = Color(0xFF536B63))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalIconButton(
                        onClick = { if (dueDay > 1) onDueDayChange(dueDay - 1) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "తగ్గించు", modifier = Modifier.size(16.dp))
                    }
                    Text("  ${dueDay}వ  ", fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp, color = accentColor)
                    FilledTonalIconButton(
                        onClick = { if (dueDay < 28) onDueDayChange(dueDay + 1) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "పెంచు", modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Live current status strip
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SoftBlueBg,
                border = BorderStroke(1.dp, Color(0xFFBFDBFE))
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        "📊 ప్రస్తుత స్థితి: కట్టినవి $paidMonths నె. • మిగిలినవి $remainingMonths నె.",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color(0xFF1E3A8A)
                    )
                    Text(
                        "🗓️ తదుపరి: $nextDueLabel  |  ముగింపు: $endLabel",
                        fontSize = 11.sp,
                        color = Color(0xFF1D4ED8)
                    )
                }
            }

            // Notification Reminder Toggle
            Surface(
                shape = RoundedCornerShape(13.dp),
                color = if (reminderEnabled) SoftGreenBg else Color(0xFFF3F4F6),
                border = BorderStroke(1.2.dp, if (reminderEnabled) PrimaryGreen else Color(0xFFD1D5DB))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "🔔 నెలవారీ నోటిఫికేషన్ అలర్ట్",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = if (reminderEnabled) Color(0xFF0A6847) else Color(0xFF4B5563)
                        )
                        Text(
                            "1 రోజు ముందు & ${dueDay}వ తేదీ ఉదయం 9:00 కి గుర్తు చేస్తుంది",
                            fontSize = 11.sp,
                            color = Color(0xFF4B625A)
                        )
                    }
                    Switch(
                        checked = reminderEnabled,
                        onCheckedChange = { wantOn ->
                            if (wantOn && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !ReminderScheduler.hasNotificationPermission(context)
                            ) {
                                permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onReminderEnabledChange(wantOn)
                            }
                        }
                    )
                }
            }
        }
    }
}
