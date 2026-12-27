package com.chittilekkalu.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chittilekkalu.app.logic.ChittiCalculator
import com.chittilekkalu.app.logic.EmiCalculator
import com.chittilekkalu.app.model.ChittiColor
import com.chittilekkalu.app.model.EmiItem
import com.chittilekkalu.app.model.TeluguCalendarHelper
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditEmiScreen(
    existingItem: EmiItem?,
    onCancel: () -> Unit,
    onSave: (EmiItem) -> Unit
) {
    var name by remember { mutableStateOf(existingItem?.name ?: "") }
    var colorKey by remember { mutableStateOf(existingItem?.colorKey ?: ChittiColor.ROYAL_BLUE.key) }
    var loanAmountText by remember { mutableStateOf(existingItem?.loanAmount?.toLong()?.toString() ?: "300000") }
    var rateText by remember { mutableStateOf(existingItem?.annualInterestRate?.toString() ?: "12.0") }
    var tenureText by remember { mutableStateOf(existingItem?.tenureMonths?.toString() ?: "36") }
    var startMonth by remember { mutableIntStateOf(existingItem?.startMonth ?: TeluguCalendarHelper.currentMonth()) }
    var startYear by remember { mutableIntStateOf(existingItem?.startYear ?: TeluguCalendarHelper.currentYear()) }
    var dueDay by remember { mutableIntStateOf(existingItem?.dueDay ?: 5) }
    var reminderEnabled by remember { mutableStateOf(existingItem?.reminderEnabled ?: true) }
    var notes by remember { mutableStateOf(existingItem?.notes ?: "") }

    val previewItem = remember(name, colorKey, loanAmountText, rateText, tenureText, startMonth, startYear, dueDay, reminderEnabled, notes) {
        EmiItem(
            id = existingItem?.id ?: UUID.randomUUID().toString(),
            name = name.ifBlank { "నా లోన్ EMI" },
            colorKey = colorKey,
            loanAmount = loanAmountText.toDoubleOrNull() ?: 300000.0,
            annualInterestRate = rateText.toDoubleOrNull() ?: 12.0,
            tenureMonths = (tenureText.toIntOrNull() ?: 36).coerceIn(1, 360),
            startMonth = startMonth,
            startYear = startYear,
            dueDay = dueDay.coerceIn(1, 28),
            reminderEnabled = reminderEnabled,
            notes = notes.trim(),
            createdAt = existingItem?.createdAt ?: System.currentTimeMillis()
        )
    }
    val previewRes = remember(previewItem) { EmiCalculator.calculate(previewItem) }
    val palette = ChittiColor.fromKey(colorKey)

    Scaffold(
        containerColor = SurfaceBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = palette.startColor,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                ),
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "వెనుకకు")
                    }
                },
                title = {
                    Text(
                        text = if (existingItem == null) "కొత్త EMI యాడ్ చేయండి" else "EMI వివరాలు మార్చండి",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (existingItem == null) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        Triple("₹1 లక్ష", "100000", "24"),
                        Triple("₹3 లక్షలు", "300000", "36"),
                        Triple("₹5 లక్షలు", "500000", "60")
                    ).forEach { (label, amt, ten) ->
                        val active = loanAmountText == amt
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    loanAmountText = amt
                                    tenureText = ten
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) palette.startColor else CardWhite,
                            border = BorderStroke(1.dp, if (active) palette.startColor else Color(0xFFD0DFD8))
                        ) {
                            Text(
                                text = label,
                                color = if (active) Color.White else Color(0xFF284139),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                modifier = Modifier.padding(vertical = 9.dp).wrapContentWidth(Alignment.CenterHorizontally)
                            )
                        }
                    }
                }
            }

            // Name & Color
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = CardWhite)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("🏦 లోన్ పేరు & కార్డ్ కలర్", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = palette.startColor)
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("లోన్ పేరు (ఉదా: బైక్ లోన్, హోమ్ లోన్)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ChittiColor.entries.forEach { c ->
                            val selected = c.key == colorKey
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(c.startColor)
                                    .then(if (selected) Modifier.border(3.dp, Color(0xFF14211D), CircleShape) else Modifier)
                                    .clickable { colorKey = c.key },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // Loan Amount, Rate, Tenure
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = CardWhite)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("🧮 EMI లెక్క వివరాలు", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = palette.startColor)
                    OutlinedTextField(
                        value = loanAmountText,
                        onValueChange = { loanAmountText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("లోన్ అమౌంట్ (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = rateText,
                            onValueChange = { input ->
                                val filtered = input.filter { it.isDigit() || it == '.' }
                                if (filtered.count { it == '.' } <= 1) rateText = filtered
                            },
                            label = { Text("వడ్డీ రేటు (%/సం.)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = tenureText,
                            onValueChange = { tenureText = it.filter { ch -> ch.isDigit() }.take(3) },
                            label = { Text("మొత్తం నెలలు") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }

            // Start Date, Due Day & Notification Reminder
            DateAndReminderCard(
                title = "📅 EMI ప్రారంభ తేదీ & అలర్ట్",
                startMonth = startMonth,
                onStartMonthChange = { startMonth = it },
                startYear = startYear,
                onStartYearChange = { startYear = it },
                dueDay = dueDay,
                onDueDayChange = { dueDay = it },
                reminderEnabled = reminderEnabled,
                onReminderEnabledChange = { reminderEnabled = it },
                accentColor = palette.startColor,
                paidMonths = previewRes.monthsPaidSoFar,
                remainingMonths = previewRes.monthsRemaining,
                endLabel = previewRes.endLabel,
                nextDueLabel = previewRes.nextDueDateLabel
            )

            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = CardWhite)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("నోట్ (ఐచ్ఛికం — ఉదా: బ్యాంక్ పేరు)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            // Live EMI Preview Strip
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A))) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("నెలవారీ EMI", color = Color.White.copy(alpha = 0.78f), fontSize = 11.sp)
                        Text(
                            ChittiCalculator.formatRupees(previewRes.monthlyEmi),
                            color = Color(0xFF93C5FD),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("మొత్తం వడ్డీ", color = Color.White.copy(alpha = 0.78f), fontSize = 11.sp)
                        Text(
                            ChittiCalculator.formatRupees(previewRes.totalInterest),
                            color = Color(0xFFFCD34D),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp
                        )
                    }
                }
            }

            Button(
                onClick = { onSave(previewItem) },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = palette.startColor)
            ) {
                Text("💾 EMI సేవ్ చేసి అలర్ట్ సెట్ చేయండి →", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
