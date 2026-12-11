package com.example.data.network

import android.app.ActivityManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit

data class UrlDiagnosticResult(
    val reachable: Boolean,
    val httpCode: Int?,
    val latencyMs: Long,
    val statusText: String
)

data class ProxyDiagnosticResult(
    val reachable: Boolean,
    val latencyMs: Long,
    val statusText: String,
    val errorDetail: String
)

data class ApiPingResult(
    val success: Boolean,
    val httpCode: Int?,
    val latencyMs: Long,
    val message: String
)

data class SystemTelemetry(
    val deviceModel: String,
    val androidVersion: String,
    val cpuCores: Int,
    val jvmUsedMb: Long,
    val jvmMaxMb: Long,
    val systemAvailRamMb: Long,
    val systemTotalRamMb: Long,
    val isLowMemory: Boolean,
    val networkTransport: String,
    val isNetworkValidated: Boolean,
    val appUptimeSeconds: Long
)

class DiagnosticsEngine(private val appStartElapsedMs: Long = SystemClock.elapsedRealtime()) {

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun checkUrlReachability(rawUrl: String): UrlDiagnosticResult = withContext(Dispatchers.IO) {
        val normalized = rawUrl.trim().let {
            if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it"
        }
        val start = SystemClock.elapsedRealtime()
        try {
            val request = Request.Builder()
                .url(normalized)
                .head()
                .header("User-Agent", "RumbleCpmStudio-Diagnostics/1.0")
                .build()
            httpClient.newCall(request).execute().use { response ->
                val elapsed = SystemClock.elapsedRealtime() - start
                UrlDiagnosticResult(
                    reachable = response.isSuccessful || response.code in 300..399,
                    httpCode = response.code,
                    latencyMs = elapsed,
                    statusText = "HTTP ${response.code} (${elapsed}ms)"
                )
            }
        } catch (e: Exception) {
            val elapsed = SystemClock.elapsedRealtime() - start
            UrlDiagnosticResult(
                reachable = false,
                httpCode = null,
                latencyMs = elapsed,
                statusText = "Error: ${e.javaClass.simpleName}: ${e.localizedMessage ?: "Connection failed"}"
            )
        }
    }

    suspend fun testProxyTcp(host: String, port: Int): ProxyDiagnosticResult = withContext(Dispatchers.IO) {
        if (host.isBlank() || port !in 1..65535) {
            return@withContext ProxyDiagnosticResult(
                reachable = false,
                latencyMs = 0L,
                statusText = "Invalid Host/Port",
                errorDetail = "Host must be non-empty and port between 1 and 65535."
            )
        }
        val start = SystemClock.elapsedRealtime()
        try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host.trim(), port), 5000)
                val elapsed = SystemClock.elapsedRealtime() - start
                ProxyDiagnosticResult(
                    reachable = true,
                    latencyMs = elapsed,
                    statusText = "TCP Reachable (${elapsed}ms)",
                    errorDetail = ""
                )
            }
        } catch (e: Exception) {
            val elapsed = SystemClock.elapsedRealtime() - start
            ProxyDiagnosticResult(
                reachable = false,
                latencyMs = elapsed,
                statusText = "Unreachable",
                errorDetail = "${e.javaClass.simpleName}: ${e.localizedMessage ?: "Timeout / Refused"}"
            )
        }
    }

    suspend fun pingApiEndpoint(endpointUrl: String, bearerKey: String): ApiPingResult = withContext(Dispatchers.IO) {
        val trimmed = endpointUrl.trim()
        if (trimmed.isBlank()) {
            return@withContext ApiPingResult(
                success = false,
                httpCode = null,
                latencyMs = 0L,
                message = "No endpoint URL configured."
            )
        }
        val start = SystemClock.elapsedRealtime()
        try {
            val builder = Request.Builder()
                .url(trimmed)
                .get()
                .header("Accept", "application/json, text/plain")
            if (bearerKey.isNotBlank()) {
                builder.header("Authorization", "Bearer ${bearerKey.trim()}")
            }
            httpClient.newCall(builder.build()).execute().use { response ->
                val elapsed = SystemClock.elapsedRealtime() - start
                ApiPingResult(
                    success = response.isSuccessful,
                    httpCode = response.code,
                    latencyMs = elapsed,
                    message = "HTTP ${response.code} ${response.message} in ${elapsed}ms"
                )
            }
        } catch (e: Exception) {
            val elapsed = SystemClock.elapsedRealtime() - start
            ApiPingResult(
                success = false,
                httpCode = null,
                latencyMs = elapsed,
                message = "${e.javaClass.simpleName}: ${e.localizedMessage ?: "Request failed"}"
            )
        }
    }

    fun collectSystemTelemetry(context: Context): SystemTelemetry {
        val runtime = Runtime.getRuntime()
        val jvmUsedMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024L * 1024L)
        val jvmMaxMb = runtime.maxMemory() / (1024L * 1024L)

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val availMb = memInfo.availMem / (1024L * 1024L)
        val totalMb = memInfo.totalMem / (1024L * 1024L)

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNet = cm?.activeNetwork
        val caps = cm?.getNetworkCapabilities(activeNet)
        val transport = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN Tunnel"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Connected"
        }
        val validated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true

        return SystemTelemetry(
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            cpuCores = runtime.availableProcessors(),
            jvmUsedMb = jvmUsedMb,
            jvmMaxMb = jvmMaxMb,
            systemAvailRamMb = availMb,
            systemTotalRamMb = totalMb,
            isLowMemory = memInfo.lowMemory,
            networkTransport = transport,
            isNetworkValidated = validated,
            appUptimeSeconds = ((SystemClock.elapsedRealtime() - appStartElapsedMs) / 1000L).coerceAtLeast(0L)
        )
    }
}
