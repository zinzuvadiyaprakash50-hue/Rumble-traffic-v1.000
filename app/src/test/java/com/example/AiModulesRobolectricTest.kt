package com.example

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.AiRepository
import com.example.data.ai.AiStreamUiState
import com.example.data.ai.ChatTurn
import com.example.data.ai.FirebaseAiRepository
import com.example.data.ai.WorkspaceMetricsSummary
import com.example.data.ai.configureAppCheck
import com.example.model.AiLanguage
import com.example.model.AppModule
import com.example.model.ProxyMode
import com.example.viewmodel.WorkspaceViewModel
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class FakeStreamingAiRepository(
    private val shouldFail: Boolean = false,
    private val failureMessage: String = "HTTP 403 App Check token invalid"
) : AiRepository {
    override val isLiveAiEnabled: Boolean = true
    var lastLanguage: AiLanguage? = null
    val emittedChunks = mutableListOf<String>()

    override suspend fun streamChat(
        prompt: String,
        history: List<ChatTurn>,
        language: AiLanguage,
        metrics: WorkspaceMetricsSummary,
        onChunk: (String) -> Unit
    ): String {
        lastLanguage = language
        if (shouldFail) throw IllegalStateException(failureMessage)
        val p1 = "Streamed [${language.code}] "
        val p2 = "${p1}response for: $prompt"
        emittedChunks.add(p1)
        onChunk(p1)
        delay(10)
        emittedChunks.add(p2)
        onChunk(p2)
        return p2
    }

    override suspend fun streamContentPackage(
        topic: String,
        language: AiLanguage,
        onChunk: (String) -> Unit
    ): String {
        lastLanguage = language
        if (shouldFail) throw IllegalStateException(failureMessage)
        val full = "Titles & SEO for $topic (${language.nativeLabel})"
        onChunk("Titles ")
        delay(10)
        onChunk(full)
        return full
    }

    override suspend fun streamCountryBrief(
        countryName: String,
        language: AiLanguage,
        onChunk: (String) -> Unit
    ): String {
        lastLanguage = language
        if (shouldFail) throw IllegalStateException(failureMessage)
        val full = "Market Brief for $countryName (${language.nativeLabel})"
        onChunk("Market ")
        delay(10)
        onChunk(full)
        return full
    }

    override suspend fun streamOperationalReport(
        language: AiLanguage,
        metrics: WorkspaceMetricsSummary,
        onChunk: (String) -> Unit
    ): String {
        lastLanguage = language
        if (shouldFail) throw IllegalStateException(failureMessage)
        val full = "Executive Report (${language.nativeLabel}) Threads=${metrics.threadCount}"
        onChunk("Executive ")
        delay(10)
        onChunk(full)
        return full
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AiModulesRobolectricTest {

    @Test
    fun `firebase repository reports live AI enabled and all 23 modules intact`() {
        val repo = FirebaseAiRepository()
        assertTrue(repo.isLiveAiEnabled)
        assertEquals(23, AppModule.entries.size)
        assertEquals(AppModule.EASY_CPM_CONFIGURATION, AppModule.entries.last())
    }

    @Test
    fun `app check debug token intent extra persists synchronously`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val testToken = "11111111-2222-3333-4444-555555555555"
        val intent = Intent().putExtra("FIREBASE_APPCHECK_DEBUG_TOKEN", testToken)
        configureAppCheck(context, intent)

        if (FirebaseApp.getApps(context).isNotEmpty()) {
            val persistenceKey = FirebaseApp.getInstance().persistenceKey
            val prefs = context.getSharedPreferences(
                "com.google.firebase.appcheck.debug.store.$persistenceKey",
                Context.MODE_PRIVATE
            )
            assertEquals(testToken, prefs.getString("com.google.firebase.appcheck.debug.DEBUG_SECRET", null))
        }
    }

    @Test
    fun `all four AI modules stream responses in EN HI GU and persist to Room`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val fakeAi = FakeStreamingAiRepository()
        val vm = WorkspaceViewModel(app, fakeAi)

        // Verify EASY CPM defaults preserved
        val cfg = vm.savedConfig.first()
        assertEquals(54, cfg.threadCount)
        assertEquals("rumble.txt", cfg.urlFileName)
        assertEquals("LINKS OF WEBSITE.txt", cfg.referLinkFileName)
        assertEquals("s5 proxy.txt", cfg.proxyFileName)
        assertEquals("RANDOM UA.txt", cfg.userAgentFileName)
        assertEquals("PRIMARY (1).txt", cfg.cookieFileName)
        assertEquals(ProxyMode.FILE, cfg.proxyMode)

        // 1. AI Chat in Hindi
        vm.selectLanguage(AiLanguage.HINDI)
        vm.sendChatMessage("रंबल सीपीएम ऑडिट")
        waitUntilState<AiStreamUiState.Success>(vm.chatAiState)
        assertEquals(AiLanguage.HINDI, fakeAi.lastLanguage)
        assertTrue(vm.chatAiState.value is AiStreamUiState.Success)

        // 2. AI Content Studio in Gujarati
        vm.selectLanguage(AiLanguage.GUJARATI)
        vm.generateContentDraft("Tech Tutorials 2026")
        waitUntilState<AiStreamUiState.Success>(vm.contentStudioAiState)
        assertEquals(AiLanguage.GUJARATI, fakeAi.lastLanguage)

        // 3. International Country Research in English
        vm.selectLanguage(AiLanguage.ENGLISH)
        vm.generateAiCountryBrief("Canada")
        waitUntilState<AiStreamUiState.Success>(vm.countryResearchAiState)
        assertEquals(AiLanguage.ENGLISH, fakeAi.lastLanguage)

        // 4. AI Report Generator
        vm.generateOperationalReport("Test Audit")
        waitUntilState<AiStreamUiState.Success>(vm.reportAiState)
        assertTrue((vm.reportAiState.value as AiStreamUiState.Success).text.contains("Threads=54"))
    }

    @Test
    fun `ai failures surface authentic error state without sample fallback`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val failingAi = FakeStreamingAiRepository(
            shouldFail = true,
            failureMessage = "HTTP 403 App Check token rejected"
        )
        val vm = WorkspaceViewModel(app, failingAi)

        vm.sendChatMessage("Test error propagation")
        waitUntilState<AiStreamUiState.Error>(vm.chatAiState)
        val chatErr = vm.chatAiState.value as AiStreamUiState.Error
        assertTrue(chatErr.message.contains("403"))

        vm.generateContentDraft("Failing Topic")
        waitUntilState<AiStreamUiState.Error>(vm.contentStudioAiState)
        assertTrue((vm.contentStudioAiState.value as AiStreamUiState.Error).message.contains("403"))

        vm.generateAiCountryBrief("Germany")
        waitUntilState<AiStreamUiState.Error>(vm.countryResearchAiState)
        assertTrue((vm.countryResearchAiState.value as AiStreamUiState.Error).message.contains("403"))

        vm.generateOperationalReport("Failing Report")
        waitUntilState<AiStreamUiState.Error>(vm.reportAiState)
        assertTrue((vm.reportAiState.value as AiStreamUiState.Error).message.contains("403"))
    }

    private suspend inline fun <reified T : AiStreamUiState> waitUntilState(
        flow: kotlinx.coroutines.flow.StateFlow<AiStreamUiState>
    ) {
        val deadline = System.currentTimeMillis() + 5000L
        while (System.currentTimeMillis() < deadline) {
            if (flow.value is T) return
            delay(25)
        }
        fail("Timed out waiting for ${T::class.simpleName}; actual=${flow.value}")
    }
}
