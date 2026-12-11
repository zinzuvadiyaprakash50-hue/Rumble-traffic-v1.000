package com.example

import com.example.data.ai.AiRepository
import com.example.data.ai.AiStreamUiState
import com.example.data.ai.ChatTurn
import com.example.data.ai.FirebaseAiRepository
import com.example.data.ai.WorkspaceMetricsSummary
import com.example.data.local.EasyCpmConfig
import com.example.model.AiLanguage
import com.example.model.AppModule
import com.example.model.ProxyMode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class AiStreamingUnitTest {

    @Test
    fun `firebase repository enables live AI and preserves all 23 modules`() {
        val repo: AiRepository = FirebaseAiRepository()
        assertTrue("FirebaseAiRepository must report live AI enabled", repo.isLiveAiEnabled)
        assertEquals(23, AppModule.entries.size)
        assertEquals("AI Chat Assistant", AppModule.AI_CHAT_ASSISTANT.title)
        assertEquals("International Country Research", AppModule.INTERNATIONAL_COUNTRY_RESEARCH.title)
        assertEquals("AI Content Studio", AppModule.AI_CONTENT_STUDIO.title)
        assertEquals("AI Report Generator", AppModule.AI_REPORT_GENERATOR.title)
        assertEquals("EASY CPM Configuration", AppModule.EASY_CPM_CONFIGURATION.title)
    }

    @Test
    fun `easy cpm defaults are preserved intact`() {
        val defaults = EasyCpmConfig()
        assertEquals(54, defaults.threadCount)
        assertEquals("rumble.txt", defaults.urlFileName)
        assertEquals("LINKS OF WEBSITE.txt", defaults.referLinkFileName)
        assertEquals("s5 proxy.txt", defaults.proxyFileName)
        assertEquals("RANDOM UA.txt", defaults.userAgentFileName)
        assertEquals("PRIMARY (1).txt", defaults.cookieFileName)
        assertEquals(ProxyMode.FILE, defaults.proxyMode)
    }

    @Test
    fun `multilingual enum supports english hindi and gujarati`() {
        val codes = AiLanguage.entries.map { it.code }.toSet()
        assertEquals(setOf("en", "hi", "gu"), codes)
        assertEquals("हिन्दी", AiLanguage.HINDI.nativeLabel)
        assertEquals("ગુજરાતી", AiLanguage.GUJARATI.nativeLabel)
    }

    @Test
    fun `ai stream ui state transitions cover loading streaming success and error`() = runTest {
        val states = mutableListOf<AiStreamUiState>()
        states.add(AiStreamUiState.Idle)
        states.add(AiStreamUiState.Loading)
        states.add(AiStreamUiState.Streaming("Chunk 1"))
        states.add(AiStreamUiState.Streaming("Chunk 1 + Chunk 2"))
        states.add(AiStreamUiState.Success("Chunk 1 + Chunk 2"))
        states.add(AiStreamUiState.Error("HTTP 403 App Check token rejected"))

        assertTrue(states[0] is AiStreamUiState.Idle)
        assertTrue(states[1] is AiStreamUiState.Loading)
        assertEquals("Chunk 1 + Chunk 2", (states[3] as AiStreamUiState.Streaming).partialText)
        assertEquals("Chunk 1 + Chunk 2", (states[4] as AiStreamUiState.Success).text)
        assertTrue((states[5] as AiStreamUiState.Error).message.contains("403"))
    }

    @Test
    fun `chat turn and workspace metrics summary models hold accurate values`() {
        val turn = ChatTurn(role = "user", text = "नमस्ते")
        val metrics = WorkspaceMetricsSummary(
            threadCount = 54,
            proxyMode = "FILE",
            urlCount = 5,
            proxyCount = 12,
            userAgentCount = 20,
            cookieCount = 3,
            totalLoggedRevenueUsd = 142.50,
            totalLoggedViews = 15000,
            scheduledPostsCount = 4,
            activeWorkflowNodes = 2
        )
        assertEquals("user", turn.role)
        assertEquals(54, metrics.threadCount)
        assertEquals(142.50, metrics.totalLoggedRevenueUsd, 0.001)
    }
}
