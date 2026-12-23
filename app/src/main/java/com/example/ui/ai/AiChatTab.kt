package com.example.ui.ai

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.AiChatMessage
import com.example.ai.AiChatRole
import com.example.ai.AttachedDocument
import com.example.ai.GroundingSource
import com.example.data.formatCurrency
import com.example.data.formatMonthLabel
import com.example.ui.theme.DieselEmerald
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.AdvisorUiState
import com.example.viewmodel.FleetUiData

@Composable
fun AiChatTab(
    fleetData: FleetUiData,
    advisorState: AdvisorUiState,
    attachedDocument: AttachedDocument?,
    onSelectRole: (AiChatRole) -> Unit,
    onToggleWebSearch: () -> Unit,
    onToggleGoogleMaps: () -> Unit,
    onSendPrompt: (String) -> Unit,
    onOpenDocsTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val context = LocalContext.current

    LaunchedEffect(advisorState.messages.size, advisorState.streamingReply.length) {
        val totalItems = advisorState.messages.size + if (advisorState.isLoading) 1 else 0
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Role Persona Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AiChatRole.entries.forEach { role ->
                val selected = advisorState.selectedRole == role
                FilterChip(
                    selected = selected,
                    onClick = { onSelectRole(role) },
                    label = { Text(role.label, style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                    modifier = Modifier.testTag("ai_role_${role.name.lowercase()}"),
                )
            }
        }

        // Grounding toggles (Google Search + Google Maps) + live context indicator
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = advisorState.useWebSearch,
                onClick = onToggleWebSearch,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
                label = { Text("Google Search", style = MaterialTheme.typography.labelMedium) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
                modifier = Modifier.testTag("ai_toggle_google_search"),
            )
            FilterChip(
                selected = advisorState.useGoogleMaps,
                onClick = onToggleGoogleMaps,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Map,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
                label = { Text("Google Maps", style = MaterialTheme.typography.labelMedium) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = DieselEmerald.copy(alpha = 0.18f),
                    selectedLabelColor = DieselEmerald,
                ),
                modifier = Modifier.testTag("ai_toggle_google_maps"),
            )
            if (attachedDocument != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenDocsTab),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = attachedDocument.fileName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(110.dp),
                        )
                    }
                }
            }
        }

        // Quick role-tailored prompts
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            advisorState.selectedRole.starterPrompts.forEach { (label, prompt) ->
                SuggestionChip(
                    onClick = { onSendPrompt(prompt) },
                    enabled = !advisorState.isLoading,
                    label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.testTag("ai_prompt_${label.lowercase().replace(" ", "_")}"),
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        // Scrollable Multi-Turn Conversation
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (advisorState.messages.isEmpty() && !advisorState.isLoading) {
                item(key = "chat_welcome") {
                    val periodLabel = fleetData.periodDisplayLabel.ifBlank {
                        fleetData.selectedMonthKey?.let { formatMonthLabel(it) } ?: "All Time"
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(18.dp),
                            ),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = advisorState.selectedRole.label,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = advisorState.selectedRole.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "$periodLabel · Spend ${formatCurrency(fleetData.periodTotalCents)} · Take-Home ${formatCurrency(fleetData.periodDriverTakeHomeCents)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            if (advisorState.selectedRole == AiChatRole.DOC_ASSISTANT && attachedDocument == null) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "No document attached yet — tap Analyze Docs above to upload a PDF, Word, Excel, or PowerPoint file.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(onClick = onOpenDocsTab)
                                        .padding(vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }

            items(advisorState.messages, key = { it.id }) { message ->
                GroundedChatBubble(
                    message = message,
                    onOpenUri = { uri ->
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)))
                        }
                    },
                )
            }

            if (advisorState.isLoading) {
                item(key = "advisor_streaming") {
                    if (advisorState.streamingReply.isNotEmpty()) {
                        GroundedChatBubble(
                            message = AiChatMessage(
                                id = "streaming",
                                isUser = false,
                                text = advisorState.streamingReply,
                                roleLabel = advisorState.selectedRole.label,
                                usedSearch = advisorState.useWebSearch,
                                usedMaps = advisorState.useGoogleMaps,
                            ),
                            onOpenUri = {},
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(8.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = when {
                                    advisorState.useGoogleMaps -> "Searching Google Maps & fleet data…"
                                    advisorState.useWebSearch -> "Checking live web data & fleet ledger…"
                                    else -> "Analyzing your fleet ledger…"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // Authentic Error Banner
        advisorState.errorMessage?.let { errorMsg ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
            ) {
                Text(
                    text = errorMsg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        // Input Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = {
                    Text(
                        when (advisorState.selectedRole) {
                            AiChatRole.ROUTE_AND_STOPS -> "Find truck stops, diesel, scales…"
                            AiChatRole.TAX_IFTA_PRO -> "Ask IFTA rates, per diem, 2290…"
                            AiChatRole.DOC_ASSISTANT -> "Ask about your uploaded file…"
                            AiChatRole.FLEET_ADVISOR -> "Ask about costs, diesel, profit…"
                        }
                    )
                },
                maxLines = 3,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_advisor_input"),
            )
            FilledIconButton(
                onClick = {
                    val toSend = inputText.trim()
                    if (toSend.isNotEmpty()) {
                        inputText = ""
                        onSendPrompt(toSend)
                    }
                },
                enabled = inputText.isNotBlank() && !advisorState.isLoading,
                modifier = Modifier
                    .size(52.dp)
                    .testTag("ai_advisor_send_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Send",
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GroundedChatBubble(
    message: AiChatMessage,
    onOpenUri: (String) -> Unit,
) {
    val isUser = message.isUser
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp,
            ),
            color = if (isUser) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            modifier = Modifier.fillMaxWidth(0.92f),
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)) {
                if (!isUser && (message.roleLabel != null || message.usedSearch || message.usedMaps)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(bottom = 4.dp),
                    ) {
                        message.roleLabel?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        if (message.usedSearch) {
                            Text(
                                text = "· Search",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (message.usedMaps) {
                            Text(
                                text = "· Maps",
                                style = MaterialTheme.typography.labelSmall,
                                color = DieselEmerald,
                            )
                        }
                    }
                }

                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isUser) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )

                if (!isUser && message.sources.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Sources & Places",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        message.sources.take(8).forEach { source ->
                            GroundingSourceChip(
                                source = source,
                                onClick = { onOpenUri(source.uri) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GroundingSourceChip(
    source: GroundingSource,
    onClick: () -> Unit,
) {
    val bgColor = if (source.isMaps) {
        DieselEmerald.copy(alpha = 0.14f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val tint = if (source.isMaps) DieselEmerald else MaterialTheme.colorScheme.primary

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        modifier = Modifier
            .border(1.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Icon(
                imageVector = if (source.isMaps) Icons.Rounded.LocationOn else Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = source.title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
