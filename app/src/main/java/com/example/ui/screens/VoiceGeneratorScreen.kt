package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.media.VoiceSynthesizer
import com.example.data.model.ProjectType
import com.example.data.model.StreamUiState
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
import com.example.ui.theme.DarkInk
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoiceGreenDeep
import kotlin.math.sin

@Composable
fun VoiceGeneratorScreen(
    initialText: String,
    voiceScriptState: StreamUiState,
    synthesizer: VoiceSynthesizer,
    onPolishScript: (text: String, character: String, style: String, lang: AppLanguage) -> Unit,
    onClearScriptState: () -> Unit,
    onSave: (title: String, prompt: String, content: String, voiceStyle: String, type: ProjectType) -> Unit,
    onBack: () -> Unit
) {
    BackHandler {
        synthesizer.stop()
        onBack()
    }

    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val isSpeaking by synthesizer.isSpeaking.collectAsStateWithLifecycle()
    val ttsUnavailable by synthesizer.isUnavailable.collectAsStateWithLifecycle()

    var scriptText by remember { mutableStateOf(initialText) }
    LaunchedEffect(initialText) {
        if (initialText.isNotBlank()) scriptText = initialText
    }
    LaunchedEffect(voiceScriptState) {
        if (voiceScriptState is StreamUiState.Success) {
            scriptText = voiceScriptState.text
            onClearScriptState()
        }
    }

    val characters = listOf(
        "Male" to (s.voiceMale to 0.85f),
        "Female" to (s.voiceFemale to 1.15f),
        "Child" to (s.voiceChild to 1.45f),
        "Elderly" to (s.voiceElderly to 0.72f)
    )
    val styles = listOf(
        "Narrator" to (s.voiceStyleNarrator to 0.95f),
        "Happy" to (s.voiceStyleHappy to 1.12f),
        "Dramatic" to (s.voiceStyleDramatic to 0.88f),
        "Calm" to (s.voiceStyleCalm to 0.82f)
    )

    var selectedChar by remember { mutableStateOf(characters.first().first) }
    var selectedStyle by remember { mutableStateOf(styles.first().first) }
    var pitch by remember { mutableFloatStateOf(0.85f) }
    var speed by remember { mutableFloatStateOf(0.95f) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val transition = rememberInfiniteTransition(label = "wave")
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
        label = "phase"
    )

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
                modifier = Modifier.testTag("voice_back_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.backBtn, tint = TextPrimary)
            }
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = CreatorEmerald, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(8.dp))
            Text(s.voiceScreenTitle, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
        }

        Spacer(Modifier.height(14.dp))

        // Live animated waveform studio card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = CosmicCard,
            border = BorderStroke(1.dp, CreatorEmerald.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(76.dp)
                ) {
                    val barCount = 28
                    val spacing = size.width / barCount
                    for (i in 0 until barCount) {
                        val amp = if (isSpeaking) {
                            (0.32f + 0.62f * kotlin.math.abs(sin(wavePhase + i * 0.45f)))
                        } else {
                            (0.14f + 0.14f * kotlin.math.abs(sin(i * 0.6f)))
                        }
                        val barH = size.height * amp
                        val x = i * spacing + spacing * 0.25f
                        val y = (size.height - barH) / 2f
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(ElectricCyan, CreatorEmerald)
                            ),
                            topLeft = Offset(x, y),
                            size = Size(spacing * 0.45f, barH),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (isSpeaking) s.voiceSpeaking else s.voiceReady,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSpeaking) CreatorEmerald else TextSecondary
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        Text(s.voiceCharacterLabel, style = MaterialTheme.typography.labelLarge, color = TextSecondary)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            characters.forEach { (key, meta) ->
                FilterChip(
                    selected = selectedChar == key,
                    onClick = {
                        selectedChar = key
                        pitch = meta.second
                    },
                    label = { Text(meta.first) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CreatorEmerald,
                        selectedLabelColor = DarkInk,
                        containerColor = CosmicSurfaceElevated,
                        labelColor = TextSecondary
                    )
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(s.voiceStyleLabel, style = MaterialTheme.typography.labelLarge, color = TextSecondary)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            styles.forEach { (key, meta) ->
                FilterChip(
                    selected = selectedStyle == key,
                    onClick = {
                        selectedStyle = key
                        speed = meta.second
                    },
                    label = { Text(meta.first) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VoiceGreenDeep,
                        selectedLabelColor = TextPrimary,
                        containerColor = CosmicSurfaceElevated,
                        labelColor = TextSecondary
                    )
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Text("${s.voiceSpeedLabel}: ${"%.2f".format(speed)}x", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        Slider(
            value = speed,
            onValueChange = { speed = it },
            valueRange = 0.65f..1.6f,
            colors = SliderDefaults.colors(thumbColor = CreatorEmerald, activeTrackColor = CreatorEmerald)
        )
        Text("${s.voicePitchLabel}: ${"%.2f".format(pitch)}", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        Slider(
            value = pitch,
            onValueChange = { pitch = it },
            valueRange = 0.65f..1.6f,
            colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan)
        )

        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = scriptText,
            onValueChange = {
                scriptText = it
                statusMessage = null
            },
            label = { Text(s.voiceScriptLabel) },
            placeholder = { Text(s.voiceScriptHint) },
            minLines = 4,
            maxLines = 7,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("voice_script_input"),
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CreatorEmerald,
                unfocusedBorderColor = CosmicCardStroke,
                focusedContainerColor = CosmicSurfaceElevated,
                unfocusedContainerColor = CosmicSurfaceElevated,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            )
        )

        Spacer(Modifier.height(10.dp))

        OutlinedButton(
            onClick = {
                if (scriptText.trim().isEmpty()) {
                    statusMessage = s.promptRequiredError
                } else {
                    onPolishScript(scriptText.trim(), selectedChar, selectedStyle, lang)
                }
            },
            enabled = voiceScriptState !is StreamUiState.Loading,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("voice_polish_button"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f))
        ) {
            Icon(Icons.Rounded.AutoAwesome, null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(s.enhanceScriptBtn, color = ElectricCyan)
        }

        Spacer(Modifier.height(10.dp))

        GradientActionButton(
            text = if (isSpeaking) s.stopVoice else s.playVoice,
            icon = if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
            colors = if (isSpeaking) listOf(CreatorCoral, Color(0xFFD62839)) else listOf(Color(0xFF0BB86B), VoiceGreenDeep),
            testTag = "voice_play_button",
            onClick = {
                if (isSpeaking) {
                    synthesizer.stop()
                } else if (scriptText.trim().isEmpty()) {
                    statusMessage = s.promptRequiredError
                } else {
                    val started = synthesizer.speak(
                        text = scriptText.trim(),
                        language = lang,
                        pitch = pitch,
                        speechRate = speed
                    )
                    if (!started) {
                        statusMessage = s.voiceTtsUnavailable
                    }
                }
            }
        )

        if (statusMessage != null || ttsUnavailable) {
            Spacer(Modifier.height(10.dp))
            Surface(
                color = CreatorCoral.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = statusMessage ?: s.voiceTtsUnavailable,
                    color = TextPrimary,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (voiceScriptState is StreamUiState.Error) {
            Spacer(Modifier.height(10.dp))
            Surface(
                color = CreatorCoral.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${s.aiErrorPrefix}${voiceScriptState.message}",
                    color = TextPrimary,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AssistChip(
                onClick = {
                    val trimmed = scriptText.trim()
                    if (trimmed.isEmpty()) {
                        statusMessage = s.promptRequiredError
                    } else {
                        onSave(
                            trimmed.lineSequence().first().take(60),
                            trimmed.take(200),
                            trimmed,
                            "$selectedChar • $selectedStyle",
                            ProjectType.VOICE
                        )
                    }
                },
                label = { Text(s.saveBtn) },
                leadingIcon = { Icon(Icons.Rounded.BookmarkAdd, null, tint = CreatorEmerald, modifier = Modifier.size(18.dp)) },
                colors = AssistChipDefaults.assistChipColors(containerColor = CosmicSurfaceElevated, labelColor = TextPrimary),
                modifier = Modifier.testTag("voice_save_button")
            )
            AssistChip(
                onClick = {
                    if (scriptText.isNotBlank()) {
                        shareText(context, s.voiceScreenTitle, scriptText)
                    }
                },
                label = { Text(s.shareBtn) },
                leadingIcon = { Icon(Icons.Rounded.Share, null, tint = ElectricCyan, modifier = Modifier.size(18.dp)) },
                colors = AssistChipDefaults.assistChipColors(containerColor = CosmicSurfaceElevated, labelColor = TextPrimary)
            )
        }

        Spacer(Modifier.height(12.dp))
        Surface(
            color = CosmicSurfaceElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, CosmicCardStroke),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Rounded.Info, null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(s.voiceTtsNotice, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
