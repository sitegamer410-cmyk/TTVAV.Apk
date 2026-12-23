package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.firebase.onGoogleSignInClicked
import com.example.localization.AppLanguage
import com.example.localization.LocalAppLanguage
import com.example.localization.LocalAppStrings
import com.example.ui.components.GradientActionButton
import com.example.ui.components.LanguageSelectorBar
import com.example.ui.components.TermsPrivacyDialog
import com.example.ui.components.TtvavLogoMark
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicCardStroke
import com.example.ui.theme.CosmicSurfaceElevated
import com.example.ui.theme.CreatorCoral
import com.example.ui.theme.CreatorEmerald
import com.example.ui.theme.CreatorGold
import com.example.ui.theme.CreatorMagenta
import com.example.ui.theme.CreatorViolet
import com.example.ui.theme.DarkInk
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun WelcomeScreen(
    onLanguageSelected: (AppLanguage) -> Unit,
    onLoginClick: () -> Unit,
    onCreateAccountClick: () -> Unit,
    onContinueGuest: () -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0E1340), CosmicBackground, Color(0xFF0A0D25))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Instant 3-language selector at the top of Welcome Screen
            LanguageSelectorBar(
                selectedLanguage = lang,
                onLanguageSelected = onLanguageSelected,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(18.dp))

            // Hero TTVAV Banner artwork provided by user
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.48f),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.5.dp, ElectricCyan.copy(alpha = 0.45f)),
                color = CosmicSurfaceElevated
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.ttvav_banner),
                        contentDescription = s.welcomeTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Transparent,
                                        CosmicBackground.copy(alpha = 0.72f)
                                    )
                                )
                            )
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                TtvavLogoMark(size = 46.dp)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = s.welcomeTitle,
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = s.welcomeSubtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(12.dp))

            // Feature trust pills echoing banner
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                WelcomeTrustPill(Icons.Rounded.RocketLaunch, s.pillOneClick, CreatorGold)
                WelcomeTrustPill(Icons.Rounded.VerifiedUser, s.pillSecure, CreatorEmerald)
            }
            Spacer(Modifier.height(8.dp))
            WelcomeTrustPill(Icons.Rounded.Language, s.pillLanguages, ElectricCyan)

            Spacer(Modifier.height(24.dp))

            GradientActionButton(
                text = s.login,
                onClick = onLoginClick,
                colors = listOf(StudioBlue, CreatorViolet, CreatorMagenta),
                icon = Icons.Rounded.AccountCircle,
                testTag = "welcome_login_button"
            )

            Spacer(Modifier.height(12.dp))

            OutlinedButton(
                onClick = onCreateAccountClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("welcome_register_button"),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.4.dp, ElectricCyan.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
            ) {
                Text(
                    text = s.createAccount,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }

            Spacer(Modifier.height(8.dp))

            TextButton(
                onClick = onContinueGuest,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("welcome_guest_button")
            ) {
                Text(
                    text = s.continueAsGuest,
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = CreatorGold,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = s.tagline,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary.copy(alpha = 0.75f),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun WelcomeTrustPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    tint: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(CircleShape)
            .background(CosmicSurfaceElevated)
            .border(1.dp, tint.copy(alpha = 0.35f), CircleShape)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(text = text, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
    }
}

@Composable
fun AuthScreen(
    initialRegisterMode: Boolean,
    onLanguageSelected: (AppLanguage) -> Unit,
    onBack: () -> Unit,
    onAuthSuccess: () -> Unit,
    onContinueGuest: () -> Unit,
    onTermsAccepted: () -> Unit
) {
    BackHandler { onBack() }

    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var isRegisterMode by remember { mutableStateOf(initialRegisterMode) }
    var fullName by remember { mutableStateOf("") }
    var termsAccepted by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    if (showTermsDialog) {
        TermsPrivacyDialog(onDismiss = { showTermsDialog = false })
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF0E1340), CosmicBackground))
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("auth_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = s.backBtn,
                        tint = TextPrimary
                    )
                }
                Spacer(Modifier.weight(1f))
                TtvavLogoMark(size = 36.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = s.appName,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.size(48.dp))
            }

            Spacer(Modifier.height(10.dp))

            LanguageSelectorBar(
                selectedLanguage = lang,
                onLanguageSelected = onLanguageSelected,
                compact = true
            )

            Spacer(Modifier.height(18.dp))

            // Mode Tabs: Login vs Create Account
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = CosmicSurfaceElevated,
                border = BorderStroke(1.dp, CosmicCardStroke)
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    listOf(false to s.login, true to s.createAccount).forEach { (register, label) ->
                        val active = isRegisterMode == register
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (active) Brush.horizontalGradient(listOf(StudioBlue, CreatorViolet))
                                    else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                )
                                .testTag(if (register) "auth_tab_register" else "auth_tab_login")
                                .clickable {
                                    isRegisterMode = register
                                    errorMessage = null
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) Color.White else TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            Text(
                text = if (isRegisterMode) s.authRegisterTitle else s.authLoginTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = s.authSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(20.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = CosmicCard.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, CosmicCardStroke)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    AnimatedVisibility(visible = isRegisterMode) {
                        Column {
                            OutlinedTextField(
                                value = fullName,
                                onValueChange = { fullName = it },
                                label = { Text(s.fullNameLabel) },
                                placeholder = { Text(s.fullNamePlaceholder) },
                                leadingIcon = { Icon(Icons.Rounded.Person, null, tint = ElectricCyan) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_name_input"),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ElectricCyan,
                                    unfocusedBorderColor = CosmicCardStroke,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                )
                            )
                            Spacer(Modifier.height(12.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { termsAccepted = !termsAccepted }
                                    .testTag("register_terms_row")
                            ) {
                                Checkbox(
                                    checked = termsAccepted,
                                    onCheckedChange = { termsAccepted = it },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = ElectricCyan,
                                        checkmarkColor = DarkInk
                                    ),
                                    modifier = Modifier.testTag("register_terms_checkbox")
                                )
                                Text(
                                    text = "${s.agreeTermsPrefix} ",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                                Text(
                                    text = s.termsAndPrivacy,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = ElectricCyan,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    modifier = Modifier.clickable { showTermsDialog = true }
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                        }
                    }

                    // Primary real Google Sign-In button via Jetpack Credential Manager
                    Button(
                        onClick = {
                            if (isRegisterMode && !termsAccepted) {
                                errorMessage = s.pleaseAcceptTerms
                                return@Button
                            }
                            errorMessage = null
                            isLoading = true
                            onTermsAccepted()
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { code ->
                                    isLoading = false
                                    errorMessage = when (code) {
                                        "ACTIVITY_MISSING" -> s.authErrorActivityMissing
                                        "CONFIG_MISSING" -> s.authErrorConfigMissing
                                        else -> {
                                            if (code.contains("network", ignoreCase = true)) s.authErrorNetwork
                                            else s.authErrorGeneric
                                        }
                                    }
                                },
                                onAuthCancelled = {
                                    isLoading = false
                                    errorMessage = s.authErrorCancelled
                                }
                            )
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("google_sign_in_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF1A1F36)
                        )
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = StudioBlue,
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = null,
                                tint = StudioBlue,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = if (isRegisterMode) s.createWithGoogle else s.continueWithGoogle,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            )
                        }
                    }

                    if (errorMessage != null) {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            color = CreatorCoral.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CreatorCoral.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage.orEmpty(),
                                color = Color(0xFFFFB4C2),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = CreatorEmerald,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = s.rememberSessionNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }

                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = CosmicCardStroke)
                    Spacer(Modifier.height(14.dp))

                    // Honest transparency notice about Email/Password auth requiring Firebase Console setup
                    Surface(
                        color = StudioBlue.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, StudioBlue.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = s.emailPasswordNoticeTitle,
                                    style = MaterialTheme.typography.labelLarge.copy(color = ElectricCyan)
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = s.emailPasswordNoticeBody,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = CosmicCardStroke)
                Text(
                    text = s.orDivider,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
                HorizontalDivider(modifier = Modifier.weight(1f), color = CosmicCardStroke)
            }

            Spacer(Modifier.height(12.dp))

            OutlinedButton(
                onClick = onContinueGuest,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("auth_guest_button"),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, CreatorGold.copy(alpha = 0.6f))
            ) {
                Text(
                    text = s.continueAsGuest,
                    style = MaterialTheme.typography.labelLarge.copy(color = CreatorGold)
                )
            }

            Spacer(Modifier.height(18.dp))
        }
    }
}
