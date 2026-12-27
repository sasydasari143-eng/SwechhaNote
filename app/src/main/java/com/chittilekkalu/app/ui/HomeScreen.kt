package com.chittilekkalu.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chittilekkalu.app.logic.ChittiCalculator
import com.chittilekkalu.app.logic.EmiCalculator
import com.chittilekkalu.app.model.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    chittis: List<ChittiItem>,
    emis: List<EmiItem>,
    selectedHomeTab: Int,
    onSelectHomeTab: (Int) -> Unit,
    onAddChitti: () -> Unit,
    onSelectChitti: (ChittiItem) -> Unit,
    onEditChitti: (ChittiItem) -> Unit,
    onDeleteChitti: (ChittiItem) -> Unit,
    onAddEmi: () -> Unit,
    onSelectEmi: (EmiItem) -> Unit,
    onEditEmi: (EmiItem) -> Unit,
    onDeleteEmi: (EmiItem) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var deleteChittiTarget by remember { mutableStateOf<ChittiItem?>(null) }
    var deleteEmiTarget by remember { mutableStateOf<EmiItem?>(null) }

    val currentMonthYear = remember {
        TeluguCalendarHelper.formatMonthYear(
            TeluguCalendarHelper.currentMonth(),
            TeluguCalendarHelper.currentYear()
        )
    }

    val topBarColor = when (selectedHomeTab) {
        1 -> Color(0xFF1D4ED8)
        2 -> Color(0xFF0F766E)
        else -> PrimaryGreen
    }

    Scaffold(
        containerColor = SurfaceBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = topBarColor,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                title = {
                    Column {
                        Text(
                            text = when (selectedHomeTab) {
                                1 -> "నా ఈఎంఐలు (${emis.size})"
                                2 -> "చెల్లింపు అలర్ట్స్"
                                else -> "నా చిట్టీలు (${chittis.size})"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp
                        )
                        Text(
                            text = when (selectedHomeTab) {
                                1 -> "$currentMonthYear • EMI లెక్క & నెలవారీ అలర్ట్స్"
                                2 -> "$currentMonthYear • రాబోయే చిట్టి & EMI తేదీలు"
                                else -> "$currentMonthYear • కట్టినవి & మిగిలిన నెలలు"
                            },
                            fontSize = 11.5.sp,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "మెనూ")
                        }
                        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text("➕ కొత్త చిట్టి యాడ్ చేయండి", fontWeight = FontWeight.Bold, color = PrimaryGreen) },
                                onClick = { menuExpanded = false; onAddChitti() }
                            )
                            DropdownMenuItem(
                                text = { Text("🏦 కొత్త EMI యాడ్ చేయండి", fontWeight = FontWeight.Bold, color = Color(0xFF1D4ED8)) },
                                onClick = { menuExpanded = false; onAddEmi() }
                            )
                            if (chittis.isNotEmpty()) {
                                HorizontalDivider()
                                chittis.forEach { ch ->
                                    val c = ChittiColor.fromKey(ch.colorKey)
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Box(Modifier.size(12.dp).clip(CircleShape).background(c.startColor))
                                        },
                                        text = {
                                            Text(
                                                "${ch.name} (${ChittiCalculator.formatRupees(ch.totalAmount)})",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        onClick = { menuExpanded = false; onSelectChitti(ch) }
                                    )
                                }
                            }
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (selectedHomeTab == 0) {
                ExtendedFloatingActionButton(
                    onClick = onAddChitti,
                    containerColor = PrimaryGreen,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(18.dp),
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("చిట్టి యాడ్", fontWeight = FontWeight.Bold, fontSize = 14.sp) }
                )
            } else if (selectedHomeTab == 1) {
                ExtendedFloatingActionButton(
                    onClick = onAddEmi,
                    containerColor = Color(0xFF1D4ED8),
                    contentColor = Color.White,
                    shape = RoundedCornerShape(18.dp),
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("EMI యాడ్", fontWeight = FontWeight.Bold, fontSize = 14.sp) }
                )
            }
        },
        bottomBar = {
            NavigationBar(containerColor = CardWhite) {
                NavigationBarItem(
                    selected = selectedHomeTab == 0,
                    onClick = { onSelectHomeTab(0) },
                    icon = { Icon(Icons.Default.AccountBalanceWallet, contentDescription = "చిట్టీలు") },
                    label = { Text("చిట్టీలు", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
                )
                NavigationBarItem(
                    selected = selectedHomeTab == 1,
                    onClick = { onSelectHomeTab(1) },
                    icon = { Icon(Icons.Default.AccountBalance, contentDescription = "ఈఎంఐలు") },
                    label = { Text("ఈఎంఐలు", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
                )
                NavigationBarItem(
                    selected = selectedHomeTab == 2,
                    onClick = { onSelectHomeTab(2) },
                    icon = { Icon(Icons.Default.NotificationsActive, contentDescription = "అలర్ట్స్") },
                    label = { Text("అలర్ట్స్", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
                )
            }
        }
    ) { padding ->
        when (selectedHomeTab) {
            0 -> ChittisListContent(
                chittis = chittis,
                onAdd = onAddChitti,
                onSelect = onSelectChitti,
                onEdit = onEditChitti,
                onDelete = { deleteChittiTarget = it },
                modifier = Modifier.padding(padding)
            )
            1 -> EmisListContent(
                emis = emis,
                onAdd = onAddEmi,
                onSelect = onSelectEmi,
                onEdit = onEditEmi,
                onDelete = { deleteEmiTarget = it },
                modifier = Modifier.padding(padding)
            )
            2 -> AlertsTab(
                chittis = chittis,
                emis = emis,
                onOpenChitti = onSelectChitti,
                onOpenEmi = onSelectEmi,
                modifier = Modifier.padding(padding)
            )
        }
    }

    deleteChittiTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteChittiTarget = null },
            title = { Text("చిట్టి తొలగించాలా?", fontWeight = FontWeight.Bold) },
            text = { Text("'${target.name}' చిట్టిని తొలగించాలనుకుంటున్నారా?") },
            confirmButton = {
                TextButton(onClick = { onDeleteChitti(target); deleteChittiTarget = null }) {
                    Text("తొలగించు", color = Color(0xFFB42318), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { deleteChittiTarget = null }) { Text("రద్దు") } }
        )
    }

    deleteEmiTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteEmiTarget = null },
            title = { Text("EMI తొలగించాలా?", fontWeight = FontWeight.Bold) },
            text = { Text("'${target.name}' EMI ను తొలగించాలనుకుంటున్నారా?") },
            confirmButton = {
                TextButton(onClick = { onDeleteEmi(target); deleteEmiTarget = null }) {
                    Text("తొలగించు", color = Color(0xFFB42318), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { deleteEmiTarget = null }) { Text("రద్దు") } }
        )
    }
}

@Composable
private fun ChittisListContent(
    chittis: List<ChittiItem>,
    onAdd: () -> Unit,
    onSelect: (ChittiItem) -> Unit,
    onEdit: (ChittiItem) -> Unit,
    onDelete: (ChittiItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val monthlyChittiTotal = remember(chittis) {
        chittis.sumOf { ChittiCalculator.calculate(it).nextDueAmount }
    }

    if (chittis.isEmpty()) {
        EmptyStateCard(
            emoji = "💰",
            title = "ఇంకా ఏ చిట్టీ యాడ్ చేయలేదు",
            subtitle = "కింద '+ చిట్టి యాడ్' నొక్కి మీ మొదటి చిట్టిని యాడ్ చేయండి.",
            btnText = "మొదటి చిట్టి యాడ్ చేయండి",
            btnColor = PrimaryGreen,
            onClick = onAdd,
            modifier = modifier
        )
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = SoftGreenBg)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(13.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("📅 తదుపరి నెల చిట్టీల మొత్తం", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0A6847))
                            Text(
                                "${ChittiCalculator.formatRupees(monthlyChittiTotal)} (${chittis.size} చిట్టీలు)",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = PrimaryGreen
                            )
                        }
                        Surface(color = Color(0xFFDCF5E8), shape = RoundedCornerShape(50)) {
                            Text("🔔 అలర్ట్స్", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0A6847), modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                    }
                }
            }

            items(chittis, key = { it.id }) { item ->
                ChittiColoredCard(item, { onSelect(item) }, { onEdit(item) }, { onDelete(item) })
            }
        }
    }
}

@Composable
private fun EmisListContent(
    emis: List<EmiItem>,
    onAdd: () -> Unit,
    onSelect: (EmiItem) -> Unit,
    onEdit: (EmiItem) -> Unit,
    onDelete: (EmiItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val monthlyEmiTotal = remember(emis) {
        emis.sumOf {
            val r = EmiCalculator.calculate(it)
            if (r.monthsRemaining > 0) r.monthlyEmi else 0.0
        }
    }

    if (emis.isEmpty()) {
        EmptyStateCard(
            emoji = "🏦",
            title = "ఇంకా ఏ EMI యాడ్ చేయలేదు",
            subtitle = "లోన్ EMI లెక్కించి ప్రతి నెల EMI తేదీ అలర్ట్ కోసం '+ EMI యాడ్' నొక్కండి.",
            btnText = "మొదటి EMI యాడ్ చేయండి",
            btnColor = Color(0xFF1D4ED8),
            onClick = onAdd,
            modifier = modifier
        )
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = SoftBlueBg)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(13.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("🏦 ప్రతి నెల మొత్తం EMI చెల్లింపు", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1D4ED8))
                            Text(
                                "${ChittiCalculator.formatRupees(monthlyEmiTotal)} / నెల",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF1E3A8A)
                            )
                        }
                        Surface(color = Color(0xFFDBEAFE), shape = RoundedCornerShape(50)) {
                            Text("${emis.size} లోన్లు", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1D4ED8), modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                    }
                }
            }

            items(emis, key = { it.id }) { emi ->
                EmiColoredCard(emi, { onSelect(emi) }, { onEdit(emi) }, { onDelete(emi) })
            }
        }
    }
}

@Composable
private fun EmptyStateCard(
    emoji: String,
    title: String,
    subtitle: String,
    btnText: String,
    btnColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = CardWhite)) {
            Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(emoji, fontSize = 42.sp)
                Spacer(Modifier.height(10.dp))
                Text(title, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = btnColor)
                Spacer(Modifier.height(6.dp))
                Text(subtitle, fontSize = 13.sp, color = Color(0xFF4F665E))
                Spacer(Modifier.height(16.dp))
                Button(onClick = onClick, colors = ButtonDefaults.buttonColors(containerColor = btnColor), shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(btnText, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ChittiColoredCard(
    item: ChittiItem,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = ChittiColor.fromKey(item.colorKey)
    val result = remember(item) { ChittiCalculator.calculate(item) }
    val progress = (result.monthsPaidSoFar.toFloat() / item.totalMonths.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(palette.startColor, palette.endColor)))
                .padding(15.dp)
        ) {
            Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.name, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${ChittiCalculator.formatRupees(item.totalAmount)} • ${result.startLabel} → ${result.endLabel}",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 12.sp
                        )
                    }
                    Surface(color = Color.White.copy(alpha = 0.22f), shape = RoundedCornerShape(50)) {
                        Text(
                            if (item.isLifted) "${item.liftedMonth}వ నెల లేపు" else "పొదుపు",
                            color = Color.White,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }

                Spacer(Modifier.height(9.dp))
                Box(modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.25f))) {
                    Box(modifier = Modifier.fillMaxHeight().fillMaxWidth(progress).clip(RoundedCornerShape(50)).background(Color.White))
                }
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("✅ కట్టినవి: ${result.monthsPaidSoFar}/${item.totalMonths} (${ChittiCalculator.formatRupees(result.paidAmountSoFar)})", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    Text("⏳ మిగిలాయి: ${result.monthsRemaining} నె.", color = Color(0xFFFDE68A), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = Color.Black.copy(alpha = 0.22f), shape = RoundedCornerShape(10.dp)) {
                        Text(
                            text = if (result.monthsRemaining > 0) {
                                "${if (item.reminderEnabled) "🔔" else "📅"} తదుపరి: ${result.nextDueDateLabel} • ${ChittiCalculator.formatRupees(result.nextDueAmount)}"
                            } else "పూర్తయింది ✅",
                            color = Color(0xFFFEF08A),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    Row {
                        IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(17.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmiColoredCard(
    item: EmiItem,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = ChittiColor.fromKey(item.colorKey)
    val res = remember(item) { EmiCalculator.calculate(item) }
    val progress = (res.monthsPaidSoFar.toFloat() / item.tenureMonths.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(palette.startColor, palette.endColor)))
                .padding(15.dp)
        ) {
            Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.name, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${ChittiCalculator.formatRupees(item.loanAmount)} • ${item.annualInterestRate}% • ${res.startLabel} → ${res.endLabel}",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 12.sp
                        )
                    }
                    Surface(color = Color.White.copy(alpha = 0.22f), shape = RoundedCornerShape(50)) {
                        Text(
                            "${ChittiCalculator.formatRupees(res.monthlyEmi)}/నె",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }

                Spacer(Modifier.height(9.dp))
                Box(modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.25f))) {
                    Box(modifier = Modifier.fillMaxHeight().fillMaxWidth(progress).clip(RoundedCornerShape(50)).background(Color.White))
                }
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("✅ కట్టినవి: ${res.monthsPaidSoFar}/${item.tenureMonths} EMIలు", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    Text("⏳ మిగిలాయి: ${res.monthsRemaining} నె.", color = Color(0xFFFDE68A), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = Color.Black.copy(alpha = 0.22f), shape = RoundedCornerShape(10.dp)) {
                        Text(
                            text = if (res.monthsRemaining > 0) {
                                "${if (item.reminderEnabled) "🔔" else "📅"} EMI: ${res.nextDueDateLabel} • ${ChittiCalculator.formatRupees(res.monthlyEmi)}"
                            } else "లోన్ పూర్తయింది 🎉",
                            color = Color(0xFFFEF08A),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    Row {
                        IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(17.dp))
                        }
                    }
                }
            }
        }
    }
}
