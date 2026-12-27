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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swechhanote.app.model.NoteCardColor
import com.swechhanote.app.model.SwechhaThemeMode
import com.swechhanote.app.ui.theme.LocalSwechhaPalette
import com.swechhanote.app.ui.theme.cardStyleFor

@Composable
fun ManualNoteScreen(
    isAnalyzing: Boolean,
    onSaveManual: (title: String, body: String, category: String, color: NoteCardColor) -> Unit,
    onAnalyzeWithAi: (fullText: String) -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalSwechhaPalette.current
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("రోజువారీ") }
    var cardColor by remember { mutableStateOf(NoteCardColor.YELLOW) }

    val categories = listOf("రోజువారీ", "షాపింగ్", "ఆఫీస్", "లెక్కలు", "వ్యక్తిగతం", "పనులు")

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
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "వెనక్కి",
                    tint = palette.textPrimary
                )
            }
            Text(
                text = "✍️ కొత్త నోట్ రాయండి",
                color = palette.textPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Card Color Picker
            Text("🎨 నోట్ రంగు ఎంచుకోండి", color = palette.textSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(NoteCardColor.entries) { colorOpt ->
                    val swatch = cardStyleFor(SwechhaThemeMode.VIBRANT_PASTEL, colorOpt).bgEnd
                    val selected = cardColor == colorOpt
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) palette.surface else Color.Transparent)
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) palette.accent else palette.surfaceBorder,
                                shape = RoundedCornerShape(999.dp)
                            )
                            .clickable { cardColor = colorOpt }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(swatch))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(colorOpt.labelTe, color = palette.textPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Category Chips
            Text("🏷️ కేటగిరీ", color = palette.textSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { cat ->
                    val selected = category == cat
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) palette.accent else palette.surface)
                            .border(1.dp, if (selected) palette.accent else palette.surfaceBorder, RoundedCornerShape(999.dp))
                            .clickable { category = cat }
                            .padding(horizontal = 13.dp, vertical = 6.dp)
                    ) {
                        Text(cat, color = if (selected) Color.White else palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Title & Body inputs
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.surfaceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("నోట్ టైటిల్ (ఉదా: సరుకుల లిస్ట్)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("వివరాలు రాయండి (ప్రతి లైన్ ఒక కలర్ పాయింట్ అవుతుంది)") },
                        placeholder = { Text("ఉదా:\nపాలు 60\nకూరగాయలు 240\nసాయంత్రం 6 కి రవికి కాల్") },
                        minLines = 7,
                        maxLines = 14,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // AI Format Option
            OutlinedButton(
                onClick = {
                    val combined = listOf(title.trim(), body.trim()).filter { it.isNotBlank() }.joinToString(". ")
                    if (combined.isNotBlank()) onAnalyzeWithAi(combined)
                },
                enabled = !isAnalyzing && (title.isNotBlank() || body.isNotBlank()),
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (isAnalyzing) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("AI అనలైజ్ చేస్తోంది...", fontWeight = FontWeight.ExtraBold)
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("✨ AI తో పాయింట్లు & లెక్కలుగా మార్చి సేవ్ చేయి", fontWeight = FontWeight.ExtraBold)
                }
            }

            // Direct Manual Save Button
            Button(
                onClick = {
                    val finalTitle = title.trim().ifBlank { body.trim().lines().firstOrNull()?.take(28) ?: "కొత్త నోట్" }
                    onSaveManual(finalTitle, body.trim(), category, cardColor)
                },
                enabled = !isAnalyzing && (title.isNotBlank() || body.isNotBlank()),
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("✅ మాన్యువల్ నోట్ సేవ్ చేయి", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}