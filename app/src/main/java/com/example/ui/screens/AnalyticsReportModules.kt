package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppModule
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.WorkspaceViewModel

@Composable
fun CountryAnalyticsScreen(viewModel: WorkspaceViewModel) {
    val entries by viewModel.countryAnalytics.collectAsStateWithLifecycle()
    var country by remember { mutableStateOf("") }
    var iso by remember { mutableStateOf("") }
    var viewsText by remember { mutableStateOf("") }
    var cpmText by remember { mutableStateOf("") }

    val maxRev = remember(entries) { entries.maxOfOrNull { it.revenueUsd }?.coerceAtLeast(0.01) ?: 1.0 }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("country_analytics_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { FluentWindowHeader(AppModule.COUNTRY_ANALYTICS) }

        item {
            FluentAcrylicCard(accentTopBorder = FluentCyan) {
                Text("LOG COUNTRY PERFORMANCE RECORD", style = MaterialTheme.typography.labelMedium, color = FluentCyan)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = country,
                        onValueChange = { country = it },
                        label = { Text("Country") },
                        singleLine = true,
                        modifier = Modifier.weight(1.5f)
                    )
                    OutlinedTextField(
                        value = iso,
                        onValueChange = { iso = it },
                        label = { Text("ISO") },
                        singleLine = true,
                        modifier = Modifier.weight(0.7f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = viewsText,
                        onValueChange = { viewsText = it.filter { c -> c.isDigit() } },
                        label = { Text("Monetized Views") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = cpmText,
                        onValueChange = { cpmText = it },
                        label = { Text("CPM ($)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        val views = viewsText.toLongOrNull() ?: 0L
                        val cpm = cpmText.toDoubleOrNull() ?: 0.0
                        viewModel.addCountryAnalytics(country, iso, views, cpm, "2026")
                        country = ""
                        iso = ""
                        viewsText = ""
                        cpmText = ""
                    },
                    enabled = country.isNotBlank() && viewsText.isNotBlank() && cpmText.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save Country Record") }
            }
        }

        if (entries.isEmpty()) {
            item {
                FluentEmptyState(
                    icon = Icons.Rounded.BarChart,
                    title = "No Country Analytics Logged",
                    subtitle = "No fabricated charts here — log your real country views & CPM above to visualize performance."
                )
            }
        } else {
            item {
                FluentAcrylicCard(accentTopBorder = StatusEmerald) {
                    Text("LOGGED REVENUE BY COUNTRY", style = MaterialTheme.typography.labelMedium, color = StatusEmerald)
                    Spacer(Modifier.height(10.dp))
                    entries.take(8).forEach { row ->
                        val ratio = (row.revenueUsd / maxRev).toFloat().coerceIn(0.05f, 1f)
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${row.isoCode} • ${row.countryName}", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "$${"%.2f".format(row.revenueUsd)} (CPM $${"%.2f".format(row.cpmUsd)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FluentCyan
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                            ) {
                                drawRoundRect(
                                    color = FluentBorder,
                                    size = size,
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                )
                                drawRoundRect(
                                    color = FluentCyan,
                                    size = Size(size.width * ratio, size.height),
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                )
                            }
                        }
                    }
                }
            }

            items(entries, key = { it.id }) { item ->
                FluentAcrylicCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${item.countryName} (${item.isoCode})", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${item.views} views • CPM $${"%.2f".format(item.cpmUsd)} • Revenue $${"%.2f".format(item.revenueUsd)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        IconButton(onClick = { viewModel.deleteCountryAnalytics(item.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete record", tint = StatusCoral)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RevenueAnalyzerScreen(viewModel: WorkspaceViewModel) {
    val entries by viewModel.revenueEntries.collectAsStateWithLifecycle()
    var label by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("US") }
    var viewsText by remember { mutableStateOf("") }
    var cpmText by remember { mutableStateOf("") }

    val totalRevenue = remember(entries) { entries.sumOf { it.calculatedRevenueUsd } }
    val totalViews = remember(entries) { entries.sumOf { it.monetizedViews } }
    val blendedCpm = if (totalViews > 0L) (totalRevenue / totalViews) * 1000.0 else 0.0

    val previewCalc = remember(viewsText, cpmText) {
        val v = viewsText.toLongOrNull() ?: 0L
        val c = cpmText.toDoubleOrNull() ?: 0.0
        (v / 1000.0) * c
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("revenue_analyzer_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { FluentWindowHeader(AppModule.REVENUE_ANALYZER) }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FluentMetricTile(
                    label = "Total Logged Revenue",
                    value = "$${"%.2f".format(totalRevenue)}",
                    icon = Icons.Rounded.AttachMoney,
                    accentColor = StatusEmerald,
                    modifier = Modifier.weight(1f)
                )
                FluentMetricTile(
                    label = "Blended CPM",
                    value = "$${"%.2f".format(blendedCpm)}",
                    icon = Icons.Rounded.TrendingUp,
                    accentColor = FluentCyan,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            FluentAcrylicCard(accentTopBorder = StatusEmerald) {
                Text("REAL CPM REVENUE CALCULATOR & LEDGER", style = MaterialTheme.typography.labelMedium, color = StatusEmerald)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text("Campaign / Video Label") },
                        singleLine = true,
                        modifier = Modifier.weight(1.6f)
                    )
                    OutlinedTextField(
                        value = country,
                        onValueChange = { country = it },
                        label = { Text("Country") },
                        singleLine = true,
                        modifier = Modifier.weight(0.7f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = viewsText,
                        onValueChange = { viewsText = it.filter { c -> c.isDigit() } },
                        label = { Text("Monetized Views") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = cpmText,
                        onValueChange = { cpmText = it },
                        label = { Text("CPM ($)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Calculated Estimate: $${"%.2f".format(previewCalc)}",
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = TelemetryMonoFamily),
                    color = StatusEmerald
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        val v = viewsText.toLongOrNull() ?: 0L
                        val c = cpmText.toDoubleOrNull() ?: 0.0
                        viewModel.addRevenueEntry(label, country, v, c)
                        label = ""
                        viewsText = ""
                        cpmText = ""
                    },
                    enabled = label.isNotBlank() && viewsText.isNotBlank() && cpmText.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().testTag("log_revenue_button")
                ) { Text("Log Revenue Entry") }
            }
        }

        if (entries.isEmpty()) {
            item {
                FluentEmptyState(
                    icon = Icons.Rounded.AttachMoney,
                    title = "No Revenue Records Logged",
                    subtitle = "Add your actual channel earnings above. Live Rumble payout sync requires official API credentials."
                )
            }
        } else {
            item {
                FluentAcrylicCard {
                    Text("LOGGED EARNINGS TREND", style = MaterialTheme.typography.labelMedium, color = FluentCyan)
                    Spacer(Modifier.height(10.dp))
                    val chartItems = entries.take(10).reversed()
                    val maxVal = chartItems.maxOfOrNull { it.calculatedRevenueUsd }?.coerceAtLeast(0.01) ?: 1.0
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                    ) {
                        val barCount = chartItems.size.coerceAtLeast(1)
                        val gap = 8.dp.toPx()
                        val barWidth = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(8f)
                        chartItems.forEachIndexed { idx, rec ->
                            val frac = (rec.calculatedRevenueUsd / maxVal).toFloat().coerceIn(0.08f, 1f)
                            val barHeight = size.height * frac
                            drawRoundRect(
                                color = StatusEmerald,
                                topLeft = Offset(idx * (barWidth + gap), size.height - barHeight),
                                size = Size(barWidth, barHeight),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                        }
                    }
                }
            }
            items(entries, key = { it.id }) { rec ->
                FluentAcrylicCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rec.label, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${rec.countryCode} • ${rec.monetizedViews} views @ $${"%.2f".format(rec.cpmUsd)} CPM",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Text(
                            "$${"%.2f".format(rec.calculatedRevenueUsd)}",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = TelemetryMonoFamily),
                            color = StatusEmerald
                        )
                        IconButton(onClick = { viewModel.deleteRevenueEntry(rec.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete entry", tint = StatusCoral)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ContentSchedulerScreen(viewModel: WorkspaceViewModel) {
    val posts by viewModel.scheduledPosts.collectAsStateWithLifecycle()
    var title by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var channel by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("content_scheduler_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { FluentWindowHeader(AppModule.CONTENT_SCHEDULER) }

        item {
            FluentAcrylicCard(accentTopBorder = FluentCyan) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Content Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = date,
                        onValueChange = { date = it },
                        label = { Text("Publish Date") },
                        placeholder = { Text("2026-12-15 18:00") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = channel,
                        onValueChange = { channel = it },
                        label = { Text("Channel") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Checklist / Notes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        viewModel.addScheduledPost(title, date, channel, notes)
                        title = ""
                        date = ""
                        channel = ""
                        notes = ""
                    },
                    enabled = title.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Add to Publish Schedule") }
            }
        }

        if (posts.isEmpty()) {
            item {
                FluentEmptyState(
                    icon = Icons.Rounded.CalendarMonth,
                    title = "Schedule Queue Is Empty",
                    subtitle = "Plan upcoming uploads and tap status badges to move items from Planned → Ready → Published."
                )
            }
        } else {
            items(posts, key = { it.id }) { post ->
                val (color, bg) = when (post.status) {
                    "Published" -> StatusEmerald to StatusEmeraldContainer
                    "Ready" -> FluentCyan to FluentCyanContainer
                    else -> StatusAmber to StatusAmberContainer
                }
                FluentAcrylicCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(post.title, style = MaterialTheme.typography.titleMedium)
                            Text("${post.channelName} • ${post.targetDate}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        FilledTonalButton(
                            onClick = { viewModel.cycleScheduledPostStatus(post) },
                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = bg, contentColor = color),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) { Text(post.status) }
                        IconButton(onClick = { viewModel.deleteScheduledPost(post.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete scheduled post", tint = StatusCoral)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AiReportGeneratorScreen(viewModel: WorkspaceViewModel) {
    val reports by viewModel.reports.collectAsStateWithLifecycle()
    val lang by viewModel.selectedLanguage.collectAsStateWithLifecycle()
    val aiState by viewModel.reportAiState.collectAsStateWithLifecycle()
    val isBusy = aiState is com.example.data.ai.AiStreamUiState.Loading ||
        aiState is com.example.data.ai.AiStreamUiState.Streaming
    val context = LocalContext.current
    var reportTitle by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("ai_report_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { FluentWindowHeader(AppModule.AI_REPORT_GENERATOR) }
        item { AiFirebaseNoticeBanner() }
        item { LanguageSelectorRow(selected = lang, onSelect = viewModel::selectLanguage) }

        item {
            FluentAcrylicCard(accentTopBorder = StudioViolet) {
                OutlinedTextField(
                    value = reportTitle,
                    onValueChange = { reportTitle = it },
                    label = { Text("Report Title (Optional)") },
                    placeholder = { Text("Weekly Operations Audit") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        viewModel.generateOperationalReport(reportTitle)
                        reportTitle = ""
                    },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth().testTag("generate_report_button")
                ) {
                    Icon(Icons.Rounded.Assessment, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Stream Gemini Workspace Report (${lang.displayName})")
                }
            }
        }

        if (aiState !is com.example.data.ai.AiStreamUiState.Idle &&
            aiState !is com.example.data.ai.AiStreamUiState.Success
        ) {
            item {
                AiStreamStatusCard(
                    state = aiState,
                    streamingLabel = "AI Report Generator (${lang.nativeLabel})",
                    onDismissError = { viewModel.resetReportAiState() }
                )
            }
        }

        if (reports.isEmpty()) {
            item {
                FluentEmptyState(
                    icon = Icons.Rounded.Assessment,
                    title = "No Generated Reports",
                    subtitle = "Generate a live audit snapshot compiled from your real Room database tables."
                )
            }
        } else {
            items(reports, key = { it.id }) { report ->
                FluentAcrylicCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(report.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${report.languageCode.uppercase()} • ${formatTimestamp(report.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = FluentCyan
                            )
                        }
                        IconButton(onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, report.title)
                                putExtra(Intent.EXTRA_TEXT, report.body)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share Report"))
                        }) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share report", tint = FluentCyan)
                        }
                        IconButton(onClick = { viewModel.deleteReport(report.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete report", tint = StatusCoral)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(report.body, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                }
            }
        }
    }
}
