package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ChatMessageEntity::class,
        AutomationJobEntity::class,
        UrlEntryEntity::class,
        CountryResearchEntity::class,
        CountryAnalyticsEntity::class,
        ProxyEntryEntity::class,
        UserAgentEntity::class,
        CookieEntryEntity::class,
        GmailProfileEntity::class,
        ContentDraftEntity::class,
        RevenueEntryEntity::class,
        ScheduledPostEntity::class,
        ReportEntity::class,
        NotificationEntity::class,
        AutomationProfileEntity::class,
        WorkflowNodeEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun workspaceDao(): WorkspaceDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "rumble_cpm_studio.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
