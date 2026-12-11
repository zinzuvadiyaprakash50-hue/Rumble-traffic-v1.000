package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkspaceDao {
    // Chat
    @Query("SELECT * FROM chat_messages ORDER BY createdAt ASC")
    fun observeChatMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(msg: ChatMessageEntity)

    @Query("DELETE FROM chat_messages")
    suspend fun clearChatMessages()

    // Automation Jobs
    @Query("SELECT * FROM automation_jobs ORDER BY id DESC")
    fun observeAutomationJobs(): Flow<List<AutomationJobEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAutomationJob(job: AutomationJobEntity)

    @Update
    suspend fun updateAutomationJob(job: AutomationJobEntity)

    @Query("DELETE FROM automation_jobs WHERE id = :id")
    suspend fun deleteAutomationJob(id: Long)

    // URLs (Five Page URL Manager)
    @Query("SELECT * FROM url_entries ORDER BY pageSlot ASC, id DESC")
    fun observeUrlEntries(): Flow<List<UrlEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUrlEntry(entry: UrlEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUrlEntries(entries: List<UrlEntryEntity>)

    @Update
    suspend fun updateUrlEntry(entry: UrlEntryEntity)

    @Query("DELETE FROM url_entries WHERE id = :id")
    suspend fun deleteUrlEntry(id: Long)

    @Query("DELETE FROM url_entries")
    suspend fun clearUrlEntries()

    // Country Research
    @Query("SELECT * FROM country_research ORDER BY updatedAt DESC")
    fun observeCountryResearch(): Flow<List<CountryResearchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCountryResearch(item: CountryResearchEntity)

    @Query("DELETE FROM country_research WHERE id = :id")
    suspend fun deleteCountryResearch(id: Long)

    // Country Analytics
    @Query("SELECT * FROM country_analytics ORDER BY revenueUsd DESC")
    fun observeCountryAnalytics(): Flow<List<CountryAnalyticsEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCountryAnalytics(item: CountryAnalyticsEntity)

    @Query("DELETE FROM country_analytics WHERE id = :id")
    suspend fun deleteCountryAnalytics(id: Long)

    // Proxies
    @Query("SELECT * FROM proxy_entries ORDER BY id DESC")
    fun observeProxies(): Flow<List<ProxyEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProxy(proxy: ProxyEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProxies(proxies: List<ProxyEntryEntity>)

    @Update
    suspend fun updateProxy(proxy: ProxyEntryEntity)

    @Query("DELETE FROM proxy_entries WHERE id = :id")
    suspend fun deleteProxy(id: Long)

    @Query("DELETE FROM proxy_entries")
    suspend fun clearProxies()

    // User Agents
    @Query("SELECT * FROM user_agents ORDER BY id DESC")
    fun observeUserAgents(): Flow<List<UserAgentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserAgent(ua: UserAgentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserAgents(list: List<UserAgentEntity>)

    @Update
    suspend fun updateUserAgent(ua: UserAgentEntity)

    @Query("DELETE FROM user_agents WHERE id = :id")
    suspend fun deleteUserAgent(id: Long)

    @Query("DELETE FROM user_agents")
    suspend fun clearUserAgents()

    // Cookies
    @Query("SELECT * FROM cookie_entries ORDER BY id DESC")
    fun observeCookies(): Flow<List<CookieEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCookie(cookie: CookieEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCookies(list: List<CookieEntryEntity>)

    @Query("DELETE FROM cookie_entries WHERE id = :id")
    suspend fun deleteCookie(id: Long)

    @Query("DELETE FROM cookie_entries")
    suspend fun clearCookies()

    // Gmail Profiles
    @Query("SELECT * FROM gmail_profiles ORDER BY id DESC")
    fun observeGmailProfiles(): Flow<List<GmailProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGmailProfile(profile: GmailProfileEntity)

    @Query("DELETE FROM gmail_profiles WHERE id = :id")
    suspend fun deleteGmailProfile(id: Long)

    // Content Drafts
    @Query("SELECT * FROM content_drafts ORDER BY createdAt DESC")
    fun observeContentDrafts(): Flow<List<ContentDraftEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContentDraft(draft: ContentDraftEntity)

    @Query("DELETE FROM content_drafts WHERE id = :id")
    suspend fun deleteContentDraft(id: Long)

    // Revenue Entries
    @Query("SELECT * FROM revenue_entries ORDER BY recordedAt DESC")
    fun observeRevenueEntries(): Flow<List<RevenueEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRevenueEntry(entry: RevenueEntryEntity)

    @Query("DELETE FROM revenue_entries WHERE id = :id")
    suspend fun deleteRevenueEntry(id: Long)

    // Scheduled Posts
    @Query("SELECT * FROM scheduled_posts ORDER BY id DESC")
    fun observeScheduledPosts(): Flow<List<ScheduledPostEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScheduledPost(post: ScheduledPostEntity)

    @Update
    suspend fun updateScheduledPost(post: ScheduledPostEntity)

    @Query("DELETE FROM scheduled_posts WHERE id = :id")
    suspend fun deleteScheduledPost(id: Long)

    // Reports
    @Query("SELECT * FROM generated_reports ORDER BY createdAt DESC")
    fun observeReports(): Flow<List<ReportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: ReportEntity)

    @Query("DELETE FROM generated_reports WHERE id = :id")
    suspend fun deleteReport(id: Long)

    // Notifications
    @Query("SELECT * FROM app_notifications ORDER BY createdAt DESC LIMIT 100")
    fun observeNotifications(): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(item: NotificationEntity)

    @Query("UPDATE app_notifications SET isRead = 1")
    suspend fun markAllNotificationsRead()

    @Query("DELETE FROM app_notifications")
    suspend fun clearNotifications()

    // Automation Profiles
    @Query("SELECT * FROM automation_profiles ORDER BY updatedAt DESC")
    fun observeAutomationProfiles(): Flow<List<AutomationProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAutomationProfile(profile: AutomationProfileEntity)

    @Query("DELETE FROM automation_profiles WHERE id = :id")
    suspend fun deleteAutomationProfile(id: Long)

    // Workflow Nodes
    @Query("SELECT * FROM workflow_nodes ORDER BY stepOrder ASC, id ASC")
    fun observeWorkflowNodes(): Flow<List<WorkflowNodeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkflowNode(node: WorkflowNodeEntity)

    @Update
    suspend fun updateWorkflowNode(node: WorkflowNodeEntity)

    @Query("DELETE FROM workflow_nodes WHERE id = :id")
    suspend fun deleteWorkflowNode(id: Long)

    @Query("DELETE FROM workflow_nodes")
    suspend fun clearWorkflowNodes()
}
