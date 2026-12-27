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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SystemUpdate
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
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swechhanote.app.BuildConfig
import com.swechhanote.app.model.AppSettings
import com.swechhanote.app.model.CloudUserState
import com.swechhanote.app.model.SwechhaThemeMode
import com.swechhanote.app.reminder.NotificationChannels
import com.swechhanote.app.ui.i18n.AppLanguage
import com.swechhanote.app.ui.i18n.LocalAppStrings
import com.swechhanote.app.ui.theme.LocalSwechhaPalette
import com.swechhanote.app.update.AutoUpdateManager

@Composable
fun SettingsScreen(
    settings: AppSettings,
    cloudUser: CloudUserState,
    apiTestStatus: String?,
    isTestingApi: Boolean,
    isCheckingUpdate: Boolean,
    updateStatusMsg: String?,
    onOpenCloudLogin: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onSelectLanguageImmediately: (AppLanguage) -> Unit,
    onSelectThemeImmediately: (SwechhaThemeMode) -> Unit,
    onTestApi: (String, String) -> Unit,
    onCheckForUpdate: () -> Unit,
    onSave: (AppSettings) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalSwechhaPalette.current
    val str = LocalAppStrings.current
    val hasNotifPerm = NotificationChannels.hasNotificationPermission(context)

    var apiKey by remember(settings.geminiApiKey) { mutableStateOf(settings.geminiApiKey) }
    var model by remember(settings.geminiModel) { mutableStateOf(settings.geminiModel) }
    var selectedTheme by remember(settings.themeMode) { mutableStateOf(settings.themeMode) }
    var selectedAppLang by remember(settings.appLanguage) { mutableStateOf(settings.appLanguage) }
    var voiceLang by remember(settings.voiceLanguage) { mutableStateOf(settings.voiceLanguage) }
    var hapticsEnabled by remember(settings.hapticsEnabled) { mutableStateOf(settings.hapticsEnabled) }
    var notificationsEnabled by remember(settings.notificationsEnabled) { mutableStateOf(settings.notificationsEnabled) }
    var userDisplayName by remember(settings.deviceNickname) { mutableStateOf(settings.deviceNickname) }
    var showKey by remember { mutableStateOf(false) }

    val presetModels = listOf("gemini-2.5-flash", "gemini-2.5-flash-lite", "gemini-2.0-flash")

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
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = str.backDesc,
                    tint = palette.textPrimary
                )
            }
            Text(
                text = str.settingsTitle,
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. App Language Switcher (Telugu / English)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.surfaceBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Language, contentDescription = null, tint = palette.accent, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(str.appLanguageSection, color = palette.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppLanguage.entries.forEach { langOpt ->
                            val active = selectedAppLang == langOpt
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (active) palette.accent else palette.background)
                                    .border(1.dp, if (active) palette.accent else palette.surfaceBorder, RoundedCornerShape(14.dp))
                                    .clickable {
                                        selectedAppLang = langOpt
                                        onSelectLanguageImmediately(langOpt)
                                    }
                                    .padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (active) "${langOpt.label} ✓" else langOpt.label,
                                    color = if (active) Color.White else palette.textPrimary,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }

            // 2. Cloud Sync & Real User Name
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.surfaceBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (cloudUser.isSignedIn) Icons.Rounded.CloudDone else Icons.Rounded.CloudSync,
                            contentDescription = null,
                            tint = if (cloudUser.isSignedIn) Color(0xFF10B981) else palette.accent,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(str.cloudAccountSection, color = palette.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Text(
                        text = if (cloudUser.isSignedIn) "${str.cloudConnectedPrefix} ${cloudUser.email} (3 ట్యాబ్స్ సింక్ ఆన్!)" else str.cloudNotLoggedIn,
                        color = if (cloudUser.isSignedIn) Color(0xFF10B981) else palette.textSecondary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedButton(
                        onClick = onOpenCloudLogin,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = if (cloudUser.isSignedIn) str.manageCloudBtn else str.loginCloudBtn,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    OutlinedTextField(
                        value = userDisplayName,
                        onValueChange = { userDisplayName = it },
                        label = { Text(str.yourNameFieldLabel) },
                        placeholder = { Text(str.userNamePlaceholder) },
                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // 3. Notifications & Reminders Permission
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.surfaceBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(str.notificationsSection, color = palette.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(str.reminderSyncAlerts, color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(str.reminderSyncAlertsSub, color = palette.textSecondary, fontSize = 11.5.sp)
                        }
                        Switch(
                            checked = notificationsEnabled,
                            onCheckedChange = {
                                notificationsEnabled = it
                                if (it && !hasNotifPerm) onRequestNotificationPermission()
                            }
                        )
                    }
                    if (!hasNotifPerm) {
                        Button(
                            onClick = onRequestNotificationPermission,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                        ) { Text(str.allowNotifBtn, fontWeight = FontWeight.ExtraBold) }
                    } else {
                        Text(str.notifAllowedOk, color = Color(0xFF10B981), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 4. Google Gemini API
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.surfaceBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.accent, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(str.geminiSection, color = palette.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(str.geminiDesc, color = palette.textSecondary, fontSize = 12.5.sp, lineHeight = 19.sp)
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text("Google Gemini API Key (AIza...)") },
                        leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { showKey = !showKey }) {
                                Icon(if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = null)
                            }
                        },
                        visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        presetModels.forEach { m ->
                            val active = model == m
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) palette.accent else palette.background)
                                    .border(1.dp, if (active) palette.accent else palette.surfaceBorder, RoundedCornerShape(10.dp))
                                    .clickable { model = m }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(m.removePrefix("gemini-"), color = if (active) Color.White else palette.textPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = { onTestApi(apiKey, model) },
                        enabled = !isTestingApi,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (isTestingApi) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(if (isTestingApi) str.testingApiBtn else str.testApiBtn, fontWeight = FontWeight.Bold)
                    }

                    if (!apiTestStatus.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(apiTestStatus, color = if (apiTestStatus.startsWith("✅")) Color(0xFF10B981) else palette.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 5. Three Themes
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.surfaceBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(str.themesSection, color = palette.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(modifier = Modifier.height(10.dp))
                    SwechhaThemeMode.entries.forEach { mode ->
                        val active = selectedTheme == mode
                        val swatchColor = when (mode) {
                            SwechhaThemeMode.VIBRANT_PASTEL -> Color(0xFFFDE047)
                            SwechhaThemeMode.DARK_NEON -> Color(0xFF06B6D4)
                            SwechhaThemeMode.CLEAN_DIARY -> Color(0xFF0F172A)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (active) palette.accent.copy(alpha = 0.14f) else palette.background)
                                .border(if (active) 1.5.dp else 1.dp, if (active) palette.accent else palette.surfaceBorder, RoundedCornerShape(16.dp))
                                .clickable {
                                    selectedTheme = mode
                                    onSelectThemeImmediately(mode)
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.size(28.dp).clip(CircleShape).background(swatchColor))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mode.labelTe, color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                Text(mode.subtitleTe, color = palette.textSecondary, fontSize = 11.5.sp)
                            }
                            if (active) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.accent)
                        }
                    }
                }
            }

            // 6. Voice & Haptics
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.surfaceBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(str.voiceHapticsSection, color = palette.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        val isTe = voiceLang == "te-IN"
                        Box(
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                                .background(if (isTe) palette.accent else palette.background)
                                .border(1.dp, palette.surfaceBorder, RoundedCornerShape(12.dp))
                                .clickable { voiceLang = "te-IN" }.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) { Text("తెలుగు (te-IN)", color = if (isTe) Color.White else palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                        Box(
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                                .background(if (!isTe) palette.accent else palette.background)
                                .border(1.dp, palette.surfaceBorder, RoundedCornerShape(12.dp))
                                .clickable { voiceLang = "en-IN" }.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) { Text("English (en-IN)", color = if (!isTe) Color.White else palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(str.hapticsTitle, color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(str.hapticsSub, color = palette.textSecondary, fontSize = 11.5.sp)
                        }
                        Switch(checked = hapticsEnabled, onCheckedChange = { hapticsEnabled = it })
                    }
                }
            }

            // 7. CHECK FOR UPDATE & ABOUT APP Section
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.surfaceBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = palette.accent, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(str.updatesAboutSection, color = palette.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    }

                    Button(
                        onClick = onCheckForUpdate,
                        enabled = !isCheckingUpdate,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                    ) {
                        if (isCheckingUpdate) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(if (isCheckingUpdate) str.checkingUpdateBtn else str.checkForUpdateBtn, fontWeight = FontWeight.ExtraBold)
                    }

                    if (!updateStatusMsg.isNullOrBlank()) {
                        Text(
                            text = updateStatusMsg,
                            color = if (updateStatusMsg.startsWith("✅")) Color(0xFF10B981) else palette.accent,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // About App Card
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.background,
                        border = BorderStroke(1.dp, palette.surfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Info, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(str.aboutAppTitle, color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            Text(
                                text = "✨ ${str.appName} • v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                                color = palette.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = str.aboutAppDesc,
                                color = palette.textSecondary,
                                fontSize = 12.sp,
                                lineHeight = 18.sp
                            )
                            Text(
                                text = "🐙 GitHub: ${AutoUpdateManager.GITHUB_OWNER}/${AutoUpdateManager.GITHUB_REPO}",
                                color = palette.accent,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    onSave(
                        AppSettings(
                            themeMode = selectedTheme,
                            geminiApiKey = apiKey.trim(),
                            geminiModel = model.trim().ifBlank { "gemini-2.5-flash" },
                            voiceLanguage = voiceLang,
                            hapticsEnabled = hapticsEnabled,
                            notificationsEnabled = notificationsEnabled,
                            deviceNickname = userDisplayName.trim(),
                            hasSetUserName = settings.hasSetUserName || userDisplayName.isNotBlank(),
                            appLanguage = selectedAppLang
                        )
                    )
                    onBack()
                },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
            ) {
                Text(str.saveSettingsBtn, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}