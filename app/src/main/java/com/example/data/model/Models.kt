package com.example.data.model

import androidx.annotation.Keep
import com.example.localization.AppLanguage
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val GUEST_PROJECT_LIMIT = 5

enum class ProjectType {
    STORY,
    VOICE,
    VIDEO;

    companion object {
        fun fromRaw(raw: String?): ProjectType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: STORY
    }
}

enum class ProjectSource {
    CLOUD,
    MIGRATED_GUEST;

    companion object {
        fun fromRaw(raw: String?): ProjectSource =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CLOUD
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val preferredLanguage: String = AppLanguage.BN.code,
    val termsAccepted: Boolean = false,
    val guestMigratedCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun languageEnum(): AppLanguage = AppLanguage.fromCode(preferredLanguage)
}

@Keep
@IgnoreExtraProperties
data class CreationProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val type: String = ProjectType.STORY.name,
    val language: String = AppLanguage.BN.code,
    val prompt: String = "",
    val content: String = "",
    val subtitle: String = "",
    val voiceStyle: String = "",
    val ageGroup: String = "",
    val videoStyle: String = "",
    val durationLabel: String = "",
    val scenePrompts: List<String> = emptyList(),
    val favorite: Boolean = false,
    val source: String = ProjectSource.CLOUD.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun typeEnum(): ProjectType = ProjectType.fromRaw(type)
    fun languageEnum(): AppLanguage = AppLanguage.fromCode(language)
    fun sourceEnum(): ProjectSource = ProjectSource.fromRaw(source)
}

/**
 * Unified UI model displayed in My Creations whether backed by Firestore (cloud) or Room (guest).
 */
data class DisplayCreation(
    val id: String,
    val title: String,
    val type: ProjectType,
    val language: AppLanguage,
    val prompt: String,
    val content: String,
    val subtitle: String = "",
    val voiceStyle: String = "",
    val ageGroup: String = "",
    val videoStyle: String = "",
    val durationLabel: String = "",
    val scenePrompts: List<String> = emptyList(),
    val favorite: Boolean = false,
    val isGuestLocal: Boolean = false,
    val sourceTag: ProjectSource = ProjectSource.CLOUD,
    val createdMillis: Long = System.currentTimeMillis()
)

data class VideoScene(
    val sceneNumber: Int,
    val visualPrompt: String,
    val narration: String,
    val subtitleText: String,
    val moodColorHex: String
)

data class VideoStoryboard(
    val title: String,
    val subtitle: String,
    val summary: String,
    val durationLabel: String,
    val scenes: List<VideoScene>
)

sealed interface StreamUiState {
    data object Idle : StreamUiState
    data object Loading : StreamUiState
    data class Streaming(val text: String) : StreamUiState
    data class Success(val text: String) : StreamUiState
    data class Error(val message: String) : StreamUiState
}

sealed interface VideoUiState {
    data object Idle : VideoUiState
    data object Loading : VideoUiState
    data class Success(val storyboard: VideoStoryboard) : VideoUiState
    data class Error(val message: String) : VideoUiState
}

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}
