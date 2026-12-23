package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.AppPreferences
import com.example.data.local.TtvavGuestDatabase
import com.example.data.media.VoiceSynthesizer
import com.example.data.model.DataUiState
import com.example.data.model.DisplayCreation
import com.example.data.model.ProjectType
import com.example.data.repository.TtvavCloudRepository
import com.example.firebase.attemptAutoSignIn
import com.example.firebase.authStateFlow
import com.example.firebase.configureAppCheck
import com.example.firebase.performSecureSignOut
import com.example.localization.AppLanguage
import com.example.localization.LocalAppLanguage
import com.example.localization.LocalAppStrings
import com.example.localization.stringsFor
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CreationsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.StoryGeneratorScreen
import com.example.ui.screens.VideoGeneratorScreen
import com.example.ui.screens.VoiceGeneratorScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.CosmicSurface
import com.example.ui.theme.DarkInk
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TtvavTheme
import com.example.ui.viewmodel.ToastEvent
import com.example.ui.viewmodel.TtvavAppViewModel
import com.example.ui.viewmodel.UserCloudViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class EntryScreen { WELCOME, LOGIN, REGISTER }
private enum class StudioTab { HOME, STORY, CREATIONS, PROFILE }
private enum class StudioOverlay { NONE, VOICE, VIDEO }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE Compose UI, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val appViewModel: TtvavAppViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        TtvavAppViewModel(
                            preferences = AppPreferences(app),
                            guestDao = TtvavGuestDatabase.getInstance(app).guestProjectDao()
                        )
                    }
                }
            )
            val language by appViewModel.language.collectAsStateWithLifecycle()
            val localizedStrings = remember(language) { stringsFor(language) }

            CompositionLocalProvider(
                LocalAppLanguage provides language,
                LocalAppStrings provides localizedStrings
            ) {
                TtvavTheme(useBengaliFont = language == AppLanguage.BN) {
                    TtvavRoot(appViewModel = appViewModel)
                }
            }
        }
    }
}

@Composable
private fun TtvavRoot(appViewModel: TtvavAppViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val s = LocalAppStrings.current
    val credentialManager = remember { CredentialManager.create(context) }

    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val isGuestMode by appViewModel.isGuestMode.collectAsStateWithLifecycle()

    var entryScreen by remember { mutableStateOf(EntryScreen.WELCOME) }
    var showUpgradeAuthOverlay by remember { mutableStateOf(false) }

    // Attempt silent Google sign-in once on cold start if not already signed in or in guest mode
    LaunchedEffect(Unit) {
        if (auth.currentUser == null && !isGuestMode) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = { appViewModel.exitGuestMode() },
                onUnauthenticated = { }
            )
        }
    }

    val user = currentUser
    when {
        user != null -> {
            // Authenticated session: key by UID so switching accounts tears down ViewModels cleanly
            LaunchedEffect(user.uid) {
                appViewModel.exitGuestMode()
                showUpgradeAuthOverlay = false
            }
            key(user.uid) {
                val cloudViewModel: UserCloudViewModel = viewModel(
                    key = user.uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val dbId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(dbId)
                            UserCloudViewModel(
                                cloudRepository = TtvavCloudRepository(db),
                                currentUserId = user.uid,
                                appViewModel = appViewModel
                            )
                        }
                    }
                )
                TtvavStudioShell(
                    appViewModel = appViewModel,
                    cloudViewModel = cloudViewModel,
                    userId = user.uid,
                    userDisplayName = user.displayName ?: user.email?.substringBefore("@") ?: "Creator",
                    userEmail = user.email,
                    userPhotoUrl = user.photoUrl?.toString(),
                    isGuest = false,
                    onRequestUpgradeAuth = {},
                    onLogout = {
                        performSecureSignOut(credentialManager, scope) {
                            entryScreen = EntryScreen.WELCOME
                        }
                    }
                )
            }
        }

        isGuestMode && !showUpgradeAuthOverlay -> {
            TtvavStudioShell(
                appViewModel = appViewModel,
                cloudViewModel = null,
                userId = "guest_local",
                userDisplayName = s.guestModeBadge,
                userEmail = null,
                userPhotoUrl = null,
                isGuest = true,
                onRequestUpgradeAuth = { showUpgradeAuthOverlay = true },
                onLogout = {
                    appViewModel.exitGuestMode()
                    entryScreen = EntryScreen.LOGIN
                }
            )
        }

        showUpgradeAuthOverlay -> {
            AuthScreen(
                initialRegisterMode = false,
                onLanguageSelected = { appViewModel.selectLanguage(it) },
                onBack = { showUpgradeAuthOverlay = false },
                onAuthSuccess = {
                    showUpgradeAuthOverlay = false
                    appViewModel.exitGuestMode()
                    appViewModel.emitEvent(ToastEvent.ErrorText(s.authSuccessLogin))
                },
                onContinueGuest = { showUpgradeAuthOverlay = false },
                onTermsAccepted = { appViewModel.acceptTermsLocally() }
            )
        }

        else -> {
            when (entryScreen) {
                EntryScreen.WELCOME -> WelcomeScreen(
                    onLanguageSelected = { appViewModel.selectLanguage(it) },
                    onLoginClick = { entryScreen = EntryScreen.LOGIN },
                    onCreateAccountClick = { entryScreen = EntryScreen.REGISTER },
                    onContinueGuest = { appViewModel.enterGuestMode() }
                )

                EntryScreen.LOGIN, EntryScreen.REGISTER -> AuthScreen(
                    initialRegisterMode = entryScreen == EntryScreen.REGISTER,
                    onLanguageSelected = { appViewModel.selectLanguage(it) },
                    onBack = { entryScreen = EntryScreen.WELCOME },
                    onAuthSuccess = {
                        appViewModel.exitGuestMode()
                        appViewModel.emitEvent(ToastEvent.ErrorText(s.authSuccessLogin))
                    },
                    onContinueGuest = { appViewModel.enterGuestMode() },
                    onTermsAccepted = { appViewModel.acceptTermsLocally() }
                )
            }
        }
    }
}

@Composable
private fun TtvavStudioShell(
    appViewModel: TtvavAppViewModel,
    cloudViewModel: UserCloudViewModel?,
    userId: String,
    userDisplayName: String,
    userEmail: String?,
    userPhotoUrl: String?,
    isGuest: Boolean,
    onRequestUpgradeAuth: () -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val snackbarHostState = remember { SnackbarHostState() }

    val synthesizer = remember(context) { VoiceSynthesizer(context) }
    DisposableEffect(synthesizer) {
        onDispose { synthesizer.release() }
    }

    var activeTab by remember { mutableStateOf(StudioTab.HOME) }
    var activeOverlay by remember { mutableStateOf(StudioOverlay.NONE) }

    val storyState by appViewModel.storyState.collectAsStateWithLifecycle()
    val voiceScriptState by appViewModel.voiceScriptState.collectAsStateWithLifecycle()
    val videoState by appViewModel.videoState.collectAsStateWithLifecycle()
    val guestProjects by appViewModel.guestProjects.collectAsStateWithLifecycle()
    val handoffIdea by appViewModel.handoffIdea.collectAsStateWithLifecycle()
    val handoffVoiceText by appViewModel.handoffVoiceText.collectAsStateWithLifecycle()
    val localAvatarUri by appViewModel.observeAvatarUri(userId).collectAsStateWithLifecycle(initialValue = null)

    val cloudProfileState = cloudViewModel?.profileState?.collectAsStateWithLifecycle()?.value
    val cloudProjectsState = cloudViewModel?.projectsState?.collectAsStateWithLifecycle()?.value

    val effectiveDisplayName = when (cloudProfileState) {
        is DataUiState.Success -> cloudProfileState.data?.displayName?.takeIf { it.isNotBlank() } ?: userDisplayName
        else -> userDisplayName
    }

    val creationsList: List<DisplayCreation> = if (isGuest) {
        guestProjects
    } else {
        when (cloudProjectsState) {
            is DataUiState.Success -> cloudProjectsState.data
            else -> emptyList()
        }
    }

    LaunchedEffect(Unit) {
        appViewModel.events.collect { event ->
            val msg = when (event) {
                ToastEvent.SavedCloud -> s.savedToCloud
                ToastEvent.SavedGuest -> s.savedLocally
                ToastEvent.GuestLimitReached -> s.guestLimitReached
                is ToastEvent.GuestMigrated -> s.guestMigrationSuccess(event.count)
                ToastEvent.ProfileUpdated -> s.profileUpdated
                ToastEvent.AccountDeleted -> s.deleteAccountSuccess
                ToastEvent.AccountDeleteNeedsRelogin -> s.deleteAccountRecentLogin
                is ToastEvent.ErrorText -> event.message
            }
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navItems = listOf(
        Triple(StudioTab.HOME, Icons.Rounded.Home, s.navHome),
        Triple(StudioTab.STORY, Icons.Rounded.AutoStories, s.navCreate),
        Triple(StudioTab.CREATIONS, Icons.Rounded.LibraryBooks, s.navCreations),
        Triple(StudioTab.PROFILE, Icons.Rounded.Person, s.navProfile)
    )

    val handleLanguageChange: (AppLanguage) -> Unit = { newLang ->
        appViewModel.selectLanguage(newLang)
        cloudViewModel?.syncLanguageToCloud(newLang)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = CosmicBackground,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!isExpanded && activeOverlay == StudioOverlay.NONE) {
                    NavigationBar(
                        containerColor = CosmicSurface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        navItems.forEach { (tab, icon: ImageVector, label) ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = DarkInk,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = ElectricCyan,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isExpanded && activeOverlay == StudioOverlay.NONE) {
                    NavigationRail(
                        containerColor = CosmicSurface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        navItems.forEach { (tab, icon, label) ->
                            NavigationRailItem(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label, maxLines = 1) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (activeOverlay) {
                        StudioOverlay.VOICE -> VoiceGeneratorScreen(
                            initialText = handoffVoiceText,
                            voiceScriptState = voiceScriptState,
                            synthesizer = synthesizer,
                            onPolishScript = { text, character, style, l ->
                                appViewModel.polishVoiceScript(text, character, style, l)
                            },
                            onClearScriptState = { appViewModel.clearVoiceScriptState() },
                            onSave = { title, prompt, content, voiceStyle, type ->
                                if (isGuest) {
                                    appViewModel.saveGuestProject(
                                        title = title, type = type, language = lang,
                                        prompt = prompt, content = content, voiceStyle = voiceStyle
                                    )
                                } else {
                                    cloudViewModel?.saveCloudProject(
                                        title = title, type = type, language = lang,
                                        prompt = prompt, content = content, voiceStyle = voiceStyle
                                    )
                                }
                            },
                            onBack = {
                                appViewModel.consumeHandoffVoiceText()
                                activeOverlay = StudioOverlay.NONE
                            }
                        )

                        StudioOverlay.VIDEO -> VideoGeneratorScreen(
                            initialIdea = handoffIdea,
                            videoState = videoState,
                            synthesizer = synthesizer,
                            onGenerate = { idea, style, dur, voice, subs, l ->
                                appViewModel.generateVideoStoryboard(idea, style, dur, voice, subs, l)
                            },
                            onSave = { title, prompt, content, subtitle, videoStyle, dur, scenes, type ->
                                if (isGuest) {
                                    appViewModel.saveGuestProject(
                                        title = title, type = type, language = lang,
                                        prompt = prompt, content = content, subtitle = subtitle,
                                        videoStyle = videoStyle, durationLabel = dur, scenePrompts = scenes
                                    )
                                } else {
                                    cloudViewModel?.saveCloudProject(
                                        title = title, type = type, language = lang,
                                        prompt = prompt, content = content, subtitle = subtitle,
                                        videoStyle = videoStyle, durationLabel = dur, scenePrompts = scenes
                                    )
                                }
                            },
                            onBack = {
                                appViewModel.consumeHandoffIdea()
                                activeOverlay = StudioOverlay.NONE
                            }
                        )

                        StudioOverlay.NONE -> when (activeTab) {
                            StudioTab.HOME -> DashboardScreen(
                                displayName = effectiveDisplayName,
                                isGuest = isGuest,
                                recentCreations = creationsList,
                                guestCount = guestProjects.size,
                                onOpenStory = { seed ->
                                    appViewModel.setHandoffIdea(seed)
                                    activeTab = StudioTab.STORY
                                },
                                onOpenVoice = { seed ->
                                    appViewModel.setHandoffVoiceText(seed)
                                    activeOverlay = StudioOverlay.VOICE
                                },
                                onOpenVideo = { seed ->
                                    appViewModel.setHandoffIdea(seed)
                                    activeOverlay = StudioOverlay.VIDEO
                                },
                                onOpenCreations = { activeTab = StudioTab.CREATIONS },
                                onOpenProfile = { activeTab = StudioTab.PROFILE },
                                onUpgradeGuest = onRequestUpgradeAuth
                            )

                            StudioTab.STORY -> StoryGeneratorScreen(
                                initialIdea = handoffIdea,
                                storyState = storyState,
                                onGenerate = { idea, mode, age, tone, l ->
                                    appViewModel.generateStory(idea, mode, age, tone, l)
                                },
                                onSave = { title, prompt, content, ageGroup, type ->
                                    if (isGuest) {
                                        appViewModel.saveGuestProject(
                                            title = title, type = type, language = lang,
                                            prompt = prompt, content = content, ageGroup = ageGroup
                                        )
                                    } else {
                                        cloudViewModel?.saveCloudProject(
                                            title = title, type = type, language = lang,
                                            prompt = prompt, content = content, ageGroup = ageGroup
                                        )
                                    }
                                },
                                onSendToVoice = { text ->
                                    appViewModel.setHandoffVoiceText(text)
                                    activeOverlay = StudioOverlay.VOICE
                                },
                                onSendToVideo = { idea ->
                                    appViewModel.setHandoffIdea(idea)
                                    activeOverlay = StudioOverlay.VIDEO
                                },
                                onShowMessage = { appViewModel.emitEvent(ToastEvent.ErrorText(it)) },
                                onBack = { activeTab = StudioTab.HOME }
                            )

                            StudioTab.CREATIONS -> CreationsScreen(
                                items = creationsList,
                                onToggleFavorite = { item ->
                                    if (item.isGuestLocal) appViewModel.toggleGuestFavorite(item.id, !item.favorite)
                                    else cloudViewModel?.toggleFavorite(item.id, !item.favorite)
                                },
                                onDelete = { item ->
                                    if (item.isGuestLocal) appViewModel.deleteGuestProject(item.id)
                                    else cloudViewModel?.deleteProject(item.id)
                                },
                                onShowMessage = { appViewModel.emitEvent(ToastEvent.ErrorText(it)) }
                            )

                            StudioTab.PROFILE -> ProfileSettingsScreen(
                                isGuest = isGuest,
                                displayName = effectiveDisplayName,
                                email = userEmail,
                                photoUrl = userPhotoUrl,
                                localAvatarUri = localAvatarUri,
                                guestProjectCount = guestProjects.size,
                                onLanguageSelected = handleLanguageChange,
                                onUpdateDisplayName = { name ->
                                    cloudViewModel?.updateProfile(name, lang)
                                },
                                onAvatarPicked = { uri ->
                                    appViewModel.saveAvatarUri(userId, uri.toString())
                                },
                                onOpenAuth = onRequestUpgradeAuth,
                                onLogout = onLogout,
                                onDeleteAccount = {
                                    cloudViewModel?.deleteAccount(onDeleted = onLogout)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
