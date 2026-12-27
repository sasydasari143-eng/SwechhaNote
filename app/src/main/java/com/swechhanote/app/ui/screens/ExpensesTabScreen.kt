package com.swechhanote.app.ui.screens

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
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
    onRequestSmsPermissionAndScan: () -> Unit,
    onScanSmsNow: () -> Unit,
    onAddManualExpense: (merchant: String, amount: Double, isDebit: Boolean, cat: String, emoji: String, mode: String, note: String) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalSwechhaPalette.current
    val hasSmsPerm = SmsExpenseParser.hasSmsPermission(context)

    var filterIdx by remember { mutableIntStateOf(0) } // 0=Today, 1=ThisMonth, 2=Debits, 3=Credits
    var showAddDialog by remember { mutableStateOf(false) }

    val startOfToday = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val startOfMonth = remember {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val todayDebits = expenses.filter { it.isDebit && it.timestampMillis >= startOfToday }
    val todaySpent = todayDebits.sumOf { it.amount }
    val monthDebits = expenses.filter { it.isDebit && it.timestampMillis >= startOfMonth }.sumOf { it.amount }
    val monthCredits = expenses.filter { !it.isDebit && it.timestampMillis >= startOfMonth }.sumOf { it.amount }

    val displayed = when (filterIdx) {
        0 -> expenses.filter { it.timestampMillis >= startOfToday }
        1 -> expenses.filter { it.timestampMillis >= startOfMonth }
        2 -> expenses.filter { it.isDebit }
        else -> expenses.filter { !it.isDebit }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "💳 రోజువారీ ఖర్చులు & ఖాతాలు",
                    color = palette.textPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = buildString {
                        append(if (hasSmsPerm) "📩 SMS ఆటో-రీడ్ ఆన్" else "📩 SMS పర్మిషన్ అవసరం")
                        if (userName.isNotBlank()) append(" • 👤 $userName")
                        if (cloudUser.isSignedIn) append(" • ☁️ సింక్")
                    },
                    color = if (hasSmsPerm) Color(0xFF10B981) else palette.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    modifier = Modifier
                        .size(40.dp)
                        .clickable {
                            if (hasSmsPerm) onScanSmsNow() else onRequestSmsPermissionAndScan()
                        },
                    shape = RoundedCornerShape(13.dp),
                    color = Color(0x1A10B981),
                    border = BorderStroke(1.dp, Color(0xFF10B981))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "SMS స్కాన్",
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Surface(
                    modifier = Modifier
                        .size(40.dp)
                        .clickable(onClick = onOpenSettings),
                    shape = RoundedCornerShape(13.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.surfaceBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "సెట్టింగ్స్",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Today Expense Hero Summary Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF0F172A), Color(0xFF1E1B4B), Color(0xFF312E81))))
                .padding(15.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x33FB923C))
                        .border(1.dp, Color(0x88FB923C), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (todayDebits.isNotEmpty()) {
                            "📢 ఈరోజు మీరు మొత్తం ₹${GeminiNoteAnalyzer.formatAmount(todaySpent)} ఖర్చు చేశారు (${todayDebits.size} పేమెంట్లు)"
                        } else {
                            "📢 ఈరోజు ఇంకా ఖర్చులు నమోదు కాలేదు — SMS స్కాన్ చేయండి లేదా యాడ్ చేయండి!"
                        },
                        color = Color(0xFFFED7AA),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = "ఈరోజు ఖర్చు",
                            color = Color(0xFFCBD5E1),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "₹ ${GeminiNoteAnalyzer.formatAmount(todaySpent)}",
                            color = Color(0xFFFDE047),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    if (cloudUser.isSignedIn) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0x3310B981))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = Color(0xFF6EE7B7), modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("క్లౌడ్ సింక్", color = Color(0xFF6EE7B7), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.1f))
                            .padding(9.dp)
                    ) {
                        Column {
                            Text("ఈ నెల ఖర్చులు (Debit)", color = Color(0xFFCBD5E1), fontSize = 10.sp)
                            Text(
                                "- ₹${GeminiNoteAnalyzer.formatAmount(monthDebits)}",
                                color = Color(0xFFFCA5A5),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.1f))
                            .padding(9.dp)
                    ) {
                        Column {
                            Text("ఈ నెల జమ (Credit)", color = Color(0xFFCBD5E1), fontSize = 10.sp)
                            Text(
                                "+ ₹${GeminiNoteAnalyzer.formatAmount(monthCredits)}",
                                color = Color(0xFF6EE7B7),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }

        // SMS Permission CTA if not granted yet
        if (!hasSmsPerm) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable(onClick = onRequestSmsPermissionAndScan),
                shape = RoundedCornerShape(16.dp),
                color = Color(0x1A6366F1),
                border = BorderStroke(1.dp, Color(0xFF6366F1))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Sms, contentDescription = null, tint = Color(0xFF6366F1), modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "📩 బ్యాంక్ / UPI SMS ఆటో-రీడ్ ఆన్ చేయండి",
                            color = palette.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "🔒 OTP & పర్సనల్ మెసేజ్‌లు అసలు చదవదు — కేవలం పేమెంట్ SMS మాత్రమే!",
                            color = palette.textSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Filter Chips + Manual Add Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.weight(1f)
            ) {
                val labels = listOf("ఈరోజు", "ఈ నెల", "🔴 ఖర్చులు", "🟢 జమ")
                items(labels.size) { idx ->
                    val active = filterIdx == idx
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (active) palette.chipActiveBg else palette.chipInactiveBg)
                            .clickable { filterIdx = idx }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = labels[idx],
                            color = if (active) palette.chipActiveText else palette.chipInactiveText,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFFF97316), Color(0xFFEC4899))))
                    .clickable { showAddDialog = true }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Text("యాడ్", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Transactions List
        if (displayed.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                    Text("💳", fontSize = 40.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "ఈ ఫిల్టర్‌లో పేమెంట్లు ఏవీ లేవు",
                        color = palette.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "పైన ఉన్న 🔄 నొక్కి SMS స్కాన్ చేయండి లేదా ➕ యాడ్ నొక్కి నగదు ఖర్చు రాయండి.",
                        color = palette.textSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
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

@Composable
private fun ExpenseRowCard(tx: ExpenseTransaction, onDelete: () -> Unit) {
    val palette = LocalSwechhaPalette.current
    val timeStr = remember(tx.timestampMillis) {
        SimpleDateFormat("dd MMM • h:mm a", Locale.getDefault()).format(Date(tx.timestampMillis))
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.surfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (tx.isDebit) Color(0x1AEF4444) else Color(0x1A10B981)),
                contentAlignment = Alignment.Center
            ) {
                Text(tx.categoryEmoji, fontSize = 19.sp)
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.merchant,
                    color = palette.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$timeStr • ${tx.paymentMode} • 👤 ${tx.updatedByUser}",
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = (if (tx.isDebit) "- " else "+ ") + "₹${GeminiNoteAnalyzer.formatAmount(tx.amount)}",
                    color = if (tx.isDebit) Color(0xFFDC2626) else Color(0xFF059669),
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (tx.fromSms) "📩 SMS" else "✍️ ఖాతా",
                        color = if (tx.fromSms) Color(0xFF0284C7) else Color(0xFFD97706),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "తొలగించు",
                        tint = palette.textSecondary.copy(alpha = 0.7f),
                        modifier = Modifier
                            .size(16.dp)
                            .clickable(onClick = onDelete)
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
        title = { Text("➕ ఖర్చు / ఖాతా నమోదు", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isDebit) Color(0xFFEF4444) else Color(0xFFE2E8F0))
                            .clickable { isDebit = true }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🔴 ఖర్చు (Paid)", color = if (isDebit) Color.White else Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (!isDebit) Color(0xFF10B981) else Color(0xFFE2E8F0))
                            .clickable { isDebit = false }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🟢 జమ (Received)", color = if (!isDebit) Color.White else Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedTextField(
                    value = merchant,
                    onValueChange = { merchant = it },
                    label = { Text("ఎవరికి పే చేశారు / వివరం") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it },
                    label = { Text("మొత్తం (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("నగదు (Cash)", "UPI", "బ్యాంక్").forEach { m ->
                        val active = paymentMode == m
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) Color(0xFF4F46E5) else Color(0xFFE2E8F0))
                                .clickable { paymentMode = m }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(m, color = if (active) Color.White else Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("చిన్న గమనిక (ఆప్షనల్)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountStr.trim().toDoubleOrNull()
                    if (merchant.isNotBlank() && amt != null && amt > 0) {
                        val emoji = if (isDebit) "💸" else "💚"
                        val cat = if (isDebit) "ఖర్చు" else "జమ"
                        onSave(merchant, amt, isDebit, cat, emoji, paymentMode, note)
                    }
                }
            ) {
                Text("సేవ్ చేయి", fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("రద్దు") }
        }
    )
}