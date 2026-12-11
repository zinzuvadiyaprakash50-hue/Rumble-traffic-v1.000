package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppModule
import com.example.model.ProxyMode
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.EasyCpmFileTarget
import com.example.viewmodel.WorkspaceViewModel

@Composable
fun FivePageUrlManagerScreen(viewModel: WorkspaceViewModel) {
    val urls by viewModel.urlEntries.collectAsStateWithLifecycle()
    val config by viewModel.savedConfig.collectAsStateWithLifecycle()
    var selectedPage by remember { mutableIntStateOf(1) }
    var urlInput by remember { mutableStateOf("") }
    var referInput by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importFileForTarget(uri, EasyCpmFileTarget.URL)
    }

    val filtered = remember(urls, selectedPage) { urls.filter { it.pageSlot == selectedPage } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("five_page_url_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { FluentWindowHeader(AppModule.FIVE_PAGE_URL_MANAGER) }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                (1..5).forEach { slot ->
                    val count = urls.count { it.pageSlot == slot }
                    FilterChip(
                        selected = selectedPage == slot,
                        onClick = { selectedPage = slot },
                        label = { Text("P$slot ($count)", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("url_page_slot_$slot")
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
                    Text("ADD TO PAGE $selectedPage", style = MaterialTheme.typography.labelMedium, color = FluentCyan)
                    TextButton(
                        onClick = { picker.launch(arrayOf("text/plain", "*/*")) },
                        modifier = Modifier.testTag("import_url_txt_button")
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Import ${config.urlFileName}")
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("Target URL (https://...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("url_entry_input")
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = referInput,
                    onValueChange = { referInput = it },
                    label = { Text("Refer Link (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        viewModel.addUrlEntry(selectedPage, urlInput, referInput)
                        urlInput = ""
                        referInput = ""
                    },
                    enabled = urlInput.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().testTag("add_url_button")
                ) {
                    Icon(Icons.Rounded.AddLink, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save URL to Page $selectedPage")
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                FluentEmptyState(
                    icon = Icons.Rounded.Link,
                    title = "Page $selectedPage Has No URLs",
                    subtitle = "Add a URL above or import rumble.txt to run real HTTP reachability checks."
                )
            }
        } else {
            items(filtered, key = { it.id }) { entry ->
                FluentAcrylicCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.url,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (entry.referLink.isNotBlank()) {
                                Text(
                                    text = "Ref: ${entry.referLink}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = entry.lastStatus,
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    entry.lastHttpCode in 200..399 -> StatusEmerald
                                    entry.lastStatus.startsWith("Error") -> StatusCoral
                                    else -> TextMuted
                                }
                            )
                        }
                        Row {
                            IconButton(onClick = { viewModel.testUrlEntry(entry) }) {
                                Icon(Icons.Rounded.NetworkCheck, contentDescription = "Test URL reachability", tint = FluentCyan)
                            }
                            IconButton(onClick = { viewModel.deleteUrlEntry(entry.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete URL", tint = StatusCoral)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProxyDiagnosticsScreen(viewModel: WorkspaceViewModel) {
    val proxies by viewModel.proxies.collectAsStateWithLifecycle()
    val config by viewModel.savedConfig.collectAsStateWithLifecycle()
    var hostInput by remember { mutableStateOf("") }
    var portInput by remember { mutableStateOf("1080") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importFileForTarget(uri, EasyCpmFileTarget.PROXY)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("proxy_diagnostics_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { FluentWindowHeader(AppModule.PROXY_DIAGNOSTICS) }

        item {
            FluentAcrylicCard(accentTopBorder = StudioViolet) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("ACTIVE PROXY MODE: ${config.proxyMode.label}", style = MaterialTheme.typography.labelMedium, color = StudioViolet)
                        Text(
                            text = if (config.proxyMode == ProxyMode.FILE) "File: ${config.proxyFileName}" else "Endpoint: ${config.proxyApiEndpoint.ifBlank { "Not configured" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    TextButton(onClick = { viewModel.navigateTo(AppModule.EASY_CPM_CONFIGURATION) }) {
                        Text("Switch Mode")
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hostInput,
                        onValueChange = { hostInput = it },
                        label = { Text("Proxy Host / IP") },
                        placeholder = { Text("127.0.0.1") },
                        singleLine = true,
                        modifier = Modifier.weight(1.6f).testTag("proxy_host_input")
                    )
                    OutlinedTextField(
                        value = portInput,
                        onValueChange = { portInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Port") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.8f).testTag("proxy_port_input")
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val port = portInput.toIntOrNull() ?: 1080
                            viewModel.addProxy(hostInput, port, config.proxyMode)
                            hostInput = ""
                        },
                        enabled = hostInput.isNotBlank(),
                        modifier = Modifier.weight(1f).testTag("add_proxy_button")
                    ) {
                        Text("Add Proxy")
                    }
                    FilledTonalButton(
                        onClick = { picker.launch(arrayOf("text/plain", "*/*")) },
                        modifier = Modifier.weight(1f).testTag("import_proxy_txt_button")
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Import .txt")
                    }
                }
            }
        }

        if (proxies.isEmpty()) {
            item {
                FluentEmptyState(
                    icon = Icons.Rounded.Router,
                    title = "No Proxies Stored",
                    subtitle = "Import s5 proxy.txt or add a host:port above to run real TCP reachability and latency diagnostics."
                )
            }
        } else {
            items(proxies, key = { it.id }) { proxy ->
                FluentAcrylicCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${proxy.host}:${proxy.port}",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = TelemetryMonoFamily)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(proxy.protocol, FluentCyan, FluentCyanContainer)
                                StatusPill(proxy.sourceMode, StudioViolet, StudioVioletContainer)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = proxy.lastStatus,
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    proxy.lastStatus.startsWith("TCP Reachable") -> StatusEmerald
                                    proxy.lastStatus == "Unreachable" -> StatusCoral
                                    else -> TextMuted
                                }
                            )
                            if (proxy.errorDetail.isNotBlank()) {
                                Text(proxy.errorDetail, style = MaterialTheme.typography.bodySmall, color = StatusCoral)
                            }
                        }
                        Row {
                            IconButton(onClick = { viewModel.testProxy(proxy) }) {
                                Icon(Icons.Rounded.Speed, contentDescription = "Test TCP latency", tint = FluentCyan)
                            }
                            IconButton(onClick = { viewModel.deleteProxy(proxy.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete proxy", tint = StatusCoral)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UserAgentManagerScreen(viewModel: WorkspaceViewModel) {
    val agents by viewModel.userAgents.collectAsStateWithLifecycle()
    val randomPreview by viewModel.randomUserAgentPreview.collectAsStateWithLifecycle()
    var uaInput by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importFileForTarget(uri, EasyCpmFileTarget.USER_AGENT)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("user_agent_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { FluentWindowHeader(AppModule.USER_AGENT_MANAGER) }

        item {
            FluentAcrylicCard(accentTopBorder = FluentCyan) {
                OutlinedTextField(
                    value = uaInput,
                    onValueChange = { uaInput = it },
                    label = { Text("User-Agent String") },
                    placeholder = { Text("Mozilla/5.0 (Windows NT 10.0; Win64; x64)...") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("ua_input")
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            viewModel.addUserAgent(uaInput)
                            uaInput = ""
                        },
                        enabled = uaInput.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) { Text("Add UA") }
                    FilledTonalButton(
                        onClick = { picker.launch(arrayOf("text/plain", "*/*")) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Import .txt") }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { viewModel.pickRandomUserAgent() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sample Random Active UA")
                }
                if (randomPreview != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Selected: $randomPreview",
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusEmerald
                    )
                }
            }
        }

        if (agents.isEmpty()) {
            item {
                FluentEmptyState(
                    icon = Icons.Rounded.DevicesOther,
                    title = "No User Agents Saved",
                    subtitle = "Add a User-Agent string above or import RANDOM UA.txt."
                )
            }
        } else {
            items(agents, key = { it.id }) { ua ->
                FluentAcrylicCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(ua.browserLabel, FluentCyan, FluentCyanContainer)
                            StatusPill(ua.platformLabel, StudioViolet, StudioVioletContainer)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(checked = ua.isActive, onCheckedChange = { viewModel.toggleUserAgent(ua) })
                            IconButton(onClick = { viewModel.deleteUserAgent(ua.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete user agent", tint = StatusCoral)
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = ua.rawUserAgent,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun CookieManagerScreen(viewModel: WorkspaceViewModel) {
    val cookies by viewModel.cookies.collectAsStateWithLifecycle()
    val config by viewModel.savedConfig.collectAsStateWithLifecycle()
    var domain by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var value by remember { mutableStateOf("") }
    var revealValues by remember { mutableStateOf(!config.maskSensitiveValues) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importFileForTarget(uri, EasyCpmFileTarget.COOKIE)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("cookie_manager_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            FluentWindowHeader(
                module = AppModule.COOKIE_MANAGER,
                trailing = {
                    IconButton(onClick = { revealValues = !revealValues }) {
                        Icon(
                            imageVector = if (revealValues) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = "Toggle cookie masking"
                        )
                    }
                }
            )
        }

        item {
            FluentAcrylicCard(accentTopBorder = StatusAmber) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = domain,
                        onValueChange = { domain = it },
                        label = { Text("Domain") },
                        placeholder = { Text(".example.com") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Cookie Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text("Cookie Value") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            viewModel.addCookie(domain, name, value, "Session")
                            domain = ""
                            name = ""
                            value = ""
                        },
                        enabled = domain.isNotBlank() && name.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) { Text("Add Cookie") }
                    FilledTonalButton(
                        onClick = { picker.launch(arrayOf("text/plain", "*/*")) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Import .txt") }
                }
                if (cookies.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(
                        onClick = { viewModel.clearAllCookies() },
                        colors = ButtonDefaults.textButtonColors(contentColor = StatusCoral)
                    ) {
                        Text("Clear All Stored Cookies (${cookies.size})")
                    }
                }
            }
        }

        if (cookies.isEmpty()) {
            item {
                FluentEmptyState(
                    icon = Icons.Rounded.Cookie,
                    title = "No Cookies Stored",
                    subtitle = "Import PRIMARY (1).txt or add cookie entries manually for safe local inspection."
                )
            }
        } else {
            items(cookies, key = { it.id }) { cookie ->
                FluentAcrylicCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${cookie.domain} • ${cookie.cookieName}", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (revealValues) cookie.cookieValue else "•••••••••••• (${cookie.cookieValue.length} chars)",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { viewModel.deleteCookie(cookie.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete cookie", tint = StatusCoral)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GmailProfileManagerScreen(viewModel: WorkspaceViewModel) {
    val profiles by viewModel.gmailProfiles.collectAsStateWithLifecycle()
    var email by remember { mutableStateOf("") }
    var channel by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("Creator Admin") }
    var notes by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("gmail_profile_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { FluentWindowHeader(AppModule.GMAIL_PROFILE_MANAGER) }

        item {
            FluentAcrylicCard(accentTopBorder = FluentCyan) {
                Text("ADD CREATOR WORKSPACE PROFILE (METADATA ONLY)", style = MaterialTheme.typography.labelMedium, color = FluentCyan)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Workspace Email Label") },
                    placeholder = { Text("creator.ops@gmail.com") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = channel,
                        onValueChange = { channel = it },
                        label = { Text("Channel Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = role,
                        onValueChange = { role = it },
                        label = { Text("Role") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Never store passwords here)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        viewModel.addGmailProfile(email, channel, role, notes)
                        email = ""
                        channel = ""
                        notes = ""
                    },
                    enabled = email.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save Profile Metadata") }
            }
        }

        if (profiles.isEmpty()) {
            item {
                FluentEmptyState(
                    icon = Icons.Rounded.AlternateEmail,
                    title = "No Creator Profiles Logged",
                    subtitle = "Organize workspace email labels and channel ownership locally."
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
                            Text(profile.emailLabel, style = MaterialTheme.typography.titleMedium)
                            Text("${profile.channelName} • ${profile.workspaceRole}", style = MaterialTheme.typography.bodySmall, color = FluentCyan)
                            Spacer(Modifier.height(4.dp))
                            StatusPill(profile.oauthStatus, StatusAmber, StatusAmberContainer)
                        }
                        IconButton(onClick = { viewModel.deleteGmailProfile(profile.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete profile", tint = StatusCoral)
                        }
                    }
                }
            }
        }
    }
}
