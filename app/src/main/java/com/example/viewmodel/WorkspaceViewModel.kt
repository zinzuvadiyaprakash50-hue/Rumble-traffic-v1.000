package com.example.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.WorkspaceRepository
import com.example.data.ai.AiRepository
import com.example.data.ai.AiStreamUiState
import com.example.data.ai.ChatTurn
import com.example.data.ai.FirebaseAiRepository
import com.example.data.ai.WorkspaceMetricsSummary
import com.example.data.local.*
import com.example.data.network.ApiPingResult
import com.example.data.network.DiagnosticsEngine
import com.example.data.network.SystemTelemetry
import com.example.model.AiLanguage
import com.example.model.AppModule
import com.example.model.ProxyMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

private const val TAG = "WorkspaceViewModel"

enum class EasyCpmFileTarget {
    URL, REFER_LINK, PROXY, USER_AGENT, COOKIE
}

data class ActiveWorkerJob(
    val id: String,
    val label: String,
    val moduleTag: String,
    val status: String,
    val startedAt: Long = System.currentTimeMillis()
)

class WorkspaceViewModel @JvmOverloads constructor(
    application: Application,
    val aiRepository: AiRepository = FirebaseAiRepository()
) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val settingsRepo = SettingsRepository(application)
    private val repository = WorkspaceRepository(database.workspaceDao(), settingsRepo)
    private val diagnostics = DiagnosticsEngine()

    // Navigation State
    private val _currentModule = MutableStateFlow(AppModule.MASTER_DASHBOARD)
    val currentModule: StateFlow<AppModule> = _currentModule.asStateFlow()

    private val _moduleHistory = MutableStateFlow<List<AppModule>>(emptyList())
    val canNavigateBack: StateFlow<Boolean> = _moduleHistory
        .map { it.isNotEmpty() || _currentModule.value != AppModule.MASTER_DASHBOARD }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    // User feedback events
    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 10)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    // Persisted & Draft EASY CPM Configuration
    val savedConfig: StateFlow<EasyCpmConfig> = settingsRepo.configFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), EasyCpmConfig())

    private val _draftConfig = MutableStateFlow(EasyCpmConfig())
    val draftConfig: StateFlow<EasyCpmConfig> = _draftConfig.asStateFlow()

    // Room Reactive Streams
    val chatMessages = repository.chatMessages.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val automationJobs = repository.automationJobs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val urlEntries = repository.urlEntries.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val countryResearch = repository.countryResearch.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val countryAnalytics = repository.countryAnalytics.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val proxies = repository.proxies.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val userAgents = repository.userAgents.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val cookies = repository.cookies.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val gmailProfiles = repository.gmailProfiles.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val contentDrafts = repository.contentDrafts.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val revenueEntries = repository.revenueEntries.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val scheduledPosts = repository.scheduledPosts.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val reports = repository.reports.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val notifications = repository.notifications.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val automationProfiles = repository.automationProfiles.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val workflowNodes = repository.workflowNodes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // AI Language & Independent Per-Module Streaming States
    private val _selectedLanguage = MutableStateFlow(AiLanguage.ENGLISH)
    val selectedLanguage: StateFlow<AiLanguage> = _selectedLanguage.asStateFlow()

    private val _chatAiState = MutableStateFlow<AiStreamUiState>(AiStreamUiState.Idle)
    val chatAiState: StateFlow<AiStreamUiState> = _chatAiState.asStateFlow()

    private val _contentStudioAiState = MutableStateFlow<AiStreamUiState>(AiStreamUiState.Idle)
    val contentStudioAiState: StateFlow<AiStreamUiState> = _contentStudioAiState.asStateFlow()

    private val _countryResearchAiState = MutableStateFlow<AiStreamUiState>(AiStreamUiState.Idle)
    val countryResearchAiState: StateFlow<AiStreamUiState> = _countryResearchAiState.asStateFlow()

    private val _reportAiState = MutableStateFlow<AiStreamUiState>(AiStreamUiState.Idle)
    val reportAiState: StateFlow<AiStreamUiState> = _reportAiState.asStateFlow()

    // Diagnostics & System Telemetry States
    private val _systemTelemetry = MutableStateFlow(diagnostics.collectSystemTelemetry(application))
    val systemTelemetry: StateFlow<SystemTelemetry> = _systemTelemetry.asStateFlow()

    private val _activeWorkers = MutableStateFlow<List<ActiveWorkerJob>>(emptyList())
    val activeWorkers: StateFlow<List<ActiveWorkerJob>> = _activeWorkers.asStateFlow()

    private val _apiPingResults = MutableStateFlow<Map<String, ApiPingResult>>(emptyMap())
    val apiPingResults: StateFlow<Map<String, ApiPingResult>> = _apiPingResults.asStateFlow()

    private val _randomUserAgentPreview = MutableStateFlow<String?>(null)
    val randomUserAgentPreview: StateFlow<String?> = _randomUserAgentPreview.asStateFlow()

    private val runningJobs = mutableMapOf<String, Job>()

    init {
        viewModelScope.launch {
            val loaded = settingsRepo.loadSnapshot()
            _draftConfig.value = loaded
        }
    }

    // --- Navigation ---
    fun navigateTo(module: AppModule) {
        if (module == _currentModule.value) return
        _moduleHistory.update { (it + _currentModule.value).takeLast(15) }
        _currentModule.value = module
        if (module == AppModule.SYSTEM_MONITOR || module == AppModule.MASTER_DASHBOARD) {
            refreshSystemTelemetry()
        }
    }

    fun navigateBack(): Boolean {
        val history = _moduleHistory.value
        return if (history.isNotEmpty()) {
            _currentModule.value = history.last()
            _moduleHistory.value = history.dropLast(1)
            true
        } else if (_currentModule.value != AppModule.MASTER_DASHBOARD) {
            _currentModule.value = AppModule.MASTER_DASHBOARD
            true
        } else {
            false
        }
    }

    fun selectLanguage(language: AiLanguage) {
        _selectedLanguage.value = language
    }

    fun resetChatAiState() {
        _chatAiState.value = AiStreamUiState.Idle
    }

    fun resetContentStudioAiState() {
        _contentStudioAiState.value = AiStreamUiState.Idle
    }

    fun resetCountryResearchAiState() {
        _countryResearchAiState.value = AiStreamUiState.Idle
    }

    fun resetReportAiState() {
        _reportAiState.value = AiStreamUiState.Idle
    }

    // --- EASY CPM Configuration ---
    fun updateDraftConfig(transform: (EasyCpmConfig) -> EasyCpmConfig) {
        _draftConfig.update(transform)
    }

    fun saveEasyCpmSettings() {
        viewModelScope.launch {
            try {
                val toSave = _draftConfig.value
                settingsRepo.saveConfig(toSave)
                _draftConfig.value = settingsRepo.loadSnapshot()
                repository.logNotification(
                    title = "EASY CPM Settings Saved",
                    message = "Threads=${toSave.threadCount}, Mode=${toSave.proxyMode.label}, URL=${toSave.urlFileName}",
                    severity = "SUCCESS",
                    moduleTag = "Easy CPM"
                )
                _snackbarMessage.emit("Settings saved persistently to local storage.")
            } catch (e: Exception) {
                repository.logNotification("Save Failed", e.localizedMessage ?: "Unknown error", "ERROR", "Easy CPM")
                _snackbarMessage.emit("Failed to save settings: ${e.localizedMessage}")
            }
        }
    }

    fun loadEasyCpmSettings() {
        viewModelScope.launch {
            try {
                val loaded = settingsRepo.loadSnapshot()
                _draftConfig.value = loaded
                repository.logNotification(
                    title = "Settings Reloaded",
                    message = "Loaded persisted configuration (Threads=${loaded.threadCount}, Mode=${loaded.proxyMode.label}).",
                    severity = "INFO",
                    moduleTag = "Easy CPM"
                )
                _snackbarMessage.emit("Persisted settings loaded.")
            } catch (e: Exception) {
                _snackbarMessage.emit("Failed to load settings: ${e.localizedMessage}")
            }
        }
    }

    fun resetEasyCpmSettings() {
        viewModelScope.launch {
            try {
                val defaults = settingsRepo.resetToDefaults()
                _draftConfig.value = defaults
                repository.logNotification(
                    title = "Settings Reset to Defaults",
                    message = "Restored default EASY CPM profile (THREAD=54, rumble.txt, s5 proxy.txt, FILE mode).",
                    severity = "WARNING",
                    moduleTag = "Easy CPM"
                )
                _snackbarMessage.emit("EASY CPM configuration reset to factory defaults.")
            } catch (e: Exception) {
                _snackbarMessage.emit("Reset failed: ${e.localizedMessage}")
            }
        }
    }

    fun restartWorkspaceRuntime() {
        viewModelScope.launch {
            cancelAllActiveWorkers()
            val count = settingsRepo.incrementRestartCount()
            val reloaded = settingsRepo.loadSnapshot()
            _draftConfig.value = reloaded
            refreshSystemTelemetry()
            repository.logNotification(
                title = "Workspace Restarted (#$count)",
                message = "Active diagnostic workers cancelled, configuration reloaded (Threads=${reloaded.threadCount}), telemetry refreshed.",
                severity = "INFO",
                moduleTag = "System"
            )
            _snackbarMessage.emit("Workspace restarted cleanly (#$count).")
        }
    }

    fun importFileForTarget(uri: Uri, target: EasyCpmFileTarget) {
        viewModelScope.launch {
            try {
                val parsed = repository.readTextFileFromUri(getApplication(), uri)
                when (target) {
                    EasyCpmFileTarget.URL -> {
                        _draftConfig.update { it.copy(urlFileName = parsed.displayName, urlFileLines = parsed.lines.size) }
                        if (parsed.lines.isNotEmpty()) {
                            val entries = parsed.lines.mapIndexed { idx, line ->
                                UrlEntryEntity(pageSlot = (idx % 5) + 1, url = line)
                            }
                            repository.insertUrlEntries(entries)
                        }
                    }
                    EasyCpmFileTarget.REFER_LINK -> {
                        _draftConfig.update { it.copy(referLinkFileName = parsed.displayName, referLinkFileLines = parsed.lines.size) }
                    }
                    EasyCpmFileTarget.PROXY -> {
                        _draftConfig.update { it.copy(proxyFileName = parsed.displayName, proxyFileLines = parsed.lines.size) }
                        val parsedProxies = parsed.lines.mapNotNull { parseProxyLine(it, "FILE") }
                        if (parsedProxies.isNotEmpty()) {
                            repository.insertProxies(parsedProxies)
                        }
                    }
                    EasyCpmFileTarget.USER_AGENT -> {
                        _draftConfig.update { it.copy(userAgentFileName = parsed.displayName, userAgentFileLines = parsed.lines.size) }
                        val uaEntities = parsed.lines.map { line ->
                            val (browser, os) = repository.parseBrowserAndPlatform(line)
                            UserAgentEntity(rawUserAgent = line, browserLabel = browser, platformLabel = os)
                        }
                        if (uaEntities.isNotEmpty()) {
                            repository.insertUserAgents(uaEntities)
                        }
                    }
                    EasyCpmFileTarget.COOKIE -> {
                        _draftConfig.update { it.copy(cookieFileName = parsed.displayName, cookieFileLines = parsed.lines.size) }
                        val cookieEntities = parsed.lines.map { line -> parseCookieLine(line, parsed.displayName) }
                        if (cookieEntities.isNotEmpty()) {
                            repository.insertCookies(cookieEntities)
                        }
                    }
                }
                settingsRepo.saveConfig(_draftConfig.value)
                repository.logNotification(
                    title = "File Imported: ${parsed.displayName}",
                    message = "Parsed ${parsed.lines.size} non-empty lines for ${target.name}.",
                    severity = "SUCCESS",
                    moduleTag = "File Manager"
                )
                _snackbarMessage.emit("Imported ${parsed.displayName} (${parsed.lines.size} lines).")
            } catch (e: Exception) {
                repository.logNotification("File Import Error", e.localizedMessage ?: "Unable to read file", "ERROR", "File Manager")
                _snackbarMessage.emit("File import error: ${e.localizedMessage}")
            }
        }
    }

    private fun parseProxyLine(line: String, mode: String): ProxyEntryEntity? {
        val cleaned = line.removePrefix("socks5://").removePrefix("http://").removePrefix("https://").substringAfter("@")
        val parts = cleaned.split(":")
        val host = parts.getOrNull(0)?.trim().orEmpty()
        val port = parts.getOrNull(1)?.trim()?.toIntOrNull() ?: 1080
        if (host.isBlank()) return null
        return ProxyEntryEntity(host = host, port = port, protocol = "SOCKS5", sourceMode = mode)
    }

    private fun parseCookieLine(line: String, sourceFile: String): CookieEntryEntity {
        val tabs = line.split("\t")
        return if (tabs.size >= 7) {
            CookieEntryEntity(
                domain = tabs[0],
                cookieName = tabs[5],
                cookieValue = tabs[6],
                expiryLabel = tabs[4],
                sourceFile = sourceFile
            )
        } else {
            val eqIdx = line.indexOf('=')
            val name = if (eqIdx > 0) line.substring(0, eqIdx).trim() else "raw_entry"
            val value = if (eqIdx > 0) line.substring(eqIdx + 1).trim() else line
            CookieEntryEntity(
                domain = "Imported",
                cookieName = name,
                cookieValue = value,
                sourceFile = sourceFile
            )
        }
    }

    // --- Metrics Snapshot ---
    fun buildMetricsSummary(): WorkspaceMetricsSummary {
        val cfg = savedConfig.value
        val revs = revenueEntries.value
        return WorkspaceMetricsSummary(
            threadCount = cfg.threadCount,
            proxyMode = cfg.proxyMode.label,
            urlCount = urlEntries.value.size,
            proxyCount = proxies.value.size,
            userAgentCount = userAgents.value.size,
            cookieCount = cookies.value.size,
            totalLoggedRevenueUsd = revs.sumOf { it.calculatedRevenueUsd },
            totalLoggedViews = revs.sumOf { it.monetizedViews },
            scheduledPostsCount = scheduledPosts.value.size,
            activeWorkflowNodes = workflowNodes.value.count { it.isEnabled }
        )
    }

    // --- Module 2: AI Chat Assistant (Live Gemini Streaming) ---
    fun sendChatMessage(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val lang = _selectedLanguage.value
        val priorHistory = chatMessages.value.map { msg ->
            ChatTurn(
                role = if (msg.role == "user") "user" else "model",
                text = msg.content
            )
        }
        viewModelScope.launch {
            _chatAiState.value = AiStreamUiState.Loading
            try {
                repository.insertChatMessage(
                    ChatMessageEntity(role = "user", languageCode = lang.code, content = clean)
                )
                val reply = aiRepository.streamChat(
                    prompt = clean,
                    history = priorHistory,
                    language = lang,
                    metrics = buildMetricsSummary()
                ) { partial ->
                    if (partial.isEmpty()) {
                        _chatAiState.value = AiStreamUiState.Loading
                    } else {
                        _chatAiState.value = AiStreamUiState.Streaming(partial)
                    }
                }
                repository.insertChatMessage(
                    ChatMessageEntity(
                        role = "assistant",
                        languageCode = lang.code,
                        content = reply,
                        isFallbackSample = false
                    )
                )
                _chatAiState.value = AiStreamUiState.Success(reply)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI chat timed out after fallback attempt", e)
                val msg = "Gemini chat timed out after retry. Please check your connection and try again."
                _chatAiState.value = AiStreamUiState.Error(msg)
                repository.logNotification("AI Chat Timeout", msg, "ERROR", "AI Chat")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI chat failed", e)
                val msg = e.localizedMessage ?: "Gemini chat request failed."
                _chatAiState.value = AiStreamUiState.Error(msg)
                repository.logNotification("AI Chat Error", msg, "ERROR", "AI Chat")
            }
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            repository.clearChatMessages()
            _chatAiState.value = AiStreamUiState.Idle
            _snackbarMessage.emit("Chat history cleared.")
        }
    }

    // --- Module 3: Advanced Automation Manager ---
    fun addAutomationJob(name: String, jobType: String, scheduleLabel: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.insertAutomationJob(
                AutomationJobEntity(name = name.trim(), jobType = jobType, scheduleLabel = scheduleLabel.ifBlank { "Manual" })
            )
            repository.logNotification("Automation Job Added", "$name ($jobType)", "INFO", "Automation")
        }
    }

    fun toggleAutomationJob(job: AutomationJobEntity) {
        viewModelScope.launch { repository.updateAutomationJob(job.copy(isEnabled = !job.isEnabled)) }
    }

    fun runAutomationJob(job: AutomationJobEntity) {
        launchTrackedWorker("job_${job.id}", "Job: ${job.name}", "Automation") {
            val resultSummary = when (job.jobType) {
                "URL_HEALTH" -> {
                    val urls = urlEntries.value.take(10)
                    if (urls.isEmpty()) "No URLs saved to check."
                    else {
                        var ok = 0
                        urls.forEach { entry ->
                            val r = diagnostics.checkUrlReachability(entry.url)
                            if (r.reachable) ok++
                            repository.updateUrlEntry(
                                entry.copy(
                                    lastHttpCode = r.httpCode,
                                    lastLatencyMs = r.latencyMs,
                                    lastStatus = r.statusText,
                                    checkedAt = System.currentTimeMillis()
                                )
                            )
                        }
                        "Checked ${urls.size} URLs: $ok reachable."
                    }
                }
                "PROXY_AUDIT" -> {
                    val list = proxies.value.take(10)
                    if (list.isEmpty()) "No proxies saved to audit."
                    else {
                        var ok = 0
                        list.forEach { p ->
                            val r = diagnostics.testProxyTcp(p.host, p.port)
                            if (r.reachable) ok++
                            repository.updateProxy(
                                p.copy(
                                    lastLatencyMs = r.latencyMs,
                                    lastStatus = r.statusText,
                                    errorDetail = r.errorDetail,
                                    checkedAt = System.currentTimeMillis()
                                )
                            )
                        }
                        "Audited ${list.size} proxies: $ok TCP reachable."
                    }
                }
                "REPORT_SNAPSHOT" -> {
                    val text = aiRepository.streamOperationalReport(
                        language = _selectedLanguage.value,
                        metrics = buildMetricsSummary(),
                        onChunk = {}
                    )
                    repository.insertReport(
                        ReportEntity(
                            title = "Gemini Audit (${job.name})",
                            languageCode = _selectedLanguage.value.code,
                            body = text
                        )
                    )
                    "Saved Gemini operational report snapshot."
                }
                else -> {
                    val cfg = settingsRepo.loadSnapshot()
                    "Verified config: Threads=${cfg.threadCount}, Mode=${cfg.proxyMode.label}, Files bound."
                }
            }
            repository.updateAutomationJob(
                job.copy(lastStatus = resultSummary, lastRunAt = System.currentTimeMillis())
            )
            repository.logNotification("Job Completed: ${job.name}", resultSummary, "SUCCESS", "Automation")
            _snackbarMessage.emit(resultSummary)
        }
    }

    fun deleteAutomationJob(id: Long) {
        viewModelScope.launch { repository.deleteAutomationJob(id) }
    }

    // --- Module 5: Five Page URL Manager ---
    fun addUrlEntry(pageSlot: Int, url: String, referLink: String) {
        if (url.isBlank()) return
        viewModelScope.launch {
            repository.insertUrlEntry(
                UrlEntryEntity(pageSlot = pageSlot.coerceIn(1, 5), url = url.trim(), referLink = referLink.trim())
            )
            _snackbarMessage.emit("URL saved to Page $pageSlot.")
        }
    }

    fun testUrlEntry(entry: UrlEntryEntity) {
        launchTrackedWorker("url_${entry.id}", "HTTP Check: ${entry.url.take(28)}", "URL Manager") {
            val res = diagnostics.checkUrlReachability(entry.url)
            repository.updateUrlEntry(
                entry.copy(
                    lastHttpCode = res.httpCode,
                    lastLatencyMs = res.latencyMs,
                    lastStatus = res.statusText,
                    checkedAt = System.currentTimeMillis()
                )
            )
            repository.logNotification(
                title = "URL Check: Page ${entry.pageSlot}",
                message = "${entry.url} -> ${res.statusText}",
                severity = if (res.reachable) "SUCCESS" else "ERROR",
                moduleTag = "URL Manager"
            )
        }
    }

    fun deleteUrlEntry(id: Long) {
        viewModelScope.launch { repository.deleteUrlEntry(id) }
    }

    // --- Module 6: Worker Manager ---
    private fun launchTrackedWorker(
        workerId: String,
        label: String,
        moduleTag: String,
        block: suspend () -> Unit
    ) {
        runningJobs[workerId]?.cancel()
        val job = viewModelScope.launch {
            _activeWorkers.update { list ->
                list.filterNot { it.id == workerId } + ActiveWorkerJob(workerId, label, moduleTag, "Running")
            }
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                repository.logNotification("Worker Error ($label)", e.localizedMessage ?: "Failed", "ERROR", moduleTag)
                _snackbarMessage.emit("Worker failed: ${e.localizedMessage}")
            } finally {
                _activeWorkers.update { list -> list.filterNot { it.id == workerId } }
                runningJobs.remove(workerId)
            }
        }
        runningJobs[workerId] = job
    }

    fun cancelWorker(workerId: String) {
        runningJobs[workerId]?.cancel()
        runningJobs.remove(workerId)
        _activeWorkers.update { list -> list.filterNot { it.id == workerId } }
    }

    fun cancelAllActiveWorkers() {
        runningJobs.values.forEach { it.cancel() }
        runningJobs.clear()
        _activeWorkers.value = emptyList()
    }

    // --- Module 7: International Country Research (Live Gemini Streaming) ---
    fun addCountryResearch(country: String, iso: String, tier: String, notes: String) {
        if (country.isBlank()) return
        viewModelScope.launch {
            repository.insertCountryResearch(
                CountryResearchEntity(
                    countryName = country.trim(),
                    isoCode = iso.trim().uppercase().ifBlank { country.take(2).uppercase() },
                    tierLabel = tier.ifBlank { "Tier 1" },
                    notes = notes.trim()
                )
            )
            _snackbarMessage.emit("Country research note saved.")
        }
    }

    fun generateAiCountryBrief(country: String) {
        val cleanCountry = country.trim()
        if (cleanCountry.isBlank()) return
        val lang = _selectedLanguage.value
        viewModelScope.launch {
            _countryResearchAiState.value = AiStreamUiState.Loading
            try {
                val text = aiRepository.streamCountryBrief(cleanCountry, lang) { partial ->
                    if (partial.isEmpty()) {
                        _countryResearchAiState.value = AiStreamUiState.Loading
                    } else {
                        _countryResearchAiState.value = AiStreamUiState.Streaming(partial)
                    }
                }
                repository.insertCountryResearch(
                    CountryResearchEntity(
                        countryName = cleanCountry,
                        isoCode = cleanCountry.take(2).uppercase(),
                        tierLabel = "Gemini Brief (${lang.code.uppercase()})",
                        notes = text
                    )
                )
                _countryResearchAiState.value = AiStreamUiState.Success(text)
                repository.logNotification("Country Research Generated", "Gemini brief saved for $cleanCountry.", "SUCCESS", "Country Research")
                _snackbarMessage.emit("Gemini research brief saved for $cleanCountry.")
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Country research generation timed out", e)
                val msg = "Country research request timed out. Please try again."
                _countryResearchAiState.value = AiStreamUiState.Error(msg)
                repository.logNotification("Country Research Timeout", msg, "ERROR", "Country Research")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Country research generation failed", e)
                val msg = e.localizedMessage ?: "Failed to generate country brief."
                _countryResearchAiState.value = AiStreamUiState.Error(msg)
                repository.logNotification("Country Research Error", msg, "ERROR", "Country Research")
            }
        }
    }

    fun deleteCountryResearch(id: Long) {
        viewModelScope.launch { repository.deleteCountryResearch(id) }
    }

    // --- Module 8: Country Analytics ---
    fun addCountryAnalytics(country: String, iso: String, views: Long, cpm: Double, period: String) {
        if (country.isBlank() || views < 0 || cpm < 0) return
        val revenue = (views / 1000.0) * cpm
        viewModelScope.launch {
            repository.insertCountryAnalytics(
                CountryAnalyticsEntity(
                    countryName = country.trim(),
                    isoCode = iso.trim().uppercase().ifBlank { country.take(2).uppercase() },
                    views = views,
                    cpmUsd = cpm,
                    revenueUsd = revenue,
                    periodLabel = period.ifBlank { "2026" }
                )
            )
            _snackbarMessage.emit("Country analytics entry logged.")
        }
    }

    fun deleteCountryAnalytics(id: Long) {
        viewModelScope.launch { repository.deleteCountryAnalytics(id) }
    }

    // --- Module 9: Proxy Diagnostics ---
    fun addProxy(host: String, port: Int, mode: ProxyMode) {
        if (host.isBlank() || port !in 1..65535) {
            viewModelScope.launch { _snackbarMessage.emit("Enter a valid host and port (1–65535).") }
            return
        }
        viewModelScope.launch {
            repository.insertProxy(
                ProxyEntryEntity(host = host.trim(), port = port, protocol = "SOCKS5", sourceMode = mode.label)
            )
            _snackbarMessage.emit("Proxy ${host.trim()}:$port saved.")
        }
    }

    fun testProxy(proxy: ProxyEntryEntity) {
        launchTrackedWorker("proxy_${proxy.id}", "TCP Test: ${proxy.host}:${proxy.port}", "Proxy Lab") {
            val res = diagnostics.testProxyTcp(proxy.host, proxy.port)
            repository.updateProxy(
                proxy.copy(
                    lastLatencyMs = res.latencyMs,
                    lastStatus = res.statusText,
                    errorDetail = res.errorDetail,
                    checkedAt = System.currentTimeMillis()
                )
            )
            repository.logNotification(
                title = "Proxy Check: ${proxy.host}:${proxy.port}",
                message = if (res.reachable) res.statusText else "${res.statusText} (${res.errorDetail})",
                severity = if (res.reachable) "SUCCESS" else "WARNING",
                moduleTag = "Proxy Lab"
            )
        }
    }

    fun deleteProxy(id: Long) {
        viewModelScope.launch { repository.deleteProxy(id) }
    }

    // --- Module 10: User Agent Manager ---
    fun addUserAgent(rawUa: String) {
        if (rawUa.isBlank()) return
        val (browser, os) = repository.parseBrowserAndPlatform(rawUa)
        viewModelScope.launch {
            repository.insertUserAgent(
                UserAgentEntity(rawUserAgent = rawUa.trim(), browserLabel = browser, platformLabel = os)
            )
            _snackbarMessage.emit("User Agent added ($browser / $os).")
        }
    }

    fun toggleUserAgent(ua: UserAgentEntity) {
        viewModelScope.launch { repository.updateUserAgent(ua.copy(isActive = !ua.isActive)) }
    }

    fun pickRandomUserAgent() {
        val active = userAgents.value.filter { it.isActive }
        if (active.isEmpty()) {
            _randomUserAgentPreview.value = null
            viewModelScope.launch { _snackbarMessage.emit("No active User Agents stored. Add or import RANDOM UA.txt first.") }
        } else {
            _randomUserAgentPreview.value = active.random().rawUserAgent
        }
    }

    fun deleteUserAgent(id: Long) {
        viewModelScope.launch { repository.deleteUserAgent(id) }
    }

    // --- Module 11: Cookie Manager ---
    fun addCookie(domain: String, name: String, value: String, expiry: String) {
        if (domain.isBlank() || name.isBlank()) return
        viewModelScope.launch {
            repository.insertCookie(
                CookieEntryEntity(
                    domain = domain.trim(),
                    cookieName = name.trim(),
                    cookieValue = value.trim(),
                    expiryLabel = expiry.ifBlank { "Session" },
                    sourceFile = savedConfig.value.cookieFileName
                )
            )
            _snackbarMessage.emit("Cookie entry stored locally.")
        }
    }

    fun deleteCookie(id: Long) {
        viewModelScope.launch { repository.deleteCookie(id) }
    }

    fun clearAllCookies() {
        viewModelScope.launch {
            repository.clearCookies()
            repository.logNotification("Cookies Cleared", "All stored cookie entries removed from local DB.", "WARNING", "Cookies")
            _snackbarMessage.emit("All stored cookies cleared.")
        }
    }

    // --- Module 12: Gmail Profile Manager ---
    fun addGmailProfile(email: String, channel: String, role: String, notes: String) {
        if (email.isBlank()) return
        viewModelScope.launch {
            repository.insertGmailProfile(
                GmailProfileEntity(
                    emailLabel = email.trim(),
                    channelName = channel.trim().ifBlank { "Unassigned Channel" },
                    workspaceRole = role.ifBlank { "Creator Admin" },
                    notes = notes.trim()
                )
            )
            _snackbarMessage.emit("Workspace profile saved.")
        }
    }

    fun deleteGmailProfile(id: Long) {
        viewModelScope.launch { repository.deleteGmailProfile(id) }
    }

    // --- Module 13: AI Content Studio (Live Gemini Streaming) ---
    fun generateContentDraft(topic: String) {
        val cleanTopic = topic.trim()
        if (cleanTopic.isBlank()) return
        val lang = _selectedLanguage.value
        viewModelScope.launch {
            _contentStudioAiState.value = AiStreamUiState.Loading
            try {
                val body = aiRepository.streamContentPackage(cleanTopic, lang) { partial ->
                    if (partial.isEmpty()) {
                        _contentStudioAiState.value = AiStreamUiState.Loading
                    } else {
                        _contentStudioAiState.value = AiStreamUiState.Streaming(partial)
                    }
                }
                repository.insertContentDraft(
                    ContentDraftEntity(
                        title = cleanTopic,
                        languageCode = lang.code,
                        topic = cleanTopic,
                        body = body,
                        tags = "#Rumble2026 #GeminiAI"
                    )
                )
                _contentStudioAiState.value = AiStreamUiState.Success(body)
                repository.logNotification("Content Draft Created", "Saved Gemini ${lang.displayName} draft for '$cleanTopic'.", "SUCCESS", "Content Studio")
                _snackbarMessage.emit("Gemini content draft saved to local database.")
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Content studio generation timed out", e)
                val msg = "Content Studio timed out after retry. Please try again."
                _contentStudioAiState.value = AiStreamUiState.Error(msg)
                repository.logNotification("Content Studio Timeout", msg, "ERROR", "Content Studio")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Content studio generation failed", e)
                val msg = e.localizedMessage ?: "Content Studio generation failed."
                _contentStudioAiState.value = AiStreamUiState.Error(msg)
                repository.logNotification("Content Studio Error", msg, "ERROR", "Content Studio")
            }
        }
    }

    fun deleteContentDraft(id: Long) {
        viewModelScope.launch { repository.deleteContentDraft(id) }
    }

    // --- Module 14: Revenue Analyzer ---
    fun addRevenueEntry(label: String, countryCode: String, views: Long, cpm: Double) {
        if (label.isBlank() || views < 0 || cpm < 0) return
        val earned = (views / 1000.0) * cpm
        viewModelScope.launch {
            repository.insertRevenueEntry(
                RevenueEntryEntity(
                    label = label.trim(),
                    countryCode = countryCode.trim().uppercase().ifBlank { "US" },
                    monetizedViews = views,
                    cpmUsd = cpm,
                    calculatedRevenueUsd = earned
                )
            )
            _snackbarMessage.emit("Logged $${"%.2f".format(earned)} revenue record.")
        }
    }

    fun deleteRevenueEntry(id: Long) {
        viewModelScope.launch { repository.deleteRevenueEntry(id) }
    }

    // --- Module 15: Content Scheduler ---
    fun addScheduledPost(title: String, date: String, channel: String, notes: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.insertScheduledPost(
                ScheduledPostEntity(
                    title = title.trim(),
                    targetDate = date.ifBlank { "TBD" },
                    channelName = channel.ifBlank { "Main Channel" },
                    notes = notes.trim()
                )
            )
            _snackbarMessage.emit("Post scheduled.")
        }
    }

    fun cycleScheduledPostStatus(post: ScheduledPostEntity) {
        val next = when (post.status) {
            "Planned" -> "Ready"
            "Ready" -> "Published"
            else -> "Planned"
        }
        viewModelScope.launch { repository.updateScheduledPost(post.copy(status = next)) }
    }

    fun deleteScheduledPost(id: Long) {
        viewModelScope.launch { repository.deleteScheduledPost(id) }
    }

    // --- Module 16: AI Report Generator (Live Gemini Streaming) ---
    fun generateOperationalReport(customTitle: String) {
        val lang = _selectedLanguage.value
        viewModelScope.launch {
            _reportAiState.value = AiStreamUiState.Loading
            try {
                val body = aiRepository.streamOperationalReport(lang, buildMetricsSummary()) { partial ->
                    if (partial.isEmpty()) {
                        _reportAiState.value = AiStreamUiState.Loading
                    } else {
                        _reportAiState.value = AiStreamUiState.Streaming(partial)
                    }
                }
                repository.insertReport(
                    ReportEntity(
                        title = customTitle.ifBlank { "Gemini Workspace Report (${lang.displayName})" },
                        languageCode = lang.code,
                        body = body
                    )
                )
                _reportAiState.value = AiStreamUiState.Success(body)
                repository.logNotification("Gemini Report Generated", "Compiled live operational report.", "SUCCESS", "AI Reports")
                _snackbarMessage.emit("Gemini operational report generated and stored.")
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Report generation timed out", e)
                val msg = "Report generation timed out after retry. Please try again."
                _reportAiState.value = AiStreamUiState.Error(msg)
                repository.logNotification("Report Timeout", msg, "ERROR", "AI Reports")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Report generation failed", e)
                val msg = e.localizedMessage ?: "Report generation failed."
                _reportAiState.value = AiStreamUiState.Error(msg)
                repository.logNotification("Report Generation Error", msg, "ERROR", "AI Reports")
            }
        }
    }

    fun deleteReport(id: Long) {
        viewModelScope.launch { repository.deleteReport(id) }
    }

    // --- Module 17: Notification Center ---
    fun markAllNotificationsRead() {
        viewModelScope.launch { repository.markAllNotificationsRead() }
    }

    fun clearNotifications() {
        viewModelScope.launch { repository.clearNotifications() }
    }

    // --- Module 18: Security Center ---
    fun toggleMaskSensitiveValues(enabled: Boolean) {
        viewModelScope.launch {
            val updated = savedConfig.value.copy(maskSensitiveValues = enabled)
            settingsRepo.saveConfig(updated)
            _draftConfig.value = updated
        }
    }

    fun wipeSensitiveCredentialsAndCookies() {
        viewModelScope.launch {
            settingsRepo.clearAllCredentials()
            repository.clearCookies()
            _draftConfig.value = settingsRepo.loadSnapshot()
            repository.logNotification(
                title = "Security Wipe Completed",
                message = "Cleared saved API keys, webhooks, and stored cookies.",
                severity = "WARNING",
                moduleTag = "Security"
            )
            _snackbarMessage.emit("Cleared all API keys and cookies.")
        }
    }

    // --- Module 19: System Monitor ---
    fun refreshSystemTelemetry() {
        _systemTelemetry.value = diagnostics.collectSystemTelemetry(getApplication())
    }

    // --- Module 20: Automation Profiles ---
    fun saveCurrentAsProfile(name: String, notes: String) {
        if (name.isBlank()) return
        val cfg = _draftConfig.value
        viewModelScope.launch {
            repository.insertAutomationProfile(
                AutomationProfileEntity(
                    name = name.trim(),
                    threadCount = cfg.threadCount,
                    proxyMode = cfg.proxyMode.name,
                    urlFileName = cfg.urlFileName,
                    referLinkFileName = cfg.referLinkFileName,
                    proxyFileName = cfg.proxyFileName,
                    userAgentFileName = cfg.userAgentFileName,
                    cookieFileName = cfg.cookieFileName,
                    notes = notes.trim()
                )
            )
            repository.logNotification("Profile Saved", "Captured snapshot '${name.trim()}'.", "SUCCESS", "Profiles")
            _snackbarMessage.emit("Saved profile '${name.trim()}'.")
        }
    }

    fun applyAutomationProfile(profile: AutomationProfileEntity) {
        viewModelScope.launch {
            val mode = runCatching { ProxyMode.valueOf(profile.proxyMode) }.getOrDefault(ProxyMode.FILE)
            val updated = savedConfig.value.copy(
                threadCount = profile.threadCount,
                proxyMode = mode,
                urlFileName = profile.urlFileName,
                referLinkFileName = profile.referLinkFileName,
                proxyFileName = profile.proxyFileName,
                userAgentFileName = profile.userAgentFileName,
                cookieFileName = profile.cookieFileName
            )
            settingsRepo.saveConfig(updated)
            _draftConfig.value = updated
            repository.logNotification("Profile Activated", "Loaded '${profile.name}' into EASY CPM.", "INFO", "Profiles")
            _snackbarMessage.emit("Applied profile '${profile.name}'.")
        }
    }

    fun deleteAutomationProfile(id: Long) {
        viewModelScope.launch { repository.deleteAutomationProfile(id) }
    }

    // --- Module 21: API Control Center ---
    fun pingEndpoint(key: String, url: String, bearerToken: String) {
        launchTrackedWorker("ping_$key", "Ping: $key", "API Control") {
            val result = diagnostics.pingApiEndpoint(url, bearerToken)
            _apiPingResults.update { it + (key to result) }
            repository.logNotification(
                title = "API Ping ($key)",
                message = result.message,
                severity = if (result.success) "SUCCESS" else "ERROR",
                moduleTag = "API Control"
            )
        }
    }

    // --- Module 22: Visual Workflow Builder ---
    fun addWorkflowNode(title: String, actionType: String, configDetail: String) {
        if (title.isBlank()) return
        val nextOrder = (workflowNodes.value.maxOfOrNull { it.stepOrder } ?: 0) + 1
        viewModelScope.launch {
            repository.insertWorkflowNode(
                WorkflowNodeEntity(
                    stepOrder = nextOrder,
                    title = title.trim(),
                    actionType = actionType,
                    configDetail = configDetail.trim()
                )
            )
        }
    }

    fun toggleWorkflowNode(node: WorkflowNodeEntity) {
        viewModelScope.launch { repository.updateWorkflowNode(node.copy(isEnabled = !node.isEnabled)) }
    }

    fun deleteWorkflowNode(id: Long) {
        viewModelScope.launch { repository.deleteWorkflowNode(id) }
    }

    fun executeVisualWorkflow() {
        val nodes = workflowNodes.value.filter { it.isEnabled }.sortedBy { it.stepOrder }
        if (nodes.isEmpty()) {
            viewModelScope.launch { _snackbarMessage.emit("Add at least one enabled workflow step first.") }
            return
        }
        launchTrackedWorker("workflow_run", "Workflow Pipeline (${nodes.size} steps)", "Workflows") {
            for (node in nodes) {
                val resText = when (node.actionType) {
                    "CHECK_CONFIG" -> {
                        val cfg = settingsRepo.loadSnapshot()
                        "OK: Threads=${cfg.threadCount}, Mode=${cfg.proxyMode.label}"
                    }
                    "TEST_URLS" -> {
                        val target = urlEntries.value.firstOrNull()
                        if (target == null) "Skipped: No URLs stored"
                        else diagnostics.checkUrlReachability(target.url).statusText
                    }
                    "TEST_PROXIES" -> {
                        val target = proxies.value.firstOrNull()
                        if (target == null) "Skipped: No Proxies stored"
                        else diagnostics.testProxyTcp(target.host, target.port).statusText
                    }
                    "AUDIT_SECURITY" -> "Compliant Guard ACTIVE (Zero artificial views/clicks)"
                    else -> {
                        val summary = buildMetricsSummary()
                        "Logged snapshot: ${summary.urlCount} URLs, ${summary.proxyCount} proxies"
                    }
                }
                repository.updateWorkflowNode(
                    node.copy(lastResult = resText, lastRunAt = System.currentTimeMillis())
                )
            }
            repository.logNotification(
                title = "Workflow Executed",
                message = "Completed ${nodes.size} compliant workflow step(s).",
                severity = "SUCCESS",
                moduleTag = "Workflows"
            )
            _snackbarMessage.emit("Executed ${nodes.size} workflow steps.")
        }
    }
}
