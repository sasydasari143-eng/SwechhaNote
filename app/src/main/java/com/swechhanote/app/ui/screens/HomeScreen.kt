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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swechhanote.app.ai.GeminiNoteAnalyzer
import com.swechhanote.app.model.AppSettings
import com.swechhanote.app.model.CloudUserState
import com.swechhanote.app.model.SmartNote
import com.swechhanote.app.model.SwechhaThemeMode
import com.swechhanote.app.ui.i18n.LocalAppStrings
import com.swechhanote.app.ui.theme.LocalSwechhaPalette
import com.swechhanote.app.ui.theme.brush
import com.swechhanote.app.ui.theme.cardStyleFor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    notes: List<SmartNote>,
    settings: AppSettings,
    cloudUser: CloudUserState,
    searchQuery: String,
    selectedCategory: String,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (String) -> Unit,
    onCycleTheme: () -> Unit,
    onOpenCloudLogin: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNote: (SmartNote) -> Unit,
    onStartNewNote: () -> Unit
) {
    val palette = LocalSwechhaPalette.current
    val str = LocalAppStrings.current
    var showSearchBox by remember { mutableStateOf(false) }

    val categories = listOf(str.allCategory) + notes.map { it.category }.distinct()
    val effectiveCat = if (selectedCategory == "అన్నీ" || selectedCategory == "All") str.allCategory else selectedCategory

    val filteredNotes = notes.filter { note ->
        val matchesCat = effectiveCat == str.allCategory || note.category == effectiveCat
        val matchesQuery = searchQuery.isBlank() ||
            note.title.contains(searchQuery, ignoreCase = true) ||
            note.briefDescription.contains(searchQuery, ignoreCase = true) ||
            note.points.any { it.text.contains(searchQuery, ignoreCase = true) }
        matchesCat && matchesQuery
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Clean Top App Bar with compact Search Icon
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val iconEmoji = when (settings.themeMode) {
                        SwechhaThemeMode.VIBRANT_PASTEL -> "✨"
                        SwechhaThemeMode.DARK_NEON -> "⚡"
                        SwechhaThemeMode.CLEAN_DIARY -> "📘"
                    }
                    Text(
                        text = "$iconEmoji ${str.appName}",
                        color = palette.textPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .clickable(onClick = onOpenCloudLogin)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (cloudUser.isSignedIn) Color(0xFF10B981) else Color(0xFFF59E0B))
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (cloudUser.isSignedIn) {
                                "${str.cloudSyncOn} • ${cloudUser.email ?: ""}"
                            } else {
                                str.cloudLoginPrompt
                            },
                            color = if (cloudUser.isSignedIn) Color(0xFF10B981) else palette.textSecondary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        modifier = Modifier
                            .size(36.dp)
                            .clickable {
                                if (showSearchBox) {
                                    onSearchChange("")
                                    showSearchBox = false
                                } else {
                                    showSearchBox = true
                                }
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = if (showSearchBox || searchQuery.isNotBlank()) palette.accent.copy(alpha = 0.16f) else palette.surface,
                        border = BorderStroke(1.dp, if (showSearchBox) palette.accent else palette.surfaceBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (showSearchBox) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = "వెతకండి",
                                tint = if (showSearchBox) palette.accent else palette.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(36.dp)
                            .clickable(onClick = onOpenCloudLogin),
                        shape = RoundedCornerShape(12.dp),
                        color = if (cloudUser.isSignedIn) Color(0x1F10B981) else palette.surface,
                        border = BorderStroke(
                            1.dp,
                            if (cloudUser.isSignedIn) Color(0xFF10B981) else palette.surfaceBorder
                        )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (cloudUser.isSignedIn) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                contentDescription = "Cloud",
                                tint = if (cloudUser.isSignedIn) Color(0xFF10B981) else palette.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(36.dp)
                            .clickable(onClick = onCycleTheme),
                        shape = RoundedCornerShape(12.dp),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.surfaceBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = "Theme",
                                tint = palette.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(36.dp)
                            .clickable(onClick = onOpenSettings),
                        shape = RoundedCornerShape(12.dp),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.surfaceBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Settings",
                                tint = palette.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Expandable Search Bar (hidden by default; opens only when search icon tapped!)
            AnimatedVisibility(
                visible = showSearchBox,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("వెతకండి...", fontSize = 13.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear",
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { onSearchChange("") }
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                items(categories) { cat ->
                    val isSelected = cat == effectiveCat
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (isSelected) palette.chipActiveBg else palette.chipInactiveBg)
                            .border(
                                width = 1.dp,
                                color = if (isSelected && palette.isDark) palette.accent else palette.surfaceBorder,
                                shape = RoundedCornerShape(999.dp)
                            )
                            .clickable { onCategorySelect(cat) }
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = cat,
                            color = if (isSelected) palette.chipActiveText else palette.chipInactiveText,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (filteredNotes.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "📝", fontSize = 40.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = str.noNotesTitle, color = palette.textPrimary, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                        Text(text = "కింద ఉన్న ✏️ నొక్కి కొత్త నోట్ రాయండి", color = palette.textSecondary, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            } else {
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(2),
                    contentPadding = PaddingValues(start = 15.dp, end = 15.dp, top = 2.dp, bottom = 78.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalItemSpacing = 10.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    items(filteredNotes, key = { it.id }) { note ->
                        NoteGridCard(
                            note = note,
                            themeMode = settings.themeMode,
                            pointsSuffix = str.pointsSuffix,
                            onClick = { onOpenNote(note) }
                        )
                    }
                }
            }
        }

        // Small, Clean, Simple Floating Action Icon Button (No giant voice bar!)
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 14.dp)
                .size(52.dp)
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    ambientColor = palette.micGradient.first(),
                    spotColor = palette.micGradient.last()
                )
                .clip(CircleShape)
                .background(Brush.linearGradient(palette.micGradient))
                .clickable(onClick = onStartNewNote),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "కొత్త నోట్",
                tint = Color.White,
                modifier = Modifier.size(23.dp)
            )
        }
    }
}

@Composable
private fun NoteGridCard(
    note: SmartNote,
    themeMode: SwechhaThemeMode,
    pointsSuffix: String,
    onClick: () -> Unit
) {
    val style = cardStyleFor(themeMode, note.cardColor)
    val shape = RoundedCornerShape(18.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(style.brush())
            .border(
                width = if (themeMode == SwechhaThemeMode.DARK_NEON) 1.5.dp else 1.dp,
                color = style.borderColor,
                shape = shape
            )
            .clickable(onClick = onClick)
    ) {
        if (style.topAccentColor != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(style.topAccentColor)
            )
        }

        Column(modifier = Modifier.padding(11.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(7.dp))
                    .background(style.pillBg)
                    .padding(horizontal = 6.dp, vertical = 2.5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "📅 ${formatDateAndTimeShort(note.updatedAtMillis)}",
                    color = style.pillText,
                    fontSize = 9.3.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (note.poweredByGemini) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "Gemini AI",
                        tint = style.pillText,
                        modifier = Modifier.size(10.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            Text(
                text = "${note.categoryEmoji} ${note.title}",
                color = style.titleColor,
                fontSize = 13.8.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 18.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            if (note.points.isNotEmpty()) {
                note.points.take(3).forEach { pt ->
                    Text(
                        text = "• ${pt.text}",
                        color = style.bodyColor,
                        fontSize = 11.2.sp,
                        lineHeight = 15.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
            } else {
                Text(
                    text = note.briefDescription,
                    color = style.bodyColor,
                    fontSize = 11.2.sp,
                    lineHeight = 15.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (note.hasActiveReminder && note.reminderAtMillis != null) {
                Spacer(modifier = Modifier.height(5.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0xFFEF4444).copy(alpha = 0.14f))
                        .padding(horizontal = 6.dp, vertical = 2.5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = if (themeMode == SwechhaThemeMode.DARK_NEON) Color(0xFFFCA5A5) else Color(0xFFB91C1C),
                        modifier = Modifier.size(10.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    val rep = note.repeatBadgeTe()
                    val remTxt = if (rep.isNotBlank()) "🔁 $rep" else "⏰ ${formatDateAndTimeShort(note.reminderAtMillis)}"
                    Text(
                        text = remTxt,
                        color = if (themeMode == SwechhaThemeMode.DARK_NEON) Color(0xFFFCA5A5) else Color(0xFFB91C1C),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(7.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(style.pillBg)
                        .padding(horizontal = 6.dp, vertical = 2.5.dp)
                ) {
                    Text(
                        text = if (note.hasCalculations) {
                            "🧮 ₹${GeminiNoteAnalyzer.formatAmount(note.totalAmount)}"
                        } else {
                            "${note.points.size} $pointsSuffix"
                        },
                        color = style.pillText,
                        fontSize = 9.8.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                if (note.updatedByDevice.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .padding(start = 4.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFFBE185D))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "👤 ${note.updatedByDevice}",
                            color = Color.White,
                            fontSize = 9.2.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

fun formatDateAndTimeShort(millis: Long): String {
    val sdf = SimpleDateFormat("dd MMM • h:mm a", Locale.getDefault())
    return sdf.format(Date(millis))
}