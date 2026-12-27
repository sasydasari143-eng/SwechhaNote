package com.swechhanote.app.ui.screens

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
import androidx.compose.material.icons.rounded.AlarmAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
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
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun NoteDetailScreen(
    note: SmartNote,
    themeMode: SwechhaThemeMode,
    onBack: () -> Unit,
    onUpdateBriefAndTitle: (newTitle: String, newBrief: String) -> Unit,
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
    var showTranscript by remember { mutableStateOf(false) }

    var isEditingBrief by remember(note.id) { mutableStateOf(false) }
    var editTitleText by remember(note.id, note.title) { mutableStateOf(note.title) }
    var editBriefText by remember(note.id, note.briefDescription) { mutableStateOf(note.briefDescription) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onBack)
                    .padding(vertical = 4.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = str.backDesc, tint = palette.textPrimary, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(note.title, color = palette.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFFEF4444), Color(0xFFF97316))))
                        .clickable { showClockDialog = true },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.Alarm, contentDescription = "Alarm", tint = Color.White, modifier = Modifier.size(20.dp)) }

                Surface(
                    modifier = Modifier.size(38.dp).clickable(onClick = onShare),
                    shape = RoundedCornerShape(12.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.surfaceBorder)
                ) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Share, contentDescription = "Share", tint = palette.textPrimary, modifier = Modifier.size(18.dp)) } }

                Surface(
                    modifier = Modifier.size(38.dp).clickable(onClick = onDelete),
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0x1AEF4444),
                    border = BorderStroke(1.dp, Color(0x44EF4444))
                ) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = Color(0xFFEF4444), modifier = Modifier.size(19.dp)) } }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.surfaceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("📅 ${formatDateFull(note.createdAtMillis)}", color = palette.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        Box(modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(Color(0xFFBE185D)).padding(horizontal = 9.dp, vertical = 3.dp)) {
                            Text("👤 ${note.updatedByDevice.ifBlank { "యూజర్" }}", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    Text("🕒 అప్‌డేట్: ${formatDateFull(note.updatedAtMillis)}", color = palette.textPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (note.hasActiveReminder) Color(0x1AEF4444) else palette.surface,
                border = BorderStroke(1.dp, if (note.hasActiveReminder) Color(0xFFEF4444) else palette.surfaceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(if (note.hasActiveReminder) Icons.Rounded.NotificationsActive else Icons.Rounded.AlarmAdd, contentDescription = null, tint = if (note.hasActiveReminder) Color(0xFFEF4444) else palette.accent, modifier = Modifier.size(19.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            val rep = note.repeatBadgeTe()
                            Text(
                                text = if (note.hasActiveReminder && note.reminderAtMillis != null) {
                                    "⏰ ${formatDateFull(note.reminderAtMillis)}" + if (rep.isNotBlank()) " • 🔁 $rep" else ""
                                } else str.alarmTitle,
                                color = palette.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(palette.accent).clickable { showClockDialog = true }.padding(horizontal = 9.dp, vertical = 5.dp)) {
                                Text(str.openClockBtn, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            if (note.hasActiveReminder) {
                                Icon(Icons.Rounded.Close, contentDescription = "Cancel", tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp).clickable { onSetReminder(null, 0) })
                            }
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        item { QuickAlarmChip("⚡ ప్రతి 1 ని.", hot = note.reminderRepeatMinutes == 1) { onSetReminder(System.currentTimeMillis() + 60_000L, 1) } }
                        item { QuickAlarmChip("🔁 ప్రతి 15 ని.", hot = note.reminderRepeatMinutes == 15) { onSetReminder(System.currentTimeMillis() + 15 * 60_000L, 15) } }
                        item { QuickAlarmChip("+1 గంట", hot = false) { onSetReminder(System.currentTimeMillis() + 60 * 60_000L, 0) } }
                        item {
                            QuickAlarmChip("సాయంత్రం 6 PM", hot = false) {
                                val cal = Calendar.getInstance().apply {
                                    set(Calendar.HOUR_OF_DAY, 18); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
                                    if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
                                }
                                onSetReminder(cal.timeInMillis, 0)
                            }
                        }
                        item {
                            QuickAlarmChip("రేపు 9 AM", hot = false) {
                                val cal = Calendar.getInstance().apply {
                                    add(Calendar.DAY_OF_YEAR, 1); set(Calendar.HOUR_OF_DAY, 9); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
                                }
                                onSetReminder(cal.timeInMillis, 0)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                items(NoteCardColor.entries) { colorOpt ->
                    val swatch = cardStyleFor(SwechhaThemeMode.VIBRANT_PASTEL, colorOpt).bgEnd
                    val selected = note.cardColor == colorOpt
                    Row(
                        modifier = Modifier.clip(RoundedCornerShape(999.dp))
                            .background(if (selected) palette.surface else Color.Transparent)
                            .border(if (selected) 2.dp else 1.dp, if (selected) palette.accent else palette.surfaceBorder, RoundedCornerShape(999.dp))
                            .clickable { onChangeCardColor(colorOpt) }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(13.dp).clip(CircleShape).background(swatch))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(colorOpt.labelTe, color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // EDITABLE Brief Description (Telugu + English + Gboard Voice Typing!)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(str.briefDescTitle, color = palette.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                if (!isEditingBrief) {
                    Surface(
                        modifier = Modifier.clickable {
                            editTitleText = note.title
                            editBriefText = note.briefDescription
                            isEditingBrief = true
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = palette.accent.copy(alpha = 0.14f)
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = palette.accent, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("ఎడిట్ చేయి", color = palette.accent, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (isEditingBrief) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.surface,
                    border = BorderStroke(1.5.dp, palette.accent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = editTitleText,
                            onValueChange = { editTitleText = it },
                            label = { Text("నోట్ టైటిల్ (తెలుగు / English)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editBriefText,
                            onValueChange = { editBriefText = it },
                            label = { Text("బ్రీఫ్ డిస్క్రిప్షన్ (తెలుగు / English / Gboard మైక్)") },
                            minLines = 4,
                            maxLines = 10,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = { isEditingBrief = false }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                                Text("రద్దు", fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = {
                                    onUpdateBriefAndTitle(editTitleText, editBriefText)
                                    isEditingBrief = false
                                },
                                modifier = Modifier.weight(1.3f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("సేవ్ చేయి", fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.briefBg)
                        .border(1.dp, palette.briefBorder, RoundedCornerShape(18.dp))
                        .clickable {
                            editTitleText = note.title
                            editBriefText = note.briefDescription
                            isEditingBrief = true
                        }
                        .padding(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(note.briefDescription, color = palette.briefText, fontSize = 14.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium)
                        Text("✏️ తెలుగు లేదా English లో ఎడిట్ చేయడానికి ఇక్కడ నొక్కండి", color = palette.accent.copy(alpha = 0.85f), fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(modifier = Modifier.height(18.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(str.colorPointsTitle, color = palette.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                Surface(
                    modifier = Modifier.clickable { showAddPointDialog = true },
                    shape = RoundedCornerShape(999.dp),
                    color = palette.accent.copy(alpha = 0.14f)
                ) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = palette.accent, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("పాయింట్", color = palette.accent, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                note.points.forEach { pt ->
                    val pStyle = pointStyleFor(palette.isDark, pt.color)
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(pStyle.bg).clickable { onTogglePoint(pt.id) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.width(5.dp).height(54.dp).background(pStyle.accent))
                        Spacer(modifier = Modifier.width(10.dp))
                        Icon(if (pt.isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, contentDescription = null, tint = pStyle.accent, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f).padding(vertical = 10.dp, horizontal = 2.dp)) {
                            Text("[${pt.tag}]", color = pStyle.accent, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                            Text(
                                text = pt.text,
                                color = pStyle.text.copy(alpha = if (pt.isDone) 0.55f else 1f),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                textDecoration = if (pt.isDone) TextDecoration.LineThrough else TextDecoration.None
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(str.smartCalcTitle, color = palette.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                Surface(
                    modifier = Modifier.clickable { showAddCalcDialog = true },
                    shape = RoundedCornerShape(999.dp),
                    color = palette.accent.copy(alpha = 0.14f)
                ) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = palette.accent, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(str.addCalcBtn, color = palette.accent, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF0F172A)).border(1.dp, Color(0xFF1E293B), RoundedCornerShape(20.dp)).padding(16.dp)
            ) {
                if (note.calculations.isEmpty()) {
                    Text("ఈ నోట్‌లో లెక్కలు ఏవీ లేవు. '+ ${str.addCalcBtn}' నొక్కి జత చేయవచ్చు.", color = Color(0xFF94A3B8), fontSize = 12.5.sp, lineHeight = 18.sp)
                } else {
                    note.calculations.forEach { item ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(item.label, color = Color(0xFFE2E8F0), fontSize = 13.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                            Text("₹ ${GeminiNoteAnalyzer.formatAmount(item.amount)}", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = Color(0xFF64748B), modifier = Modifier.size(16.dp).clickable { onRemoveCalcItem(item.id) })
                        }
                    }
                    HorizontalDivider(color = Color(0xFF334155), modifier = Modifier.padding(vertical = 10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(str.totalLabel, color = Color(0xFF34D399), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                            if (note.calculationExpression.isNotBlank()) Text(note.calculationExpression, color = Color(0xFF94A3B8), fontSize = 11.sp)
                        }
                        Text("₹ ${GeminiNoteAnalyzer.formatAmount(note.totalAmount)}", color = Color(0xFF34D399), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            if (note.rawTranscript.isNotBlank()) {
                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable { showTranscript = !showTranscript },
                    shape = RoundedCornerShape(16.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.surfaceBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(if (showTranscript) "🎙️ అసలు వాయిస్ టెక్స్ట్ ▲" else "🎙️ అసలు వాయిస్ టెక్స్ట్ చూడండి ▼", color = palette.textSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        if (showTranscript) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("“${note.rawTranscript}”", color = palette.textPrimary, fontSize = 13.sp, lineHeight = 20.sp)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(28.dp))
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
        title = { Text("🎨 కొత్త పాయింట్ జోడించండి", fontWeight = FontWeight.ExtraBold) },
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
private fun QuickAlarmChip(label: String, hot: Boolean, onClick: () -> Unit) {
    val palette = LocalSwechhaPalette.current
    Box(
        modifier = Modifier.clip(RoundedCornerShape(10.dp))
            .background(if (hot) Color(0xFFEF4444) else palette.background)
            .border(1.dp, if (hot) Color(0xFFEF4444) else palette.surfaceBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp)
    ) { Text(label, color = if (hot) Color.White else palette.textPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold) }
}

@Composable
private fun AddCalcItemDialog(onDismiss: () -> Unit, onAdd: (String, Double) -> Unit) {
    var label by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🧮 కొత్త లెక్క జోడించండి", fontWeight = FontWeight.ExtraBold) },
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

private fun formatDateFull(millis: Long): String {
    val sdf = SimpleDateFormat("dd MMM yyyy, h:mm a", Locale.getDefault())
    return sdf.format(Date(millis))
}