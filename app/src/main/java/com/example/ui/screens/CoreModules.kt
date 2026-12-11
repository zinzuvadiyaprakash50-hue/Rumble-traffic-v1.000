package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.AppModule
import com.example.model.ProxyMode
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.EasyCpmFileTarget
import com.example.viewmodel.WorkspaceViewModel

@Composable
fun MasterDashboardScreen(viewModel: WorkspaceViewModel) {
    val config by viewModel.savedConfig.collectAsStateWithLifecycle()
    val urls by viewModel.urlEntries.collectAsStateWithLifecycle()
    val proxies by viewModel.proxies.collectAsStateWithLifecycle()
    val userAgents by viewModel.userAgents.collectAsStateWithLifecycle()
    val cookies by viewModel.cookies.collectAsStateWithLifecycle()
    val revenue by viewModel.revenueEntries.collectAsStateWithLifecycle()
    val schedules by viewModel.scheduledPosts.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val telemetry by viewModel.systemTelemetry.collectAsStateWithLifecycle()
    val activeWorkers by viewModel.activeWorkers.collectAsStateWithLifecycle()

    val totalRevenue = remember(revenue) { revenue.sumOf { it.calculatedRevenueUsd } }
    val unreadNotifs = remember(notifications) { notifications.count { !it.isRead } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("master_dashboard_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            // Premium Dark Windows Fluent Hero Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, FluentBorderBright, RoundedCornerShape(14.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_dashboard_hero_1796972448302),
                    contentDescription = "Dark Windows Fluent hero backdrop",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MicaCanvas.copy(alpha = 0.92f),
                                    MicaCanvas.copy(alpha = 0.65f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill("WINDOWS FLUENT SHELL", FluentCyan, FluentCyanContainer)
                        StatusPill("23 MODULES LIVE", StatusEmerald, StatusEmeraldContainer)
                    }
                    Column {
                        Text(
                            text = "RUMBLE CPM WORK 2026",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "2000X ULTRA AI AUTOMATION • Local SQLite + Real Diagnostics",
                            style = MaterialTheme.typography.bodySmall,
                            color = FluentCyan
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.navigateTo(AppModule.EASY_CPM_CONFIGURATION) },
                            modifier = Modifier.testTag("hero_open_easy_cpm"),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Easy CPM (${config.threadCount}T)")
                        }
                        OutlinedButton(
                            onClick = { viewModel.navigateTo(AppModule.AI_CHAT_ASSISTANT) },
                            modifier = Modifier.testTag("hero_open_ai_chat"),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("AI Chat")
                        }
                    }
                }
            }
        }

        item { ComplianceGuardBanner() }

        item {
            Text(
                text = "LIVE WORKSPACE TELEMETRY (REAL LOCAL DB)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FluentMetricTile(
                        label = "EASY CPM Threads",
                        value = config.threadCount.toString(),
                        icon = Icons.Rounded.Tune,
                        accentColor = FluentCyan,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.navigateTo(AppModule.EASY_CPM_CONFIGURATION) }
                    )
                    FluentMetricTile(
                        label = "Proxy Mode",
                        value = config.proxyMode.label,
                        icon = Icons.Rounded.Router,
                        accentColor = StudioViolet,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.navigateTo(AppModule.PROXY_DIAGNOSTICS) }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FluentMetricTile(
                        label = "Saved URLs",
                        value = urls.size.toString(),
                        icon = Icons.Rounded.Link,
                        accentColor = StatusEmerald,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.navigateTo(AppModule.FIVE_PAGE_URL_MANAGER) }
                    )
                    FluentMetricTile(
                        label = "Proxies / UAs / Cookies",
                        value = "${proxies.size}/${userAgents.size}/${cookies.size}",
                        icon = Icons.Rounded.Storage,
                        accentColor = FluentCyan,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.navigateTo(AppModule.USER_AGENT_MANAGER) }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FluentMetricTile(
                        label = "Logged Revenue",
                        value = "$${"%.2f".format(totalRevenue)}",
                        icon = Icons.Rounded.AttachMoney,
                        accentColor = StatusEmerald,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.navigateTo(AppModule.REVENUE_ANALYZER) }
                    )
                    FluentMetricTile(
                        label = "Active Workers / Alerts",
                        value = "${activeWorkers.size} / $unreadNotifs",
                        icon = Icons.Rounded.Memory,
                        accentColor = StatusAmber,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.navigateTo(AppModule.WORKER_MANAGER) }
                    )
                }
            }
        }

        item {
            FluentAcrylicCard(accentTopBorder = FluentCyan) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Device & Network Status", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { viewModel.navigateTo(AppModule.SYSTEM_MONITOR) }) {
                        Text("Open Monitor")
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${telemetry.deviceModel} • ${telemetry.androidVersion}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(
                        text = "NET: ${telemetry.networkTransport}",
                        color = if (telemetry.isNetworkValidated) StatusEmerald else StatusAmber,
                        containerColor = if (telemetry.isNetworkValidated) StatusEmeraldContainer else StatusAmberContainer
                    )
                    StatusPill(
                        text = "RAM: ${telemetry.systemAvailRamMb}/${telemetry.systemTotalRamMb} MB",
                        color = FluentCyan,
                        containerColor = FluentCyanContainer
                    )
                    StatusPill(
                        text = "SCHEDULED: ${schedules.size}",
                        color = StudioViolet,
                        containerColor = StudioVioletContainer
                    )
                }
            }
        }

        item {
            FluentAcrylicCard(accentTopBorder = StatusAmber) {
                Text("External Credentials & Deployment Readiness", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                ReadinessRow("Local Room SQLite & DataStore Persistence", "READY", true)
                ReadinessRow("Real HTTP URL & TCP Proxy Diagnostics", "READY", true)
                ReadinessRow("Android SAF .txt File Import & Config Controls", "READY", true)
                ReadinessRow("Gemini AI via Firebase AI Logic (EN / HI / GU)", "FIREBASE AI LOGIC", true)
                ReadinessRow("API S5 Remote Proxy Fetch & Rumble Payout Sync", "NEEDS API CREDENTIALS", false)
                ReadinessRow("Gmail Account OAuth Sync", "NEEDS GOOGLE OAUTH", false)
            }
        }
    }
}

@Composable
private fun ReadinessRow(label: String, status: String, ready: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        StatusPill(
            text = status,
            color = if (ready) StatusEmerald else StatusAmber,
            containerColor = if (ready) StatusEmeraldContainer else StatusAmberContainer
        )
    }
}

@Composable
fun EasyCpmConfigurationScreen(viewModel: WorkspaceViewModel) {
    val draft by viewModel.draftConfig.collectAsStateWithLifecycle()
    val saved by viewModel.savedConfig.collectAsStateWithLifecycle()
    var showApiKey by remember { mutableStateOf(false) }
    var activePickerTarget by remember { mutableStateOf<EasyCpmFileTarget?>(null) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val target = activePickerTarget
        if (uri != null && target != null) {
            viewModel.importFileForTarget(uri, target)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("easy_cpm_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { FluentWindowHeader(AppModule.EASY_CPM_CONFIGURATION) }

        item {
            FluentAcrylicCard(accentTopBorder = FluentCyan) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("THREAD CONCURRENCY", style = MaterialTheme.typography.labelMedium, color = FluentCyan)
                        Text(
                            text = "Default: 54 (Bounded 1–256 local worker limit)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        text = "SAVED: ${saved.threadCount}",
                        color = StatusEmerald,
                        containerColor = StatusEmeraldContainer
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = {
                            viewModel.updateDraftConfig { it.copy(threadCount = (it.threadCount - 1).coerceAtLeast(1)) }
                        },
                        modifier = Modifier.testTag("thread_decrement_button")
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease thread count")
                    }
                    OutlinedTextField(
                        value = draft.threadCount.toString(),
                        onValueChange = { raw ->
                            val parsed = raw.filter { it.isDigit() }.toIntOrNull()
                            if (parsed != null) {
                                viewModel.updateDraftConfig { it.copy(threadCount = parsed.coerceIn(1, 256)) }
                            }
                        },
                        label = { Text("THREAD") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("thread_input_field")
                    )
                    FilledTonalIconButton(
                        onClick = {
                            viewModel.updateDraftConfig { it.copy(threadCount = (it.threadCount + 1).coerceAtMost(256)) }
                        },
                        modifier = Modifier.testTag("thread_increment_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase thread count")
                    }
                }
            }
        }

        item {
            FluentAcrylicCard(accentTopBorder = StudioViolet) {
                Text("S5 PROXY MODE & SECURE API KEY", style = MaterialTheme.typography.labelMedium, color = StudioViolet)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ProxyMode.entries.forEach { mode ->
                        val selected = draft.proxyMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.updateDraftConfig { it.copy(proxyMode = mode) } },
                            label = {
                                Text(
                                    text = "${mode.label} MODE",
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (mode == ProxyMode.FILE) Icons.Rounded.Description else Icons.Rounded.CloudSync,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("proxy_mode_${mode.name.lowercase()}")
                        )
                    }
                }
                if (draft.proxyMode == ProxyMode.API_S5) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = draft.proxyApiEndpoint,
                        onValueChange = { v -> viewModel.updateDraftConfig { it.copy(proxyApiEndpoint = v) } },
                        label = { Text("API S5 Endpoint URL") },
                        placeholder = { Text("https://provider.example.com/v1/socks5") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("proxy_api_endpoint_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = draft.proxyApiKey,
                        onValueChange = { v -> viewModel.updateDraftConfig { it.copy(proxyApiKey = v) } },
                        label = { Text("Secure API Key (Stored Locally)") },
                        singleLine = true,
                        visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(
                                onClick = { showApiKey = !showApiKey },
                                modifier = Modifier.testTag("toggle_api_key_visibility")
                            ) {
                                Icon(
                                    imageVector = if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showApiKey) "Hide API key" else "Show API key"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("proxy_api_key_input")
                    )
                }
            }
        }

        item {
            FluentAcrylicCard(accentTopBorder = StatusEmerald) {
                Text("WORKSPACE RESOURCE FILES (SAF PICKER)", style = MaterialTheme.typography.labelMedium, color = StatusEmerald)
                Spacer(Modifier.height(10.dp))
                EasyCpmFileRow(
                    label = "URL",
                    fileName = draft.urlFileName,
                    lineCount = draft.urlFileLines,
                    onValueChange = { v -> viewModel.updateDraftConfig { it.copy(urlFileName = v) } },
                    onPick = {
                        activePickerTarget = EasyCpmFileTarget.URL
                        filePickerLauncher.launch(arrayOf("text/plain", "*/*"))
                    },
                    tagPrefix = "url_file"
                )
                Spacer(Modifier.height(10.dp))
                EasyCpmFileRow(
                    label = "REFER LINK",
                    fileName = draft.referLinkFileName,
                    lineCount = draft.referLinkFileLines,
                    onValueChange = { v -> viewModel.updateDraftConfig { it.copy(referLinkFileName = v) } },
                    onPick = {
                        activePickerTarget = EasyCpmFileTarget.REFER_LINK
                        filePickerLauncher.launch(arrayOf("text/plain", "*/*"))
                    },
                    tagPrefix = "refer_file"
                )
                Spacer(Modifier.height(10.dp))
                EasyCpmFileRow(
                    label = "PROXY",
                    fileName = draft.proxyFileName,
                    lineCount = draft.proxyFileLines,
                    onValueChange = { v -> viewModel.updateDraftConfig { it.copy(proxyFileName = v) } },
                    onPick = {
                        activePickerTarget = EasyCpmFileTarget.PROXY
                        filePickerLauncher.launch(arrayOf("text/plain", "*/*"))
                    },
                    tagPrefix = "proxy_file"
                )
                Spacer(Modifier.height(10.dp))
                EasyCpmFileRow(
                    label = "USERAGENT",
                    fileName = draft.userAgentFileName,
                    lineCount = draft.userAgentFileLines,
                    onValueChange = { v -> viewModel.updateDraftConfig { it.copy(userAgentFileName = v) } },
                    onPick = {
                        activePickerTarget = EasyCpmFileTarget.USER_AGENT
                        filePickerLauncher.launch(arrayOf("text/plain", "*/*"))
                    },
                    tagPrefix = "ua_file"
                )
                Spacer(Modifier.height(10.dp))
                EasyCpmFileRow(
                    label = "COOKIE",
                    fileName = draft.cookieFileName,
                    lineCount = draft.cookieFileLines,
                    onValueChange = { v -> viewModel.updateDraftConfig { it.copy(cookieFileName = v) } },
                    onPick = {
                        activePickerTarget = EasyCpmFileTarget.COOKIE
                        filePickerLauncher.launch(arrayOf("text/plain", "*/*"))
                    },
                    tagPrefix = "cookie_file"
                )
            }
        }

        item {
            FluentAcrylicCard {
                Text("PERSISTENT CONTROL ACTIONS", style = MaterialTheme.typography.labelMedium, color = FluentCyan)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Last Saved: ${formatTimestamp(saved.lastSavedAt)} • Restarts: ${saved.restartCount}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { viewModel.saveEasyCpmSettings() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_settings_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Settings")
                    }
                    OutlinedButton(
                        onClick = { viewModel.loadEasyCpmSettings() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("load_settings_button")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Load Settings")
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.resetEasyCpmSettings() },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusAmber),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reset_settings_button")
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reset Settings")
                    }
                    FilledTonalButton(
                        onClick = { viewModel.restartWorkspaceRuntime() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("restart_runtime_button")
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Restart")
                    }
                }
            }
        }
    }
}

@Composable
private fun EasyCpmFileRow(
    label: String,
    fileName: String,
    lineCount: Int,
    onValueChange: (String) -> Unit,
    onPick: () -> Unit,
    tagPrefix: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = fileName,
            onValueChange = onValueChange,
            label = { Text("$label ($lineCount lines)") },
            singleLine = true,
            modifier = Modifier
                .weight(1f)
                .testTag("${tagPrefix}_input")
        )
        FilledTonalButton(
            onClick = onPick,
            modifier = Modifier
                .height(52.dp)
                .testTag("${tagPrefix}_picker_button"),
            contentPadding = PaddingValues(horizontal = 12.dp)
        ) {
            Icon(Icons.Rounded.FolderOpen, contentDescription = "Select $label file", modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("File")
        }
    }
}

@Composable
fun AdvancedAutomationManagerScreen(viewModel: WorkspaceViewModel) {
    val jobs by viewModel.automationJobs.collectAsStateWithLifecycle()
    var jobName by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("URL_HEALTH") }
    var scheduleLabel by remember { mutableStateOf("Manual / On-Demand") }

    val jobTypes = listOf(
        "URL_HEALTH" to "URL Health Check",
        "PROXY_AUDIT" to "Proxy TCP Audit",
        "FILE_VERIFY" to "Config Verification",
        "REPORT_SNAPSHOT" to "Report Snapshot"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("automation_manager_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { FluentWindowHeader(AppModule.ADVANCED_AUTOMATION_MANAGER) }
        item { ComplianceGuardBanner() }

        item {
            FluentAcrylicCard(accentTopBorder = FluentCyan) {
                Text("CREATE COMPLIANT AUTOMATION JOB", style = MaterialTheme.typography.labelMedium, color = FluentCyan)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = jobName,
                    onValueChange = { jobName = it },
                    label = { Text("Job Name") },
                    placeholder = { Text("e.g., Daily Proxy & URL Audit") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("automation_job_name_input")
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    jobTypes.take(2).forEach { (code, label) ->
                        FilterChip(
                            selected = selectedType == code,
                            onClick = { selectedType = code },
                            label = { Text(label, style = MaterialTheme.typography.bodySmall) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    jobTypes.drop(2).forEach { (code, label) ->
                        FilterChip(
                            selected = selectedType == code,
                            onClick = { selectedType = code },
                            label = { Text(label, style = MaterialTheme.typography.bodySmall) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = scheduleLabel,
                    onValueChange = { scheduleLabel = it },
                    label = { Text("Cadence Note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        viewModel.addAutomationJob(jobName, selectedType, scheduleLabel)
                        jobName = ""
                    },
                    enabled = jobName.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().testTag("add_automation_job_button")
                ) {
                    Icon(Icons.Rounded.AddTask, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Save Automation Job")
                }
            }
        }

        if (jobs.isEmpty()) {
            item {
                FluentEmptyState(
                    icon = Icons.Rounded.PrecisionManufacturing,
                    title = "No Automation Jobs Configured",
                    subtitle = "Create a compliant URL, Proxy, Config, or Report job above to execute real local diagnostics."
                )
            }
        } else {
            items(jobs, key = { it.id }) { job ->
                FluentAcrylicCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(job.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${job.jobType} • ${job.scheduleLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = FluentCyan
                            )
                        }
                        Switch(
                            checked = job.isEnabled,
                            onCheckedChange = { viewModel.toggleAutomationJob(job) }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Last Status: ${job.lastStatus}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Last Run: ${formatTimestamp(job.lastRunAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.runAutomationJob(job) },
                            enabled = job.isEnabled,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Run Real Check")
                        }
                        IconButton(onClick = { viewModel.deleteAutomationJob(job.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete job", tint = StatusCoral)
                        }
                    }
                }
            }
        }
    }
}
