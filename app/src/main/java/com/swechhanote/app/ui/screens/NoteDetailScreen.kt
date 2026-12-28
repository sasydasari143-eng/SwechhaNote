package com.swechhanote.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swechhanote.app.ai.GeminiNoteAnalyzer
import com.swechhanote.app.model.NoteCardColor
import com.swechhanote.app.model.SmartNote
import com.swechhanote.app.model.SwechhaThemeMode
import com.swechhanote.app.ui.components.ClockAlarmDialog
import com.swechhanote.app.ui.i18n.LocalAppStrings
import com.swechhanote.app.ui.theme.LocalSwechhaPalette
import com.swechhanote.app.ui.theme.cardStyleFor
import com.swechhanote.app.ui.theme.pointStyleFor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NoteDetailScreen(
    note: SmartNote,
    themeMode: SwechhaThemeMode,
    isAnalyzing: Boolean,
    onBack: () -> Unit,
    onUpdateBriefAndTitle: (newTitle: String, newBrief: String, onDone: () -> Unit) -> Unit,
    onAddManualPoint: (pointText: String, tag: String) -> Unit,
    onTogglePoint: (String) -> Unit,
    onChangeCardColor: (NoteCardColor) -> Unit,
    onSetReminder: (triggerAtMillis: Long?, repeatMinutes: Int) -> Unit,
    onAddCalcItem: (String, Double) -> Unit,
    onRemoveCalcItem: (String) -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalSwechhaPalette.current
    val str = LocalAppStrings.current
    var showClockDialog by remember { mutableStateOf(false) }
    var showAddCalcDialog by remember { mutableStateOf(false) }
    var showAddPointDialog by remember { mutableStateOf(false) }
    var showColorDropdown by remember { mutableStateOf(false) }

    var isEditingBrief by remember(note.id) { mutableStateOf(false) }
    var editTitleText by remember(note.id, note.title) { mutableStateOf(note.title) }
    var editBriefText by remember(note.id, note.briefDescription) { mutableStateOf(note.briefDescription) }

    val currentColorSwatch = cardStyleFor(SwechhaThemeMode.VIBRANT_PASTEL, note.cardColor).bgEnd

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Minimal Clean Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onBack)
                    .padding(vertical = 4.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = str.backDesc,
                    tint = palette.textPrimary,
                    modifier = Modifier.size(21.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = note.title,
                    color = palette.textPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    modifier = Modifier.size(35.dp).clickable(onClick = onShare),
                    shape = RoundedCornerShape(11.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.surfaceBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share", tint = palette.textPrimary, modifier = Modifier.size(17.dp))
                    }
                }
                Surface(
                    modifier = Modifier.size(35.dp).clickable(onClick = onDelete),
                    shape = RoundedCornerShape(11.dp),
                    color = Color(0x1AEF4444),
                    border = BorderStroke(1.dp, Color(0x44EF4444))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = Color(0xFFEF4444), modifier = Modifier.size(17.dp))
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            // Slim 1-line Date + User strip (zero clutter)
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "🕒 ${formatDateCompact(note.updatedAtMillis)}",
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "👤 ${note.updatedByDevice.ifBlank { "యూజర్" }}",
                    color = palette.accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Compact Single-Line Action Bar: Color Dropdown Arrow + Compact Alarm Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Collapsed Color Picker Arrow Button
                Surface(
                    modifier = Modifier.clickable { showColorDropdown = !showColorDropdown },
                    shape = RoundedCornerShape(999.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, if (showColorDropdown) palette.accent else palette.surfaceBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(11.dp).clip(CircleShape).background(currentColorSwatch))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(note.cardColor.labelTe, color = palette.textPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        Icon(
                            imageVector = if (showColorDropdown) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "రంగులు",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Compact Alarm Icon/Pill Button (No big alarm tag block!)
                Surface(
                    modifier = Modifier.clickable { showClockDialog = true },
                    shape = RoundedCornerShape(999.dp),
                    color = if (note.hasActiveReminder) Color(0x1AEF4444) else palette.surface,
                    border = BorderStroke(1.dp, if (note.hasActiveReminder) Color(0xFFEF4444) else palette.surfaceBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (note.hasActiveReminder) Icons.Rounded.NotificationsActive else Icons.Rounded.Alarm,
                            contentDescription = "అలారం",
                            tint = if (note.hasActiveReminder) Color(0xFFEF4444) else palette.accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        val alarmTxt = if (note.hasActiveReminder && note.reminderAtMillis != null) {
                            val rep = note.repeatBadgeTe()
                            if (rep.isNotBlank()) rep else formatAlarmShort(note.reminderAtMillis)
                        } else "అలారం"
                        Text(
                            text = alarmTxt,
                            color = if (note.hasActiveReminder) Color(0xFFEF4444) else palette.textPrimary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        if (note.hasActiveReminder) {
                            Spacer(modifier = Modifier.width(5.dp))
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "అలారం రద్దు",
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(14.dp).clickable { onSetReminder(null, 0) }
                            )
                        }
                    }
                }
            }

            // Smooth Expandable Color Swatch Bar (Opens ONLY when arrow is clicked!)
            AnimatedVisibility(
                visible = showColorDropdown,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                LazyRow(
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(NoteCardColor.entries) { colorOpt ->
                        val swatch = cardStyleFor(SwechhaThemeMode.VIBRANT_PASTEL, colorOpt).bgEnd
                        val selected = note.cardColor == colorOpt
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) palette.surface else Color.Transparent)
                                .border(if (selected) 2.dp else 1.dp, if (selected) palette.accent else palette.surfaceBorder, RoundedCornerShape(999.dp))
                                .clickable {
                                    onChangeCardColor(colorOpt)
                                    showColorDropdown = false
                                }
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(swatch))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(colorOpt.labelTe, color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Brief Description Section (Edit -> Auto-updates Points & Calculations!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(str.briefDescTitle, color = palette.textSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                if (!isEditingBrief) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.accent.copy(alpha = 0.12f))
                            .clickable {
                                editTitleText = note.title
                                editBriefText = note.briefDescription
                                isEditingBrief = true
                            }
                            .padding(horizontal = 9.dp, vertical = 3.5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, tint = palette.accent, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ఎడిట్", color = palette.accent, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (isEditingBrief) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.surface,
                    border = BorderStroke(1.2.dp, palette.accent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        OutlinedTextField(
                            value = editTitleText,
                            onValueChange = { editTitleText = it },
                            label = { Text("టైటిల్ (తెలుగు / English)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editBriefText,
                            onValueChange = { editBriefText = it },
                            label = { Text("సారాంశం (సేవ్ చేయగానే కింద పాయింట్లు మారతాయి)") },
                            minLines = 4,
                            maxLines = 10,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { isEditingBrief = false },
                                enabled = !isAnalyzing,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(11.dp)
                            ) { Text("రద్దు", fontWeight = FontWeight.Bold) }
                            Button(
                                onClick = {
                                    onUpdateBriefAndTitle(editTitleText, editBriefText) {
                                        isEditingBrief = false
                                    }
                                },
                                enabled = !isAnalyzing,
                                modifier = Modifier.weight(1.3f),
                                shape = RoundedCornerShape(11.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                            ) {
                                if (isAnalyzing) {
                                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("అప్‌డేట్...", fontWeight = FontWeight.ExtraBold)
                                } else {
                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("సేవ్ చేయి", fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(15.dp))
                        .background(palette.briefBg)
                        .border(1.dp, palette.briefBorder, RoundedCornerShape(15.dp))
                        .clickable {
                            editTitleText = note.title
                            editBriefText = note.briefDescription
                            isEditingBrief = true
                        }
                        .padding(12.dp)
                ) {
                    Text(
                        text = note.briefDescription,
                        color = palette.briefText,
                        fontSize = 13.8.sp,
                        lineHeight = 21.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Color-Coded Points Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("✨ పాయింట్లు", color = palette.textSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.accent.copy(alpha = 0.12f))
                        .clickable { showAddPointDialog = true }
                        .padding(horizontal = 9.dp, vertical = 3.5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = palette.accent, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(2.dp))
                    Text("పాయింట్", color = palette.accent, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }
            }

            Spacer(modifier = Modifier.height(7.dp))

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                note.points.forEach { pt ->
                    val pStyle = pointStyleFor(palette.isDark, pt.color)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(13.dp))
                            .background(pStyle.bg)
                            .clickable { onTogglePoint(pt.id) }
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.width(4.dp).height(26.dp).clip(RoundedCornerShape(99.dp)).background(pStyle.accent))
                        Spacer(modifier = Modifier.width(9.dp))
                        Icon(
                            if (pt.isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = pStyle.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(9.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pt.text,
                                color = pStyle.text.copy(alpha = if (pt.isDone) 0.55f else 1f),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = if (pt.isDone) TextDecoration.LineThrough else TextDecoration.None
                            )
                        }
                        if (pt.tag.isNotBlank() && pt.tag != "పాయింట్") {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(pt.tag, color = pStyle.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Compact Smart Calculator Strip / Mini Card (No bulky empty box!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (note.hasCalculations) "🧮 లెక్కలు • మొత్తం ₹${GeminiNoteAnalyzer.formatAmount(note.totalAmount)}" else "🧮 లెక్కలు",
                    color = palette.textSecondary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.accent.copy(alpha = 0.12f))
                        .clickable { showAddCalcDialog = true }
                        .padding(horizontal = 9.dp, vertical = 3.5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = palette.accent, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(2.dp))
                    Text("లెక్క", color = palette.accent, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }
            }

            if (note.calculations.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF0F172A))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    note.calculations.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(item.label, color = Color(0xFFE2E8F0), fontSize = 12.5.sp, modifier = Modifier.weight(1f))
                            Text("₹${GeminiNoteAnalyzer.formatAmount(item.amount)}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Remove",
                                tint = Color(0xFF64748B),
                                modifier = Modifier.size(15.dp).clickable { onRemoveCalcItem(item.id) }
                            )
                        }
                    }
                    HorizontalDivider(color = Color(0xFF334155), modifier = Modifier.padding(vertical = 6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(str.totalLabel, color = Color(0xFF34D399), fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                        Text("₹ ${GeminiNoteAnalyzer.formatAmount(note.totalAmount)}", color = Color(0xFF34D399), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showClockDialog) {
        ClockAlarmDialog(
            initialMillis = note.reminderAtMillis,
            initialRepeatMinutes = note.reminderRepeatMinutes,
            onDismiss = { showClockDialog = false },
            onConfirm = { millis, repeatMin -> onSetReminder(millis, repeatMin); showClockDialog = false }
        )
    }

    if (showAddPointDialog) {
        AddPointDialog(
            onDismiss = { showAddPointDialog = false },
            onAdd = { text, tag -> onAddManualPoint(text, tag); showAddPointDialog = false }
        )
    }

    if (showAddCalcDialog) {
        AddCalcItemDialog(
            onDismiss = { showAddCalcDialog = false },
            onAdd = { label, amt -> onAddCalcItem(label, amt); showAddCalcDialog = false }
        )
    }
}

@Composable
private fun AddPointDialog(onDismiss: () -> Unit, onAdd: (String, String) -> Unit) {
    var text by remember { mutableStateOf("") }
    var tag by remember { mutableStateOf("పాయింట్") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🎨 కొత్త పాయింట్", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("పాయింట్ వివరం (తెలుగు / English)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = tag, onValueChange = { tag = it }, label = { Text("ట్యాగ్ (ఉదా: పని, ఖర్చు, కాల్)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { TextButton(onClick = { if (text.isNotBlank()) onAdd(text, tag) }) { Text("జోడించు", fontWeight = FontWeight.ExtraBold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("రద్దు") } }
    )
}

@Composable
private fun AddCalcItemDialog(onDismiss: () -> Unit, onAdd: (String, Double) -> Unit) {
    var label by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🧮 కొత్త లెక్క", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("వివరం (ఉదా: పాలు, ఆటో చార్జీ)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = amountText, onValueChange = { amountText = it }, label = { Text("మొత్తం (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val amt = amountText.trim().toDoubleOrNull()
                if (label.isNotBlank() && amt != null) onAdd(label, amt)
            }) { Text("జోడించు", fontWeight = FontWeight.ExtraBold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("రద్దు") } }
    )
}

private fun formatDateCompact(millis: Long): String {
    val sdf = SimpleDateFormat("dd MMM, h:mm a", Locale.getDefault())
    return sdf.format(Date(millis))
}

private fun formatAlarmShort(millis: Long): String {
    val sdf = SimpleDateFormat("dd MMM, h:mm a", Locale.getDefault())
    return sdf.format(Date(millis))
}