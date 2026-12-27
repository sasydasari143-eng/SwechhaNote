package com.chittilekkalu.app.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chittilekkalu.app.logic.ChittiCalculator
import com.chittilekkalu.app.model.ChittiColor
import com.chittilekkalu.app.model.ChittiItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChittiDetailScreen(
    item: ChittiItem,
    allChittis: List<ChittiItem>,
    onBackHome: () -> Unit,
    onEdit: () -> Unit,
    onAddNew: () -> Unit,
    onSwitchChitti: (ChittiItem) -> Unit
) {
    val context = LocalContext.current
    val palette = ChittiColor.fromKey(item.colorKey)
    val result = remember(item) { ChittiCalculator.calculate(item) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var menuExpanded by remember { mutableStateOf(false) }

    fun shareReport() {
        val shareText = buildString {
            append("📊 ${item.name} — చిట్టి లెక్కలు\n")
            append("━━━━━━━━━━━━━━━━━━\n")
            append(result.logicalTeluguDescription)
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "${item.name} - చిట్టి లెక్కలు")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(intent, "చిట్టి లెక్క షేర్ చేయండి"))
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
                    IconButton(onClick = onBackHome) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "హోమ్")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = item.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${ChittiCalculator.formatRupees(item.totalAmount)} • ${item.totalMonths} నెలలు",
                            fontSize = 11.5.sp,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "మార్చండి")
                    }
                    IconButton(onClick = { shareReport() }) {
                        Icon(Icons.Default.Share, contentDescription = "షేర్")
                    }
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "మెనూ")
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("➕ కొత్త చిట్టి యాడ్ చేయండి", fontWeight = FontWeight.Bold, color = PrimaryGreen) },
                                onClick = {
                                    menuExpanded = false
                                    onAddNew()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("🏠 నా చిట్టీలన్నీ చూడండి") },
                                onClick = {
                                    menuExpanded = false
                                    onBackHome()
                                }
                            )
                            if (allChittis.size > 1) {
                                HorizontalDivider()
                                allChittis.forEach { other ->
                                    val c = ChittiColor.fromKey(other.colorKey)
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(c.startColor)
                                            )
                                        },
                                        text = {
                                            Text(
                                                other.name,
                                                fontWeight = if (other.id == item.id) FontWeight.ExtraBold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            onSwitchChitti(other)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = CardWhite) {
                NavigationBarItem(
                    selected = false,
                    onClick = onBackHome,
                    icon = { Icon(Icons.Default.Home, contentDescription = "నా చిట్టీలు") },
                    label = { Text("నా చిట్టీలు", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                )
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Assessment, contentDescription = "ఫలితం") },
                    label = { Text("ఫలితం", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Balance, contentDescription = "పోలిక") },
                    label = { Text("పోలిక", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.CalendarMonth, contentDescription = "పట్టిక") },
                    label = { Text("పట్టిక", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                )
            }
        }
    ) { padding ->
        when (selectedTab) {
            0 -> ResultsTab(
                item = item,
                result = result,
                accentColor = palette.startColor,
                onShare = { shareReport() },
                modifier = Modifier.padding(padding)
            )
            1 -> ComparisonTab(
                item = item,
                result = result,
                accentColor = palette.startColor,
                modifier = Modifier.padding(padding)
            )
            2 -> ScheduleTab(
                item = item,
                result = result,
                accentColor = palette.startColor,
                onEditMonths = onEdit,
                modifier = Modifier.padding(padding)
            )
        }
    }
}
