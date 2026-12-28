package com.swechhanote.app.ui.screens

import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swechhanote.app.ai.GeminiNoteAnalyzer
import com.swechhanote.app.expense.ExpenseTransaction
import com.swechhanote.app.expense.SmsExpenseParser
import com.swechhanote.app.model.CloudUserState
import com.swechhanote.app.ui.theme.LocalSwechhaPalette
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun ExpensesTabScreen(
    expenses: List<ExpenseTransaction>,
    cloudUser: CloudUserState,
    userName: String,
    onRequestSmsPermission: () -> Unit,
    onScanSmsNow: () -> Unit,
    onAddManualExpense: (merchant: String, amount: Double, isDebit: Boolean, cat: String, emoji: String, mode: String, note: String) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalSwechhaPalette.current
    val hasSmsPerm = SmsExpenseParser.hasSmsPermission(context)

    // 0=Today, 1=Yesterday, 2=CustomDate, 3=ThisMonth, 4=AllDebits, 5=AllCredits
    var filterIdx by remember { mutableIntStateOf(0) }
    var selectedDateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var showAddDialog by remember { mutableStateOf(false) }

    val startOfToday = remember { dayStartMillis(System.currentTimeMillis()) }
    val endOfToday = startOfToday + 24L * 3600_000L
    val startOfYesterday = startOfToday - 24L * 3600_000L

    val startOfMonth = remember {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val pickedDayStart = dayStartMillis(selectedDateMillis)
    val pickedDayEnd = pickedDayStart + 24L * 3600_000L
    val pickedDateLabel = remember(selectedDateMillis) {
        SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(selectedDateMillis))
    }

    // Active day window for top Hero Summary (Today / Yesterday / Picked Date)
    val (heroDayLabel, activeDayStart, activeDayEnd) = when (filterIdx) {
        1 -> Triple("నిన్న", startOfYesterday, startOfToday)
        2 -> Triple(pickedDateLabel, pickedDayStart, pickedDayEnd)
        else -> Triple("ఈరోజు", startOfToday, endOfToday)
    }

    val dayTransactions = expenses.filter { it.timestampMillis in activeDayStart until activeDayEnd }
    val daySpent = dayTransactions.filter { it.isDebit }.sumOf { it.amount }
    val dayReceived = dayTransactions.filter { !it.isDebit }.sumOf { it.amount }

    val monthDebits = expenses.filter { it.isDebit && it.timestampMillis >= startOfMonth }.sumOf { it.amount }
    val monthCredits = expenses.filter { !it.isDebit && it.timestampMillis >= startOfMonth }.sumOf { it.amount }

    val displayed = when (filterIdx) {
        0 -> expenses.filter { it.timestampMillis in startOfToday until endOfToday }
        1 -> expenses.filter { it.timestampMillis in startOfYesterday until startOfToday }
        2 -> expenses.filter { it.timestampMillis in pickedDayStart until pickedDayEnd }
        3 -> expenses.filter { it.timestampMillis >= startOfMonth }
        4 -> expenses.filter { it.isDebit }
        else -> expenses.filter { !it.isDebit }
    }

    fun openDatePicker() {
        val cal = Calendar.getInstance().apply { timeInMillis = selectedDateMillis }
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val chosen = Calendar.getInstance().apply {
                    set(year, month, dayOfMonth, 12, 0, 0)
                }
                selectedDateMillis = chosen.timeInMillis
                filterIdx = 2
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
    ) {
        // Clean Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "💳 ఖర్చులు & ఖాతాలు",
                    color = palette.textPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = buildString {
                        append(if (hasSmsPerm) "📩 SMS ఆటో-రీడ్ ఆన్ ✓" else "📩 SMS పర్మిషన్ అవసరం")
                        if (cloudUser.isSignedIn) append(" • ☁️ సింక్")
                    },
                    color = if (hasSmsPerm) Color(0xFF10B981) else Color(0xFFF59E0B),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Surface(
                    modifier = Modifier
                        .size(37.dp)
                        .clickable { openDatePicker() },
                    shape = RoundedCornerShape(12.dp),
                    color = if (filterIdx == 2) palette.accent.copy(alpha = 0.16f) else palette.surface,
                    border = BorderStroke(1.dp, if (filterIdx == 2) palette.accent else palette.surfaceBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = "తేదీ ఎంచుకోండి",
                            tint = palette.accent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Surface(
                    modifier = Modifier
                        .size(37.dp)
                        .clickable {
                            if (hasSmsPerm) onScanSmsNow() else onRequestSmsPermission()
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0x1A10B981),
                    border = BorderStroke(1.dp, Color(0xFF10B981))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "SMS స్కాన్",
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Surface(
                    modifier = Modifier
                        .size(37.dp)
                        .clickable(onClick = onOpenSettings),
                    shape = RoundedCornerShape(12.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.surfaceBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "సెట్టింగ్స్",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }

        // Hero Summary Card: BOTH Spent (ఖర్చు) & Received (వచ్చింది) for Selected Day + Month!
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF0F172A), Color(0xFF1E1B4B), Color(0xFF312E81))))
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "📅 $heroDayLabel వివరాలు (${dayTransactions.size})",
                        color = Color(0xFFE0E7FF),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (cloudUser.isSignedIn) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0x3310B981))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = Color(0xFF6EE7B7), modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("సింక్", color = Color(0xFF6EE7B7), fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Prominent Day Spent + Day Received Side-by-Side!
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0x28EF4444))
                            .border(1.dp, Color(0x55EF4444), RoundedCornerShape(14.dp))
                            .padding(horizontal = 11.dp, vertical = 9.dp)
                    ) {
                        Column {
                            Text("🔴 $heroDayLabel ఖర్చు", color = Color(0xFFFECACA), fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "₹ ${GeminiNoteAnalyzer.formatAmount(daySpent)}",
                                color = Color(0xFFFDE047),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0x2810B981))
                            .border(1.dp, Color(0x5510B981), RoundedCornerShape(14.dp))
                            .padding(horizontal = 11.dp, vertical = 9.dp)
                    ) {
                        Column {
                            Text("🟢 $heroDayLabel వచ్చింది", color = Color(0xFFA7F3D0), fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "₹ ${GeminiNoteAnalyzer.formatAmount(dayReceived)}",
                                color = Color(0xFF6EE7B7),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Compact Monthly Totals Row
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.09f)).padding(horizontal = 9.dp, vertical = 6.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("ఈ నెల ఖర్చు", color = Color(0xFFCBD5E1), fontSize = 10.sp)
                            Text("-₹${GeminiNoteAnalyzer.formatAmount(monthDebits)}", color = Color(0xFFFCA5A5), fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    Box(
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.09f)).padding(horizontal = 9.dp, vertical = 6.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("ఈ నెల వచ్చింది", color = Color(0xFFCBD5E1), fontSize = 10.sp)
                            Text("+₹${GeminiNoteAnalyzer.formatAmount(monthCredits)}", color = Color(0xFF6EE7B7), fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }

        // SMS Permission Guide Card (shown only when permission not yet granted)
        if (!hasSmsPerm) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                color = Color(0x1A6366F1),
                border = BorderStroke(1.dp, Color(0xFF6366F1))
            ) {
                Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Sms, contentDescription = null, tint = Color(0xFF6366F1), modifier = Modifier.size(19.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("📩 SMS ఆటో-రీడ్ పర్మిషన్ అలో చేయండి", color = palette.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onRequestSmsPermission,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6366F1))
                        ) { Text("SMS అలో", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold) }
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.fromParts("package", context.packageName, null)
                                }
                                context.startActivity(intent)
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) { Text("App Info", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold) }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Filter Chips (Today, Yesterday, Pick Date, This Month, Debits, Credits) + Manual Add
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                val labels = listOf(
                    "ఈరోజు",
                    "నిన్న",
                    if (filterIdx == 2) "📅 $pickedDateLabel" else "📅 తేదీ",
                    "ఈ నెల",
                    "🔴 ఖర్చులు",
                    "🟢 వచ్చింది"
                )
                items(labels.size) { idx ->
                    val active = filterIdx == idx
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (active) palette.chipActiveBg else palette.chipInactiveBg)
                            .clickable {
                                if (idx == 2) openDatePicker() else filterIdx = idx
                            }
                            .padding(horizontal = 11.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = labels[idx],
                            color = if (active) palette.chipActiveText else palette.chipInactiveText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(11.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFFF97316), Color(0xFFEC4899))))
                    .clickable { showAddDialog = true }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                    Text("యాడ్", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (displayed.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                    Text("💳", fontSize = 36.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("ఈ తేదీలో లావాదేవీలు ఏవీ లేవు", color = palette.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                    Text("వేరే తేదీ ఎంచుకోవడానికి 📅 నొక్కండి లేదా ➕ యాడ్ చేయండి.", color = palette.textSecondary, fontSize = 11.5.sp)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                items(displayed, key = { it.id }) { tx ->
                    ExpenseRowCard(tx = tx, onDelete = { onDeleteExpense(tx.id) })
                }
            }
        }
    }

    if (showAddDialog) {
        AddManualExpenseDialog(
            onDismiss = { showAddDialog = false },
            onSave = { m, a, d, c, e, mode, note ->
                onAddManualExpense(m, a, d, c, e, mode, note)
                showAddDialog = false
            }
        )
    }
}

private fun dayStartMillis(millis: Long): Long {
    return Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

@Composable
private fun ExpenseRowCard(tx: ExpenseTransaction, onDelete: () -> Unit) {
    val palette = LocalSwechhaPalette.current
    val timeStr = remember(tx.timestampMillis) {
        SimpleDateFormat("dd MMM • h:mm a", Locale.getDefault()).format(Date(tx.timestampMillis))
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.surfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(11.dp))
                    .background(if (tx.isDebit) Color(0x1AEF4444) else Color(0x1A10B981)),
                contentAlignment = Alignment.Center
            ) { Text(tx.categoryEmoji, fontSize = 18.sp) }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(tx.merchant, color = palette.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = "$timeStr • ${tx.paymentMode}",
                    color = palette.textSecondary,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = (if (tx.isDebit) "- " else "+ ") + "₹${GeminiNoteAnalyzer.formatAmount(tx.amount)}",
                    color = if (tx.isDebit) Color(0xFFDC2626) else Color(0xFF059669),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (tx.fromSms) "📩 SMS" else "✍️ ఖాతా",
                        color = if (tx.fromSms) Color(0xFF0284C7) else Color(0xFFD97706),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete",
                        tint = palette.textSecondary.copy(alpha = 0.7f),
                        modifier = Modifier.size(15.dp).clickable(onClick = onDelete)
                    )
                }
            }
        }
    }
}

@Composable
private fun AddManualExpenseDialog(
    onDismiss: () -> Unit,
    onSave: (String, Double, Boolean, String, String, String, String) -> Unit
) {
    var isDebit by remember { mutableStateOf(true) }
    var merchant by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf("") }
    var paymentMode by remember { mutableStateOf("నగదు (Cash)") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("➕ ఖర్చు / వచ్చింది నమోదు", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                            .background(if (isDebit) Color(0xFFEF4444) else Color(0xFFE2E8F0))
                            .clickable { isDebit = true }.padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) { Text("🔴 ఖర్చు (Paid)", color = if (isDebit) Color.White else Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    Box(
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                            .background(if (!isDebit) Color(0xFF10B981) else Color(0xFFE2E8F0))
                            .clickable { isDebit = false }.padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) { Text("🟢 వచ్చింది (Credit)", color = if (!isDebit) Color.White else Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                }
                OutlinedTextField(value = merchant, onValueChange = { merchant = it }, label = { Text("ఎవరికి / ఎవరి నుండి వివరం") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = amountStr, onValueChange = { amountStr = it }, label = { Text("మొత్తం (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("నగదు (Cash)", "UPI", "బ్యాంక్").forEach { m ->
                        val active = paymentMode == m
                        Box(
                            modifier = Modifier.clip(RoundedCornerShape(8.dp))
                                .background(if (active) Color(0xFF4F46E5) else Color(0xFFE2E8F0))
                                .clickable { paymentMode = m }.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) { Text(m, color = if (active) Color.White else Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    }
                }
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("చిన్న గమనిక (ఆప్షనల్)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amountStr.trim().toDoubleOrNull()
                if (merchant.isNotBlank() && amt != null && amt > 0) {
                    onSave(merchant, amt, isDebit, if (isDebit) "ఖర్చు" else "వచ్చింది", if (isDebit) "💸" else "💚", paymentMode, note)
                }
            }) { Text("సేవ్ చేయి", fontWeight = FontWeight.ExtraBold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("రద్దు") } }
    )
}