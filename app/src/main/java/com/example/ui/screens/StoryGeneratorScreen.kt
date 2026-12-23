package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ProjectType
import com.example.data.model.StreamUiState
import com.example.localization.AppLanguage
import com.example.localization.LocalAppLanguage
import com.example.localization.LocalAppStrings
import com.example.ui.components.GradientActionButton
import com.example.ui.components.copyToClipboard
import com.example.ui.components.shareText
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicCardStroke
import com.example.ui.theme.CosmicSurfaceElevated
import com.example.ui.theme.CreatorCoral
import com.example.ui.theme.CreatorEmerald
import com.example.ui.theme.CreatorViolet
import com.example.ui.theme.DarkInk
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.StoryBlueDeep
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun StoryGeneratorScreen(
    initialIdea: String,
    storyState: StreamUiState,
    onGenerate: (idea: String, mode: String, ageGroup: String, tone: String, language: AppLanguage) -> Unit,
    onSave: (title: String, prompt: String, content: String, ageGroup: String, type: ProjectType) -> Unit,
    onSendToVoice: (String) -> Unit,
    onSendToVideo: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val context = LocalContext.current

    var idea by remember { mutableStateOf(initialIdea) }
    LaunchedEffect(initialIdea) {
        if (initialIdea.isNotBlank()) idea = initialIdea
    }

    val modes = listOf("Story" to s.storyModeStory, "Educational Information" to s.storyModeInfo, "Video Script" to s.storyModeScript)
    val ages = listOf("5-9", "10-15", "16+")
    val tones = listOf("Happy" to s.toneHappy, "Adventure" to s.toneAdventure, "Educational" to s.toneEducational, "Inspirational" to s.toneInspirational)

    var selectedMode by remember { mutableStateOf(modes.first().first) }
    var selectedAge by remember { mutableStateOf(ages[1]) }
    var selectedTone by remember { mutableStateOf(tones.first().first) }
    var localValidationError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("story_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.backBtn, tint = TextPrimary)
            }
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = s.storyScreenTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
        }

        Spacer(Modifier.height(14.dp))

        // Mode chips
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            modes.forEach { (key, label) ->
                FilterChip(
                    selected = selectedMode == key,
                    onClick = { selectedMode = key },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = StudioBlue,
                        selectedLabelColor = TextPrimary,
                        containerColor = CosmicSurfaceElevated,
                        labelColor = TextSecondary
                    ),
                    modifier = Modifier.testTag("story_mode_${key.replace(" ", "_").lowercase()}")
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(s.ageGroupLabel, style = MaterialTheme.typography.labelLarge, color = TextSecondary)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ages.forEach { age ->
                FilterChip(
                    selected = selectedAge == age,
                    onClick = { selectedAge = age },
                    label = { Text(age) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricCyan,
                        selectedLabelColor = DarkInk,
                        containerColor = CosmicSurfaceElevated,
                        labelColor = TextSecondary
                    )
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(s.toneLabel, style = MaterialTheme.typography.labelLarge, color = TextSecondary)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tones.forEach { (key, label) ->
                FilterChip(
                    selected = selectedTone == key,
                    onClick = { selectedTone = key },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = StoryBlueDeep,
                        selectedLabelColor = TextPrimary,
                        containerColor = CosmicSurfaceElevated,
                        labelColor = TextSecondary
                    )
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        OutlinedTextField(
            value = idea,
            onValueChange = {
                idea = it
                localValidationError = null
            },
            label = { Text(s.ideaLabel) },
            placeholder = { Text(s.storyIdeaHint) },
            minLines = 3,
            maxLines = 5,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("story_idea_input"),
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ElectricCyan,
                unfocusedBorderColor = CosmicCardStroke,
                focusedContainerColor = CosmicSurfaceElevated,
                unfocusedContainerColor = CosmicSurfaceElevated,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            )
        )

        if (localValidationError != null) {
            Spacer(Modifier.height(6.dp))
            Text(localValidationError.orEmpty(), color = CreatorCoral, style = MaterialTheme.typography.bodyMedium)
        }

        Spacer(Modifier.height(14.dp))

        GradientActionButton(
            text = if (storyState is StreamUiState.Loading) s.generatingStory else s.generateStoryBtn,
            icon = Icons.Rounded.AutoAwesome,
            enabled = storyState !is StreamUiState.Loading,
            colors = listOf(StudioBlue, ElectricCyan),
            testTag = "story_generate_button",
            onClick = {
                if (idea.trim().isEmpty()) {
                    localValidationError = s.promptRequiredError
                } else {
                    onGenerate(idea.trim(), selectedMode, selectedAge, selectedTone, lang)
                }
            }
        )

        Spacer(Modifier.height(18.dp))

        AnimatedVisibility(visible = storyState is StreamUiState.Loading) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = CosmicCard,
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = ElectricCyan, strokeWidth = 2.5.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(s.generatingStory, color = TextPrimary, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }

        when (storyState) {
            is StreamUiState.Streaming, is StreamUiState.Success -> {
                val text = if (storyState is StreamUiState.Streaming) storyState.text else (storyState as StreamUiState.Success).text
                val derivedTitle = text.lineSequence().firstOrNull { it.isNotBlank() }?.take(80) ?: idea.take(60)
                val isDone = storyState is StreamUiState.Success

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("story_result_card"),
                    shape = RoundedCornerShape(20.dp),
                    color = CosmicCard,
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextPrimary
                        )
                        if (isDone) {
                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AssistChip(
                                    onClick = {
                                        onSave(derivedTitle, idea.trim(), text, selectedAge, ProjectType.STORY)
                                    },
                                    label = { Text(s.saveBtn) },
                                    leadingIcon = { Icon(Icons.Rounded.BookmarkAdd, null, tint = CreatorEmerald, modifier = Modifier.size(18.dp)) },
                                    colors = AssistChipDefaults.assistChipColors(containerColor = CosmicSurfaceElevated, labelColor = TextPrimary),
                                    modifier = Modifier.testTag("story_save_button")
                                )
                                AssistChip(
                                    onClick = {
                                        copyToClipboard(context, derivedTitle, text)
                                        onShowMessage(s.copiedMsg)
                                    },
                                    label = { Text(s.copyBtn) },
                                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, null, tint = ElectricCyan, modifier = Modifier.size(18.dp)) },
                                    colors = AssistChipDefaults.assistChipColors(containerColor = CosmicSurfaceElevated, labelColor = TextPrimary)
                                )
                                AssistChip(
                                    onClick = { shareText(context, derivedTitle, text) },
                                    label = { Text(s.shareBtn) },
                                    leadingIcon = { Icon(Icons.Rounded.Share, null, tint = ElectricCyan, modifier = Modifier.size(18.dp)) },
                                    colors = AssistChipDefaults.assistChipColors(containerColor = CosmicSurfaceElevated, labelColor = TextPrimary)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onSendToVoice(text) },
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, CreatorEmerald.copy(alpha = 0.6f))
                                ) {
                                    Icon(Icons.Rounded.GraphicEq, null, tint = CreatorEmerald, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(s.sendToVoice, color = CreatorEmerald, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onSendToVideo(idea.ifBlank { derivedTitle }) },
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, CreatorViolet.copy(alpha = 0.6f))
                                ) {
                                    Icon(Icons.Rounded.MovieCreation, null, tint = CreatorViolet, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(s.sendToVideo, color = CreatorViolet, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            is StreamUiState.Error -> {
                val msg = when (storyState.message) {
                    "TIMEOUT" -> s.timeoutError
                    "EMPTY_RESPONSE" -> s.emptyResponseError
                    else -> "${s.aiErrorPrefix}${storyState.message}"
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = CreatorCoral.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, CreatorCoral.copy(alpha = 0.5f))
                ) {
                    Text(msg, color = TextPrimary, modifier = Modifier.padding(14.dp))
                }
            }

            else -> Unit
        }
        Spacer(Modifier.height(24.dp))
    }
}
