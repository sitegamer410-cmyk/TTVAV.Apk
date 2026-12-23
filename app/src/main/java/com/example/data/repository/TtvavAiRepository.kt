package com.example.data.repository

import android.util.Log
import com.example.data.model.VideoScene
import com.example.data.model.VideoStoryboard
import com.example.localization.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val AI_TAG = "TtvavAiRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class TtvavAiRepository {

    private val storyboardSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Catchy short title for the 3D video"),
            "subtitle" to Schema.string(description = "One-line tagline or subtitle"),
            "summary" to Schema.string(description = "Brief overview of the video plot"),
            "durationLabel" to Schema.string(description = "Total estimated duration like 0:30"),
            "scenes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "sceneNumber" to Schema.integer(description = "Sequential scene index starting at 1"),
                        "visualPrompt" to Schema.string(description = "Rich 3D animation visual description for the scene"),
                        "narration" to Schema.string(description = "Voiceover line spoken in the selected language"),
                        "subtitleText" to Schema.string(description = "Short readable subtitle displayed on screen"),
                        "moodColorHex" to Schema.string(description = "Hex color reflecting scene lighting, e.g. #1E88E5")
                    )
                ),
                description = "List of 4 to 6 sequential 3D cartoon scenes"
            )
        )
    )

    private fun textModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun jsonStoryboardModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = storyboardSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryTextModel by lazy { textModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackTextModel by lazy { textModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private val primaryVideoModel by lazy { jsonStoryboardModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackVideoModel by lazy { jsonStoryboardModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; switching to fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(AI_TAG, "Primary model transient failure; switching to fallback", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun languageInstruction(language: AppLanguage): String = when (language) {
        AppLanguage.BN -> "Write EVERYTHING strictly in natural, fluent Bengali script (বাংলা). Do not use English sentences."
        AppLanguage.EN -> "Write EVERYTHING strictly in clear, engaging English."
        AppLanguage.BANGLISH -> "Write EVERYTHING strictly in natural Banglish (Bengali language transliterated using Latin/English letters, e.g. 'Ekdin ekta choto chele jongole gelo...'). Do NOT write plain English sentences."
    }

    fun streamStoryOrInfo(
        idea: String,
        mode: String,
        ageGroup: String,
        tone: String,
        language: AppLanguage
    ): Flow<String> = flow {
        val prompt = """
            You are TTVAV, a creative AI content writer.
            ${languageInstruction(language)}
            
            Task: Create a high-quality "$mode" about: "$idea".
            Target Audience Age: $ageGroup
            Tone / Mood: $tone
            
            Formatting guidelines:
            - Start with a catchy short title on the first line.
            - Use clean, readable paragraphs and clear headings or dialogue markers where helpful.
            - Keep it vivid, warm, family-friendly, and ready for narration or 3D video production.
            - Avoid markdown asterisks or raw JSON.
        """.trimIndent()

        var emittedAny = false
        try {
            val fullText = withTimeout(PRIMARY_TIMEOUT_MS) {
                val buffer = StringBuilder()
                primaryTextModel.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        emittedAny = true
                        emit(buffer.toString())
                    }
                }
                buffer.toString()
            }
            if (fullText.isBlank()) throw IllegalStateException("EMPTY_RESPONSE")
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (emittedAny) return@flow
            val fallbackText = withTimeout(FALLBACK_TIMEOUT_MS) {
                val buffer = StringBuilder()
                fallbackTextModel.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        emit(buffer.toString())
                    }
                }
                buffer.toString()
            }
            if (fallbackText.isBlank()) throw IllegalStateException("EMPTY_RESPONSE")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (emittedAny || !isTransientFailure(e)) throw e
            val fallbackText = withTimeout(FALLBACK_TIMEOUT_MS) {
                val buffer = StringBuilder()
                fallbackTextModel.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        emit(buffer.toString())
                    }
                }
                buffer.toString()
            }
            if (fallbackText.isBlank()) throw IllegalStateException("EMPTY_RESPONSE")
        }
    }

    suspend fun polishVoiceScript(
        ideaOrText: String,
        voiceCharacter: String,
        voiceStyle: String,
        language: AppLanguage
    ): String {
        val prompt = """
            You are TTVAV Voice Director.
            ${languageInstruction(language)}
            
            Rewrite or polish the following text into a smooth, expressive spoken narration script (3 to 6 short sentences) tailored for:
            - Voice Character: $voiceCharacter
            - Delivery Style: $voiceStyle
            
            Input text or idea:
            "$ideaOrText"
            
            Output ONLY the spoken narration lines ready for Text-to-Speech. Do not add stage directions, brackets, emojis, or markdown.
        """.trimIndent()

        val result = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString().trim()
        }
        if (result.isBlank()) throw IllegalStateException("EMPTY_RESPONSE")
        return result
    }

    suspend fun generateVideoStoryboard(
        idea: String,
        videoStyle: String,
        duration: String,
        includeVoice: Boolean,
        includeSubtitles: Boolean,
        language: AppLanguage
    ): VideoStoryboard {
        val sceneCount = when (duration) {
            "0:15" -> 3
            "1:00" -> 6
            else -> 4
        }
        val prompt = """
            You are TTVAV 3D Video Director.
            ${languageInstruction(language)}
            
            Create a structured $sceneCount-scene animated video storyboard for the idea: "$idea".
            Visual Style: $videoStyle
            Total Duration: $duration
            Include Voice Narration: $includeVoice
            Include Subtitles: $includeSubtitles
            
            Requirements:
            - Each scene must have sceneNumber (1..$sceneCount), visualPrompt (vivid 3D camera & character action), narration (natural spoken line), subtitleText (concise caption under 12 words), and moodColorHex (valid #RRGGBB lighting color).
            - Return strictly valid JSON matching the configured schema.
        """.trimIndent()

        val jsonText = runWithFallback(primaryVideoModel, fallbackVideoModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString().trim()
        }
        if (jsonText.isBlank()) throw IllegalStateException("EMPTY_RESPONSE")

        val root = JSONObject(jsonText)
        val scenesArray = root.getJSONArray("scenes")
        val scenes = (0 until scenesArray.length()).map { i ->
            val obj = scenesArray.getJSONObject(i)
            VideoScene(
                sceneNumber = obj.optInt("sceneNumber", i + 1),
                visualPrompt = obj.optString("visualPrompt", ""),
                narration = obj.optString("narration", ""),
                subtitleText = obj.optString("subtitleText", ""),
                moodColorHex = obj.optString("moodColorHex", "#2979FF")
            )
        }
        return VideoStoryboard(
            title = root.optString("title", idea.take(48)),
            subtitle = root.optString("subtitle", videoStyle),
            summary = root.optString("summary", ""),
            durationLabel = root.optString("durationLabel", duration),
            scenes = scenes
        )
    }
}
