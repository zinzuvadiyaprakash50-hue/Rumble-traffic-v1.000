package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.local.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

data class ParsedTextFile(
    val displayName: String,
    val lines: List<String>
)

class WorkspaceRepository(
    private val dao: WorkspaceDao,
    val settings: SettingsRepository
) {
    val chatMessages: Flow<List<ChatMessageEntity>> = dao.observeChatMessages()
    val automationJobs: Flow<List<AutomationJobEntity>> = dao.observeAutomationJobs()
    val urlEntries: Flow<List<UrlEntryEntity>> = dao.observeUrlEntries()
    val countryResearch: Flow<List<CountryResearchEntity>> = dao.observeCountryResearch()
    val countryAnalytics: Flow<List<CountryAnalyticsEntity>> = dao.observeCountryAnalytics()
    val proxies: Flow<List<ProxyEntryEntity>> = dao.observeProxies()
    val userAgents: Flow<List<UserAgentEntity>> = dao.observeUserAgents()
    val cookies: Flow<List<CookieEntryEntity>> = dao.observeCookies()
    val gmailProfiles: Flow<List<GmailProfileEntity>> = dao.observeGmailProfiles()
    val contentDrafts: Flow<List<ContentDraftEntity>> = dao.observeContentDrafts()
    val revenueEntries: Flow<List<RevenueEntryEntity>> = dao.observeRevenueEntries()
    val scheduledPosts: Flow<List<ScheduledPostEntity>> = dao.observeScheduledPosts()
    val reports: Flow<List<ReportEntity>> = dao.observeReports()
    val notifications: Flow<List<NotificationEntity>> = dao.observeNotifications()
    val automationProfiles: Flow<List<AutomationProfileEntity>> = dao.observeAutomationProfiles()
    val workflowNodes: Flow<List<WorkflowNodeEntity>> = dao.observeWorkflowNodes()

    suspend fun insertChatMessage(msg: ChatMessageEntity) = dao.insertChatMessage(msg)
    suspend fun clearChatMessages() = dao.clearChatMessages()

    suspend fun insertAutomationJob(job: AutomationJobEntity) = dao.insertAutomationJob(job)
    suspend fun updateAutomationJob(job: AutomationJobEntity) = dao.updateAutomationJob(job)
    suspend fun deleteAutomationJob(id: Long) = dao.deleteAutomationJob(id)

    suspend fun insertUrlEntry(entry: UrlEntryEntity) = dao.insertUrlEntry(entry)
    suspend fun insertUrlEntries(entries: List<UrlEntryEntity>) = dao.insertUrlEntries(entries)
    suspend fun updateUrlEntry(entry: UrlEntryEntity) = dao.updateUrlEntry(entry)
    suspend fun deleteUrlEntry(id: Long) = dao.deleteUrlEntry(id)
    suspend fun clearUrlEntries() = dao.clearUrlEntries()

    suspend fun insertCountryResearch(item: CountryResearchEntity) = dao.insertCountryResearch(item)
    suspend fun deleteCountryResearch(id: Long) = dao.deleteCountryResearch(id)

    suspend fun insertCountryAnalytics(item: CountryAnalyticsEntity) = dao.insertCountryAnalytics(item)
    suspend fun deleteCountryAnalytics(id: Long) = dao.deleteCountryAnalytics(id)

    suspend fun insertProxy(proxy: ProxyEntryEntity) = dao.insertProxy(proxy)
    suspend fun insertProxies(list: List<ProxyEntryEntity>) = dao.insertProxies(list)
    suspend fun updateProxy(proxy: ProxyEntryEntity) = dao.updateProxy(proxy)
    suspend fun deleteProxy(id: Long) = dao.deleteProxy(id)
    suspend fun clearProxies() = dao.clearProxies()

    suspend fun insertUserAgent(ua: UserAgentEntity) = dao.insertUserAgent(ua)
    suspend fun insertUserAgents(list: List<UserAgentEntity>) = dao.insertUserAgents(list)
    suspend fun updateUserAgent(ua: UserAgentEntity) = dao.updateUserAgent(ua)
    suspend fun deleteUserAgent(id: Long) = dao.deleteUserAgent(id)
    suspend fun clearUserAgents() = dao.clearUserAgents()

    suspend fun insertCookie(cookie: CookieEntryEntity) = dao.insertCookie(cookie)
    suspend fun insertCookies(list: List<CookieEntryEntity>) = dao.insertCookies(list)
    suspend fun deleteCookie(id: Long) = dao.deleteCookie(id)
    suspend fun clearCookies() = dao.clearCookies()

    suspend fun insertGmailProfile(profile: GmailProfileEntity) = dao.insertGmailProfile(profile)
    suspend fun deleteGmailProfile(id: Long) = dao.deleteGmailProfile(id)

    suspend fun insertContentDraft(draft: ContentDraftEntity) = dao.insertContentDraft(draft)
    suspend fun deleteContentDraft(id: Long) = dao.deleteContentDraft(id)

    suspend fun insertRevenueEntry(entry: RevenueEntryEntity) = dao.insertRevenueEntry(entry)
    suspend fun deleteRevenueEntry(id: Long) = dao.deleteRevenueEntry(id)

    suspend fun insertScheduledPost(post: ScheduledPostEntity) = dao.insertScheduledPost(post)
    suspend fun updateScheduledPost(post: ScheduledPostEntity) = dao.updateScheduledPost(post)
    suspend fun deleteScheduledPost(id: Long) = dao.deleteScheduledPost(id)

    suspend fun insertReport(report: ReportEntity) = dao.insertReport(report)
    suspend fun deleteReport(id: Long) = dao.deleteReport(id)

    suspend fun logNotification(
        title: String,
        message: String,
        severity: String = "INFO",
        moduleTag: String = "System"
    ) {
        dao.insertNotification(
            NotificationEntity(
                title = title,
                message = message,
                severity = severity,
                moduleTag = moduleTag
            )
        )
    }

    suspend fun markAllNotificationsRead() = dao.markAllNotificationsRead()
    suspend fun clearNotifications() = dao.clearNotifications()

    suspend fun insertAutomationProfile(profile: AutomationProfileEntity) =
        dao.insertAutomationProfile(profile)

    suspend fun deleteAutomationProfile(id: Long) = dao.deleteAutomationProfile(id)

    suspend fun insertWorkflowNode(node: WorkflowNodeEntity) = dao.insertWorkflowNode(node)
    suspend fun updateWorkflowNode(node: WorkflowNodeEntity) = dao.updateWorkflowNode(node)
    suspend fun deleteWorkflowNode(id: Long) = dao.deleteWorkflowNode(id)
    suspend fun clearWorkflowNodes() = dao.clearWorkflowNodes()

    suspend fun readTextFileFromUri(context: Context, uri: Uri): ParsedTextFile =
        withContext(Dispatchers.IO) {
            var name = uri.lastPathSegment?.substringAfterLast('/') ?: "selected.txt"
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) {
                            name = cursor.getString(idx) ?: name
                        }
                    }
                }
            val lines = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { reader ->
                reader.lineSequence()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() && !it.startsWith("#") }
                    .take(500)
                    .toList()
            } ?: emptyList()
            ParsedTextFile(displayName = name, lines = lines)
        }

    fun parseBrowserAndPlatform(ua: String): Pair<String, String> {
        val lower = ua.lowercase()
        val browser = when {
            "edg/" in lower -> "Microsoft Edge"
            "chrome/" in lower && "safari/" in lower -> "Google Chrome"
            "firefox/" in lower -> "Mozilla Firefox"
            "safari/" in lower -> "Apple Safari"
            "opr/" in lower || "opera" in lower -> "Opera"
            else -> "Custom Client"
        }
        val platform = when {
            "windows nt" in lower -> "Windows"
            "android" in lower -> "Android"
            "iphone" in lower || "ipad" in lower -> "iOS"
            "macintosh" in lower || "mac os" in lower -> "macOS"
            "linux" in lower -> "Linux"
            else -> "Unknown OS"
        }
        return browser to platform
    }
}
