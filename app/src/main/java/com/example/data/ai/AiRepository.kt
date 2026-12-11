package com.example.data.ai

import android.util.Log
import com.example.model.AiLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "FirebaseAiRepo"
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class ChatTurn(
    val role: String, // "user" or "model"
    val text: String
)

data class WorkspaceMetricsSummary(
    val threadCount: Int,
    val proxyMode: String,
    val urlCount: Int,
    val proxyCount: Int,
    val userAgentCount: Int,
    val cookieCount: Int,
    val totalLoggedRevenueUsd: Double,
    val totalLoggedViews: Long,
    val scheduledPostsCount: Int,
    val activeWorkflowNodes: Int
)

sealed interface AiStreamUiState {
    data object Idle : AiStreamUiState
    data object Loading : AiStreamUiState
    data class Streaming(val partialText: String) : AiStreamUiState
    data class Success(val text: String) : AiStreamUiState
    data class Error(val message: String) : AiStreamUiState
}

interface AiRepository {
    val isLiveAiEnabled: Boolean

    suspend fun streamChat(
        prompt: String,
        history: List<ChatTurn>,
        language: AiLanguage,
        metrics: WorkspaceMetricsSummary,
        onChunk: (String) -> Unit
    ): String

    suspend fun streamContentPackage(
        topic: String,
        language: AiLanguage,
        onChunk: (String) -> Unit
    ): String

    suspend fun streamCountryBrief(
        countryName: String,
        language: AiLanguage,
        onChunk: (String) -> Unit
    ): String

    suspend fun streamOperationalReport(
        language: AiLanguage,
        metrics: WorkspaceMetricsSummary,
        onChunk: (String) -> Unit
    ): String
}

/**
 * Production Gemini AI repository powered by Firebase AI Logic (`Firebase.ai`) and App Check.
 * Uses `gemini-4-hydrogen` (`ThinkingLevel.LOW`) as primary with automatic split-timeout failover
 * to `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`) on transient 429/503/504/timeout errors.
 */
class FirebaseAiRepository : AiRepository {
    override val isLiveAiEnabled: Boolean = true

    private val sharedSystemInstruction: Content = content {
        text(
            """
            You are the AI Operations Assistant inside Rumble CPM Studio (RUMBLE CPM WORK 2026).
            Rules you MUST follow strictly:
            1. Always respond in the exact target language requested (English, Hindi in Devanagari script, or Gujarati in Gujarati script).
            2. Provide actionable, authentic creator growth, SEO metadata, video retention, legitimate network/proxy diagnostics, and analytics guidance.
            3. NEVER provide instructions or assistance for artificial Rumble views, fake watch time, fake ad impressions, click fraud, or bot traffic inflation.
            4. Never invent live ad-network CPM numbers or fake revenue figures; only reference real workspace numbers provided in the prompt context.
            5. Keep responses concise, structured, and easy to scan on mobile screens.
            """.trimIndent()
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = sharedSystemInstruction
        )

    // Lazily initialized so Firebase.ai is only evaluated after MainActivity configures App Check.
    private val primaryModel: GenerativeModel by lazy {
        createModel(modelName = PRIMARY_MODEL_NAME, level = ThinkingLevel.LOW)
    }

    private val fallbackModel: GenerativeModel by lazy {
        createModel(modelName = FALLBACK_MODEL_NAME, level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        onResetAttempt: () -> Unit = {},
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model ($PRIMARY_MODEL_NAME) timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model ($PRIMARY_MODEL_NAME) hit transient error; falling back", e)
        }
        onResetAttempt()
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private fun languageDirective(language: AiLanguage): String = when (language) {
        AiLanguage.HINDI -> "Respond strictly in clear, natural Hindi (हिन्दी, Devanagari script)."
        AiLanguage.GUJARATI -> "Respond strictly in clear, natural Gujarati (ગુજરાતી, Gujarati script)."
        AiLanguage.ENGLISH -> "Respond strictly in clear, professional English."
    }

    override suspend fun streamChat(
        prompt: String,
        history: List<ChatTurn>,
        language: AiLanguage,
        metrics: WorkspaceMetricsSummary,
        onChunk: (String) -> Unit
    ): String {
        val sdkHistory = history.takeLast(12).map { turn ->
            content(if (turn.role == "user") "user" else "model") {
                text(turn.text)
            }
        }
        val enrichedPrompt = """
            ${languageDirective(language)}

            Current local workspace snapshot (real Room/DataStore values):
            - EASY CPM Threads: ${metrics.threadCount}
            - Proxy Mode: ${metrics.proxyMode}
            - Stored URLs: ${metrics.urlCount}, Proxies: ${metrics.proxyCount}, User Agents: ${metrics.userAgentCount}, Cookies: ${metrics.cookieCount}
            - Logged Revenue: $${"%.2f".format(metrics.totalLoggedRevenueUsd)} across ${metrics.totalLoggedViews} logged views
            - Scheduled Posts: ${metrics.scheduledPostsCount}, Enabled Workflow Nodes: ${metrics.activeWorkflowNodes}

            User message:
            ${prompt.trim()}
        """.trimIndent()

        val result = runWithFallback(
            onResetAttempt = { onChunk("") }
        ) { model ->
            val chat = model.startChat(history = sdkHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(enrichedPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
        if (result.isBlank()) {
            throw IllegalStateException("Gemini returned an empty chat response.")
        }
        return result
    }

    override suspend fun streamContentPackage(
        topic: String,
        language: AiLanguage,
        onChunk: (String) -> Unit
    ): String {
        val prompt = """
            ${languageDirective(language)}

            Create a complete, high-retention organic Rumble video content package for the topic:
            "${topic.trim()}"

            Include clearly labeled sections:
            1. 3 High-CTR Video Titles (authentic, no clickbait spam)
            2. 15-Second Opening Hook Script
            3. SEO-Optimized Video Description (with chapter outline)
            4. 10 Relevant Tags / Hashtags
            5. Thumbnail Concept Idea
        """.trimIndent()

        return streamUnaryPrompt(prompt, onChunk)
    }

    override suspend fun streamCountryBrief(
        countryName: String,
        language: AiLanguage,
        onChunk: (String) -> Unit
    ): String {
        val prompt = """
            ${languageDirective(language)}

            Prepare a strategic international creator market research brief for: "${countryName.trim()}".
            Cover:
            1. High-advertiser-demand organic content niches in this market
            2. Audience viewing preferences & optimal upload timing windows
            3. Localization & title/language tips for higher organic retention
            4. Compliance & data transparency reminder (note that exact live ad-network CPM rates require official platform analytics APIs, so do not fabricate exact dollar CPM figures).
        """.trimIndent()

        return streamUnaryPrompt(prompt, onChunk)
    }

    override suspend fun streamOperationalReport(
        language: AiLanguage,
        metrics: WorkspaceMetricsSummary,
        onChunk: (String) -> Unit
    ): String {
        val blendedCpm = if (metrics.totalLoggedViews > 0L) {
            (metrics.totalLoggedRevenueUsd / metrics.totalLoggedViews) * 1000.0
        } else 0.0

        val prompt = """
            ${languageDirective(language)}

            Generate a concise executive operational report based STRICTLY on these real local workspace metrics (do not invent any numbers):
            - EASY CPM Configured Threads: ${metrics.threadCount}
            - Proxy Mode: ${metrics.proxyMode}
            - Managed URLs: ${metrics.urlCount}
            - Managed Proxies: ${metrics.proxyCount}
            - Stored User Agents: ${metrics.userAgentCount}
            - Stored Cookies: ${metrics.cookieCount}
            - Total Logged Views: ${metrics.totalLoggedViews}
            - Total Logged Revenue: $${"%.2f".format(metrics.totalLoggedRevenueUsd)}
            - Blended Logged CPM: $${"%.2f".format(blendedCpm)}
            - Scheduled Content Posts: ${metrics.scheduledPostsCount}
            - Active Workflow Nodes: ${metrics.activeWorkflowNodes}

            Structure the report into:
            1. Executive Summary
            2. Configuration & Asset Readiness Audit
            3. Revenue & Publishing Pipeline Analysis
            4. Top 3 Compliant Action Items for Next Week
        """.trimIndent()

        return streamUnaryPrompt(prompt, onChunk)
    }

    private suspend fun streamUnaryPrompt(
        prompt: String,
        onChunk: (String) -> Unit
    ): String {
        val result = runWithFallback(
            onResetAttempt = { onChunk("") }
        ) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
        if (result.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response.")
        }
        return result
    }
}
