package com.example.ui.brokers

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BrokerScorecardItem
import com.example.data.CarrierInvoiceProfile
import com.example.data.Earning
import com.example.data.LedgerPeriodMode
import com.example.data.PendingInvoiceItem
import com.example.data.deriveInvoiceNumber
import com.example.data.formatCurrency
import com.example.data.formatDateShort
import com.example.data.normalizeBrokerLabel
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.TruckFilterRow
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DieselEmerald
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.FleetUiData
import java.util.Locale

private enum class BrokersSubTab(val label: String) {
    INVOICES("Invoices"),
    BROKERS("Brokers"),
    LANES("Lanes"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrokersLanesScreen(
    data: FleetUiData,
    carrierProfile: CarrierInvoiceProfile,
    isSaving: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onToggleAllTime: () -> Unit,
    onSelectPeriodMode: (LedgerPeriodMode) -> Unit,
    onSelectTruckFilter: (String?) -> Unit,
    onExportLoadInvoicePdf: (Earning, String?) -> Unit,
    onExportBrokerStatementPdf: (BrokerScorecardItem) -> Unit,
    onSendPaymentReminder: (PendingInvoiceItem) -> Unit,
    onMarkEarningPaid: (String) -> Unit,
    onMarkBrokerAllPaid: (String, List<String>) -> Unit,
    onEditLoad: (Earning) -> Unit,
    onLogLoadClick: () -> Unit,
    onSaveCarrierProfile: (CarrierInvoiceProfile) -> Unit,
) {
    val summary = data.brokerLaneSummary
    var activeTab by rememberSaveable { mutableStateOf(BrokersSubTab.INVOICES) }
    var overdueOnlyFilter by rememberSaveable { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }

    val displayedInvoices = remember(summary.pendingInvoices, overdueOnlyFilter) {
        if (overdueOnlyFilter) summary.pendingInvoices.filter { it.isOverdue }
        else summary.pendingInvoices
    }

    val maxLaneNetRpm = remember(summary.laneRankings) {
        summary.laneRankings.mapNotNull { it.estimatedNetRpm }.maxOrNull()?.coerceAtLeast(0.5) ?: 1.0
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("brokers_lanes_screen"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "period_bar") {
                MonthSelectorBar(
                    selectedMonthKey = data.selectedMonthKey,
                    activeMonthKey = data.activeMonthKey,
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth,
                    onToggleAllTime = onToggleAllTime,
                    periodMode = data.periodMode,
                    onSelectPeriodMode = onSelectPeriodMode,
                )
            }

            if (data.trucks.isNotEmpty()) {
                item(key = "truck_filter") {
                    TruckFilterRow(
                        trucks = data.trucks,
                        selectedTruckId = data.selectedTruckId,
                        onSelectTruck = onSelectTruckFilter,
                    )
                }
            }

            item(key = "aging_hero") {
                BrokerAgingHeroCard(
                    summary = summary,
                    profile = carrierProfile,
                    onEditProfileClick = { showProfileSheet = true },
                )
            }

            // 3-Tab Segmented Switcher
            item(key = "subtab_switcher") {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("brokers_subtab_switcher"),
                ) {
                    BrokersSubTab.entries.forEachIndexed { idx, tab ->
                        val countSuffix = when (tab) {
                            BrokersSubTab.INVOICES -> if (summary.pendingInvoiceCount > 0) " (${summary.pendingInvoiceCount})" else ""
                            BrokersSubTab.BROKERS -> if (summary.brokerScorecards.isNotEmpty()) " (${summary.brokerScorecards.size})" else ""
                            BrokersSubTab.LANES -> if (summary.laneRankings.isNotEmpty()) " (${summary.laneRankings.size})" else ""
                        }
                        SegmentedButton(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = idx,
                                count = BrokersSubTab.entries.size,
                            ),
                            icon = {
                                Icon(
                                    imageVector = when (tab) {
                                        BrokersSubTab.INVOICES -> Icons.Rounded.ReceiptLong
                                        BrokersSubTab.BROKERS -> Icons.Rounded.BusinessCenter
                                        BrokersSubTab.LANES -> Icons.Rounded.Route
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("brokers_tab_${tab.name.lowercase()}"),
                        ) {
                            Text(
                                text = "${tab.label}$countSuffix",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            when (activeTab) {
                BrokersSubTab.INVOICES -> {
                    item(key = "invoice_filters") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FilterChip(
                                selected = !overdueOnlyFilter,
                                onClick = { overdueOnlyFilter = false },
                                label = { Text("All Open (${summary.pendingInvoiceCount})") },
                                modifier = Modifier.testTag("invoices_filter_all"),
                            )
                            FilterChip(
                                selected = overdueOnlyFilter,
                                onClick = { overdueOnlyFilter = true },
                                label = {
                                    Text(
                                        text = "Overdue (${summary.overdueInvoiceCount})",
                                        color = if (summary.overdueInvoiceCount > 0 && !overdueOnlyFilter) CrimsonAlert else MaterialTheme.colorScheme.onSurface,
                                    )
                                },
                                modifier = Modifier.testTag("invoices_filter_overdue"),
                            )
                        }
                    }

                    if (displayedInvoices.isEmpty()) {
                        item(key = "invoices_empty") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 1.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                                    .testTag("invoices_empty_card"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = DieselEmerald,
                                        modifier = Modifier.size(36.dp),
                                    )
                                    Text(
                                        text = if (overdueOnlyFilter) {
                                            "No overdue broker invoices"
                                        } else {
                                            "All freight loads are settled"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = if (overdueOnlyFilter) {
                                            "Every open load is within your Net ${summary.paymentTermsDays} payment terms."
                                        } else {
                                            "Log a pending load to track aging, send payment reminders, and export PDF Freight Invoices."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Button(
                                        onClick = onLogLoadClick,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("invoices_empty_log_load_button"),
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Log Freight Load")
                                    }
                                }
                            }
                        }
                    } else {
                        items(displayedInvoices, key = { "inv_${it.earning.id}" }) { item ->
                            PendingInvoiceCard(
                                item = item,
                                isSaving = isSaving,
                                onExportPdf = { onExportLoadInvoicePdf(item.earning, item.invoiceNumber) },
                                onSendReminder = { onSendPaymentReminder(item) },
                                onMarkPaid = { onMarkEarningPaid(item.earning.id) },
                                onEditLoad = { onEditLoad(item.earning) },
                            )
                        }
                    }

                    // Recent Settled Loads — allow 1-tap PDF invoice receipt even after paid
                    if (summary.recentSettledLoads.isNotEmpty()) {
                        item(key = "settled_header") {
                            Spacer(Modifier.height(4.dp))
                            SectionHeader(title = "Recent Settled Loads (PDF Receipt)")
                        }
                        items(summary.recentSettledLoads, key = { "settled_${it.id}" }) { load ->
                            val invNo = deriveInvoiceNumber(load)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = normalizeBrokerLabel(load),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "$invNo · ${formatDateShort(load.earningDateMillis)} · ${load.statusEnum.label}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = formatCurrency(load.amountCents),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = DieselEmerald,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    OutlinedButton(
                                        onClick = { onExportLoadInvoicePdf(load, invNo) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("settled_pdf_${load.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PictureAsPdf,
                                            contentDescription = "Export PDF Invoice for $invNo",
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("PDF", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }

                BrokersSubTab.BROKERS -> {
                    if (summary.brokerScorecards.isEmpty()) {
                        item(key = "brokers_empty") {
                            BrokersEmptyStateCard(
                                title = "No broker activity in ${data.periodDisplayLabel}",
                                subtitle = "Log freight loads with broker names to rank your highest-paying brokers, track open receivables, and export PDF aging statements.",
                                buttonLabel = "Log Freight Load",
                                onActionClick = onLogLoadClick,
                            )
                        }
                    } else {
                        itemsIndexed(
                            summary.brokerScorecards,
                            key = { _, item -> "broker_${item.brokerName}" },
                        ) { index, scorecard ->
                            BrokerScorecardCard(
                                rank = index + 1,
                                item = scorecard,
                                isSaving = isSaving,
                                onExportStatementPdf = { onExportBrokerStatementPdf(scorecard) },
                                onMarkAllPaid = {
                                    onMarkBrokerAllPaid(scorecard.brokerName, scorecard.pendingEarningIds)
                                },
                            )
                        }
                    }
                }

                BrokersSubTab.LANES -> {
                    if (summary.laneRankings.isEmpty()) {
                        item(key = "lanes_empty") {
                            BrokersEmptyStateCard(
                                title = "No corridor lanes logged yet",
                                subtitle = "Add Origin and Destination states (e.g. TX → IL) plus loaded miles on your loads to see which corridors earn the highest net profit per mile after your live fleet CPM.",
                                buttonLabel = "Log Load With Lane",
                                onActionClick = onLogLoadClick,
                            )
                        }
                    } else {
                        if (summary.loadsMissingLaneCount > 0) {
                            item(key = "lanes_hint") {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = String.format(
                                            Locale.US,
                                            "Ranked by Est. Net $/mi using your live $%.2f/mi fleet CPM · %d load(s) in this period have no Origin/Dest state yet.",
                                            summary.fleetCpmUsedForEstimate,
                                            summary.loadsMissingLaneCount,
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    )
                                }
                            }
                        }

                        itemsIndexed(
                            summary.laneRankings,
                            key = { _, lane -> "lane_${lane.laneKey}" },
                        ) { index, lane ->
                            LaneProfitabilityCard(
                                rank = index + 1,
                                item = lane,
                                maxNetRpm = maxLaneNetRpm,
                                fleetCpm = summary.fleetCpmUsedForEstimate,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showProfileSheet) {
        CarrierInvoiceProfileSheet(
            currentProfile = carrierProfile,
            onDismiss = { showProfileSheet = false },
            onSave = { updated ->
                onSaveCarrierProfile(updated)
                showProfileSheet = false
            },
        )
    }
}

@Composable
private fun BrokersEmptyStateCard(
    title: String,
    subtitle: String,
    buttonLabel: String,
    onActionClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onActionClick,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("brokers_empty_action_button"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(buttonLabel)
            }
        }
    }
}
