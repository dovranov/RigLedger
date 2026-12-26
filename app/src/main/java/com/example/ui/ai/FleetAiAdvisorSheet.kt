package com.example.ui.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.ManageSearch
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.AiChatRole
import com.example.ai.AiHubTab
import com.example.ai.AttachedDocument
import com.example.ai.ParsedEarningDraft
import com.example.ai.ParsedExpenseDraft
import com.example.data.Earning
import com.example.data.Expense
import com.example.data.RecurringBill
import com.example.data.Truck
import com.example.viewmodel.AdvisorUiState
import com.example.viewmodel.DocumentAnalyzerUiState
import com.example.viewmodel.FleetUiData
import com.example.viewmodel.SmartSearchUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FleetAiAdvisorSheet(
    fleetData: FleetUiData,
    initialTab: AiHubTab,
    initialRole: AiChatRole?,
    advisorState: AdvisorUiState,
    documentState: DocumentAnalyzerUiState,
    smartSearchState: SmartSearchUiState,
    onSelectRole: (AiChatRole) -> Unit,
    onToggleWebSearch: () -> Unit,
    onToggleGoogleMaps: () -> Unit,
    onSendPrompt: (String) -> Unit,
    onClearChat: () -> Unit,
    onAnalyzeDocument: (AttachedDocument) -> Unit,
    onClearDocument: () -> Unit,
    onLogDocAsExpense: (ParsedExpenseDraft) -> Unit,
    onLogDocAsEarning: (ParsedEarningDraft) -> Unit,
    onSmartSearchQueryChange: (String) -> Unit,
    onRunSmartSearch: (String) -> Unit,
    onClearSmartSearch: () -> Unit,
    onOpenMatchedExpense: (Expense) -> Unit,
    onOpenMatchedEarning: (Earning) -> Unit,
    onOpenMatchedBill: (RecurringBill) -> Unit,
    onOpenMatchedTruck: (Truck) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }

    LaunchedEffect(initialRole) {
        if (initialRole != null) {
            onSelectRole(initialRole)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Truck Ledger AI Hub",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Chat · Docs · Smart Search · Search & Maps",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Row {
                    if (activeTab == AiHubTab.CHAT && advisorState.messages.isNotEmpty()) {
                        IconButton(
                            onClick = onClearChat,
                            modifier = Modifier.testTag("ai_advisor_clear_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = "Clear conversation",
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close),
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // 3-Mode Segmented Switcher (AI Chat | Analyze Docs | Smart Search)
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth(),
            ) {
                AiHubTab.entries.forEachIndexed { index, tab ->
                    SegmentedButton(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = AiHubTab.entries.size,
                        ),
                        icon = {
                            Icon(
                                imageVector = when (tab) {
                                    AiHubTab.CHAT -> Icons.Rounded.Forum
                                    AiHubTab.DOCS -> Icons.Rounded.Description
                                    AiHubTab.SMART_SEARCH -> Icons.Rounded.ManageSearch
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        modifier = Modifier.testTag("ai_hub_tab_${tab.name.lowercase()}"),
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Active Tab Content
            when (activeTab) {
                AiHubTab.CHAT -> AiChatTab(
                    fleetData = fleetData,
                    advisorState = advisorState,
                    attachedDocument = documentState.attachedDocument,
                    onSelectRole = onSelectRole,
                    onToggleWebSearch = onToggleWebSearch,
                    onToggleGoogleMaps = onToggleGoogleMaps,
                    onSendPrompt = onSendPrompt,
                    onOpenDocsTab = { activeTab = AiHubTab.DOCS },
                    modifier = Modifier.weight(1f),
                )

                AiHubTab.DOCS -> AiDocumentTab(
                    documentState = documentState,
                    onAnalyzeDocument = onAnalyzeDocument,
                    onClearDocument = onClearDocument,
                    onLogAsExpense = onLogDocAsExpense,
                    onLogAsEarning = onLogDocAsEarning,
                    onAskFollowUpInChat = {
                        onSelectRole(AiChatRole.DOC_ASSISTANT)
                        activeTab = AiHubTab.CHAT
                    },
                    modifier = Modifier.weight(1f),
                )

                AiHubTab.SMART_SEARCH -> AiSmartSearchTab(
                    fleetData = fleetData,
                    searchState = smartSearchState,
                    onQueryChange = onSmartSearchQueryChange,
                    onRunSearch = onRunSmartSearch,
                    onClearSearch = onClearSmartSearch,
                    onOpenExpense = onOpenMatchedExpense,
                    onOpenEarning = onOpenMatchedEarning,
                    onOpenBill = onOpenMatchedBill,
                    onOpenTruck = onOpenMatchedTruck,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
