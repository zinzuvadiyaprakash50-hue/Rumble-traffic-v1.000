package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppModule
import com.example.model.ModuleCategory
import com.example.ui.components.StatusPill
import com.example.ui.components.moduleIcon
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.viewmodel.WorkspaceViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RumbleCpmShell(viewModel: WorkspaceViewModel) {
    val currentModule by viewModel.currentModule.collectAsStateWithLifecycle()
    val canGoBack by viewModel.canNavigateBack.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val unreadCount = remember(notifications) { notifications.count { !it.isRead } }

    val snackbarHostState = remember { SnackbarHostState() }
    var showStartMenu by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    BackHandler(enabled = showStartMenu || canGoBack) {
        if (showStartMenu) {
            showStartMenu = false
        } else {
            viewModel.navigateBack()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isExpanded = maxWidth >= 840.dp

        if (isExpanded) {
            // Desktop / Tablet Dark Windows Sidebar + Workspace Layout
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                ExpandedSidebar(
                    currentModule = currentModule,
                    onSelect = viewModel::navigateTo
                )
                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        WindowsCommandTopBar(
                            currentModule = currentModule,
                            showBack = canGoBack,
                            unreadNotifications = unreadCount,
                            showMenuButton = false,
                            onBack = { viewModel.navigateBack() },
                            onOpenMenu = { showStartMenu = true },
                            onOpenSearch = { viewModel.navigateTo(AppModule.SMART_SEARCH_ENGINE) },
                            onOpenNotifications = { viewModel.navigateTo(AppModule.NOTIFICATION_CENTER) }
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 900.dp)
                        ) {
                            ModuleHost(currentModule = currentModule, viewModel = viewModel)
                        }
                    }
                }
            }
        } else {
            // Mobile-First Dark Windows Shell with Fluent Bottom Taskbar + Start Menu
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    WindowsCommandTopBar(
                        currentModule = currentModule,
                        showBack = canGoBack,
                        unreadNotifications = unreadCount,
                        showMenuButton = true,
                        onBack = { viewModel.navigateBack() },
                        onOpenMenu = { showStartMenu = true },
                        onOpenSearch = { viewModel.navigateTo(AppModule.SMART_SEARCH_ENGINE) },
                        onOpenNotifications = { viewModel.navigateTo(AppModule.NOTIFICATION_CENTER) }
                    )
                },
                bottomBar = {
                    FluentBottomTaskbar(
                        currentModule = currentModule,
                        startMenuOpen = showStartMenu,
                        onSelectModule = {
                            showStartMenu = false
                            viewModel.navigateTo(it)
                        },
                        onToggleStartMenu = { showStartMenu = true }
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    ModuleHost(currentModule = currentModule, viewModel = viewModel)
                }
            }
        }

        if (showStartMenu) {
            ModalBottomSheet(
                onDismissRequest = { showStartMenu = false },
                containerColor = MicaSurface,
                contentColor = TextPrimary,
                dragHandle = { BottomSheetDefaults.DragHandle(color = FluentBorderBright) }
            ) {
                WindowsStartMenuSheet(
                    currentModule = currentModule,
                    onSelect = { mod ->
                        showStartMenu = false
                        viewModel.navigateTo(mod)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WindowsCommandTopBar(
    currentModule: AppModule,
    showBack: Boolean,
    unreadNotifications: Int,
    showMenuButton: Boolean,
    onBack: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit
) {
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MicaSurface,
            titleContentColor = TextPrimary,
            navigationIconContentColor = FluentCyan,
            actionIconContentColor = TextPrimary
        ),
        navigationIcon = {
            if (showBack && currentModule != AppModule.MASTER_DASHBOARD) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("top_bar_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            } else if (showMenuButton) {
                IconButton(
                    onClick = onOpenMenu,
                    modifier = Modifier.testTag("top_bar_start_menu_button")
                ) {
                    Icon(Icons.Rounded.GridView, contentDescription = "Open all 23 modules")
                }
            }
        },
        title = {
            Column {
                Text(
                    text = currentModule.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "RUMBLE CPM WORK 2026 • MOD ${currentModule.formattedNumber}/23",
                    style = MaterialTheme.typography.labelSmall,
                    color = FluentCyan,
                    maxLines = 1
                )
            }
        },
        actions = {
            IconButton(
                onClick = onOpenSearch,
                modifier = Modifier.testTag("top_bar_search_button")
            ) {
                Icon(Icons.Rounded.Search, contentDescription = "Smart Search Engine")
            }
            IconButton(
                onClick = onOpenNotifications,
                modifier = Modifier.testTag("top_bar_notifications_button")
            ) {
                BadgedBox(
                    badge = {
                        if (unreadNotifications > 0) {
                            Badge(containerColor = StatusCoral, contentColor = TextPrimary) {
                                Text(unreadNotifications.coerceAtMost(99).toString())
                            }
                        }
                    }
                ) {
                    Icon(Icons.Rounded.Notifications, contentDescription = "Notification Center")
                }
            }
        }
    )
}

@Composable
private fun FluentBottomTaskbar(
    currentModule: AppModule,
    startMenuOpen: Boolean,
    onSelectModule: (AppModule) -> Unit,
    onToggleStartMenu: () -> Unit
) {
    NavigationBar(
        containerColor = MicaSurface,
        contentColor = TextPrimary,
        tonalElevation = 0.dp,
        windowInsets = WindowInsets.navigationBars
    ) {
        NavigationBarItem(
            selected = !startMenuOpen && currentModule == AppModule.MASTER_DASHBOARD,
            onClick = { onSelectModule(AppModule.MASTER_DASHBOARD) },
            icon = { Icon(Icons.Rounded.Dashboard, contentDescription = "Master Dashboard") },
            label = { Text("Home", maxLines = 1) },
            modifier = Modifier.testTag("taskbar_dashboard")
        )
        NavigationBarItem(
            selected = !startMenuOpen && currentModule == AppModule.EASY_CPM_CONFIGURATION,
            onClick = { onSelectModule(AppModule.EASY_CPM_CONFIGURATION) },
            icon = { Icon(Icons.Rounded.Tune, contentDescription = "EASY CPM Configuration") },
            label = { Text("Easy CPM", maxLines = 1) },
            modifier = Modifier.testTag("taskbar_easy_cpm")
        )
        NavigationBarItem(
            selected = !startMenuOpen && currentModule == AppModule.AI_CHAT_ASSISTANT,
            onClick = { onSelectModule(AppModule.AI_CHAT_ASSISTANT) },
            icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = "AI Chat Assistant") },
            label = { Text("AI Chat", maxLines = 1) },
            modifier = Modifier.testTag("taskbar_ai_chat")
        )
        NavigationBarItem(
            selected = !startMenuOpen && currentModule == AppModule.PROXY_DIAGNOSTICS,
            onClick = { onSelectModule(AppModule.PROXY_DIAGNOSTICS) },
            icon = { Icon(Icons.Rounded.Router, contentDescription = "Proxy Diagnostics") },
            label = { Text("Proxies", maxLines = 1) },
            modifier = Modifier.testTag("taskbar_proxies")
        )
        NavigationBarItem(
            selected = startMenuOpen,
            onClick = onToggleStartMenu,
            icon = { Icon(Icons.Rounded.Apps, contentDescription = "All 23 Modules Start Menu") },
            label = { Text("All (23)", maxLines = 1) },
            modifier = Modifier.testTag("taskbar_start_menu")
        )
    }
}

@Composable
private fun ExpandedSidebar(
    currentModule: AppModule,
    onSelect: (AppModule) -> Unit
) {
    Surface(
        modifier = Modifier
            .width(280.dp)
            .fillMaxHeight(),
        color = MicaSurface,
        border = BorderStroke(1.dp, FluentBorder)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.padding(16.dp)) {
                StatusPill("WINDOWS FLUENT SHELL", FluentCyan, FluentCyanContainer)
                Spacer(Modifier.height(6.dp))
                Text("RUMBLE CPM 2026", style = MaterialTheme.typography.titleMedium)
                Text("23 Live Modules", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
            HorizontalDivider(color = FluentBorder)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(AppModule.entries, key = { it.name }) { mod ->
                    val selected = mod == currentModule
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) FluentCyanContainer else MicaSurface)
                            .clickable { onSelect(mod) }
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = moduleIcon(mod),
                            contentDescription = null,
                            tint = if (selected) FluentCyan else TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "${mod.formattedNumber}. ${mod.title}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) TextPrimary else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WindowsStartMenuSheet(
    currentModule: AppModule,
    onSelect: (AppModule) -> Unit
) {
    var filter by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ModuleCategory?>(null) }

    val filteredModules = remember(filter, selectedCategory) {
        AppModule.entries.filter { mod ->
            val matchCat = selectedCategory == null || mod.category == selectedCategory
            val q = filter.trim().lowercase()
            val matchText = q.isEmpty() ||
                mod.title.lowercase().contains(q) ||
                mod.formattedNumber.contains(q) ||
                mod.description.lowercase().contains(q)
            matchCat && matchText
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.86f)
            .padding(horizontal = 16.dp)
            .navigationBarsPadding()
            .testTag("start_menu_sheet")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Start Menu • All 23 Modules", style = MaterialTheme.typography.titleLarge)
                Text("RUMBLE CPM WORK 2026 — 2000X ULTRA AI", style = MaterialTheme.typography.labelSmall, color = FluentCyan)
            }
            StatusPill("${filteredModules.size} SHOWN", FluentCyan, FluentCyanContainer)
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = filter,
            onValueChange = { filter = it },
            placeholder = { Text("Filter modules by name or number (01–23)...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("start_menu_filter_input")
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = selectedCategory == null,
                onClick = { selectedCategory = null },
                label = { Text("All", style = MaterialTheme.typography.labelSmall) }
            )
            ModuleCategory.entries.take(3).forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                    label = { Text(cat.label.substringBefore(" "), style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(filteredModules, key = { it.name }) { mod ->
                val isCurrent = mod == currentModule
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(mod) }
                        .testTag("start_module_${mod.formattedNumber}"),
                    shape = RoundedCornerShape(10.dp),
                    color = if (isCurrent) FluentCyanContainer else AcrylicCard,
                    border = BorderStroke(
                        1.dp,
                        if (isCurrent) FluentCyan else FluentBorder
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isCurrent) FluentCyan.copy(alpha = 0.2f) else MicaSurface)
                                .border(1.dp, FluentBorderBright, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = moduleIcon(mod),
                                contentDescription = null,
                                tint = if (isCurrent) FluentCyan else TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = mod.formattedNumber,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = FluentCyan
                                )
                                Text(
                                    text = mod.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = mod.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (mod.externalRequirement != null) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(StatusAmber)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModuleHost(
    currentModule: AppModule,
    viewModel: WorkspaceViewModel
) {
    AnimatedContent(
        targetState = currentModule,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "module_transition"
    ) { target ->
        when (target) {
            AppModule.MASTER_DASHBOARD -> MasterDashboardScreen(viewModel)
            AppModule.AI_CHAT_ASSISTANT -> AiChatAssistantScreen(viewModel)
            AppModule.ADVANCED_AUTOMATION_MANAGER -> AdvancedAutomationManagerScreen(viewModel)
            AppModule.SMART_SEARCH_ENGINE -> SmartSearchEngineScreen(viewModel)
            AppModule.FIVE_PAGE_URL_MANAGER -> FivePageUrlManagerScreen(viewModel)
            AppModule.WORKER_MANAGER -> WorkerManagerScreen(viewModel)
            AppModule.INTERNATIONAL_COUNTRY_RESEARCH -> InternationalCountryResearchScreen(viewModel)
            AppModule.COUNTRY_ANALYTICS -> CountryAnalyticsScreen(viewModel)
            AppModule.PROXY_DIAGNOSTICS -> ProxyDiagnosticsScreen(viewModel)
            AppModule.USER_AGENT_MANAGER -> UserAgentManagerScreen(viewModel)
            AppModule.COOKIE_MANAGER -> CookieManagerScreen(viewModel)
            AppModule.GMAIL_PROFILE_MANAGER -> GmailProfileManagerScreen(viewModel)
            AppModule.AI_CONTENT_STUDIO -> AiContentStudioScreen(viewModel)
            AppModule.REVENUE_ANALYZER -> RevenueAnalyzerScreen(viewModel)
            AppModule.CONTENT_SCHEDULER -> ContentSchedulerScreen(viewModel)
            AppModule.AI_REPORT_GENERATOR -> AiReportGeneratorScreen(viewModel)
            AppModule.NOTIFICATION_CENTER -> NotificationCenterScreen(viewModel)
            AppModule.SECURITY_CENTER -> SecurityCenterScreen(viewModel)
            AppModule.SYSTEM_MONITOR -> SystemMonitorScreen(viewModel)
            AppModule.AUTOMATION_PROFILES -> AutomationProfilesScreen(viewModel)
            AppModule.API_CONTROL_CENTER -> ApiControlCenterScreen(viewModel)
            AppModule.VISUAL_WORKFLOW_BUILDER -> VisualWorkflowBuilderScreen(viewModel)
            AppModule.EASY_CPM_CONFIGURATION -> EasyCpmConfigurationScreen(viewModel)
        }
    }
}
