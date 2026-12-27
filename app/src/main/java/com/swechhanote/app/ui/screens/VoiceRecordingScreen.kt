package com.swechhanote.app.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun VoiceRecordingScreen(
    isListening: Boolean,
    transcript: String,
    rmsLevel: Float,
    errorMessage: String?,
    isAnalyzing: Boolean,
    hasGeminiApiKey: Boolean,
    voiceLanguage: String,
    onLanguageChange: (String) -> Unit,
    onTranscriptEdit: (String) -> Unit,
    onToggleListening: () -> Unit,
    onAnalyzeAndSave: () -> Unit,
    onClose: () -> Unit
) {
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var wavePhase by remember { mutableStateOf(0f) }

    LaunchedEffect(isListening) {
        while (isListening) {
            delay(1000L)
            elapsedSeconds++
        }
    }

    LaunchedEffect(isListening) {
        while (isListening) {
            delay(90L)
            wavePhase += 0.55f
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "micPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isListening) 1.14f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val bgBrush = Brush.verticalGradient(
        listOf(Color(0xFF1E1B4B), Color(0xFF312E81), Color(0xFF0F172A))
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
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
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onClose)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "వెనక్కి",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "స్వేచ్ఛ నోట్",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (isListening) Color(0x33EF4444) else Color(0x22FFFFFF))
                    .border(
                        1.dp,
                        if (isListening) Color(0xFFEF4444) else Color(0x44FFFFFF),
                        RoundedCornerShape(999.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (isListening) Color(0xFFEF4444) else Color(0xFF94A3B8))
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isListening) "రికార్డ్ అవుతోంది" else "పాజ్‌లో ఉంది",
                    color = if (isListening) Color(0xFFFCA5A5) else Color(0xFFE2E8F0),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LangChip("తెలుగు", voiceLanguage == "te-IN") { onLanguageChange("te-IN") }
                LangChip("English", voiceLanguage == "en-IN") { onLanguageChange("en-IN") }
            }

            Text(
                text = if (hasGeminiApiKey) "✨ Google Gemini AI" else "⚡ లోకల్ AI",
                color = Color(0xFF67E8F9),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier.height(54.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0 until 10) {
                    val dynamicFactor = if (isListening) {
                        val wave = abs(sin((wavePhase + i * 0.65f).toDouble())).toFloat()
                        (0.25f + wave * 0.55f + rmsLevel * 0.35f).coerceIn(0.2f, 1f)
                    } else {
                        0.22f
                    }
                    Box(
                        modifier = Modifier
                            .width(6.dp)
                            .height((52 * dynamicFactor).dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF67E8F9), Color(0xFFA78BFA), Color(0xFFF472B6))
                                )
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.clickable(enabled = !isAnalyzing, onClick = onToggleListening)
            ) {
                Box(
                    modifier = Modifier
                        .size(124.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(Color(0xFF8B5CF6).copy(alpha = 0.16f))
                )
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .scale(pulseScale * 0.96f)
                        .clip(CircleShape)
                        .background(Color(0xFFEC4899).copy(alpha = 0.24f))
                )
                Box(
                    modifier = Modifier
                        .size(82.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Color(0xFFEC4899), Color(0xFF8B5CF6)))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Rounded.Mic else Icons.Rounded.PlayArrow,
                        contentDescription = "మైక్",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val mm = elapsedSeconds / 60
            val ss = elapsedSeconds % 60
            Text(
                text = String.format("%02d:%02d", mm, ss),
                color = Color(0xFFE0E7FF),
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.5.sp
            )

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorMessage,
                    color = Color(0xFFFDE68A),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.White.copy(alpha = 0.09f))
                    .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(22.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = "✨ లైవ్ తెలుగు / ఇంగ్లీష్ ట్రాన్స్‌క్రిప్ట్ (ఎడిట్ కూడా చేయవచ్చు)",
                    color = Color(0xFF67E8F9),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (transcript.isEmpty()) {
                        Text(
                            text = "మీరు మాట్లాడే మాటలు ఇక్కడ కనిపిస్తాయి...\nఉదా: \"ఈరోజు పాలు 60, కూరగాయలు 240, పెట్రోల్ 500 ఖర్చయింది. సాయంత్రం రవికి కాల్ చేయాలి\"",
                            color = Color(0xFFCBD5E1).copy(alpha = 0.72f),
                            fontSize = 14.sp,
                            lineHeight = 22.sp
                        )
                    }
                    BasicTextField(
                        value = transcript,
                        onValueChange = onTranscriptEdit,
                        textStyle = TextStyle(
                            color = Color.White,
                            fontSize = 15.sp,
                            lineHeight = 24.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        cursorBrush = SolidColor(Color(0xFF67E8F9)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(128.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            onTranscriptEdit("ఈరోజు మార్కెట్‌లో పాలు 60 రూపాయలు, కూరగాయలు 240, పెట్రోల్ 500 ఖర్చయింది. సాయంత్రం 6 గంటలకు రవికి కాల్ చేయాలి, రేపు ఉదయం బైక్ సర్వీసింగ్ ఇవ్వాలి.")
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    Text(
                        text = "🧪 డెమో 1: ఖర్చులు & పనులు",
                        color = Color(0xFFE0E7FF),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            onTranscriptEdit("ఆఫీస్ ట్రిప్ కోసం ఫ్లైట్ టికెట్ 4500, హోటల్ 3200, ఫుడ్ 1300 రూపాయలు. శుక్రవారం ఉదయం 10 గంటలకు క్లయింట్ ప్రెజెంటేషన్ సిద్ధం చేయాలి.")
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    Text(
                        text = "🧪 డెమో 2: ఆఫీస్ ట్రిప్",
                        color = Color(0xFFE0E7FF),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .clickable(enabled = !isAnalyzing, onClick = onToggleListening),
                shape = RoundedCornerShape(18.dp),
                color = Color.White.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Rounded.Pause else Icons.Rounded.Mic,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isListening) "పాజ్ చేయి" else "మళ్ళీ విను",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1.3f)
                    .height(54.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF22D3EE), Color(0xFF6366F1))))
                    .clickable(enabled = !isAnalyzing && transcript.isNotBlank(), onClick = onAnalyzeAndSave),
                contentAlignment = Alignment.Center
            ) {
                if (isAnalyzing) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "AI అనలైజ్ చేస్తోంది...",
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "ఆపు & AI అనలైజ్",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LangChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) Color(0xFF6366F1) else Color.White.copy(alpha = 0.1f))
            .border(1.dp, if (selected) Color(0xFFA5B4FC) else Color.White.copy(alpha = 0.2f), RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}