package com.chittilekkalu.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chittilekkalu.app.logic.ChittiCalculator
import com.chittilekkalu.app.model.ChittiCalculationResult
import com.chittilekkalu.app.model.ChittiItem
import com.chittilekkalu.app.model.MonthStatus
import com.chittilekkalu.app.model.VerdictLevel

@Composable
fun ResultsTab(
    item: ChittiItem,
    result: ChittiCalculationResult,
    accentColor: Color,
    onShare: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (bannerBg, bannerTitleColor, badgeBg) = when (result.verdictLevel) {
        VerdictLevel.PROFIT_EXCELLENT -> Triple(SoftGreenBg, Color(0xFF0A6847), Color(0xFFDCF5E8))
        VerdictLevel.BORROW_GOOD -> Triple(SoftAmberBg, Color(0xFF9A3412), Color(0xFFFFF0C7))
        VerdictLevel.BORROW_EXPENSIVE -> Triple(SoftRedBg, Color(0xFFB42318), Color(0xFFFDE8E8))
        VerdictLevel.NOT_LIFTED_YET -> Triple(SoftBlueBg, Color(0xFF1D4ED8), Color(0xFFDBEAFE))
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Calendar Progress Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SoftBlueBg)
        ) {
            Column(modifier = Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        "📅 ${result.startLabel} → ${result.endLabel}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF1E3A8A)
                    )
                    Text(
                        if (item.reminderEnabled) "🔔 ${item.dueDay}వ తేదీ అలర్ట్" else "${item.dueDay}వ తేదీ",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1D4ED8)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        "✅ కట్టినవి: ${result.monthsPaidSoFar}/${item.totalMonths} (${ChittiCalculator.formatRupees(result.paidAmountSoFar)})",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0A6847)
                    )
                    Text(
                        "⏳ మిగిలాయి: ${result.monthsRemaining} నె.",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFB42318)
                    )
                }
                if (result.monthsRemaining > 0) {
                    Text(
                        "తదుపరి చెల్లింపు: ${result.nextDueDateLabel} — ${ChittiCalculator.formatRupees(result.nextDueAmount)}",
                        fontSize = 11.5.sp,
                        color = Color(0xFF1E40AF),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (item.notes.isNotBlank()) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SoftBlueBg)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("📝 మీ నోట్", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1D4ED8))
                    Spacer(Modifier.height(2.dp))
                    Text(item.notes, fontSize = 12.5.sp, color = Color(0xFF1E3A5F))
                }
            }
        }

        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = bannerBg),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (item.isLifted) "లాభమా? నష్టమా? (${item.liftedMonth}వ నెల లేపు)" else "పొదుపు స్థితి",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = bannerTitleColor
                    )
                    Surface(color = badgeBg, shape = RoundedCornerShape(50)) {
                        Text(
                            text = result.verdictBadgeTelugu,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = bannerTitleColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (result.netProfitOrLoss >= 0) {
                        "+ ${ChittiCalculator.formatRupees(result.netProfitOrLoss)} (లాభం)"
                    } else {
                        "${ChittiCalculator.formatRupees(result.netProfitOrLoss)} (వడ్డీ ఖర్చు)"
                    },
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = bannerTitleColor
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = result.verdictHeadlineTelugu,
                    fontSize = 13.sp,
                    color = Color(0xFF2B3A35),
                    lineHeight = 19.sp
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite)
            ) {
                Column(modifier = Modifier.padding(13.dp)) {
                    Text("మొత్తం కట్టేది (${item.totalMonths} నె.)", fontSize = 11.5.sp, color = Color(0xFF5D736B))
                    Spacer(Modifier.height(4.dp))
                    Text(
                        ChittiCalculator.formatRupees(result.grandTotalPaid),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF13251F)
                    )
                    Text(
                        "ముందు ${result.preLiftMonthsCount} + తర్వాత ${result.postLiftMonthsCount}",
                        fontSize = 10.5.sp,
                        color = Color(0xFF6B7D76)
                    )
                }
            }
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite)
            ) {
                Column(modifier = Modifier.padding(13.dp)) {
                    Text("చేతికి వచ్చే అమౌంట్", fontSize = 11.5.sp, color = Color(0xFF5D736B))
                    Spacer(Modifier.height(4.dp))
                    Text(
                        ChittiCalculator.formatRupees(result.payoutReceived),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentColor
                    )
                    Text(
                        if (item.isLifted) "${item.liftedMonth}వ నెలలో" else "${item.totalMonths}వ నెలలో (అంచనా)",
                        fontSize = 10.5.sp,
                        color = Color(0xFF6B7D76)
                    )
                }
            }
        }

        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = CardWhite)
        ) {
            Column(modifier = Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("📈 వడ్డీ పూర్తి వివరాలు", fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp, color = accentColor)
                InfoRow(
                    "${item.totalMonths} నెలలకు మొత్తం ${if (result.netProfitOrLoss >= 0) "లాభం" else "వడ్డీ"}",
                    ChittiCalculator.formatRupees(result.totalInterestAmount),
                    if (result.netProfitOrLoss >= 0) Color(0xFF0A6847) else Color(0xFFB42318)
                )
                HorizontalDivider(color = Color(0xFFEDF3F0))
                InfoRow("1 నెలకు సగటు వడ్డీ", ChittiCalculator.formatRupees(result.monthlyAvgInterest), Color(0xFF14211D))
                HorizontalDivider(color = Color(0xFFEDF3F0))
                InfoRow("2 నెలలకు వడ్డీ అమౌంట్", ChittiCalculator.formatRupees(result.twoMonthsInterest), accentColor)
                HorizontalDivider(color = Color(0xFFEDF3F0))
                InfoRow(
                    "నూటికి నెలవారీ వడ్డీ",
                    "₹${ChittiCalculator.formatDecimal(result.per100MonthlyRate)} / ₹100",
                    Color(0xFF9A5B00)
                )
                HorizontalDivider(color = Color(0xFFEDF3F0))
                InfoRow("వార్షిక వడ్డీ రేటు (Annual)", "${ChittiCalculator.formatDecimal(result.annualRatePercent)}% / సం.", Color(0xFF14211D))
            }
        }

        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = CardWhite)
        ) {
            Column(modifier = Modifier.padding(15.dp)) {
                Text("📊 చెల్లింపుల విభజన", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = accentColor)
                Spacer(Modifier.height(10.dp))
                val preRatio = if (result.grandTotalPaid > 0) (result.preLiftTotal / result.grandTotalPaid).toFloat().coerceIn(0f, 1f) else 0f
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFE2ECE8))
                ) {
                    if (preRatio > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .weight(preRatio.coerceAtLeast(0.01f))
                                .background(Color(0xFF22C55E))
                        )
                    }
                    if (1f - preRatio > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .weight((1f - preRatio).coerceAtLeast(0.01f))
                                .background(accentColor)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        "🟢 లేపకముందు (${result.preLiftMonthsCount} నె.): ${ChittiCalculator.formatRupees(result.preLiftTotal)}",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "🔒 ఫిక్స్డ్ (${result.postLiftMonthsCount} నె.): ${ChittiCalculator.formatRupees(result.postLiftTotal)}",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = CardWhite),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "🧠 లాజికల్ తెలుగు వివరణ",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = accentColor
                    )
                    TextButton(onClick = onShare) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("షేర్", fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = result.logicalTeluguDescription,
                    fontSize = 13.sp,
                    color = Color(0xFF1F2E29),
                    lineHeight = 20.sp
                )
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun InfoRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 13.sp, color = Color(0xFF475E56))
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = valueColor)
    }
}

@Composable
fun ComparisonTab(
    item: ChittiItem,
    result: ChittiCalculationResult,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val maxVal = maxOf(
        result.bankRdMaturity,
        result.sipMaturity,
        result.payoutReceived,
        item.totalAmount,
        1.0
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = CardWhite)
        ) {
            Column(modifier = Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "⚖️ ఇదే ${ChittiCalculator.formatRupees(result.grandTotalPaid)} — ఎక్కడ ఎంత వస్తుంది?",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    color = accentColor
                )

                CompareBar(
                    label = "🏦 బ్యాంక్ RD (7% వడ్డీ)",
                    valueText = "${ChittiCalculator.formatRupees(result.bankRdMaturity)} (+${ChittiCalculator.formatRupees(result.bankRdProfit)})",
                    fraction = (result.bankRdMaturity / maxVal).toFloat(),
                    barColor = Color(0xFF16A34A)
                )
                CompareBar(
                    label = "📈 మ్యూచువల్ ఫండ్ SIP (12%)",
                    valueText = "${ChittiCalculator.formatRupees(result.sipMaturity)} (+${ChittiCalculator.formatRupees(result.sipProfit)})",
                    fraction = (result.sipMaturity / maxVal).toFloat(),
                    barColor = PrimaryGreen
                )
                CompareBar(
                    label = "🤝 చిట్టి (${item.totalMonths}వ నెలలో లేపితే)",
                    valueText = "${ChittiCalculator.formatRupees(item.totalAmount)} (${ChittiCalculator.formatRupees(result.lastMonthLiftProfit)})",
                    fraction = (item.totalAmount / maxVal).toFloat(),
                    barColor = Color(0xFF0EA5E9)
                )
                CompareBar(
                    label = "🤝 మీ ప్రస్తుత చిట్టి (${if (item.isLifted) "${item.liftedMonth}వ నెల" else "అంచనా"})",
                    valueText = "${ChittiCalculator.formatRupees(result.payoutReceived)} (${ChittiCalculator.formatRupees(result.netProfitOrLoss)})",
                    fraction = (result.payoutReceived / maxVal).toFloat(),
                    barColor = if (result.netProfitOrLoss >= 0) Color(0xFF10B981) else Color(0xFFD97706)
                )
            }
        }

        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = SoftGreenBg)
        ) {
            Column(modifier = Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("✅ చిట్టి ఎప్పుడు ఉపయోగపడుతుంది?", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = Color(0xFF0A6847))
                result.adviceGoodPoints.forEach { point ->
                    Text("• $point", fontSize = 12.8.sp, color = Color(0xFF1D3A2F), lineHeight = 19.sp)
                }
            }
        }

        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = SoftRedBg)
        ) {
            Column(modifier = Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("⚠️ ఎప్పుడు వేరే దగ్గర వేయడం మంచిది?", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = Color(0xFFB42318))
                result.adviceCautionPoints.forEach { point ->
                    Text("• $point", fontSize = 12.8.sp, color = Color(0xFF4A1D1D), lineHeight = 19.sp)
                }
            }
        }

        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun CompareBar(label: String, valueText: String, fraction: Float, barColor: Color) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text(valueText, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = barColor)
        }
        Spacer(Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0xFFE7F0EC))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction.coerceIn(0.05f, 1f))
                    .clip(RoundedCornerShape(50))
                    .background(barColor)
            )
        }
    }
}

@Composable
fun ScheduleTab(
    item: ChittiItem,
    result: ChittiCalculationResult,
    accentColor: Color,
    onEditMonths: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = accentColor)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${item.totalMonths} నెలల చెల్లింపుల పట్టిక",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                        Text(
                            "మొత్తం చెల్లింపు: ${ChittiCalculator.formatRupees(result.grandTotalPaid)}",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 12.sp
                        )
                    }
                    FilledTonalButton(
                        onClick = onEditMonths,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (item.isFixedPreLift) "మార్చండి" else "+ నెల యాడ్", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("నెల", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF5A7068), modifier = Modifier.weight(0.9f))
                Text("స్థితి", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF5A7068), modifier = Modifier.weight(1.3f))
                Text("కట్టేది", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF5A7068), modifier = Modifier.weight(1f))
                Text("మొత్తం", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF5A7068), modifier = Modifier.weight(1.1f))
            }
        }

        items(result.schedule, key = { it.monthNumber }) { entry ->
            val isLiftedRow = entry.status == MonthStatus.LIFTED
            val (badgeText, badgeBg, badgeTextColor) = when (entry.status) {
                MonthStatus.LIFTED -> Triple("★ ${ChittiCalculator.formatRupees(item.payoutAmount)}", Color(0xFFFFF0C7), Color(0xFF9A5B00))
                MonthStatus.POST_LIFT_FIXED -> Triple("ఫిక్స్డ్", SoftBlueBg, Color(0xFF1D4ED8))
                MonthStatus.PRE_LIFT -> Triple(if (entry.isEnteredCustom) "నమోదు" else "లేపకముందు", SoftGreenBg, Color(0xFF0A6847))
            }

            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isLiftedRow) Color(0xFFFFF6DC) else CardWhite
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1.05f)) {
                        Text(
                            "${if (entry.isPastOrDue) "✅ " else ""}${entry.monthNumber}వ నెల",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp
                        )
                        Text(
                            entry.calendarLabel,
                            fontSize = 10.sp,
                            color = Color(0xFF5A7068)
                        )
                    }
                    Box(modifier = Modifier.weight(1.3f)) {
                        Surface(color = badgeBg, shape = RoundedCornerShape(50)) {
                            Text(
                                text = badgeText,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = badgeTextColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        ChittiCalculator.formatRupees(entry.payment),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        ChittiCalculator.formatRupees(entry.cumulativePaid),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                        color = Color(0xFF475E56),
                        modifier = Modifier.weight(1.1f)
                    )
                }
            }
        }
    }
}

