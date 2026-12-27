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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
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
    isAudioMode: Boolean,
    transcript: String,
    rmsLevel: Float,
    errorMessage: String?,
    isAnalyzing: Boolean,
    hasGeminiApiKey: Boolean,
    voiceLanguage: String,
    onSwitchAudioMode: (Boolean) -> Unit,
    onLanguageChange: (String) -> Unit,
    onTranscriptEdit: (String) -> Unit,
    onReleaseMicForGboard: () -> Unit,
    onOpenGoogleVoiceDialog: () -> Unit,
    onStopAndAnalyze: () -> Unit,
    onClose: () -> Unit
) {
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var wavePhase by remember { mutableStateOf(0f) }
    // Local synchronous state avoids Compose StateFlow async lag that breaks Gboard Voice Typing & Telugu IME
    var localTranscript by remember { mutableStateOf(transcript) }

    LaunchedEffect(transcript) {
        if (transcript != localTranscript) {
            localTranscript = transcript
        }
    }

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
        targetValue = if (isListening) 1.15f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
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
            .imePadding()
    ) {
        // Header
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

            // Continuous Live Recording Badge (Never says Paused!)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0x38EF4444))
                    .border(1.dp, Color(0xFFEF4444), RoundedCornerShape(999.dp))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEF4444))
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isAnalyzing) "AI అనలైజ్..." else "వింటూనే ఉంది (ఆగదు)",
                    color = Color(0xFFFCA5A5),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // Language + Mode Selector Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                ModeChip("తెలుగు", voiceLanguage == "te-IN") { onLanguageChange("te-IN") }
                ModeChip("English", voiceLanguage == "en-IN") { onLanguageChange("en-IN") }
            }

            if (hasGeminiApiKey) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ModeChip("🎙️ లైవ్", !isAudioMode) { onSwitchAudioMode(false) }
                    ModeChip("🎧 ఆడియో", isAudioMode) { onSwitchAudioMode(true) }
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(20.dp))

            // Animated Waveform
            Row(
                modifier = Modifier.height(54.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0 until 10) {
                    val dynamicFactor = if (isListening) {
                        val wave = abs(sin((wavePhase + i * 0.65f).toDouble())).toFloat()
                        (0.25f + wave * 0.55f + rmsLevel * 0.35f).coerceIn(0.2f, 1f)
                    } else 0.22f
                    Box(
                        modifier = Modifier
                            .width(6.dp)
                            .height((52 * dynamicFactor).dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFF67E8F9), Color(0xFFA78BFA), Color(0xFFF472B6))))
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Big Pulsing Live Mic Orb (tapping it does NOT pause — stays listening until Stop!)
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(124.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(Color(0xFF8B5CF6).copy(alpha = 0.18f))
                )
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .scale(pulseScale * 0.96f)
                        .clip(CircleShape)
                        .background(Color(0xFFEC4899).copy(alpha = 0.26f))
                )
                Box(
                    modifier = Modifier
                        .size(82.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Color(0xFFEC4899), Color(0xFF8B5CF6)))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = "Recording",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val mm = elapsedSeconds / 60
            val ss = elapsedSeconds % 60
            Text(
                text = String.format("%02d:%02d", mm, ss),
                color = Color(0xFFE0E7FF),
                fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.5.sp
            )

            Text(
                text = if (isAudioMode) {
                    "🎧 నాన్‌స్టాప్ ఆడియో రికార్డింగ్ (జీరో బ్రేక్ • జీరో బీప్) — మీరు ఆపు నొక్కగానే Gemini AI రాస్తుంది"
                } else {
                    "🔇 సైలెంట్ కంటిన్యూస్ రికార్డింగ్ — మీరు కింద ‘ఆపు’ నొక్కేదాకా వింటూనే ఉంటుంది"
                },
                color = Color(0xFFBAE6FD),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp)
            )

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = errorMessage, color = Color(0xFFFDE68A), fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Live Editable Transcript Box
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.White.copy(alpha = 0.09f))
                    .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(22.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = if (isAudioMode) "🎧 నాన్‌స్టాప్ ఆడియో మోడ్ (అదనపు గమనిక ఇక్కడ టైప్ చేయవచ్చు)" else "✨ లైవ్ ట్రాన్స్‌క్రిప్ట్ (ఆపు నొక్కాక కూడా ఎడిట్ చేయవచ్చు)",
                    color = Color(0xFF67E8F9),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = localTranscript,
                    onValueChange = { updated ->
                        localTranscript = updated
                        onTranscriptEdit(updated)
                    },
                    placeholder = {
                        Text(
                            text = if (isAudioMode) {
                                "మీరు స్వేచ్ఛగా ఎంతసేపైనా మాట్లాడండి... పూర్తి అయ్యాక కింద ‘ఆపు & AI నోట్’ నొక్కండి."
                            } else {
                                "మీరు మాట్లాడే మాటలు ఇక్కడ కనిపిస్తాయి... లేదా ఇక్కడ నొక్కి Gboard మైక్‌తో తెలుగు/English లో మాట్లాడండి!"
                            },
                            color = Color(0xFFCBD5E1).copy(alpha = 0.75f),
                            fontSize = 13.5.sp
                        )
                    },
                    textStyle = TextStyle(
                        color = Color.White,
                        fontSize = 15.sp,
                        lineHeight = 23.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = Color(0xFF67E8F9),
                        focusedBorderColor = Color(0xFF67E8F9),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.25f)
                    ),
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focusState ->
                            if (focusState.isFocused && isListening) {
                                // Hand over the Android mic immediately so Gboard Voice Typing works without conflict!
                                onReleaseMicForGboard()
                            }
                        }
                )
            }

            if (!isAudioMode) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isAnalyzing, onClick = onOpenGoogleVoiceDialog),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                ) {
                    Text(
                        text = "🎙️ Google వాయిస్ పాప్-అప్ ద్వారా మాట్లాడండి (అదనపు ఆప్షన్)",
                        color = Color(0xFFE0E7FF),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // SINGLE CLEAR STOP & AI ANALYZE BUTTON (NO PAUSE BUTTON!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .height(58.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.linearGradient(listOf(Color(0xFFEF4444), Color(0xFFEC4899), Color(0xFF6366F1))))
                .clickable(enabled = !isAnalyzing && (isAudioMode || transcript.isNotBlank() || isListening), onClick = onStopAndAnalyze),
            contentAlignment = Alignment.Center
        ) {
            if (isAnalyzing) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("✨ AI నోట్ తయారు చేస్తోంది...", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Stop, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("⏹️ ఆపు & AI నోట్ తయారు చేయి", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun ModeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) Color(0xFF6366F1) else Color.White.copy(alpha = 0.1f))
            .border(1.dp, if (selected) Color(0xFFA5B4FC) else Color.White.copy(alpha = 0.2f), RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 5.dp)
    ) {
        Text(text = label, color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
    }
}