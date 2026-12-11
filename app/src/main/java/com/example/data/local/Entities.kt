package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // "user" or "assistant"
    val languageCode: String,
    val content: String,
    val isFallbackSample: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "automation_jobs")
data class AutomationJobEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val jobType: String, // "URL_HEALTH", "PROXY_AUDIT", "FILE_VERIFY", "REPORT_SNAPSHOT"
    val scheduleLabel: String,
    val isEnabled: Boolean = true,
    val lastStatus: String = "Idle",
    val lastRunAt: Long? = null
)

@Entity(tableName = "url_entries")
data class UrlEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pageSlot: Int, // 1..5
    val url: String,
    val referLink: String = "",
    val lastHttpCode: Int? = null,
    val lastLatencyMs: Long? = null,
    val lastStatus: String = "Unchecked",
    val checkedAt: Long? = null
)

@Entity(tableName = "country_research")
data class CountryResearchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val countryName: String,
    val isoCode: String,
    val tierLabel: String,
    val notes: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "country_analytics")
data class CountryAnalyticsEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val countryName: String,
    val isoCode: String,
    val views: Long,
    val cpmUsd: Double,
    val revenueUsd: Double,
    val periodLabel: String,
    val recordedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "proxy_entries")
data class ProxyEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val host: String,
    val port: Int,
    val protocol: String = "SOCKS5",
    val sourceMode: String = "FILE",
    val lastLatencyMs: Long? = null,
    val lastStatus: String = "Untested",
    val errorDetail: String = "",
    val checkedAt: Long? = null
)

@Entity(tableName = "user_agents")
data class UserAgentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val rawUserAgent: String,
    val browserLabel: String,
    val platformLabel: String,
    val isActive: Boolean = true,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "cookie_entries")
data class CookieEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val domain: String,
    val cookieName: String,
    val cookieValue: String,
    val expiryLabel: String = "Session",
    val sourceFile: String = "PRIMARY (1).txt",
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "gmail_profiles")
data class GmailProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val emailLabel: String,
    val channelName: String,
    val workspaceRole: String,
    val oauthStatus: String = "Local Metadata Only (OAuth Not Linked)",
    val notes: String = "",
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "content_drafts")
data class ContentDraftEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val languageCode: String,
    val topic: String,
    val body: String,
    val tags: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "revenue_entries")
data class RevenueEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val countryCode: String,
    val monetizedViews: Long,
    val cpmUsd: Double,
    val calculatedRevenueUsd: Double,
    val recordedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "scheduled_posts")
data class ScheduledPostEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val targetDate: String,
    val channelName: String,
    val status: String = "Planned", // "Planned", "Ready", "Published"
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "generated_reports")
data class ReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val languageCode: String,
    val body: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_notifications")
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val message: String,
    val severity: String = "INFO", // "INFO", "SUCCESS", "WARNING", "ERROR"
    val moduleTag: String,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "automation_profiles")
data class AutomationProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val threadCount: Int,
    val proxyMode: String,
    val urlFileName: String,
    val referLinkFileName: String,
    val proxyFileName: String,
    val userAgentFileName: String,
    val cookieFileName: String,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "workflow_nodes")
data class WorkflowNodeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val stepOrder: Int,
    val title: String,
    val actionType: String, // "CHECK_CONFIG", "TEST_URLS", "TEST_PROXIES", "AUDIT_SECURITY", "LOG_SUMMARY"
    val configDetail: String = "",
    val isEnabled: Boolean = true,
    val lastResult: String = "Not Run",
    val lastRunAt: Long? = null
)
