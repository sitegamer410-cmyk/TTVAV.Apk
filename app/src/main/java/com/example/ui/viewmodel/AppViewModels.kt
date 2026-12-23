package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppPreferences
import com.example.data.local.GuestProjectDao
import com.example.data.local.GuestProjectEntity
import com.example.data.model.DataUiState
import com.example.data.model.DisplayCreation
import com.example.data.model.GUEST_PROJECT_LIMIT
import com.example.data.model.ProjectSource
import com.example.data.model.ProjectType
import com.example.data.model.StreamUiState
import com.example.data.model.UserProfile
import com.example.data.model.VideoStoryboard
import com.example.data.model.VideoUiState
import com.example.data.repository.TtvavAiRepository
import com.example.data.repository.TtvavCloudRepository
import com.example.localization.AppLanguage
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val VM_TAG = "TtvavViewModel"

sealed interface ToastEvent {
    data object SavedCloud : ToastEvent
    data object SavedGuest : ToastEvent
    data object GuestLimitReached : ToastEvent
    data class GuestMigrated(val count: Int) : ToastEvent
    data object ProfileUpdated : ToastEvent
    data object AccountDeleted : ToastEvent
    data object AccountDeleteNeedsRelogin : ToastEvent
    data class ErrorText(val message: String) : ToastEvent
}

/**
 * App-scoped ViewModel handling language persistence, Guest Mode state, and Guest Room drafts.
 * Zero unauthenticated Firestore calls live here.
 */
class TtvavAppViewModel(
    private val preferences: AppPreferences,
    private val guestDao: GuestProjectDao,
    private val aiRepository: TtvavAiRepository = TtvavAiRepository()
) : ViewModel() {

    val language: StateFlow<AppLanguage> = preferences.selectedLanguage.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = AppLanguage.BN
    )

    val isGuestMode: StateFlow<Boolean> = preferences.isGuestMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = false
    )

    val guestProjects: StateFlow<List<DisplayCreation>> = guestDao.observeAll()
        .map { list -> list.map { it.toDisplayCreation() } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    // Cross-screen handoff text (e.g., Story -> Voice / Video or Dashboard quick idea)
    private val _handoffIdea = MutableStateFlow("")
    val handoffIdea: StateFlow<String> = _handoffIdea.asStateFlow()

    private val _handoffVoiceText = MutableStateFlow("")
    val handoffVoiceText: StateFlow<String> = _handoffVoiceText.asStateFlow()

    // AI generation states
    private val _storyState = MutableStateFlow<StreamUiState>(StreamUiState.Idle)
    val storyState: StateFlow<StreamUiState> = _storyState.asStateFlow()

    private val _voiceScriptState = MutableStateFlow<StreamUiState>(StreamUiState.Idle)
    val voiceScriptState: StateFlow<StreamUiState> = _voiceScriptState.asStateFlow()

    private val _videoState = MutableStateFlow<VideoUiState>(VideoUiState.Idle)
    val videoState: StateFlow<VideoUiState> = _videoState.asStateFlow()

    private val _events = MutableSharedFlow<ToastEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<ToastEvent> = _events.asSharedFlow()

    fun emitEvent(event: ToastEvent) {
        _events.tryEmit(event)
    }

    fun selectLanguage(newLang: AppLanguage) {
        viewModelScope.launch {
            preferences.setLanguage(newLang)
        }
    }

    fun enterGuestMode() {
        viewModelScope.launch {
            preferences.setGuestMode(true)
        }
    }

    fun exitGuestMode() {
        viewModelScope.launch {
            preferences.setGuestMode(false)
        }
    }

    fun acceptTermsLocally() {
        viewModelScope.launch {
            preferences.setTermsAccepted(true)
        }
    }

    fun observeAvatarUri(userKey: String) = preferences.observeLocalAvatarUri(userKey)

    fun saveAvatarUri(userKey: String, uri: String?) {
        viewModelScope.launch {
            preferences.setLocalAvatarUri(userKey, uri)
        }
    }

    fun setHandoffIdea(text: String) {
        _handoffIdea.value = text
    }

    fun consumeHandoffIdea(): String {
        val v = _handoffIdea.value
        _handoffIdea.value = ""
        return v
    }

    fun setHandoffVoiceText(text: String) {
        _handoffVoiceText.value = text
    }

    fun consumeHandoffVoiceText(): String {
        val v = _handoffVoiceText.value
        _handoffVoiceText.value = ""
        return v
    }

    fun resetStoryState() {
        _storyState.value = StreamUiState.Idle
    }

    fun resetVideoState() {
        _videoState.value = VideoUiState.Idle
    }

    fun generateStory(idea: String, mode: String, ageGroup: String, tone: String, lang: AppLanguage) {
        val trimmed = idea.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            _storyState.value = StreamUiState.Loading
            var finalAccumulated = ""
            try {
                aiRepository.streamStoryOrInfo(trimmed, mode, ageGroup, tone, lang).collect { text ->
                    finalAccumulated = text
                    _storyState.value = StreamUiState.Streaming(text)
                }
                if (finalAccumulated.isNotBlank()) {
                    _storyState.value = StreamUiState.Success(finalAccumulated)
                } else {
                    _storyState.value = StreamUiState.Error("EMPTY_RESPONSE")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Story generation timed out", e)
                _storyState.value = StreamUiState.Error("TIMEOUT")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Story generation failed", e)
                _storyState.value = StreamUiState.Error(e.localizedMessage ?: "AI_FAILED")
            }
        }
    }

    fun polishVoiceScript(ideaOrText: String, character: String, style: String, lang: AppLanguage) {
        val trimmed = ideaOrText.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            _voiceScriptState.value = StreamUiState.Loading
            try {
                val script = aiRepository.polishVoiceScript(trimmed, character, style, lang)
                _voiceScriptState.value = StreamUiState.Success(script)
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Voice script polish timed out", e)
                _voiceScriptState.value = StreamUiState.Error("TIMEOUT")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Voice script polish failed", e)
                _voiceScriptState.value = StreamUiState.Error(e.localizedMessage ?: "AI_FAILED")
            }
        }
    }

    fun clearVoiceScriptState() {
        _voiceScriptState.value = StreamUiState.Idle
    }

    fun generateVideoStoryboard(
        idea: String,
        videoStyle: String,
        duration: String,
        includeVoice: Boolean,
        includeSubtitles: Boolean,
        lang: AppLanguage
    ) {
        val trimmed = idea.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            _videoState.value = VideoUiState.Loading
            try {
                val board: VideoStoryboard = aiRepository.generateVideoStoryboard(
                    idea = trimmed,
                    videoStyle = videoStyle,
                    duration = duration,
                    includeVoice = includeVoice,
                    includeSubtitles = includeSubtitles,
                    language = lang
                )
                _videoState.value = VideoUiState.Success(board)
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Video storyboard timed out", e)
                _videoState.value = VideoUiState.Error("TIMEOUT")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Video storyboard generation failed", e)
                _videoState.value = VideoUiState.Error(e.localizedMessage ?: "AI_FAILED")
            }
        }
    }

    fun saveGuestProject(
        title: String,
        type: ProjectType,
        language: AppLanguage,
        prompt: String,
        content: String,
        subtitle: String = "",
        voiceStyle: String = "",
        ageGroup: String = "",
        videoStyle: String = "",
        durationLabel: String = "",
        scenePrompts: List<String> = emptyList()
    ) {
        viewModelScope.launch {
            val currentCount = guestDao.count()
            if (currentCount >= GUEST_PROJECT_LIMIT) {
                _events.emit(ToastEvent.GuestLimitReached)
                return@launch
            }
            guestDao.insert(
                GuestProjectEntity.fromCreation(
                    title = title,
                    type = type,
                    language = language,
                    prompt = prompt,
                    content = content,
                    subtitle = subtitle,
                    voiceStyle = voiceStyle,
                    ageGroup = ageGroup,
                    videoStyle = videoStyle,
                    durationLabel = durationLabel,
                    scenePrompts = scenePrompts
                )
            )
            _events.emit(ToastEvent.SavedGuest)
        }
    }

    fun toggleGuestFavorite(localId: String, favorite: Boolean) {
        viewModelScope.launch {
            guestDao.setFavorite(localId, favorite)
        }
    }

    fun deleteGuestProject(localId: String) {
        viewModelScope.launch {
            guestDao.deleteById(localId)
        }
    }

    suspend fun getGuestEntitiesOnce(): List<GuestProjectEntity> = guestDao.getAllOnce()

    suspend fun clearAllGuestProjects() {
        guestDao.deleteAll()
    }
}

/**
 * Authenticated per-user ViewModel keyed by Firebase UID.
 * Never instantiated when unauthenticated.
 */
class UserCloudViewModel(
    private val cloudRepository: TtvavCloudRepository,
    private val currentUserId: String,
    private val appViewModel: TtvavAppViewModel
) : ViewModel() {

    val profileState: StateFlow<DataUiState<UserProfile?>> =
        cloudRepository.observeProfile(currentUserId)
            .map<UserProfile?, DataUiState<UserProfile?>> { DataUiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(VM_TAG, "Error observing profile", root)
                emit(DataUiState.Error(root.message ?: "Failed to load profile"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = DataUiState.Loading
            )

    val projectsState: StateFlow<DataUiState<List<DisplayCreation>>> =
        cloudRepository.observeProjects(currentUserId)
            .map<List<DisplayCreation>, DataUiState<List<DisplayCreation>>> { DataUiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(VM_TAG, "Error observing projects", root)
                emit(DataUiState.Error(root.message ?: "Failed to load projects"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = DataUiState.Loading
            )

    init {
        viewModelScope.launch {
            cloudRepository.ensureUserProfile(preferredLanguage = appViewModel.language.value)
            migrateAnyPendingGuestProjects()
        }
    }

    private suspend fun migrateAnyPendingGuestProjects() {
        val guestItems = appViewModel.getGuestEntitiesOnce()
        if (guestItems.isEmpty()) return
        val result = cloudRepository.migrateGuestProjects(guestItems)
        result.onSuccess { count ->
            if (count > 0) {
                appViewModel.clearAllGuestProjects()
                appViewModel.emitEvent(ToastEvent.GuestMigrated(count))
            }
        }
    }

    fun syncLanguageToCloud(language: AppLanguage) {
        viewModelScope.launch {
            cloudRepository.updatePreferredLanguage(language)
        }
    }

    fun updateProfile(displayName: String, language: AppLanguage) {
        viewModelScope.launch {
            val res = cloudRepository.updateProfile(displayName, language)
            if (res.isSuccess) {
                appViewModel.selectLanguage(language)
                appViewModel.emitEvent(ToastEvent.ProfileUpdated)
            } else {
                appViewModel.emitEvent(
                    ToastEvent.ErrorText(res.exceptionOrNull()?.localizedMessage ?: "Profile update failed")
                )
            }
        }
    }

    fun saveCloudProject(
        title: String,
        type: ProjectType,
        language: AppLanguage,
        prompt: String,
        content: String,
        subtitle: String = "",
        voiceStyle: String = "",
        ageGroup: String = "",
        videoStyle: String = "",
        durationLabel: String = "",
        scenePrompts: List<String> = emptyList()
    ) {
        viewModelScope.launch {
            val res = cloudRepository.saveProject(
                title = title,
                type = type,
                language = language,
                prompt = prompt,
                content = content,
                subtitle = subtitle,
                voiceStyle = voiceStyle,
                ageGroup = ageGroup,
                videoStyle = videoStyle,
                durationLabel = durationLabel,
                scenePrompts = scenePrompts,
                source = ProjectSource.CLOUD
            )
            if (res.isSuccess) {
                appViewModel.emitEvent(ToastEvent.SavedCloud)
            } else {
                appViewModel.emitEvent(
                    ToastEvent.ErrorText(res.exceptionOrNull()?.localizedMessage ?: "Failed to save project")
                )
            }
        }
    }

    fun toggleFavorite(projectId: String, favorite: Boolean) {
        viewModelScope.launch {
            cloudRepository.toggleFavorite(projectId, favorite)
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            cloudRepository.deleteProject(projectId)
        }
    }

    fun deleteAccount(onDeleted: () -> Unit) {
        viewModelScope.launch {
            val res = cloudRepository.deleteAccountAndData()
            if (res.isSuccess) {
                appViewModel.emitEvent(ToastEvent.AccountDeleted)
                onDeleted()
            } else {
                val err = res.exceptionOrNull()
                if (err is FirebaseAuthRecentLoginRequiredException) {
                    appViewModel.emitEvent(ToastEvent.AccountDeleteNeedsRelogin)
                } else {
                    appViewModel.emitEvent(
                        ToastEvent.ErrorText(err?.localizedMessage ?: "Delete account failed")
                    )
                }
            }
        }
    }
}
