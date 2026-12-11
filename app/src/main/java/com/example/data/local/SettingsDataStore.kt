package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ProxyMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "easy_cpm_settings_v1"
)

data class EasyCpmConfig(
    val threadCount: Int = 54,
    val urlFileName: String = "rumble.txt",
    val urlFileLines: Int = 0,
    val referLinkFileName: String = "LINKS OF WEBSITE.txt",
    val referLinkFileLines: Int = 0,
    val proxyFileName: String = "s5 proxy.txt",
    val proxyFileLines: Int = 0,
    val userAgentFileName: String = "RANDOM UA.txt",
    val userAgentFileLines: Int = 0,
    val cookieFileName: String = "PRIMARY (1).txt",
    val cookieFileLines: Int = 0,
    val proxyMode: ProxyMode = ProxyMode.FILE,
    val proxyApiEndpoint: String = "",
    val proxyApiKey: String = "",
    val rumbleApiEndpoint: String = "",
    val rumbleApiKey: String = "",
    val webhookUrl: String = "",
    val maskSensitiveValues: Boolean = true,
    val lastSavedAt: Long = 0L,
    val restartCount: Int = 0
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THREAD_COUNT = intPreferencesKey("thread_count")
        val URL_FILE = stringPreferencesKey("url_file")
        val URL_LINES = intPreferencesKey("url_lines")
        val REFER_FILE = stringPreferencesKey("refer_file")
        val REFER_LINES = intPreferencesKey("refer_lines")
        val PROXY_FILE = stringPreferencesKey("proxy_file")
        val PROXY_LINES = intPreferencesKey("proxy_lines")
        val UA_FILE = stringPreferencesKey("ua_file")
        val UA_LINES = intPreferencesKey("ua_lines")
        val COOKIE_FILE = stringPreferencesKey("cookie_file")
        val COOKIE_LINES = intPreferencesKey("cookie_lines")
        val PROXY_MODE = stringPreferencesKey("proxy_mode")
        val PROXY_API_ENDPOINT = stringPreferencesKey("proxy_api_endpoint")
        val PROXY_API_KEY = stringPreferencesKey("proxy_api_key")
        val RUMBLE_API_ENDPOINT = stringPreferencesKey("rumble_api_endpoint")
        val RUMBLE_API_KEY = stringPreferencesKey("rumble_api_key")
        val WEBHOOK_URL = stringPreferencesKey("webhook_url")
        val MASK_SENSITIVE = booleanPreferencesKey("mask_sensitive")
        val LAST_SAVED_AT = longPreferencesKey("last_saved_at")
        val RESTART_COUNT = intPreferencesKey("restart_count")
    }

    val configFlow: Flow<EasyCpmConfig> = context.settingsDataStore.data.map { prefs ->
        mapPrefsToConfig(prefs)
    }

    suspend fun loadSnapshot(): EasyCpmConfig {
        return mapPrefsToConfig(context.settingsDataStore.data.first())
    }

    suspend fun saveConfig(config: EasyCpmConfig) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.THREAD_COUNT] = config.threadCount.coerceIn(1, 256)
            prefs[Keys.URL_FILE] = config.urlFileName.ifBlank { "rumble.txt" }
            prefs[Keys.URL_LINES] = config.urlFileLines
            prefs[Keys.REFER_FILE] = config.referLinkFileName.ifBlank { "LINKS OF WEBSITE.txt" }
            prefs[Keys.REFER_LINES] = config.referLinkFileLines
            prefs[Keys.PROXY_FILE] = config.proxyFileName.ifBlank { "s5 proxy.txt" }
            prefs[Keys.PROXY_LINES] = config.proxyFileLines
            prefs[Keys.UA_FILE] = config.userAgentFileName.ifBlank { "RANDOM UA.txt" }
            prefs[Keys.UA_LINES] = config.userAgentFileLines
            prefs[Keys.COOKIE_FILE] = config.cookieFileName.ifBlank { "PRIMARY (1).txt" }
            prefs[Keys.COOKIE_LINES] = config.cookieFileLines
            prefs[Keys.PROXY_MODE] = config.proxyMode.name
            prefs[Keys.PROXY_API_ENDPOINT] = config.proxyApiEndpoint.trim()
            prefs[Keys.PROXY_API_KEY] = config.proxyApiKey.trim()
            prefs[Keys.RUMBLE_API_ENDPOINT] = config.rumbleApiEndpoint.trim()
            prefs[Keys.RUMBLE_API_KEY] = config.rumbleApiKey.trim()
            prefs[Keys.WEBHOOK_URL] = config.webhookUrl.trim()
            prefs[Keys.MASK_SENSITIVE] = config.maskSensitiveValues
            prefs[Keys.LAST_SAVED_AT] = System.currentTimeMillis()
            prefs[Keys.RESTART_COUNT] = config.restartCount
        }
    }

    suspend fun resetToDefaults(): EasyCpmConfig {
        val defaults = EasyCpmConfig(lastSavedAt = System.currentTimeMillis())
        saveConfig(defaults)
        return defaults
    }

    suspend fun incrementRestartCount(): Int {
        var newCount = 0
        context.settingsDataStore.edit { prefs ->
            newCount = (prefs[Keys.RESTART_COUNT] ?: 0) + 1
            prefs[Keys.RESTART_COUNT] = newCount
        }
        return newCount
    }

    suspend fun clearAllCredentials() {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.PROXY_API_KEY] = ""
            prefs[Keys.RUMBLE_API_KEY] = ""
            prefs[Keys.WEBHOOK_URL] = ""
        }
    }

    private fun mapPrefsToConfig(prefs: Preferences): EasyCpmConfig {
        val modeName = prefs[Keys.PROXY_MODE] ?: ProxyMode.FILE.name
        val mode = runCatching { ProxyMode.valueOf(modeName) }.getOrDefault(ProxyMode.FILE)
        return EasyCpmConfig(
            threadCount = prefs[Keys.THREAD_COUNT] ?: 54,
            urlFileName = prefs[Keys.URL_FILE] ?: "rumble.txt",
            urlFileLines = prefs[Keys.URL_LINES] ?: 0,
            referLinkFileName = prefs[Keys.REFER_FILE] ?: "LINKS OF WEBSITE.txt",
            referLinkFileLines = prefs[Keys.REFER_LINES] ?: 0,
            proxyFileName = prefs[Keys.PROXY_FILE] ?: "s5 proxy.txt",
            proxyFileLines = prefs[Keys.PROXY_LINES] ?: 0,
            userAgentFileName = prefs[Keys.UA_FILE] ?: "RANDOM UA.txt",
            userAgentFileLines = prefs[Keys.UA_LINES] ?: 0,
            cookieFileName = prefs[Keys.COOKIE_FILE] ?: "PRIMARY (1).txt",
            cookieFileLines = prefs[Keys.COOKIE_LINES] ?: 0,
            proxyMode = mode,
            proxyApiEndpoint = prefs[Keys.PROXY_API_ENDPOINT] ?: "",
            proxyApiKey = prefs[Keys.PROXY_API_KEY] ?: "",
            rumbleApiEndpoint = prefs[Keys.RUMBLE_API_ENDPOINT] ?: "",
            rumbleApiKey = prefs[Keys.RUMBLE_API_KEY] ?: "",
            webhookUrl = prefs[Keys.WEBHOOK_URL] ?: "",
            maskSensitiveValues = prefs[Keys.MASK_SENSITIVE] ?: true,
            lastSavedAt = prefs[Keys.LAST_SAVED_AT] ?: 0L,
            restartCount = prefs[Keys.RESTART_COUNT] ?: 0
        )
    }
}
