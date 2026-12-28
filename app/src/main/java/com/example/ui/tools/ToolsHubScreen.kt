package com.example.ui.tools

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.RoadModeAiAuditResult
import com.example.data.RoadModeConfig
import com.example.data.RoadModePreset
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.AsphaltElevated
import com.example.ui.theme.AsphaltSlate
import com.example.ui.theme.CatDispatchColor
import com.example.ui.theme.CatPaymentColor
import com.example.ui.theme.CatPermitsColor
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DieselEmerald
import com.example.ui.theme.HighwayAmber
import com.example.ui.theme.HighwayAmberBright
import com.example.viewmodel.FleetUiData
import com.example.viewmodel.RoadAuditUiState

private enum class ToolHubSection(val title: String, val filterLabel: String) {
    DAILY_CAB("Daily Cab & Quick Logging", "Daily Cab"),
    MONEY_PAYROLL("Money, Brokers & Payroll", "Money"),
    COMPLIANCE_FLEET("Compliance, Fleet & AI", "Fleet & AI"),
}

private enum class ToolsHubFilter(val label: String) {
    ALL("All"),
    PINNED("Pinned"),
    DAILY_CAB("Daily Cab"),
    MONEY_PAYROLL("Money"),
    COMPLIANCE_FLEET("Fleet & AI"),
}

private data class HubToolItem(
    val routeKey: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val section: ToolHubSection,
    val badgeText: String? = null,
    val badgeUrgent: Boolean = false,
    val onClick: () -> Unit,
)

@Composable
fun ToolsHubScreen(
    data: FleetUiData,
    roadModeConfig: RoadModeConfig,
    isRoadView: Boolean,
    roadAuditState: RoadAuditUiState,
    isExportingPdf: Boolean,
    onApplyPreset: (RoadModePreset) -> Unit,
    onOpenCustomizeRoadHome: () -> Unit,
    onTogglePinTool: (String) -> Unit,
    onExportRoadBriefPdf: () -> Unit,
    onRunAiRoadAudit: () -> Unit,
    onClearAiRoadAudit: () -> Unit,
    onQuickLogFuel: () -> Unit,
    onQuickLogLoad: () -> Unit,
    onQuickLogExpense: () -> Unit,
    onOpenScanRateCon: () -> Unit,
    onOpenCostCalculator: () -> Unit,
    onOpenFuelCalculator: () -> Unit,
    onOpenBrokers: () -> Unit,
    onOpenDriverSettlements: () -> Unit,
    onOpenReserves: () -> Unit,
    onOpenBills: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenIftaCalculator: () -> Unit = {},
    onOpenCabCardVault: () -> Unit,
    onOpenMaintenance: () -> Unit,
    onOpenFleet: () -> Unit,
    onOpenAiHub: () -> Unit,
    onOpenDvir: () -> Unit = {},
    onOpenDriverProfile: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
) {
    val overdueBrokers = data.brokerLaneSummary.overdueInvoiceCount
    val pendingBrokers = data.brokerLaneSummary.pendingInvoiceCount
    val vaultAlerts = data.complianceVaultSummary.urgentCount
    val maintAlerts = data.overdueMaintenanceCount + data.dueSoonMaintenanceCount
    val unpaidBillsCount = data.unpaidBillsThisMonth.size
    val activeTruckCount = data.trucks.count { !it.archived }
    val profileCompleteness = data.driverProfile.completenessPercent
    val dvirSummary = data.dvirSummary

    val allTools = remember(
        overdueBrokers,
        pendingBrokers,
        vaultAlerts,
        maintAlerts,
        unpaidBillsCount,
        activeTruckCount,
        data.driverSettlements.size,
        data.taxReportSummary.iftaStates.size,
        profileCompleteness,
        dvirSummary,
    ) {
        listOf(
            // Daily Cab & Quick Logging
            HubToolItem(
                routeKey = "dvir",
                title = "Pre / Post-Trip DVIR",
                subtitle = "FMCSA inspection log & PDF",
                icon = Icons.Rounded.FactCheck,
                accent = HighwayAmber,
                section = ToolHubSection.DAILY_CAB,
                badgeText = when {
                    dvirSummary.outOfServiceCount > 0 -> "${dvirSummary.outOfServiceCount} OOS"
                    dvirSummary.openDefectCount > 0 -> "${dvirSummary.openDefectCount} open"
                    dvirSummary.todayPreTripDone -> "Today OK"
                    activeTruckCount > 0 -> "Pre-Trip due"
                    else -> null
                },
                badgeUrgent = dvirSummary.outOfServiceCount > 0 || dvirSummary.openDefectCount > 0,
                onClick = onOpenDvir,
            ),
            HubToolItem(
                routeKey = "quick_fuel",
                title = "Log Fuel",
                subtitle = "Diesel gallons & IFTA",
                icon = Icons.Rounded.LocalGasStation,
                accent = HighwayAmber,
                section = ToolHubSection.DAILY_CAB,
                onClick = onQuickLogFuel,
            ),
            HubToolItem(
                routeKey = "quick_load",
                title = "Log Load",
                subtitle = "Gross pay & driver split",
                icon = Icons.Rounded.TrendingUp,
                accent = DieselEmerald,
                section = ToolHubSection.DAILY_CAB,
                onClick = onQuickLogLoad,
            ),
            HubToolItem(
                routeKey = "scan_rate_con",
                title = "Scan Rate Con",
                subtitle = "Photo / PDF straight to Active Trip",
                icon = Icons.Rounded.DocumentScanner,
                accent = DieselEmerald,
                section = ToolHubSection.DAILY_CAB,
                onClick = onOpenScanRateCon,
            ),
            HubToolItem(
                routeKey = "quick_expense",
                title = "Log Expense",
                subtitle = "Receipt scan & shop costs",
                icon = Icons.Rounded.ReceiptLong,
                accent = CrimsonAlert,
                section = ToolHubSection.DAILY_CAB,
                onClick = onQuickLogExpense,
            ),
            HubToolItem(
                routeKey = "load_quote",
                title = "Cost & Quote Calc",
                subtitle = "Break-even CPM & bids",
                icon = Icons.Rounded.Calculate,
                accent = CatPaymentColor,
                section = ToolHubSection.DAILY_CAB,
                onClick = onOpenCostCalculator,
            ),
            HubToolItem(
                routeKey = "fuel_calc",
                title = "MPG & Fuel Calc",
                subtitle = "Live fleet fuel efficiency",
                icon = Icons.Rounded.Speed,
                accent = HighwayAmber,
                section = ToolHubSection.DAILY_CAB,
                onClick = onOpenFuelCalculator,
            ),

            // Money, Brokers & Payroll
            HubToolItem(
                routeKey = "brokers",
                title = "Brokers & Invoices",
                subtitle = "AR aging & PDF billing",
                icon = Icons.Rounded.BusinessCenter,
                accent = CatDispatchColor,
                section = ToolHubSection.MONEY_PAYROLL,
                badgeText = when {
                    overdueBrokers > 0 -> "$overdueBrokers overdue"
                    pendingBrokers > 0 -> "$pendingBrokers open"
                    else -> null
                },
                badgeUrgent = overdueBrokers > 0,
                onClick = onOpenBrokers,
            ),
            HubToolItem(
                routeKey = "driver_settlements",
                title = "Driver Settlements",
                subtitle = "Pay stubs & AI audit",
                icon = Icons.Rounded.Payments,
                accent = DieselEmerald,
                section = ToolHubSection.MONEY_PAYROLL,
                badgeText = data.driverSettlements.size.takeIf { it > 0 }?.let { "$it saved" },
                onClick = onOpenDriverSettlements,
            ),
            HubToolItem(
                routeKey = "reserves",
                title = "Reserves & Goals",
                subtitle = "Tax, PM & profit vaults",
                icon = Icons.Rounded.Savings,
                accent = DieselEmerald,
                section = ToolHubSection.MONEY_PAYROLL,
                onClick = onOpenReserves,
            ),
            HubToolItem(
                routeKey = "bills",
                title = "Monthly Bills",
                subtitle = "Truck note, ins & ELD",
                icon = Icons.Rounded.CalendarMonth,
                accent = HighwayAmber,
                section = ToolHubSection.MONEY_PAYROLL,
                badgeText = unpaidBillsCount.takeIf { it > 0 }?.let { "$it due" },
                badgeUrgent = unpaidBillsCount > 0,
                onClick = onOpenBills,
            ),
            HubToolItem(
                routeKey = "ifta_calc",
                title = "IFTA Tax & Miles",
                subtitle = "State mileage & fuel tax calc",
                icon = Icons.Rounded.Map,
                accent = HighwayAmber,
                section = ToolHubSection.MONEY_PAYROLL,
                badgeText = data.taxReportSummary.iftaStates.size
                    .takeIf { it > 0 }
                    ?.let { "$it states" },
                onClick = onOpenIftaCalculator,
            ),
            HubToolItem(
                routeKey = "reports",
                title = "Tax & IFTA Reports",
                subtitle = "Quarterly P&L, CSV & PDF",
                icon = Icons.Rounded.Assessment,
                accent = CatPaymentColor,
                section = ToolHubSection.MONEY_PAYROLL,
                onClick = onOpenReports,
            ),

            // Compliance, Fleet & AI
            HubToolItem(
                routeKey = "vault",
                title = "Cab-Card Vault",
                subtitle = "DOT roadside doc photos",
                icon = Icons.Rounded.FolderShared,
                accent = CatPermitsColor,
                section = ToolHubSection.COMPLIANCE_FLEET,
                badgeText = vaultAlerts.takeIf { it > 0 }?.let { "$it alert" },
                badgeUrgent = data.complianceVaultSummary.expiredCount > 0,
                onClick = onOpenCabCardVault,
            ),
            HubToolItem(
                routeKey = "maintenance",
                title = "PM & DOT Service",
                subtitle = "Oil, tires & DOT intervals",
                icon = Icons.Rounded.Build,
                accent = HighwayAmber,
                section = ToolHubSection.COMPLIANCE_FLEET,
                badgeText = maintAlerts.takeIf { it > 0 }?.let { "$it due" },
                badgeUrgent = data.overdueMaintenanceCount > 0,
                onClick = onOpenMaintenance,
            ),
            HubToolItem(
                routeKey = "fleet",
                title = "Fleet & Unit P&L",
                subtitle = "Per-truck profit, CPM & miles",
                icon = Icons.Rounded.LocalShipping,
                accent = CatPaymentColor,
                section = ToolHubSection.MONEY_PAYROLL,
                badgeText = activeTruckCount.takeIf { it > 0 }?.let { "$it rigs" },
                onClick = onOpenFleet,
            ),
            HubToolItem(
                routeKey = "ai_hub",
                title = "AI Fleet Hub",
                subtitle = "Chat, Maps & doc analyzer",
                icon = Icons.Rounded.AutoAwesome,
                accent = CatDispatchColor,
                section = ToolHubSection.COMPLIANCE_FLEET,
                onClick = onOpenAiHub,
            ),
            HubToolItem(
                routeKey = "driver_profile",
                title = "Driver Profile",
                subtitle = "Photo, CDL, MC/DOT & contact",
                icon = Icons.Rounded.Person,
                accent = HighwayAmber,
                section = ToolHubSection.COMPLIANCE_FLEET,
                badgeText = "$profileCompleteness%",
                onClick = onOpenDriverProfile,
            ),
            HubToolItem(
                routeKey = "settings",
                title = "App Settings",
                subtitle = "Day/Night, permissions & defaults",
                icon = Icons.Rounded.Settings,
                accent = CatPermitsColor,
                section = ToolHubSection.COMPLIANCE_FLEET,
                onClick = onOpenSettings,
            ),
        )
    }

    val pinnedTools = remember(allTools, roadModeConfig.pinnedToolRoutes) {
        allTools.filter { it.routeKey in roadModeConfig.pinnedToolRoutes }
    }
    var selectedFilter by rememberSaveable { mutableStateOf(ToolsHubFilter.ALL) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val normalizedSearch = searchQuery.trim().lowercase()
    val searchResults = remember(allTools, normalizedSearch) {
        if (normalizedSearch.isBlank()) {
            emptyList()
        } else {
            allTools.filter { tool ->
                tool.title.lowercase().contains(normalizedSearch) ||
                    tool.subtitle.lowercase().contains(normalizedSearch) ||
                    tool.section.title.lowercase().contains(normalizedSearch)
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("tools_hub_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Compact Road Command & Preset Switcher Card
            item(key = "tools_hub_hero") {
                ToolsHubCommandHero(
                    config = roadModeConfig,
                    isRoadView = isRoadView,
                    isExportingPdf = isExportingPdf,
                    isAuditing = roadAuditState.isLoading,
                    onApplyPreset = onApplyPreset,
                    onOpenCustomize = onOpenCustomizeRoadHome,
                    onExportPdf = onExportRoadBriefPdf,
                    onRunAiAudit = onRunAiRoadAudit,
                )
            }

            // Gemini AI Road Audit Result / Loading / Error Card
            if (roadAuditState.isLoading || roadAuditState.result != null || roadAuditState.errorMessage != null) {
                item(key = "tools_hub_ai_audit") {
                    RoadAuditResultCard(
                        state = roadAuditState,
                        activePreset = roadModeConfig.preset,
                        onApplyRecommendedPreset = onApplyPreset,
                        onDismiss = onClearAiRoadAudit,
                        onRetry = onRunAiRoadAudit,
                    )
                }
            }

            // Instant Quick-Jump Search Bar across all 18 trucking tools
            item(key = "tools_hub_search_bar") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it.take(40) },
                    placeholder = { Text("Jump to tool (IFTA, DVIR, Rate Con, Brokers…)") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.testTag("tools_hub_search_clear"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear tool search",
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tools_hub_search_input"),
                )
            }

            if (normalizedSearch.isNotBlank()) {
                item(key = "tools_hub_search_results") {
                    if (searchResults.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tools_hub_search_empty"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "No tools match \"$searchQuery\"",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedButton(onClick = { searchQuery = "" }) {
                                    Text("Clear")
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "MATCHING TOOLS (${searchResults.size})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            ToolsTwoColumnGrid(
                                items = searchResults,
                                pinnedRoutes = roadModeConfig.pinnedToolRoutes,
                                onTogglePin = onTogglePinTool,
                                tagPrefix = "hub_tool",
                            )
                        }
                    }
                }
            } else {
            // Clean Section Filter Pills
            item(key = "tools_hub_filter_bar") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ToolsHubFilter.entries.forEach { filter ->
                        val isSelected = selectedFilter == filter
                        val labelText = if (filter == ToolsHubFilter.PINNED && pinnedTools.isNotEmpty()) {
                            "${filter.label} (${pinnedTools.size})"
                        } else {
                            filter.label
                        }
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedFilter = filter },
                            label = {
                                Text(
                                    text = labelText,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("tools_filter_${filter.name.lowercase()}"),
                        )
                    }
                }
            }

            // Compact Horizontal Pinned Strip when viewing All (avoids duplicating full cards)
            if (selectedFilter == ToolsHubFilter.ALL && pinnedTools.isNotEmpty()) {
                item(key = "tools_hub_pinned_strip") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Pinned tools",
                            tint = HighwayAmber,
                            modifier = Modifier.size(16.dp),
                        )
                        pinnedTools.forEach { tool ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(onClick = tool.onClick)
                                    .testTag("pinned_tool_${tool.routeKey}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = tool.icon,
                                        contentDescription = null,
                                        tint = tool.accent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = tool.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (selectedFilter == ToolsHubFilter.PINNED) {
                item(key = "tools_hub_pinned_grid") {
                    if (pinnedTools.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Tap the star on any tool to pin it here for quick cab access.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    } else {
                        ToolsTwoColumnGrid(
                            items = pinnedTools,
                            pinnedRoutes = roadModeConfig.pinnedToolRoutes,
                            onTogglePin = onTogglePinTool,
                            tagPrefix = "pinned_tool",
                        )
                    }
                }
            } else {
                val visibleSections = when (selectedFilter) {
                    ToolsHubFilter.ALL -> ToolHubSection.entries
                    ToolsHubFilter.DAILY_CAB -> listOf(ToolHubSection.DAILY_CAB)
                    ToolsHubFilter.MONEY_PAYROLL -> listOf(ToolHubSection.MONEY_PAYROLL)
                    ToolsHubFilter.COMPLIANCE_FLEET -> listOf(ToolHubSection.COMPLIANCE_FLEET)
                    ToolsHubFilter.PINNED -> emptyList()
                }
                visibleSections.forEach { section ->
                    val sectionTools = allTools.filter { it.section == section }
                    item(key = "tools_section_${section.name}") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (selectedFilter == ToolsHubFilter.ALL) {
                                Text(
                                    text = section.title.uppercase(),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            ToolsTwoColumnGrid(
                                items = sectionTools,
                                pinnedRoutes = roadModeConfig.pinnedToolRoutes,
                                onTogglePin = onTogglePinTool,
                                tagPrefix = "hub_tool",
                            )
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun ToolsHubCommandHero(
    config: RoadModeConfig,
    isRoadView: Boolean,
    isExportingPdf: Boolean,
    isAuditing: Boolean,
    onApplyPreset: (RoadModePreset) -> Unit,
    onOpenCustomize: () -> Unit,
    onExportPdf: () -> Unit,
    onRunAiAudit: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = AsphaltDeep,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, AsphaltSlate, RoundedCornerShape(20.dp))
            .testTag("tools_hub_command_hero"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(AsphaltDeep, AsphaltElevated),
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Road Mode Presets",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isRoadView) DieselEmerald.copy(alpha = 0.25f) else HighwayAmber.copy(alpha = 0.22f),
                ) {
                    Text(
                        text = if (isRoadView) "Road Mode" else "Full View",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isRoadView) Color(0xFF6EE7B7) else HighwayAmberBright,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            // One-Tap Cab Presets Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RoadModePreset.entries.forEach { preset ->
                    val active = config.preset == preset
                    FilterChip(
                        selected = active,
                        onClick = { onApplyPreset(preset) },
                        label = {
                            Text(
                                text = preset.label,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color.White.copy(alpha = 0.08f),
                            labelColor = Color(0xFFE2E8F0),
                            selectedContainerColor = HighwayAmber,
                            selectedLabelColor = AsphaltDeep,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = active,
                            borderColor = Color.White.copy(alpha = 0.16f),
                            selectedBorderColor = HighwayAmberBright,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("tools_hub_preset_${preset.name.lowercase()}"),
                    )
                }
            }

            // Road-Ready Actions: Customize Home, PDF Brief, AI Road Audit
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(
                    onClick = onOpenCustomize,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Color.White.copy(alpha = 0.14f),
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .weight(1.05f)
                        .heightIn(min = 48.dp)
                        .testTag("tools_hub_customize_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Customize",
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                FilledTonalButton(
                    onClick = onExportPdf,
                    enabled = !isExportingPdf,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = DieselEmerald.copy(alpha = 0.25f),
                        contentColor = Color(0xFFA7F3D0),
                    ),
                    modifier = Modifier
                        .weight(0.95f)
                        .heightIn(min = 48.dp)
                        .testTag("tools_hub_pdf_button"),
                ) {
                    if (isExportingPdf) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(15.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFFA7F3D0),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.tools_hub_pdf_brief),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Button(
                    onClick = onRunAiAudit,
                    enabled = !isAuditing,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HighwayAmber,
                        contentColor = AsphaltDeep,
                    ),
                    modifier = Modifier
                        .weight(1.05f)
                        .heightIn(min = 48.dp)
                        .testTag("tools_hub_ai_audit_button"),
                ) {
                    if (isAuditing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(15.dp),
                            strokeWidth = 2.dp,
                            color = AsphaltDeep,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "AI Audit",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun RoadAuditResultCard(
    state: RoadAuditUiState,
    activePreset: RoadModePreset,
    onApplyRecommendedPreset: (RoadModePreset) -> Unit,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tools_hub_ai_audit_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (state.isLoading) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.2.dp)
                    Text(
                        text = "Auditing your Road Mode setup, CPM & alerts with Gemini…",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                }
            } else if (state.errorMessage != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                    )
                    Text(
                        text = state.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(onClick = onRetry) { Text("Retry") }
                }
            } else if (state.result != null) {
                val audit: RoadModeAiAuditResult = state.result
                val recommendedPreset = RoadModePreset.fromRaw(audit.recommendedPresetName)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = DieselEmerald.copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = "${audit.readinessBadge} · ${audit.readinessScore}/100",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = DieselEmerald,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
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

                Text(
                    text = audit.headlineSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )

                if (audit.workflowTips.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "ROAD WORKFLOW TIPS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = DieselEmerald,
                        )
                        audit.workflowTips.forEach { tip ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = DieselEmerald,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(15.dp),
                                )
                                Text(
                                    text = tip,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                if (audit.priorityAlerts.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "PRIORITY AUDIT CHECKS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = HighwayAmber,
                        )
                        audit.priorityAlerts.forEach { alert ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = HighwayAmber,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(15.dp),
                                )
                                Text(
                                    text = alert,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Next Best Action: ${audit.nextBestAction}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp),
                    )
                }

                AnimatedVisibility(visible = recommendedPreset != activePreset) {
                    OutlinedButton(
                        onClick = { onApplyRecommendedPreset(recommendedPreset) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("tools_hub_apply_recommended_preset"),
                    ) {
                        Text("Apply Recommended Preset: ${recommendedPreset.label}")
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolsTwoColumnGrid(
    items: List<HubToolItem>,
    pinnedRoutes: Set<String>,
    onTogglePin: (String) -> Unit,
    tagPrefix: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                pair.forEach { tool ->
                    val isPinned = tool.routeKey in pinnedRoutes
                    HubToolCard(
                        tool = tool,
                        isPinned = isPinned,
                        onTogglePin = { onTogglePin(tool.routeKey) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("${tagPrefix}_${tool.routeKey}"),
                    )
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun HubToolCard(
    tool: HubToolItem,
    isPinned: Boolean,
    onTogglePin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = tool.onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(tool.accent.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = tool.icon,
                        contentDescription = null,
                        tint = tool.accent,
                        modifier = Modifier.size(20.dp),
                    )
                }

                IconButton(
                    onClick = onTogglePin,
                    modifier = Modifier.testTag("pin_tool_${tool.routeKey}"),
                ) {
                    Icon(
                        imageVector = if (isPinned) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = stringResource(R.string.cd_pin_tool),
                        tint = if (isPinned) HighwayAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = tool.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = tool.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (tool.badgeText != null) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (tool.badgeUrgent) {
                        CrimsonAlert.copy(alpha = 0.14f)
                    } else {
                        tool.accent.copy(alpha = 0.14f)
                    },
                ) {
                    Text(
                        text = tool.badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (tool.badgeUrgent) CrimsonAlert else tool.accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        }
    }
}
