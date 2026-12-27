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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swechhanote.app.model.CloudUserState
import com.swechhanote.app.ui.theme.LocalSwechhaPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CloudLoginScreen(
    cloudUser: CloudUserState,
    onSignIn: (String, String) -> Unit,
    onSignUp: (String, String) -> Unit,
    onResetPassword: (String) -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalSwechhaPalette.current
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isSignUpMode by remember { mutableStateOf(false) }
    var showPass by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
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
                text = "☁️ క్లౌడ్ సింక్ & ఫ్యామిలీ లాగిన్",
                color = palette.textPrimary,
                fontSize = 18.5.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(palette.micGradient))
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (cloudUser.isSignedIn) Icons.Rounded.CloudDone else Icons.Rounded.CloudSync,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (cloudUser.isSignedIn) "క్లౌడ్ సింక్ యాక్టివ్‌లో ఉంది!" else "మల్టీ-డివైస్ రియల్-టైమ్ సింక్",
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = if (cloudUser.isSignedIn) cloudUser.email ?: "" else "ఏ ఫోన్‌లో లాగిన్ అయినా అదే డేటా & రిమైండర్లు",
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "💡 ఒకే ఈమెయిల్ ఐడీతో మీ ఫోన్ & మీ కుటుంబ సభ్యుల ఫోన్ (ఉదా: భార్య–భర్త) లో లాగిన్ అయితే, ఒక ఫోన్‌లో చెప్పిన సరుకుల లిస్ట్ & రిమైండర్ మరో ఫోన్‌లోనూ ఆటోమేటిక్‌గా సింక్ అయి అలర్ట్ వస్తుంది!",
                        color = Color.White.copy(alpha = 0.94f),
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                }
            }

            if (cloudUser.isSignedIn) {
                // Signed-In Status Card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "✅ లాగిన్ అయిన ఈమెయిల్",
                            color = palette.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = cloudUser.email ?: "Unknown",
                            color = palette.textPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (cloudUser.lastSyncedAtMillis != null) {
                            val fmt = SimpleDateFormat("dd MMM, h:mm:ss a", Locale.getDefault())
                                .format(Date(cloudUser.lastSyncedAtMillis))
                            Text(
                                text = "🕒 చివరి సింక్: $fmt",
                                color = Color(0xFF10B981),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "• నెట్ ఆన్ అవ్వగానే ఆటోమేటిక్‌గా నోట్స్ & రిమైండర్లు సింక్ అవుతాయి.\n• కొత్త ఫోన్ కొన్నా ఇదే ఈమెయిల్‌తో లాగిన్ అయితే మొత్తం డేటా తిరిగి వస్తుంది.",
                            color = palette.textSecondary,
                            fontSize = 12.5.sp,
                            lineHeight = 19.sp
                        )

                        Button(
                            onClick = onSyncNow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                        ) {
                            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(19.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("ఇప్పుడే సింక్ చేయండి", fontWeight = FontWeight.ExtraBold)
                        }

                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("🚪 లాగ్ అవుట్", color = Color(0xFFEF4444), fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            } else {
                // Email + Password Login / Sign Up Form
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Mode Toggle Tabs
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.background)
                                .border(1.dp, palette.surfaceBorder, RoundedCornerShape(14.dp))
                                .padding(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (!isSignUpMode) palette.accent else Color.Transparent)
                                    .clickable { isSignUpMode = false }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "లాగిన్ (Sign In)",
                                    color = if (!isSignUpMode) Color.White else palette.textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSignUpMode) palette.accent else Color.Transparent)
                                    .clickable { isSignUpMode = true }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "కొత్త అకౌంట్ (Sign Up)",
                                    color = if (isSignUpMode) Color.White else palette.textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("ఈమెయిల్ ఐడీ (Email ID)") },
                            leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("పాస్‌వర్డ్ (కనీసం 6 అక్షరాలు)") },
                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                            trailingIcon = {
                                IconButton(onClick = { showPass = !showPass }) {
                                    Icon(
                                        imageVector = if (showPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = null
                                    )
                                }
                            },
                            visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (!cloudUser.errorMessage.isNullOrBlank()) {
                            Text(
                                text = "⚠️ ${cloudUser.errorMessage}",
                                color = Color(0xFFEF4444),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = {
                                if (isSignUpMode) onSignUp(email, password) else onSignIn(email, password)
                            },
                            enabled = !cloudUser.isSyncing && email.isNotBlank() && password.length >= 6,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                        ) {
                            if (cloudUser.isSyncing) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("కనెక్ట్ అవుతోంది...", fontWeight = FontWeight.ExtraBold)
                            } else {
                                Text(
                                    text = if (isSignUpMode) "✨ అకౌంట్ క్రియేట్ చేసి సింక్ చేయి" else "☁️ లాగిన్ చేసి సింక్ చేయి",
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        if (!isSignUpMode) {
                            TextButton(
                                onClick = {
                                    if (email.isNotBlank()) onResetPassword(email)
                                },
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text("పాస్‌వర్డ్ మర్చిపోయారా?", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}