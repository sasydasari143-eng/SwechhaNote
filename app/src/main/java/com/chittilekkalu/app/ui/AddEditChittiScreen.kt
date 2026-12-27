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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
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
import com.chittilekkalu.app.model.ChittiColor
import com.chittilekkalu.app.model.ChittiItem
import com.chittilekkalu.app.model.TeluguCalendarHelper
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditChittiScreen(
    existingItem: ChittiItem?,
    onCancel: () -> Unit,
    onSave: (ChittiItem) -> Unit
) {
    var name by remember { mutableStateOf(existingItem?.name ?: "") }
    var colorKey by remember { mutableStateOf(existingItem?.colorKey ?: ChittiColor.EMERALD.key) }
    var totalAmountText by remember { mutableStateOf(existingItem?.totalAmount?.toLong()?.toString() ?: "100000") }
    var totalMonthsText by remember { mutableStateOf(existingItem?.totalMonths?.toString() ?: "20") }
    var isLifted by remember { mutableStateOf(existingItem?.isLifted ?: true) }
    var liftedMonth by remember { mutableIntStateOf(existingItem?.liftedMonth ?: 5) }
    var payoutText by remember { mutableStateOf(existingItem?.payoutAmount?.toLong()?.toString() ?: "82000") }
    var isFixedPreLift by remember { mutableStateOf(existingItem?.isFixedPreLift ?: true) }
    var preLiftAmountText by remember { mutableStateOf(existingItem?.preLiftAmount?.toLong()?.toString() ?: "4000") }
    var postLiftFixedText by remember { mutableStateOf(existingItem?.postLiftFixedAmount?.toLong()?.toString() ?: "5500") }
    var fixedStartsFromLifted by remember { mutableStateOf(existingItem?.fixedStartsFromLiftedMonth ?: true) }
    var startMonth by remember { mutableIntStateOf(existingItem?.startMonth ?: TeluguCalendarHelper.currentMonth()) }
    var startYear by remember { mutableIntStateOf(existingItem?.startYear ?: TeluguCalendarHelper.currentYear()) }
    var dueDay by remember { mutableIntStateOf(existingItem?.dueDay ?: 10) }
    var reminderEnabled by remember { mutableStateOf(existingItem?.reminderEnabled ?: true) }
    var notes by remember { mutableStateOf(existingItem?.notes ?: "") }

    val initialMonths = remember {
        if (existingItem != null && existingItem.variableMonthlyAmounts.isNotEmpty()) {
            existingItem.variableMonthlyAmounts.map { it.toLong().toString() }
        } else {
            listOf("4000")
        }
    }
    val variableMonthTexts = remember { mutableStateListOf<String>().apply { addAll(initialMonths) } }

    val totalMonths = (totalMonthsText.toIntOrNull() ?: 20).coerceIn(2, 120)
    val safeLiftedMonth = liftedMonth.coerceIn(1, totalMonths)
    val maxVariableMonths = if (!isLifted) {
        totalMonths
    } else if (fixedStartsFromLifted) {
        (safeLiftedMonth - 1).coerceAtLeast(0)
    } else {
        safeLiftedMonth
    }

    val currentPreviewItem = remember(
        name, colorKey, totalAmountText, totalMonths, isLifted, safeLiftedMonth,
        payoutText, isFixedPreLift, preLiftAmountText, postLiftFixedText,
        fixedStartsFromLifted, startMonth, startYear, dueDay, reminderEnabled, notes, variableMonthTexts.toList()
    ) {
        ChittiItem(
            id = existingItem?.id ?: UUID.randomUUID().toString(),
            name = name.ifBlank { "నా చిట్టి" },
            colorKey = colorKey,
            totalAmount = totalAmountText.toDoubleOrNull() ?: 100000.0,
            totalMonths = totalMonths,
            isLifted = isLifted,
            liftedMonth = safeLiftedMonth,
            payoutAmount = payoutText.toDoubleOrNull() ?: 82000.0,
            isFixedPreLift = isFixedPreLift,
            preLiftAmount = preLiftAmountText.toDoubleOrNull() ?: 4000.0,
            postLiftFixedAmount = postLiftFixedText.toDoubleOrNull() ?: 5500.0,
            fixedStartsFromLiftedMonth = fixedStartsFromLifted,
            variableMonthlyAmounts = variableMonthTexts.map { it.toDoubleOrNull() ?: 0.0 },
            startMonth = startMonth,
            startYear = startYear,
            dueDay = dueDay.coerceIn(1, 28),
            reminderEnabled = reminderEnabled,
            notes = notes.trim(),
            createdAt = existingItem?.createdAt ?: System.currentTimeMillis()
        )
    }
    val previewResult = remember(currentPreviewItem) { ChittiCalculator.calculate(currentPreviewItem) }
    val selectedPalette = ChittiColor.fromKey(colorKey)

    Scaffold(
        containerColor = SurfaceBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = selectedPalette.startColor,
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
                        text = if (existingItem == null) "కొత్త చిట్టి యాడ్ చేయండి" else "చిట్టి వివరాలు మార్చండి",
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
                        Triple("₹1 లక్ష", "100000", Triple("4000", "5500", "82000")),
                        Triple("₹2 లక్షలు", "200000", Triple("8000", "11000", "165000")),
                        Triple("₹5 లక్షలు", "500000", Triple("20000", "27500", "420000"))
                    ).forEach { (label, amt, defaults) ->
                        val active = totalAmountText == amt
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    totalAmountText = amt
                                    totalMonthsText = "20"
                                    preLiftAmountText = defaults.first
                                    postLiftFixedText = defaults.second
                                    payoutText = defaults.third
                                    if (variableMonthTexts.isNotEmpty()) variableMonthTexts[0] = defaults.first
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) selectedPalette.startColor else CardWhite,
                            border = BorderStroke(1.dp, if (active) selectedPalette.startColor else Color(0xFFD0DFD8))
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

            // Card 1: Name & Color
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = CardWhite)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("📋 చిట్టి పేరు & కార్డ్ కలర్", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = selectedPalette.startColor)
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("చిట్టి పేరు (ఉదా: ఇంటి చిట్టి, బంగారం చిట్టి)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ChittiColor.entries.forEach { c ->
                            val isSelected = c.key == colorKey
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(c.startColor)
                                    .then(if (isSelected) Modifier.border(3.dp, Color(0xFF14211D), CircleShape) else Modifier)
                                    .clickable { colorKey = c.key },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // Card 2: Start Month/Year + Due Day + Notification Reminder
            DateAndReminderCard(
                title = "📅 చిట్టి ప్రారంభ తేదీ & నోటిఫికేషన్ అలర్ట్",
                startMonth = startMonth,
                onStartMonthChange = { startMonth = it },
                startYear = startYear,
                onStartYearChange = { startYear = it },
                dueDay = dueDay,
                onDueDayChange = { dueDay = it },
                reminderEnabled = reminderEnabled,
                onReminderEnabledChange = { reminderEnabled = it },
                accentColor = selectedPalette.startColor,
                paidMonths = previewResult.monthsPaidSoFar,
                remainingMonths = previewResult.monthsRemaining,
                endLabel = previewResult.endLabel,
                nextDueLabel = previewResult.nextDueDateLabel
            )

            // Card 3: Core Chitti Details
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = CardWhite)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("💰 చిట్టి మొత్తం & నెలలు", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = selectedPalette.startColor)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = totalAmountText,
                            onValueChange = { totalAmountText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("మొత్తం చిట్టి (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1.25f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = totalMonthsText,
                            onValueChange = { totalMonthsText = it.filter { ch -> ch.isDigit() }.take(3) },
                            label = { Text("నెలలు / మంది") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.95f),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFF3F8F6))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("చిట్టి లేపారా / లేపుతున్నారా?", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(
                                if (isLifted) "లేపిన నెల & చేతికి వచ్చే అమౌంట్ ఇవ్వండి" else "ఇంకా లేపలేదు (పొదుపు మోడ్)",
                                fontSize = 11.sp,
                                color = Color(0xFF536B63)
                            )
                        }
                        Switch(checked = isLifted, onCheckedChange = { isLifted = it })
                    }

                    if (isLifted) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("ఏ నెలలో లేపుతున్నారు? (${safeLiftedMonth}వ నెల)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                FilledTonalIconButton(
                                    onClick = { if (safeLiftedMonth > 1) liftedMonth = safeLiftedMonth - 1 },
                                    modifier = Modifier.size(32.dp)
                                ) { Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                Text("  $safeLiftedMonth  ", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = selectedPalette.startColor)
                                FilledTonalIconButton(
                                    onClick = { if (safeLiftedMonth < totalMonths) liftedMonth = safeLiftedMonth + 1 },
                                    modifier = Modifier.size(32.dp)
                                ) { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            }
                        }

                        Slider(
                            value = safeLiftedMonth.toFloat(),
                            onValueChange = { liftedMonth = it.toInt().coerceIn(1, totalMonths) },
                            valueRange = 1f..totalMonths.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = selectedPalette.startColor,
                                activeTrackColor = selectedPalette.startColor
                            )
                        )

                        OutlinedTextField(
                            value = payoutText,
                            onValueChange = { payoutText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("లేపినప్పుడు చేతికి వచ్చే అమౌంట్ (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = fixedStartsFromLifted,
                                onClick = { fixedStartsFromLifted = true },
                                label = { Text("${safeLiftedMonth}వ నెల నుండే ఫిక్స్డ్", fontSize = 11.5.sp) },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = !fixedStartsFromLifted,
                                onClick = { fixedStartsFromLifted = false },
                                label = { Text("${(safeLiftedMonth + 1).coerceAtMost(totalMonths)}వ నెల నుండి ఫిక్స్డ్", fontSize = 11.5.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Card 4: Fixed vs Variable (+ Add Month)
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = CardWhite)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { isFixedPreLift = !isFixedPreLift },
                        shape = RoundedCornerShape(13.dp),
                        color = if (isFixedPreLift) SoftGreenBg else SoftAmberBg,
                        border = BorderStroke(1.5.dp, if (isFixedPreLift) PrimaryGreen else Color(0xFFD97706))
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = isFixedPreLift,
                                onCheckedChange = { isFixedPreLift = it },
                                colors = CheckboxDefaults.colors(checkedColor = PrimaryGreen)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isFixedPreLift) "ప్రతి నెల ఫిక్స్డ్ అమౌంట్ (Fixed)" else "ఫిక్స్డ్ కాదు — నెలవారీ వేర్వేరు అమౌంట్",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    color = if (isFixedPreLift) PrimaryGreen else Color(0xFF9A5B00)
                                )
                                Text(
                                    text = if (isFixedPreLift) "టిక్ తీసేస్తే '+' నొక్కి ప్రతి నెలకు వేర్వేరు అమౌంట్ యాడ్ చేయవచ్చు" else "కింద '+' బటన్ నొక్కిన కొద్దీ నెలలు యాడ్ అవుతాయి",
                                    fontSize = 11.sp,
                                    color = Color(0xFF4F615A)
                                )
                            }
                        }
                    }

                    if (isFixedPreLift) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = preLiftAmountText,
                                onValueChange = { preLiftAmountText = it.filter { ch -> ch.isDigit() } },
                                label = { Text("లేపకముందు (₹/నెల)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = postLiftFixedText,
                                onValueChange = { postLiftFixedText = it.filter { ch -> ch.isDigit() } },
                                label = { Text("లేపిన తర్వాత ఫిక్స్డ్ (₹)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    } else {
                        Text(
                            text = "📅 లేపకముందు నెలవారీ అమౌంట్ (${variableMonthTexts.size}/$maxVariableMonths)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color(0xFF9A5B00)
                        )
                        if (maxVariableMonths > 0) {
                            variableMonthTexts.take(maxVariableMonths).forEachIndexed { index, value ->
                                val (cm, cy) = TeluguCalendarHelper.addMonths(startMonth, startYear, index)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(color = SoftBlueBg, shape = RoundedCornerShape(10.dp), modifier = Modifier.width(86.dp)) {
                                        Text(
                                            text = "${index + 1}. ${TeluguCalendarHelper.shortMonthName(cm)} $cy",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = Color(0xFF1D4ED8),
                                            modifier = Modifier.padding(vertical = 10.dp).wrapContentWidth(Alignment.CenterHorizontally)
                                        )
                                    }
                                    OutlinedTextField(
                                        value = value,
                                        onValueChange = { input -> variableMonthTexts[index] = input.filter { ch -> ch.isDigit() } },
                                        prefix = { Text("₹ ") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    if (variableMonthTexts.size > 1) {
                                        IconButton(onClick = { variableMonthTexts.removeAt(index) }, modifier = Modifier.size(34.dp)) {
                                            Icon(Icons.Default.Close, contentDescription = null, tint = Color(0xFFB42318), modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                            if (variableMonthTexts.size < maxVariableMonths) {
                                OutlinedButton(
                                    onClick = { variableMonthTexts.add(variableMonthTexts.lastOrNull() ?: preLiftAmountText) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.5.dp, selectedPalette.startColor)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, tint = selectedPalette.startColor)
                                    Spacer(Modifier.width(6.dp))
                                    Text("${variableMonthTexts.size + 1}వ నెల యాడ్ చేయండి (+)", fontWeight = FontWeight.Bold, color = selectedPalette.startColor)
                                }
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        OutlinedTextField(
                            value = postLiftFixedText,
                            onValueChange = { postLiftFixedText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("లేపిన తర్వాత ఫిక్స్డ్ నెలవారీ అమౌంట్ (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }

            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = CardWhite)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("సొంత నోట్ (ఐచ్ఛికం)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        maxLines = 2
                    )
                }
            }

            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF13251F))) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("${totalMonths} నెలల మొత్తం కట్టేది", color = Color.White.copy(alpha = 0.78f), fontSize = 11.sp)
                        Text(ChittiCalculator.formatRupees(previewResult.grandTotalPaid), color = Color(0xFF6EE7B7), fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(if (previewResult.netProfitOrLoss >= 0) "నికర లాభం" else "వడ్డీ ఖర్చు", color = Color.White.copy(alpha = 0.78f), fontSize = 11.sp)
                        Text(
                            "${ChittiCalculator.formatRupees(previewResult.netProfitOrLoss)} (₹${ChittiCalculator.formatDecimal(previewResult.per100MonthlyRate)})",
                            color = if (previewResult.netProfitOrLoss >= 0) Color(0xFFA7F3D0) else Color(0xFFFCD34D),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                    }
                }
            }

            Button(
                onClick = { onSave(currentPreviewItem) },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = selectedPalette.startColor)
            ) {
                Text("💾 సేవ్ చేసి రిమైండర్ సెట్ చేయండి →", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
