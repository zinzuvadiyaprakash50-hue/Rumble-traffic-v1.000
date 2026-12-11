package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppModule
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.WorkspaceViewModel

@Composable
fun WorkerManagerScreen(viewModel: WorkspaceViewModel) {
    val workers by viewModel.activeWorkers.collectAsStateWithLifecycle()
    val config by viewModel.savedConfig.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("worker_manager_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { FluentWindowHeader(AppModule.WORKER_MANAGER) }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FluentMetricTile(
                    label = "Configured Thread Limit",
                    value = config.threadCount.toString(),
                    icon = Icons.Rounded.Tune,
                    accentColor = FluentCyan,
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.navigateTo(AppModule.EASY_CPM_CONFIGURATION) }
                )
                FluentMetricTile(
                    label = "Running Coroutines",
                    value = workers.size.toString(),
                    icon = Icons.Rounded.Memory,
                    accentColor = if (workers.isEmpty()) TextSecondary else StatusEmerald,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (workers.isEmpty()) {
            item {
                FluentEmptyState(
                    icon = Icons.Rounded.Memory,
                    title = "0 Active Background Workers",
                    subtitle = "Real Kotlin coroutine jobs appear here when running URL checks, Proxy TCP diagnostics, API pings, or Workflows."
                )
            }
        } else {
            item {
                OutlinedButton(
                    onClick = { viewModel.cancelAllActiveWorkers() },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusCoral),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Cancel All Active Workers (${workers.size})")
                }
            }
            items(workers, key = { it.id }) { worker ->
                FluentAcrylicCard(accentTopBorder = StatusEmerald) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(worker.label, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${worker.moduleTag} • ${worker.status} • Started ${formatTimestamp(worker.startedAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusEmerald
                            )
                        }
                        IconButton(onClick = { viewModel.cancelWorker(worker.id) }) {
                            Icon(Icons.Rounded.StopCircle, contentDescription = "Stop worker", tint = StatusCoral)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationCenterScreen(viewModel: WorkspaceViewModel) {
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("notification_center_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            FluentWindowHeader(
                module = AppModule.NOTIFICATION_CENTER,
                trailing = {
                    Row {
                        IconButton(onClick = { viewModel.markAllNotificationsRead() }) {
                            Icon(Icons.Rounded.DoneAll, contentDescription = "Mark all read", tint = FluentCyan)
                        }
                        IconButton(onClick = { viewModel.clearNotifications() }) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear notifications", tint = StatusCoral)
                        }
                    }
                }
            )
        }

        if (notifications.isEmpty()) {
            item {
                FluentEmptyState(
                    icon = Icons.Rounded.NotificationsNone,
                    title = "No Logged Events Yet",
                    subtitle = "Saving settings, importing files, running proxy checks, or restarting will record real audit events here."
                )
            }
        } else {
            items(notifications, key = { it.id }) { item ->
                val (color, bg) = when (item.severity) {
                    "SUCCESS" -> StatusEmerald to StatusEmeraldContainer
                    "WARNING" -> StatusAmber to StatusAmberContainer
                    "ERROR" -> StatusCoral to StatusCoralContainer
                    else -> FluentCyan to FluentCyanContainer
                }
                FluentAcrylicCard(accentTopBorder = if (!item.isRead) color else null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            StatusPill(item.severity, color, bg)
                            Text(item.moduleTag, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Text(formatTimestamp(item.createdAt), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(item.title, style = MaterialTheme.typography.titleSmall)
                    Text(item.message, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }
    }
}

@Composable
fun SecurityCenterScreen(viewModel: WorkspaceViewModel) {
    val config by viewModel.savedConfig.collectAsStateWithLifecycle()
    val cookies by viewModel.cookies.collectAsStateWithLifecycle()
    var confirmWipe by remember { mutableStateOf(false) }

    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            title = { Text("Wipe Local Credentials & Cookies?") },
            text = { Text("This clears all saved API keys, webhook URLs, and stored cookie entries from device storage.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.wipeSensitiveCredentialsAndCookies()
                        confirmWipe = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusCoral)
                ) { Text("Wipe Now") }
            },
            dismissButton = {
                TextButton(onClick = { confirmWipe = false }) { Text("Cancel") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("security_center_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { FluentWindowHeader(AppModule.SECURITY_CENTER) }
        item { ComplianceGuardBanner() }

        item {
            FluentAcrylicCard(accentTopBorder = StatusEmerald) {
                Text("SECURITY POSTURE CONTROLS", style = MaterialTheme.typography.labelMedium, color = StatusEmerald)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Mask Cookies & API Keys by Default", style = MaterialTheme.typography.titleSmall)
                        Text("Prevents shoulder-surfing on diagnostic screens.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Switch(
                        checked = config.maskSensitiveValues,
                        onCheckedChange = { viewModel.toggleMaskSensitiveValues(it) }
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = FluentBorder)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Proxy API Key Configured", style = MaterialTheme.typography.bodySmall)
                    StatusPill(
                        if (config.proxyApiKey.isNotBlank()) "STORED (MASKED)" else "EMPTY",
                        if (config.proxyApiKey.isNotBlank()) FluentCyan else TextSecondary,
                        FluentCyanContainer
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Stored Local Cookies", style = MaterialTheme.typography.bodySmall)
                    Text("${cookies.size} entries", style = MaterialTheme.typography.labelMedium, color = FluentCyan)
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { confirmWipe = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusCoral),
                    modifier = Modifier.fillMaxWidth().testTag("wipe_credentials_button")
                ) {
                    Icon(Icons.Rounded.GppMaybe, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Wipe API Keys & Stored Cookies")
                }
            }
        }
    }
}

@Composable
fun SystemMonitorScreen(viewModel: WorkspaceViewModel) {
    val telemetry by viewModel.systemTelemetry.collectAsStateWithLifecycle()
    val urls by viewModel.urlEntries.collectAsStateWithLifecycle()
    val proxies by viewModel.proxies.collectAsStateWithLifecycle()
    val reports by viewModel.reports.collectAsStateWithLifecycle()
    val notifs by viewModel.notifications.collectAsStateWithLifecycle()

    val ramUsedMb = (telemetry.systemTotalRamMb - telemetry.systemAvailRamMb).coerceAtLeast(0L)
    val ramProgress = if (telemetry.systemTotalRamMb > 0L) {
        (ramUsedMb.toFloat() / telemetry.systemTotalRamMb.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val heapProgress = if (telemetry.jvmMaxMb > 0L) {
        (telemetry.jvmUsedMb.toFloat() / telemetry.jvmMaxMb.toFloat()).coerceIn(0f, 1f)
    } else 0f

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("system_monitor_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            FluentWindowHeader(
                module = AppModule.SYSTEM_MONITOR,
                trailing = {
                    FilledTonalIconButton(
                        onClick = { viewModel.refreshSystemTelemetry() },
                        modifier = Modifier.testTag("refresh_telemetry_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh device telemetry")
                    }
                }
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FluentMetricTile(
                    label = "CPU Cores",
                    value = "${telemetry.cpuCores}",
                    icon = Icons.Rounded.DeveloperBoard,
                    accentColor = FluentCyan,
                    modifier = Modifier.weight(1f)
                )
                FluentMetricTile(
                    label = "Network",
                    value = telemetry.networkTransport,
                    icon = Icons.Rounded.Wifi,
                    accentColor = if (telemetry.isNetworkValidated) StatusEmerald else StatusAmber,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            FluentAcrylicCard(accentTopBorder = FluentCyan) {
                Text("REAL DEVICE MEMORY & JVM HEAP", style = MaterialTheme.typography.labelMedium, color = FluentCyan)
                Spacer(Modifier.height(10.dp))
                Text("System RAM: $ramUsedMb MB / ${telemetry.systemTotalRamMb} MB", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { ramProgress },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = FluentCyan,
                    trackColor = FluentBorder
                )
                Spacer(Modifier.height(12.dp))
                Text("App JVM Heap: ${telemetry.jvmUsedMb} MB / ${telemetry.jvmMaxMb} MB", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { heapProgress },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = StudioViolet,
                    trackColor = FluentBorder
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Hardware: ${telemetry.deviceModel}\nOS: ${telemetry.androidVersion}\nSession Uptime: ${telemetry.appUptimeSeconds}s",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }

        item {
            FluentAcrylicCard {
                Text("LOCAL SQLITE DATABASE ROWS", style = MaterialTheme.typography.labelMedium, color = StatusEmerald)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "URLs: ${urls.size} • Proxies: ${proxies.size} • Reports: ${reports.size} • Audit Notifications: ${notifs.size}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary
                )
            }
        }
    }
}

@Composable
fun AutomationProfilesScreen(viewModel: WorkspaceViewModel) {
    val profiles by viewModel.automationProfiles.collectAsStateWithLifecycle()
    val draft by viewModel.draftConfig.collectAsStateWithLifecycle()
    var name by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("automation_profiles_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { FluentWindowHeader(AppModule.AUTOMATION_PROFILES) }

        item {
            FluentAcrylicCard(accentTopBorder = FluentCyan) {
                Text("CAPTURE CURRENT EASY CPM SNAPSHOT", style = MaterialTheme.typography.labelMedium, color = FluentCyan)
                Text(
                    "Active: Threads=${draft.threadCount}, Mode=${draft.proxyMode.label}, URL=${draft.urlFileName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Profile Name") },
                    placeholder = { Text("e.g., High-Speed US Audit Preset") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        viewModel.saveCurrentAsProfile(name, notes)
                        name = ""
                        notes = ""
                    },
                    enabled = name.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save Profile Snapshot") }
            }
        }

        if (profiles.isEmpty()) {
            item {
                FluentEmptyState(
                    icon = Icons.Rounded.Layers,
                    title = "No Saved Profiles",
                    subtitle = "Save your current EASY CPM setup as a reusable preset above."
                )
            }
        } else {
            items(profiles, key = { it.id }) { profile ->
                FluentAcrylicCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Threads=${profile.threadCount} • ${profile.proxyMode} • ${profile.urlFileName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = FluentCyan
                            )
                        }
                        FilledTonalButton(onClick = { viewModel.applyAutomationProfile(profile) }) {
                            Text("Load")
                        }
                        IconButton(onClick = { viewModel.deleteAutomationProfile(profile.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete profile", tint = StatusCoral)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ApiControlCenterScreen(viewModel: WorkspaceViewModel) {
    val draft by viewModel.draftConfig.collectAsStateWithLifecycle()
    val pings by viewModel.apiPingResults.collectAsStateWithLifecycle()
    var showKeys by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("api_control_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            FluentWindowHeader(
                module = AppModule.API_CONTROL_CENTER,
                trailing = {
                    IconButton(onClick = { showKeys = !showKeys }) {
                        Icon(
                            imageVector = if (showKeys) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = "Toggle key visibility"
                        )
                    }
                }
            )
        }

        item {
            ApiEndpointCard(
                title = "API S5 Proxy Endpoint",
                endpoint = draft.proxyApiEndpoint,
                apiKey = draft.proxyApiKey,
                showKey = showKeys,
                pingResult = pings["proxy_s5"],
                onEndpointChange = { v -> viewModel.updateDraftConfig { it.copy(proxyApiEndpoint = v) } },
                onKeyChange = { v -> viewModel.updateDraftConfig { it.copy(proxyApiKey = v) } },
                onPing = { viewModel.pingEndpoint("proxy_s5", draft.proxyApiEndpoint, draft.proxyApiKey) }
            )
        }

        item {
            ApiEndpointCard(
                title = "Rumble / Analytics API Endpoint",
                endpoint = draft.rumbleApiEndpoint,
                apiKey = draft.rumbleApiKey,
                showKey = showKeys,
                pingResult = pings["rumble_api"],
                onEndpointChange = { v -> viewModel.updateDraftConfig { it.copy(rumbleApiEndpoint = v) } },
                onKeyChange = { v -> viewModel.updateDraftConfig { it.copy(rumbleApiKey = v) } },
                onPing = { viewModel.pingEndpoint("rumble_api", draft.rumbleApiEndpoint, draft.rumbleApiKey) }
            )
        }

        item {
            FluentAcrylicCard {
                Text("Webhook Notification URL", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = draft.webhookUrl,
                    onValueChange = { v -> viewModel.updateDraftConfig { it.copy(webhookUrl = v) } },
                    label = { Text("Webhook Endpoint (HTTPS)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { viewModel.saveEasyCpmSettings() },
                    modifier = Modifier.fillMaxWidth().testTag("save_api_controls_button")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Persist API Endpoints & Keys")
                }
            }
        }
    }
}

@Composable
private fun ApiEndpointCard(
    title: String,
    endpoint: String,
    apiKey: String,
    showKey: Boolean,
    pingResult: com.example.data.network.ApiPingResult?,
    onEndpointChange: (String) -> Unit,
    onKeyChange: (String) -> Unit,
    onPing: () -> Unit
) {
    FluentAcrylicCard(accentTopBorder = FluentCyan) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = endpoint,
            onValueChange = onEndpointChange,
            label = { Text("Endpoint URL") },
            placeholder = { Text("https://api.example.com/v1/status") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = apiKey,
            onValueChange = onKeyChange,
            label = { Text("API Key / Bearer Token") },
            singleLine = true,
            visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        if (pingResult != null) {
            Spacer(Modifier.height(8.dp))
            StatusPill(
                text = pingResult.message,
                color = if (pingResult.success) StatusEmerald else StatusCoral,
                containerColor = if (pingResult.success) StatusEmeraldContainer else StatusCoralContainer
            )
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onPing,
            enabled = endpoint.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.NetworkPing, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Test Real HTTP Connection")
        }
    }
}

@Composable
fun VisualWorkflowBuilderScreen(viewModel: WorkspaceViewModel) {
    val nodes by viewModel.workflowNodes.collectAsStateWithLifecycle()
    var stepTitle by remember { mutableStateOf("") }
    var actionType by remember { mutableStateOf("CHECK_CONFIG") }

    val actions = listOf(
        "CHECK_CONFIG" to "Verify EASY CPM Config",
        "TEST_URLS" to "HTTP Check First URL",
        "TEST_PROXIES" to "TCP Check First Proxy",
        "AUDIT_SECURITY" to "Compliance Guard Audit",
        "LOG_SUMMARY" to "Snapshot Metrics"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("visual_workflow_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { FluentWindowHeader(AppModule.VISUAL_WORKFLOW_BUILDER) }

        item {
            FluentAcrylicCard(accentTopBorder = StudioViolet) {
                Text("ADD WORKFLOW PIPELINE NODE", style = MaterialTheme.typography.labelMedium, color = StudioViolet)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = stepTitle,
                    onValueChange = { stepTitle = it },
                    label = { Text("Node Title") },
                    placeholder = { Text("e.g., Pre-Flight Proxy Reachability") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    actions.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            pair.forEach { (code, label) ->
                                FilterChip(
                                    selected = actionType == code,
                                    onClick = { actionType = code },
                                    label = { Text(label, style = MaterialTheme.typography.bodySmall) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            viewModel.addWorkflowNode(stepTitle, actionType, actionType)
                            stepTitle = ""
                        },
                        enabled = stepTitle.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) { Text("Add Node") }
                    FilledTonalButton(
                        onClick = { viewModel.executeVisualWorkflow() },
                        enabled = nodes.any { it.isEnabled },
                        modifier = Modifier.weight(1f).testTag("execute_workflow_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Run Pipeline")
                    }
                }
            }
        }

        if (nodes.isEmpty()) {
            item {
                FluentEmptyState(
                    icon = Icons.Rounded.AccountTree,
                    title = "Workflow Canvas Is Empty",
                    subtitle = "Add diagnostic and audit nodes above to build an executable visual pipeline."
                )
            }
        } else {
            items(nodes, key = { it.id }) { node ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    FluentAcrylicCard(accentTopBorder = if (node.isEnabled) FluentCyan else FluentBorder) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(FluentCyanContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("${node.stepOrder}", style = MaterialTheme.typography.labelMedium, color = FluentCyan)
                                }
                                Column {
                                    Text(node.title, style = MaterialTheme.typography.titleSmall)
                                    Text(node.actionType, style = MaterialTheme.typography.labelSmall, color = StudioViolet)
                                }
                            }
                            Switch(checked = node.isEnabled, onCheckedChange = { viewModel.toggleWorkflowNode(node) })
                            IconButton(onClick = { viewModel.deleteWorkflowNode(node.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete node", tint = StatusCoral)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Result: ${node.lastResult}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    if (node != nodes.last()) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(14.dp)
                                .background(FluentCyan.copy(alpha = 0.5f))
                        )
                    }
                }
            }
        }
    }
}
