package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AiLanguage
import com.example.model.AppModule
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

fun moduleIcon(module: AppModule): ImageVector = when (module) {
    AppModule.MASTER_DASHBOARD -> Icons.Rounded.Dashboard
    AppModule.AI_CHAT_ASSISTANT -> Icons.Rounded.AutoAwesome
    AppModule.ADVANCED_AUTOMATION_MANAGER -> Icons.Rounded.PrecisionManufacturing
    AppModule.SMART_SEARCH_ENGINE -> Icons.Rounded.ManageSearch
    AppModule.FIVE_PAGE_URL_MANAGER -> Icons.Rounded.Link
    AppModule.WORKER_MANAGER -> Icons.Rounded.Memory
    AppModule.INTERNATIONAL_COUNTRY_RESEARCH -> Icons.Rounded.Public
    AppModule.COUNTRY_ANALYTICS -> Icons.Rounded.BarChart
    AppModule.PROXY_DIAGNOSTICS -> Icons.Rounded.Router
    AppModule.USER_AGENT_MANAGER -> Icons.Rounded.DevicesOther
    AppModule.COOKIE_MANAGER -> Icons.Rounded.Cookie
    AppModule.GMAIL_PROFILE_MANAGER -> Icons.Rounded.AlternateEmail
    AppModule.AI_CONTENT_STUDIO -> Icons.Rounded.EditNote
    AppModule.REVENUE_ANALYZER -> Icons.Rounded.AttachMoney
    AppModule.CONTENT_SCHEDULER -> Icons.Rounded.CalendarMonth
    AppModule.AI_REPORT_GENERATOR -> Icons.Rounded.Assessment
    AppModule.NOTIFICATION_CENTER -> Icons.Rounded.NotificationsActive
    AppModule.SECURITY_CENTER -> Icons.Rounded.VerifiedUser
    AppModule.SYSTEM_MONITOR -> Icons.Rounded.MonitorHeart
    AppModule.AUTOMATION_PROFILES -> Icons.Rounded.Layers
    AppModule.API_CONTROL_CENTER -> Icons.Rounded.Api
    AppModule.VISUAL_WORKFLOW_BUILDER -> Icons.Rounded.AccountTree
    AppModule.EASY_CPM_CONFIGURATION -> Icons.Rounded.Tune
}

fun formatTimestamp(millis: Long?): String {
    if (millis == null || millis <= 0L) return "Never"
    val fmt = SimpleDateFormat("MMM dd, HH:mm:ss", Locale.getDefault())
    return fmt.format(Date(millis))
}

@Composable
fun FluentAcrylicCard(
    modifier: Modifier = Modifier,
    accentTopBorder: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (accentTopBorder != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(accentTopBorder, accentTopBorder.copy(alpha = 0.2f))
                            )
                        )
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                content = content
            )
        }
    }
}

@Composable
fun FluentWindowHeader(
    module: AppModule,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = moduleIcon(module),
                    contentDescription = module.title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusPill(
                        text = "MOD ${module.formattedNumber}",
                        color = MaterialTheme.colorScheme.primary,
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                    Text(
                        text = module.category.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = module.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (trailing != null) {
                trailing()
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = module.description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (module.externalRequirement != null) {
            Spacer(Modifier.height(10.dp))
            ExternalCredentialNote(text = module.externalRequirement)
        }
    }
}

@Composable
fun ExternalCredentialNote(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(StatusAmberContainer)
            .border(1.dp, StatusAmber.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Key,
            contentDescription = "External credential info",
            tint = StatusAmber,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFFDE68A)
        )
    }
}

@Composable
fun AiFirebaseNoticeBanner(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(StudioVioletContainer)
            .border(1.dp, StudioViolet.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = "Firebase AI Logic Active",
            tint = StudioViolet,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = "Firebase AI Logic + App Check configured • Streaming Gemini responses (English, हिन्दी, ગુજરાતી).",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFE9D5FF)
        )
    }
}

@Composable
fun AiStreamStatusCard(
    state: com.example.data.ai.AiStreamUiState,
    streamingLabel: String,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (state) {
        is com.example.data.ai.AiStreamUiState.Idle,
        is com.example.data.ai.AiStreamUiState.Success -> Unit

        is com.example.data.ai.AiStreamUiState.Loading -> {
            FluentAcrylicCard(
                modifier = modifier.testTag("ai_loading_card"),
                accentTopBorder = StudioViolet
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.5.dp,
                        color = StudioViolet
                    )
                    Column {
                        Text(
                            text = streamingLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = "Connecting to Gemini via Firebase AI Logic...",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        is com.example.data.ai.AiStreamUiState.Streaming -> {
            FluentAcrylicCard(
                modifier = modifier.testTag("ai_streaming_card"),
                accentTopBorder = FluentCyan
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = FluentCyan
                    )
                    StatusPill("LIVE STREAMING", FluentCyan, FluentCyanContainer)
                    Text(
                        text = streamingLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = state.partialText,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary
                )
            }
        }

        is com.example.data.ai.AiStreamUiState.Error -> {
            FluentAcrylicCard(
                modifier = modifier.testTag("ai_error_card"),
                accentTopBorder = StatusCoral
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = "AI Error",
                            tint = StatusCoral,
                            modifier = Modifier.size(18.dp)
                        )
                        StatusPill("GEMINI ERROR", StatusCoral, StatusCoralContainer)
                    }
                    IconButton(onClick = onDismissError) {
                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss error", tint = TextSecondary)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFFECACA)
                )
            }
        }
    }
}

@Composable
fun ComplianceGuardBanner(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(StatusEmeraldContainer)
            .border(1.dp, StatusEmerald.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.VerifiedUser,
            contentDescription = "Compliance Guard Active",
            tint = StatusEmerald,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = "Compliance Guard Active: Diagnostics & creator ops only. Zero artificial Rumble views, watch time, ad impressions, or ad clicks.",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFA7F3D0)
        )
    }
}

@Composable
fun StatusPill(
    text: String,
    color: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(containerColor)
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
fun FluentMetricTile(
    label: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val clickableMod = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else Modifier

    Surface(
        modifier = modifier
            .then(clickableMod)
            .minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = TelemetryMonoFamily),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun FluentEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    FluentAcrylicCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun LanguageSelectorRow(
    selected: AiLanguage,
    onSelect: (AiLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AiLanguage.entries.forEach { lang ->
            val isSelected = lang == selected
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(lang) },
                label = {
                    Text(
                        text = "${lang.nativeLabel} (${lang.code.uppercase()})",
                        style = MaterialTheme.typography.labelLarge
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("lang_chip_${lang.code}"),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    }
}
