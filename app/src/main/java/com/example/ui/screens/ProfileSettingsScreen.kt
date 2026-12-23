package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.localization.AppLanguage
import com.example.localization.LocalAppLanguage
import com.example.localization.LocalAppStrings
import com.example.ui.components.HelpSupportDialog
import com.example.ui.components.LanguageSelectorBar
import com.example.ui.components.TermsPrivacyDialog
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicCardStroke
import com.example.ui.theme.CosmicSurfaceElevated
import com.example.ui.theme.CreatorCoral
import com.example.ui.theme.CreatorEmerald
import com.example.ui.theme.CreatorGold
import com.example.ui.theme.CreatorViolet
import com.example.ui.theme.DarkInk
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ProfileSettingsScreen(
    isGuest: Boolean,
    displayName: String,
    email: String?,
    photoUrl: String?,
    localAvatarUri: String?,
    guestProjectCount: Int,
    onLanguageSelected: (AppLanguage) -> Unit,
    onUpdateDisplayName: (String) -> Unit,
    onAvatarPicked: (Uri) -> Unit,
    onOpenAuth: () -> Unit,
    onLogout: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current

    // Zero-permission Android Photo Picker (Play Policy compliant!)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onAvatarPicked(uri)
        }
    }

    var showEditNameDialog by remember { mutableStateOf(false) }
    var editedName by remember(displayName) { mutableStateOf(displayName) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showHelpDialog) HelpSupportDialog(onDismiss = { showHelpDialog = false })
    if (showTermsDialog) TermsPrivacyDialog(onDismiss = { showTermsDialog = false })

    if (showEditNameDialog) {
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            containerColor = CosmicSurfaceElevated,
            title = { Text(s.editProfile, color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = editedName,
                    onValueChange = { editedName = it },
                    label = { Text(s.displayNameLabel) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = CosmicCardStroke,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) {
                    Text(s.cancelBtn, color = TextSecondary)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (editedName.trim().isNotEmpty()) {
                            onUpdateDisplayName(editedName.trim())
                            showEditNameDialog = false
                        }
                    }
                ) {
                    Text(s.saveProfile, color = ElectricCyan)
                }
            }
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor = CosmicSurfaceElevated,
            title = { Text(s.logoutBtn, color = TextPrimary) },
            text = { Text(s.logoutConfirmBody, color = TextSecondary) },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(s.cancelBtn, color = TextSecondary)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showLogoutDialog = false
                    onLogout()
                }) {
                    Text(s.logoutBtn, color = CreatorCoral)
                }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = CosmicSurfaceElevated,
            title = { Text(s.deleteAccountTitle, color = TextPrimary) },
            text = { Text(s.deleteAccountBody, color = TextSecondary) },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(s.cancelBtn, color = TextSecondary)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    onDeleteAccount()
                }) {
                    Text(s.deleteAccountBtn, color = CreatorCoral)
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(s.profileTitle, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)

        // Profile Card with Photo Picker avatar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = CosmicCard,
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f))
        ) {
            Row(
                modifier = Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .testTag("profile_avatar_picker")
                        .clickable {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                ) {
                    val avatarModel = localAvatarUri?.takeIf { it.isNotBlank() }
                        ?: photoUrl?.takeIf { it.isNotBlank() }
                    if (avatarModel != null) {
                        AsyncImage(
                            model = avatarModel,
                            contentDescription = s.changePhoto,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .border(2.dp, ElectricCyan, CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(StudioBlue, CreatorViolet))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = s.changePhoto, tint = Color.White, modifier = Modifier.size(36.dp))
                        }
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(ElectricCyan)
                            .border(2.dp, CosmicCard, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = s.changePhoto, tint = DarkInk, modifier = Modifier.size(14.dp))
                    }
                }

                Spacer(Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isGuest) s.guestModeBadge else displayName,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    if (!isGuest && !email.isNullOrBlank()) {
                        Text(email, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (isGuest) CreatorGold.copy(alpha = 0.16f)
                                else CreatorEmerald.copy(alpha = 0.16f)
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.VerifiedUser,
                            null,
                            tint = if (isGuest) CreatorGold else CreatorEmerald,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isGuest) s.guestModeBadge else s.cloudSyncedBadge,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isGuest) CreatorGold else CreatorEmerald
                        )
                    }
                }
            }
        }

        // Guest Migration Prompt Banner
        if (isGuest) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = StudioBlue.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CloudUpload, null, tint = ElectricCyan)
                        Spacer(Modifier.width(8.dp))
                        Text(s.syncGuestTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(s.syncGuestSubtitle(guestProjectCount), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onOpenAuth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("profile_upgrade_login_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = DarkInk)
                    ) {
                        Text(s.continueWithGoogle, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Language Settings Section (3 instant options)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = CosmicSurfaceElevated,
            border = BorderStroke(1.dp, CosmicCardStroke)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Language, null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(s.languageSettings, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                Spacer(Modifier.height(12.dp))
                LanguageSelectorBar(
                    selectedLanguage = lang,
                    onLanguageSelected = onLanguageSelected,
                    compact = true
                )
            }
        }

        // Settings Menu Actions
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = CosmicSurfaceElevated,
            border = BorderStroke(1.dp, CosmicCardStroke)
        ) {
            Column {
                if (!isGuest) {
                    SettingsRow(
                        icon = Icons.Rounded.Edit,
                        tint = ElectricCyan,
                        label = s.editProfile,
                        testTag = "profile_edit_name_row",
                        onClick = { showEditNameDialog = true }
                    )
                }
                SettingsRow(
                    icon = Icons.Rounded.SupportAgent,
                    tint = CreatorEmerald,
                    label = s.helpAndSupport,
                    testTag = "profile_help_row",
                    onClick = { showHelpDialog = true }
                )
                SettingsRow(
                    icon = Icons.Rounded.Gavel,
                    tint = CreatorViolet,
                    label = s.termsAndPrivacy,
                    testTag = "profile_terms_row",
                    onClick = { showTermsDialog = true }
                )
                if (!isGuest) {
                    SettingsRow(
                        icon = Icons.Rounded.DeleteForever,
                        tint = CreatorCoral,
                        label = s.deleteAccountBtn,
                        testTag = "profile_delete_account_row",
                        onClick = { showDeleteDialog = true }
                    )
                }
            }
        }

        // Logout Button
        OutlinedButton(
            onClick = {
                if (isGuest) onLogout() else showLogoutDialog = true
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("profile_logout_button"),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, CreatorCoral.copy(alpha = 0.6f))
        ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, null, tint = CreatorCoral, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (isGuest) s.login else s.logoutBtn,
                color = CreatorCoral,
                style = MaterialTheme.typography.titleMedium
            )
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    tint: Color,
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .testTag(testTag)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = TextPrimary, modifier = Modifier.weight(1f))
    }
}
