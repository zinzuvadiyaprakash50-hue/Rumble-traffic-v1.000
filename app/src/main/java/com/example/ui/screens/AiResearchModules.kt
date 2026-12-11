package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ai.AiStreamUiState
import com.example.model.AiLanguage
import com.example.model.AppModule
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.WorkspaceViewModel

@Composable
fun AiChatAssistantScreen(viewModel: WorkspaceViewModel) {
    val messages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val selectedLang by viewModel.selectedLanguage.collectAsStateWithLifecycle()
    val aiState by viewModel.chatAiState.collectAsStateWithLifecycle()
    val isBusy = aiState is AiStreamUiState.Loading || aiState is AiStreamUiState.Streaming
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, aiState) {
        if (messages.isNotEmpty() || isBusy) {
            val targetIndex = (messages.size + if (isBusy) 1 else 0).coerceAtLeast(1) - 1
            listState.animateScrollToItem(targetIndex)
        }
    }

    val quickPrompts = remember(selectedLang) {
        when (selectedLang) {
            AiLanguage.HINDI -> listOf(
                "मेरा वर्तमान EASY CPM और डेटाबेस स्टेटस विश्लेषित करें",
                "ऑर्गेनिक Rumble CPM बढ़ाने के लिए SEO टिप्स दें"
            )
            AiLanguage.GUJARATI -> listOf(
                "મારું વર્તમાન EASY CPM અને વર્કસ્પેસ સ્ટેટસ સમજાવો",
                "ઓર્ગેનિક Rumble CPM માટે કન્ટેન્ટ સ્ટ્રેટેજી આપો"
            )
            AiLanguage.ENGLISH -> listOf(
                "Audit my current EASY CPM settings and local stats",
                "Suggest compliant high-CPM creator content niches for 2026"
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("ai_chat_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        FluentWindowHeader(
            module = AppModule.AI_CHAT_ASSISTANT,
            trailing = {
                if (messages.isNotEmpty()) {
                    IconButton(
                        onClick = { viewModel.clearChatHistory() },
                        modifier = Modifier.testTag("clear_chat_button")
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear chat history", tint = StatusCoral)
                    }
                }
            }
        )

        AiFirebaseNoticeBanner()
        LanguageSelectorRow(selected = selectedLang, onSelect = viewModel::selectLanguage)

        if (aiState is AiStreamUiState.Error) {
            AiStreamStatusCard(
                state = aiState,
                streamingLabel = "Gemini AI Chat",
                onDismissError = { viewModel.resetChatAiState() }
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty() && !isBusy) {
                item {
                    FluentAcrylicCard(accentTopBorder = StudioViolet) {
                        Text("Start a Multilingual Gemini Session", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Ask questions in English, Hindi (हिन्दी), or Gujarati (ગુજરાતી). Responses stream live via Firebase AI Logic.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        quickPrompts.forEach { sample ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clickable(enabled = !isBusy) { viewModel.sendChatMessage(sample) },
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = sample,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FluentCyan,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    val isUser = msg.role == "user"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 320.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isUser) FluentCyanContainer else AcrylicCardElevated
                                )
                                .border(
                                    1.dp,
                                    if (isUser) FluentCyan.copy(alpha = 0.5f) else FluentBorderBright,
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(12.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isUser) "YOU" else "GEMINI AI",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isUser) FluentCyan else StudioViolet
                                )
                                Text(
                                    text = "• ${msg.languageCode.uppercase()} • ${formatTimestamp(msg.createdAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = msg.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            if (aiState is AiStreamUiState.Loading || aiState is AiStreamUiState.Streaming) {
                item(key = "live_chat_stream_bubble") {
                    AiStreamStatusCard(
                        state = aiState,
                        streamingLabel = "Gemini (${selectedLang.nativeLabel})",
                        onDismissError = { viewModel.resetChatAiState() }
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = {
                    Text(
                        when (selectedLang) {
                            AiLanguage.HINDI -> "हिन्दी में प्रश्न लिखें..."
                            AiLanguage.GUJARATI -> "ગુજરાતીમાં પ્રશ્ન લખો..."
                            AiLanguage.ENGLISH -> "Ask Gemini in English, Hindi, or Gujarati..."
                        }
                    )
                },
                singleLine = false,
                maxLines = 3,
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_chat_input")
            )
            FilledIconButton(
                onClick = {
                    val toSend = inputText
                    inputText = ""
                    viewModel.sendChatMessage(toSend)
                },
                enabled = inputText.isNotBlank() && !isBusy,
                modifier = Modifier
                    .size(52.dp)
                    .testTag("ai_chat_send_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send message")
                }
            }
        }
    }
}

@Composable
fun SmartSearchEngineScreen(viewModel: WorkspaceViewModel) {
    var query by remember { mutableStateOf("") }
    val urls by viewModel.urlEntries.collectAsStateWithLifecycle()
    val proxies by viewModel.proxies.collectAsStateWithLifecycle()
    val userAgents by viewModel.userAgents.collectAsStateWithLifecycle()
    val cookies by viewModel.cookies.collectAsStateWithLifecycle()
    val profiles by viewModel.gmailProfiles.collectAsStateWithLifecycle()
    val drafts by viewModel.contentDrafts.collectAsStateWithLifecycle()
    val reports by viewModel.reports.collectAsStateWithLifecycle()

    val cleanQuery = query.trim().lowercase()
    val matchedModules = remember(cleanQuery) {
        if (cleanQuery.isEmpty()) AppModule.entries
        else AppModule.entries.filter {
            it.title.lowercase().contains(cleanQuery) ||
                it.description.lowercase().contains(cleanQuery) ||
                it.formattedNumber.contains(cleanQuery)
        }
    }
    val matchedUrls = remember(cleanQuery, urls) {
        if (cleanQuery.isEmpty()) emptyList()
        else urls.filter { it.url.lowercase().contains(cleanQuery) || it.referLink.lowercase().contains(cleanQuery) }
    }
    val matchedProxies = remember(cleanQuery, proxies) {
        if (cleanQuery.isEmpty()) emptyList()
        else proxies.filter { "${it.host}:${it.port}".lowercase().contains(cleanQuery) }
    }
    val matchedDrafts = remember(cleanQuery, drafts) {
        if (cleanQuery.isEmpty()) emptyList()
        else drafts.filter { it.title.lowercase().contains(cleanQuery) || it.body.lowercase().contains(cleanQuery) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("smart_search_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { FluentWindowHeader(AppModule.SMART_SEARCH_ENGINE) }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search across all 23 modules & local Room DB") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("smart_search_input")
            )
        }

        item {
            Text(
                text = "INDEXED LOCAL RECORDS: ${urls.size} URLs • ${proxies.size} Proxies • ${userAgents.size} UAs • ${cookies.size} Cookies • ${profiles.size} Profiles • ${drafts.size} Drafts • ${reports.size} Reports",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (matchedUrls.isNotEmpty()) {
            item { Text("MATCHED URLS (${matchedUrls.size})", style = MaterialTheme.typography.labelMedium, color = FluentCyan) }
            items(matchedUrls.take(5)) { u ->
                FluentAcrylicCard(modifier = Modifier.clickable { viewModel.navigateTo(AppModule.FIVE_PAGE_URL_MANAGER) }) {
                    Text(u.url, style = MaterialTheme.typography.titleSmall)
                    Text("Page ${u.pageSlot} • ${u.lastStatus}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }

        if (matchedProxies.isNotEmpty()) {
            item { Text("MATCHED PROXIES (${matchedProxies.size})", style = MaterialTheme.typography.labelMedium, color = StudioViolet) }
            items(matchedProxies.take(5)) { p ->
                FluentAcrylicCard(modifier = Modifier.clickable { viewModel.navigateTo(AppModule.PROXY_DIAGNOSTICS) }) {
                    Text("${p.host}:${p.port}", style = MaterialTheme.typography.titleSmall)
                    Text("${p.sourceMode} • ${p.lastStatus}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }

        if (matchedDrafts.isNotEmpty()) {
            item { Text("MATCHED CONTENT DRAFTS (${matchedDrafts.size})", style = MaterialTheme.typography.labelMedium, color = StatusEmerald) }
            items(matchedDrafts.take(5)) { d ->
                FluentAcrylicCard(modifier = Modifier.clickable { viewModel.navigateTo(AppModule.AI_CONTENT_STUDIO) }) {
                    Text(d.title, style = MaterialTheme.typography.titleSmall)
                    Text(d.body.take(120), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }

        item {
            Text(
                text = "MODULES (${matchedModules.size})",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        items(matchedModules, key = { it.name }) { mod ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.navigateTo(mod) },
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(moduleIcon(mod), contentDescription = null, tint = FluentCyan)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${mod.formattedNumber}. ${mod.title}", style = MaterialTheme.typography.titleSmall)
                        Text(mod.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1)
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Open ${mod.title}", tint = TextMuted)
                }
            }
        }
    }
}

@Composable
fun InternationalCountryResearchScreen(viewModel: WorkspaceViewModel) {
    val notes by viewModel.countryResearch.collectAsStateWithLifecycle()
    val lang by viewModel.selectedLanguage.collectAsStateWithLifecycle()
    val aiState by viewModel.countryResearchAiState.collectAsStateWithLifecycle()
    val isBusy = aiState is AiStreamUiState.Loading || aiState is AiStreamUiState.Streaming

    var country by remember { mutableStateOf("") }
    var iso by remember { mutableStateOf("") }
    var tier by remember { mutableStateOf("Tier 1") }
    var researchNote by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("country_research_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { FluentWindowHeader(AppModule.INTERNATIONAL_COUNTRY_RESEARCH) }
        item { AiFirebaseNoticeBanner() }
        item { LanguageSelectorRow(selected = lang, onSelect = viewModel::selectLanguage) }

        item {
            FluentAcrylicCard(accentTopBorder = FluentCyan) {
                Text("ADD COUNTRY RESEARCH OR STREAM GEMINI BRIEF", style = MaterialTheme.typography.labelMedium, color = FluentCyan)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = country,
                        onValueChange = { country = it },
                        label = { Text("Country Name") },
                        placeholder = { Text("United States") },
                        singleLine = true,
                        modifier = Modifier.weight(1.6f).testTag("country_research_name_input")
                    )
                    OutlinedTextField(
                        value = iso,
                        onValueChange = { iso = it },
                        label = { Text("ISO") },
                        placeholder = { Text("US") },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Tier 1", "Tier 2", "Tier 3").forEach { t ->
                        FilterChip(
                            selected = tier == t,
                            onClick = { tier = t },
                            label = { Text(t) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = researchNote,
                    onValueChange = { researchNote = it },
                    label = { Text("Manual Research Notes (Optional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            viewModel.addCountryResearch(country, iso, tier, researchNote)
                            country = ""
                            iso = ""
                            researchNote = ""
                        },
                        enabled = country.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save Note")
                    }
                    FilledTonalButton(
                        onClick = {
                            viewModel.generateAiCountryBrief(country)
                            country = ""
                        },
                        enabled = country.isNotBlank() && !isBusy,
                        modifier = Modifier.weight(1f).testTag("generate_country_brief_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Gemini Brief")
                    }
                }
            }
        }

        if (aiState !is AiStreamUiState.Idle && aiState !is AiStreamUiState.Success) {
            item {
                AiStreamStatusCard(
                    state = aiState,
                    streamingLabel = "International Country Research (${lang.nativeLabel})",
                    onDismissError = { viewModel.resetCountryResearchAiState() }
                )
            }
        }

        if (notes.isEmpty()) {
            item {
                FluentEmptyState(
                    icon = Icons.Rounded.Public,
                    title = "No Country Research Entries Yet",
                    subtitle = "Save your own market notes or stream a live multilingual Gemini brief above."
                )
            }
        } else {
            items(notes, key = { it.id }) { item ->
                FluentAcrylicCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            StatusPill(item.isoCode, FluentCyan, FluentCyanContainer)
                            Text(item.countryName, style = MaterialTheme.typography.titleMedium)
                            StatusPill(item.tierLabel, StudioViolet, StudioVioletContainer)
                        }
                        IconButton(onClick = { viewModel.deleteCountryResearch(item.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete research", tint = StatusCoral)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(item.notes, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }
    }
}

@Composable
fun AiContentStudioScreen(viewModel: WorkspaceViewModel) {
    val drafts by viewModel.contentDrafts.collectAsStateWithLifecycle()
    val lang by viewModel.selectedLanguage.collectAsStateWithLifecycle()
    val aiState by viewModel.contentStudioAiState.collectAsStateWithLifecycle()
    val isBusy = aiState is AiStreamUiState.Loading || aiState is AiStreamUiState.Streaming
    var topic by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("ai_content_studio_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { FluentWindowHeader(AppModule.AI_CONTENT_STUDIO) }
        item { AiFirebaseNoticeBanner() }
        item { LanguageSelectorRow(selected = lang, onSelect = viewModel::selectLanguage) }

        item {
            FluentAcrylicCard(accentTopBorder = StudioViolet) {
                Text("STREAM ORGANIC VIDEO METADATA WITH GEMINI", style = MaterialTheme.typography.labelMedium, color = StudioViolet)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Video Topic / Niche") },
                    placeholder = { Text("e.g., AI Productivity Tools Review 2026") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("content_studio_topic_input")
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        viewModel.generateContentDraft(topic)
                        topic = ""
                    },
                    enabled = topic.isNotBlank() && !isBusy,
                    modifier = Modifier.fillMaxWidth().testTag("generate_content_draft_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Stream & Save Draft (${lang.displayName})")
                }
            }
        }

        if (aiState !is AiStreamUiState.Idle && aiState !is AiStreamUiState.Success) {
            item {
                AiStreamStatusCard(
                    state = aiState,
                    streamingLabel = "AI Content Studio (${lang.nativeLabel})",
                    onDismissError = { viewModel.resetContentStudioAiState() }
                )
            }
        }

        if (drafts.isEmpty()) {
            item {
                FluentEmptyState(
                    icon = Icons.Rounded.EditNote,
                    title = "No Saved Content Drafts",
                    subtitle = "Enter a video topic above to stream Gemini titles, hooks, SEO descriptions, and tags."
                )
            }
        } else {
            items(drafts, key = { it.id }) { draft ->
                FluentAcrylicCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(draft.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${draft.languageCode.uppercase()} • ${formatTimestamp(draft.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioViolet
                            )
                        }
                        IconButton(onClick = { viewModel.deleteContentDraft(draft.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete draft", tint = StatusCoral)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(draft.body, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                }
            }
        }
    }
}
