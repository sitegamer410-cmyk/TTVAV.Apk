package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.media.VoiceSynthesizer
import com.example.data.model.ProjectType
import com.example.data.model.VideoStoryboard
import com.example.data.model.VideoUiState
import com.example.localization.AppLanguage
import com.example.localization.LocalAppLanguage
import com.example.localization.LocalAppStrings
import com.example.ui.components.GradientActionButton
import com.example.ui.components.shareText
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicCardStroke
import com.example.ui.theme.CosmicSurfaceElevated
import com.example.ui.theme.CreatorCoral
import com.example.ui.theme.CreatorEmerald
import com.example.ui.theme.CreatorGold
import com.example.ui.theme.CreatorMagenta
import com.example.ui.theme.CreatorViolet
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VideoPurpleDeep
import kotlinx.coroutines.delay

@Composable
fun VideoGeneratorScreen(
    initialIdea: String,
    videoState: VideoUiState,
    synthesizer: VoiceSynthesizer,
    onGenerate: (
        idea: String,
        style: String,
        duration: String,
        includeVoice: Boolean,
        includeSubtitles: Boolean,
        lang: AppLanguage
    ) -> Unit,
    onSave: (
        title: String,
        prompt: String,
        content: String,
        subtitle: String,
        videoStyle: String,
        durationLabel: String,
        scenePrompts: List<String>,
        type: ProjectType
    ) -> Unit,
    onBack: () -> Unit
) {
    BackHandler {
        synthesizer.stop()
        onBack()
    }

    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val context = LocalContext.current

    var idea by remember { mutableStateOf(initialIdea) }
    LaunchedEffect(initialIdea) {
        if (initialIdea.isNotBlank()) idea = initialIdea
    }

    val styles = listOf(
        "3D Cartoon" to s.videoStyleCartoon,
        "Pixar Adventure" to s.videoStylePixar,
        "Anime Magic" to s.videoStyleAnime,
        "Storybook Art" to s.videoStyleStorybook
    )
    val durations = listOf("0:15", "0:30", "1:00")

    var selectedStyle by remember { mutableStateOf(styles.first().first) }
    var selectedDuration by remember { mutableStateOf(durations[1]) }
    var includeVoice by remember { mutableStateOf(true) }
    var includeSubtitles by remember { mutableStateOf(true) }
    var localError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = {
                    synthesizer.stop()
                    onBack()
                },
                modifier = Modifier.testTag("video_back_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.backBtn, tint = TextPrimary)
            }
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Rounded.MovieCreation, contentDescription = null, tint = CreatorViolet, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(8.dp))
            Text(s.videoScreenTitle, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
        }

        Spacer(Modifier.height(14.dp))

        OutlinedTextField(
            value = idea,
            onValueChange = {
                idea = it
                localError = null
            },
            label = { Text(s.ideaLabel) },
            placeholder = { Text(s.videoIdeaHint) },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("video_idea_input"),
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CreatorViolet,
                unfocusedBorderColor = CosmicCardStroke,
                focusedContainerColor = CosmicSurfaceElevated,
                unfocusedContainerColor = CosmicSurfaceElevated,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            )
        )

        if (localError != null) {
            Spacer(Modifier.height(6.dp))
            Text(localError.orEmpty(), color = CreatorCoral, style = MaterialTheme.typography.bodyMedium)
        }

        Spacer(Modifier.height(12.dp))
        Text(s.videoStyleLabel, style = MaterialTheme.typography.labelLarge, color = TextSecondary)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            styles.forEach { (key, label) ->
                FilterChip(
                    selected = selectedStyle == key,
                    onClick = { selectedStyle = key },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CreatorViolet,
                        selectedLabelColor = Color.White,
                        containerColor = CosmicSurfaceElevated,
                        labelColor = TextSecondary
                    )
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(s.videoDurationLabel, style = MaterialTheme.typography.labelLarge, color = TextSecondary)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            durations.forEach { dur ->
                FilterChip(
                    selected = selectedDuration == dur,
                    onClick = { selectedDuration = dur },
                    label = { Text(dur) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VideoPurpleDeep,
                        selectedLabelColor = Color.White,
                        containerColor = CosmicSurfaceElevated,
                        labelColor = TextSecondary
                    )
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(s.includeVoiceLabel, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
            Switch(
                checked = includeVoice,
                onCheckedChange = { includeVoice = it },
                colors = SwitchDefaults.colors(checkedTrackColor = CreatorEmerald)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(s.includeSubtitleLabel, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
            Switch(
                checked = includeSubtitles,
                onCheckedChange = { includeSubtitles = it },
                colors = SwitchDefaults.colors(checkedTrackColor = ElectricCyan)
            )
        }

        Spacer(Modifier.height(12.dp))
        GradientActionButton(
            text = if (videoState is VideoUiState.Loading) s.generatingVideo else s.generateVideoBtn,
            icon = Icons.Rounded.AutoAwesome,
            enabled = videoState !is VideoUiState.Loading,
            colors = listOf(CreatorViolet, CreatorMagenta),
            testTag = "video_generate_button",
            onClick = {
                if (idea.trim().isEmpty()) {
                    localError = s.promptRequiredError
                } else {
                    synthesizer.stop()
                    onGenerate(idea.trim(), selectedStyle, selectedDuration, includeVoice, includeSubtitles, lang)
                }
            }
        )

        Spacer(Modifier.height(16.dp))

        when (videoState) {
            is VideoUiState.Loading -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = CosmicCard,
                    border = BorderStroke(1.dp, CreatorViolet.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), color = CreatorViolet, strokeWidth = 2.5.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(s.generatingVideo, color = TextPrimary)
                    }
                }
            }

            is VideoUiState.Success -> {
                StoryboardPreviewPlayer(
                    storyboard = videoState.storyboard,
                    language = lang,
                    includeVoice = includeVoice,
                    includeSubtitles = includeSubtitles,
                    synthesizer = synthesizer,
                    onSave = {
                        val b = videoState.storyboard
                        val scriptContent = b.scenes.joinToString("\n\n") { sc ->
                            "Scene ${sc.sceneNumber}: ${sc.visualPrompt}\nNarration: ${sc.narration}"
                        }
                        onSave(
                            b.title,
                            idea.trim(),
                            scriptContent,
                            b.subtitle,
                            selectedStyle,
                            b.durationLabel,
                            b.scenes.map { it.visualPrompt.take(350) },
                            ProjectType.VIDEO
                        )
                    },
                    onShare = {
                        val b = videoState.storyboard
                        val text = buildString {
                            appendLine(b.title)
                            appendLine(b.subtitle)
                            appendLine()
                            b.scenes.forEach {
                                appendLine("Scene ${it.sceneNumber}: ${it.visualPrompt}")
                                appendLine("\"${it.narration}\"")
                                appendLine()
                            }
                        }
                        shareText(context, b.title, text)
                    }
                )
            }

            is VideoUiState.Error -> {
                val msg = when (videoState.message) {
                    "TIMEOUT" -> s.timeoutError
                    "EMPTY_RESPONSE" -> s.emptyResponseError
                    else -> "${s.aiErrorPrefix}${videoState.message}"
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

        Spacer(Modifier.height(14.dp))
        Surface(
            color = CosmicSurfaceElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, CosmicCardStroke),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Rounded.Info, null, tint = CreatorViolet, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(s.videoRenderNotice, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun StoryboardPreviewPlayer(
    storyboard: VideoStoryboard,
    language: AppLanguage,
    includeVoice: Boolean,
    includeSubtitles: Boolean,
    synthesizer: VoiceSynthesizer,
    onSave: () -> Unit,
    onShare: () -> Unit
) {
    val s = LocalAppStrings.current
    val scenes = storyboard.scenes
    var currentIndex by remember(storyboard) { mutableIntStateOf(0) }
    var isPlaying by remember(storyboard) { mutableStateOf(false) }

    LaunchedEffect(isPlaying, currentIndex, storyboard) {
        if (isPlaying && scenes.isNotEmpty()) {
            val scene = scenes[currentIndex]
            if (includeVoice) {
                synthesizer.speak(scene.narration, language, pitch = 1.0f, speechRate = 0.96f)
            }
            delay(4800L)
            if (currentIndex + 1 < scenes.size) {
                currentIndex++
            } else {
                isPlaying = false
                currentIndex = 0
                synthesizer.stop()
            }
        }
    }

    if (scenes.isEmpty()) return

    val activeScene = scenes[currentIndex]
    val sceneColor = remember(activeScene.moodColorHex) {
        try {
            Color(android.graphics.Color.parseColor(activeScene.moodColorHex))
        } catch (_: Exception) {
            CreatorViolet
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "${s.storyboardPreview}: ${storyboard.title}",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary
        )
        Spacer(Modifier.height(8.dp))

        // Phone-frame animated preview player echoing the TTVAV banner
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .border(2.5.dp, ElectricCyan.copy(alpha = 0.65f), RoundedCornerShape(24.dp)),
            shape = RoundedCornerShape(24.dp),
            color = Color.Black
        ) {
            AnimatedContent(
                targetState = activeScene,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "sceneAnim"
            ) { scene ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(sceneColor.copy(alpha = 0.9f), CosmicBackground, VideoPurpleDeep)
                            )
                        )
                        .padding(18.dp)
                ) {
                    Text(
                        text = s.sceneLabel(scene.sceneNumber, scenes.size),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = CreatorGold,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                    Text(
                        text = storyboard.durationLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )

                    Text(
                        text = scene.visualPrompt,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 8.dp)
                    )

                    if (includeSubtitles) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Black.copy(alpha = 0.7f))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = scene.subtitleText,
                                style = MaterialTheme.typography.labelLarge,
                                color = CreatorGold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { (currentIndex + 1).toFloat() / scenes.size.toFloat() },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            color = ElectricCyan,
            trackColor = CosmicCardStroke
        )
        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AssistChip(
                onClick = {
                    if (isPlaying) {
                        isPlaying = false
                        synthesizer.stop()
                    } else {
                        isPlaying = true
                    }
                },
                label = { Text(if (isPlaying) s.pausePreview else s.playPreview) },
                leadingIcon = {
                    Icon(
                        if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        null,
                        tint = CreatorEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                },
                colors = AssistChipDefaults.assistChipColors(containerColor = CosmicSurfaceElevated, labelColor = TextPrimary),
                modifier = Modifier.testTag("video_play_preview_button")
            )
            IconButton(
                onClick = {
                    synthesizer.stop()
                    currentIndex = (currentIndex + 1) % scenes.size
                }
            ) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next Scene", tint = ElectricCyan)
            }
            Spacer(Modifier.weight(1f))
            AssistChip(
                onClick = onSave,
                label = { Text(s.saveBtn) },
                leadingIcon = { Icon(Icons.Rounded.BookmarkAdd, null, tint = CreatorGold, modifier = Modifier.size(18.dp)) },
                colors = AssistChipDefaults.assistChipColors(containerColor = CosmicSurfaceElevated, labelColor = TextPrimary),
                modifier = Modifier.testTag("video_save_button")
            )
            IconButton(onClick = onShare) {
                Icon(Icons.Rounded.Share, contentDescription = s.shareBtn, tint = ElectricCyan)
            }
        }

        Spacer(Modifier.height(10.dp))
        scenes.forEachIndexed { idx, sc ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clickable {
                        synthesizer.stop()
                        currentIndex = idx
                    },
                shape = RoundedCornerShape(14.dp),
                color = if (idx == currentIndex) CosmicCard else CosmicSurfaceElevated,
                border = BorderStroke(1.dp, if (idx == currentIndex) ElectricCyan else CosmicCardStroke)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = s.sceneLabel(sc.sceneNumber, scenes.size),
                        style = MaterialTheme.typography.labelLarge.copy(color = CreatorGold)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(sc.visualPrompt, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text("“${sc.narration}”", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }
        }
    }
}
