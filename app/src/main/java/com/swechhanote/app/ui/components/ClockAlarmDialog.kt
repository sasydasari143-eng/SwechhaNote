package com.swechhanote.app.ui.components

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.swechhanote.app.model.AppUpdateInfo
import com.swechhanote.app.ui.i18n.LocalAppStrings
import com.swechhanote.app.ui.theme.LocalSwechhaPalette
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClockAlarmDialog(
    initialMillis: Long?,
    initialRepeatMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (triggerAtMillis: Long, repeatMinutes: Int) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalSwechhaPalette.current
    val str = LocalAppStrings.current

    val initialCal = remember(initialMillis) {
        Calendar.getInstance().apply {
            if (initialMillis != null && initialMillis > System.currentTimeMillis()) {
                timeInMillis = initialMillis
            } else {
                add(Calendar.MINUTE, 15)
            }
        }
    }

    val timeState = rememberTimePickerState(
        initialHour = initialCal.get(Calendar.HOUR_OF_DAY),
        initialMinute = initialCal.get(Calendar.MINUTE),
        is24Hour = false
    )

    var selectedDayOffset by remember { mutableIntStateOf(0) } // 0=Today, 1=Tomorrow, -1=Custom
    var customCal by remember { mutableStateOf(initialCal) }
    var repeatMinutes by remember { mutableIntStateOf(initialRepeatMinutes) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(28.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.surfaceBorder),
            shadowElevation = 18.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = str.setAlarmTitle,
                        color = palette.textPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "✕",
                        color = palette.textSecondary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }

                // Real Interactive Material 3 Analog Clock Dial
                TimePicker(state = timeState)

                // Date Selector Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DateTabBtn(str.todayLabel, selectedDayOffset == 0, Modifier.weight(1f)) {
                        selectedDayOffset = 0
                    }
                    DateTabBtn(str.tomorrowLabel, selectedDayOffset == 1, Modifier.weight(1f)) {
                        selectedDayOffset = 1
                    }
                    val customLabel = if (selectedDayOffset == -1) {
                        SimpleDateFormat("dd MMM", Locale.getDefault()).format(customCal.time)
                    } else str.pickDateLabel
                    DateTabBtn(customLabel, selectedDayOffset == -1, Modifier.weight(1f)) {
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                customCal = Calendar.getInstance().apply {
                                    set(Calendar.YEAR, y)
                                    set(Calendar.MONTH, m)
                                    set(Calendar.DAY_OF_MONTH, d)
                                }
                                selectedDayOffset = -1
                            },
                            customCal.get(Calendar.YEAR),
                            customCal.get(Calendar.MONTH),
                            customCal.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    }
                }

                // Repeat Interval Suggestions
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(
                        text = str.repeatSuggestionsTitle,
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        RepeatChip(str.repeatOnce, repeatMinutes == 0, Modifier.weight(1f)) { repeatMinutes = 0 }
                        RepeatChip(str.repeat1Min, repeatMinutes == 1, Modifier.weight(1f)) { repeatMinutes = 1 }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        RepeatChip(str.repeat15Min, repeatMinutes == 15, Modifier.weight(1f)) { repeatMinutes = 15 }
                        RepeatChip(str.repeat1Hr, repeatMinutes == 60, Modifier.weight(1f)) { repeatMinutes = 60 }
                    }
                    RepeatChip(str.repeatDaily, repeatMinutes == 1440, Modifier.fillMaxWidth()) { repeatMinutes = 1440 }
                }

                // Confirm Alarm Button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.linearGradient(palette.micGradient))
                        .clickable {
                            val target = Calendar.getInstance().apply {
                                when (selectedDayOffset) {
                                    0 -> Unit
                                    1 -> add(Calendar.DAY_OF_YEAR, 1)
                                    else -> {
                                        set(Calendar.YEAR, customCal.get(Calendar.YEAR))
                                        set(Calendar.MONTH, customCal.get(Calendar.MONTH))
                                        set(Calendar.DAY_OF_MONTH, customCal.get(Calendar.DAY_OF_MONTH))
                                    }
                                }
                                set(Calendar.HOUR_OF_DAY, timeState.hour)
                                set(Calendar.MINUTE, timeState.minute)
                                set(Calendar.SECOND, 0)
                                set(Calendar.MILLISECOND, 0)
                                if (timeInMillis <= System.currentTimeMillis()) {
                                    if (repeatMinutes > 0) {
                                        timeInMillis = System.currentTimeMillis() + repeatMinutes * 60_000L
                                    } else {
                                        add(Calendar.DAY_OF_YEAR, 1)
                                    }
                                }
                            }
                            onConfirm(target.timeInMillis, repeatMinutes)
                        }
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = str.saveAlarmSyncBtn,
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun DateTabBtn(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val palette = LocalSwechhaPalette.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) palette.accent else palette.background)
            .border(1.dp, if (selected) palette.accent else palette.surfaceBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else palette.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun RepeatChip(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val palette = LocalSwechhaPalette.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) Color(0x1FEF4444) else palette.background)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) Color(0xFFEF4444) else palette.surfaceBorder,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (selected) "$label ✓" else label,
            color = if (selected) Color(0xFFDC2626) else palette.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
fun UserNamePromptDialog(
    initialName: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val str = LocalAppStrings.current
    var name by remember { mutableStateOf(initialName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(str.userNameDialogTitle, fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(str.userNameDialogBody, fontSize = 13.sp, lineHeight = 19.sp)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text(str.userNamePlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onSave(name.trim()) },
                enabled = name.isNotBlank()
            ) {
                Text(str.saveLabel, fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(str.cancelLabel)
            }
        }
    )
}

@Composable
fun AppUpdatePopupDialog(
    updateInfo: AppUpdateInfo,
    downloadProgress: Float?,
    onDownloadAndInstall: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalSwechhaPalette.current
    val str = LocalAppStrings.current
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val maxDialogHeight = (screenHeightDp * 0.85f).dp
    val notesScrollState = rememberScrollState()

    Dialog(onDismissRequest = { if (downloadProgress == null) onDismiss() }) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxDialogHeight),
            shape = RoundedCornerShape(26.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.surfaceBorder)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.linearGradient(palette.micGradient))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "v${updateInfo.latestVersion}",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = str.updateReadyTitle,
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.background)
                        .border(1.dp, palette.surfaceBorder, RoundedCornerShape(14.dp))
                ) {
                    Text(
                        text = updateInfo.releaseNotes,
                        color = palette.textPrimary,
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(notesScrollState)
                            .padding(12.dp)
                    )
                    if (notesScrollState.canScrollForward) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(28.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, palette.background)
                                    )
                                )
                        )
                    }
                }

                if (downloadProgress != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "${str.downloadingApk} ${(downloadProgress * 100).toInt()}%",
                            color = palette.accent,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        LinearProgressIndicator(
                            progress = { downloadProgress },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Button(
                    onClick = onDownloadAndInstall,
                    enabled = downloadProgress == null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) {
                    Text(str.downloadInstallBtn, fontWeight = FontWeight.ExtraBold)
                }

                if (downloadProgress == null) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(str.laterBtn, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}