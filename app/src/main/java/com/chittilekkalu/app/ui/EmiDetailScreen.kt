package com.chittilekkalu.app.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chittilekkalu.app.logic.ChittiCalculator
import com.chittilekkalu.app.logic.EmiCalculator
import com.chittilekkalu.app.model.ChittiColor
import com.chittilekkalu.app.model.EmiItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmiDetailScreen(
    item: EmiItem,
    onBack: () -> Unit,
    onEdit: () -> Unit
) {
    val context = LocalContext.current
    val palette = ChittiColor.fromKey(item.colorKey)
    val res = remember(item) { EmiCalculator.calculate(item) }
    var tab by remember { mutableIntStateOf(0) } // 0=వివరాలు, 1=పట్టిక

    fun shareEmi() {
        val text = "🏦 ${item.name} — EMI లెక్క\n━━━━━━━━━━━━━━━━━━\n${res.teluguExplanation}"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "EMI లెక్క షేర్ చేయండి"))
    }

    Scaffold(
        containerColor = SurfaceBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = palette.startColor,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "వెనుకకు")
                    }
                },
                title = {
                    Column {
                        Text(item.name, fontWeight = FontWeight.Bold, fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${ChittiCalculator.formatRupees(item.loanAmount)} • ${item.annualInterestRate}% • ${item.tenureMonths} నె.",
                            fontSize = 11.5.sp,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = "మార్చండి") }
                    IconButton(onClick = { shareEmi() }) { Icon(Icons.Default.Share, contentDescription = "షేర్") }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = CardWhite) {
                NavigationBarItem(
                    selected = false,
                    onClick = onBack,
                    icon = { Icon(Icons.Default.Home, contentDescription = "హోమ్") },
                    label = { Text("ఈఎంఐలు", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                )
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    icon = { Icon(Icons.Default.Assessment, contentDescription = "వివరాలు") },
                    label = { Text("EMI లెక్క", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = { Icon(Icons.Default.CalendarMonth, contentDescription = "పట్టిక") },
                    label = { Text("నెలవారీ పట్టిక", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                )
            }
        }
    ) { padding ->
        if (tab == 0) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = SoftBlueBg)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("నెలవారీ EMI అమౌంట్", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E40AF))
                            Surface(color = Color(0xFFDBEAFE), shape = RoundedCornerShape(50)) {
                                Text(
                                    text = if (item.reminderEnabled) "🔔 ${item.dueDay}వ తేదీ అలర్ట్" else "${item.dueDay}వ తేదీ",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1D4ED8),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${ChittiCalculator.formatRupees(res.monthlyEmi)} / నెల",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF1E3A8A)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "📅 ${res.startLabel} → ${res.endLabel}  |  తదుపరి: ${res.nextDueDateLabel}",
                            fontSize = 12.sp,
                            color = Color(0xFF1E40AF),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Paid vs Remaining
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Card(modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = CardWhite)) {
                        Column(modifier = Modifier.padding(13.dp)) {
                            Text("✅ కట్టిన EMIలు", fontSize = 11.5.sp, color = Color(0xFF0A6847), fontWeight = FontWeight.Bold)
                            Text("${res.monthsPaidSoFar} / ${item.tenureMonths} నె.", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                            Text(ChittiCalculator.formatRupees(res.paidAmountSoFar), fontSize = 12.sp, color = Color(0xFF5D736B))
                        }
                    }
                    Card(modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = CardWhite)) {
                        Column(modifier = Modifier.padding(13.dp)) {
                            Text("⏳ మిగిలిన EMIలు", fontSize = 11.5.sp, color = Color(0xFFB42318), fontWeight = FontWeight.Bold)
                            Text("${res.monthsRemaining} నెలలు", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                            Text(ChittiCalculator.formatRupees(res.remainingAmountToPay), fontSize = 12.sp, color = Color(0xFF5D736B))
                        }
                    }
                }

                // Principal vs Interest Bar
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = CardWhite)) {
                    Column(modifier = Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text("📊 అసలు vs వడ్డీ పూర్తి లెక్క", fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp, color = palette.startColor)
                        val pRatio = if (res.totalPayable > 0) (item.loanAmount / res.totalPayable).toFloat().coerceIn(0.05f, 0.99f) else 0.8f
                        Row(modifier = Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(50))) {
                            Box(modifier = Modifier.fillMaxHeight().weight(pRatio).background(Color(0xFF2563EB)))
                            Box(modifier = Modifier.fillMaxHeight().weight((1f - pRatio).coerceAtLeast(0.01f)).background(Color(0xFFF59E0B)))
                        }
                        EmiRow("🔵 లోన్ అసలు అమౌంట్", ChittiCalculator.formatRupees(item.loanAmount), Color(0xFF14211D))
                        HorizontalDivider(color = Color(0xFFEDF3F0))
                        EmiRow(
                            "🟠 మొత్తం వడ్డీ (${ChittiCalculator.formatDecimal(res.interestSharePercent)}%)",
                            ChittiCalculator.formatRupees(res.totalInterest),
                            Color(0xFFB42318)
                        )
                        HorizontalDivider(color = Color(0xFFEDF3F0))
                        EmiRow("మొత్తం కట్టాల్సిన అమౌంట్", ChittiCalculator.formatRupees(res.totalPayable), palette.startColor)
                        HorizontalDivider(color = Color(0xFFEDF3F0))
                        EmiRow("మిగిలిన అసలు బ్యాలెన్స్", ChittiCalculator.formatRupees(res.remainingPrincipal), Color(0xFF1E3A8A))
                    }
                }

                // Telugu Explanation
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = CardWhite)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("🧠 తెలుగు వివరణ", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = palette.startColor)
                            TextButton(onClick = { shareEmi() }) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("షేర్", fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(res.teluguExplanation, fontSize = 13.sp, color = Color(0xFF1F2E29), lineHeight = 20.sp)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                        Text("నెల", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = Color(0xFF5A7068), modifier = Modifier.weight(1.1f))
                        Text("అసలు", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = Color(0xFF5A7068), modifier = Modifier.weight(0.95f))
                        Text("వడ్డీ", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = Color(0xFF5A7068), modifier = Modifier.weight(0.9f))
                        Text("బ్యాలెన్స్", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = Color(0xFF5A7068), modifier = Modifier.weight(1.05f))
                    }
                }
                items(res.schedule, key = { it.monthNumber }) { row ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = if (row.isPaid) SoftGreenBg else CardWhite)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1.1f)) {
                                Text(
                                    "${if (row.isPaid) "✅ " else ""}${row.monthNumber}. ${row.calendarLabel}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp
                                )
                            }
                            Text(ChittiCalculator.formatRupees(row.principalComponent), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(0.95f))
                            Text(ChittiCalculator.formatRupees(row.interestComponent), fontSize = 11.5.sp, color = Color(0xFFB42318), modifier = Modifier.weight(0.9f))
                            Text(ChittiCalculator.formatRupees(row.closingBalance), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E3A8A), modifier = Modifier.weight(1.05f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmiRow(label: String, value: String, color: Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 13.sp, color = Color(0xFF475E56))
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = color)
    }
}
