package com.example.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiChatRole
import com.example.ai.AiHubTab
import com.example.data.AccessorialDockTab
import com.example.data.DetentionTimerState
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.LedgerPeriodMode
import com.example.data.RecurringBill
import com.example.data.RoadHomeWidget
import com.example.data.RoadModeConfig
import com.example.data.RoadQuickAction
import com.example.data.formatCurrency
import com.example.data.formatMonthLabel
import com.example.data.formatOrdinalDay
import com.example.data.formatPercent
import com.example.data.formatSignedCurrency
import com.example.ui.components.EmptyLedgerBanner
import com.example.ui.components.ExpenseListCard
import com.example.ui.components.FormulaBreakdownDialog
import com.example.ui.components.FormulaBreakdownSpec
import com.example.ui.components.FormulaInputRow
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.MonthlyTrendChart
import com.example.ui.components.PeriodScopeHeaderLabel
import com.example.ui.components.SectionHeader
import com.example.ui.components.SegmentedCategoryBar
import com.example.ui.components.TruckFilterRow
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.AsphaltElevated
import com.example.ui.theme.AsphaltSlate
import com.example.ui.theme.CatDispatchColor
import com.example.ui.theme.CatPermitsColor
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonAlertDark
import com.example.ui.theme.DieselEmerald
import com.example.ui.theme.DieselEmeraldDark
import com.example.ui.theme.HighwayAmber
import com.example.ui.theme.HighwayAmberBright
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.FleetUiData
import java.util.Locale

@Composable
fun OverviewScreen(
    data: FleetUiData,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onToggleAllTime: () -> Unit,
    onSelectTruckFilter: (String?) -> Unit,
    onQuickAddCategory: (ExpenseCategory) -> Unit,
    onExpenseClick: (Expense) -> Unit,
    onCaptureReceiptClick: (Expense) -> Unit,
    onViewReceiptClick: (Expense) -> Unit,
    onLogBillPaid: (RecurringBill) -> Unit,
    onOpenAllExpenses: () -> Unit,
    onOpenEarnings: () -> Unit,
    onOpenBills: () -> Unit,
    onOpenFleet: () -> Unit,
    onOpenFuelCalculator: () -> Unit = {},
    onOpenReports: () -> Unit = {},
    onOpenLoadQuote: () -> Unit = {},
    onOpenCostCalculator: () -> Unit = onOpenLoadQuote,
    onOpenMaintenance: () -> Unit = {},
    onOpenReserves: () -> Unit = {},
    onOpenBrokers: () -> Unit = {},
    onOpenCabCardVault: () -> Unit = {},
    onOpenDvir: () -> Unit = {},
    onSelectPeriodMode: (LedgerPeriodMode) -> Unit = {},
    isRoadView: Boolean = false,
    onToggleRoadView: (Boolean) -> Unit = {},
    roadModeConfig: RoadModeConfig = RoadModeConfig(),
    onRoadQuickAction: (RoadQuickAction) -> Unit = {},
    onOpenToolsHub: () -> Unit = {},
    onOpenCustomizeRoadMode: () -> Unit = {},
    onOpenAddExpense: () -> Unit,
    onOpenAddEarning: () -> Unit,
    onOpenAddTruck: () -> Unit,
    onOpenAiHub: (AiHubTab, AiChatRole?) -> Unit,
    detentionTimerState: DetentionTimerState = DetentionTimerState(),
    onOpenExpressFuel: () -> Unit = { onQuickAddCategory(ExpenseCategory.FUEL) },
    onOpenAccessorialsDock: (AccessorialDockTab) -> Unit = {},
    onToggleDetentionClock: () -> Unit = {},
) {
    val visibleRoadWidgets = roadModeConfig.effectiveWidgets
    var showDeepAnalytics by rememberSaveable { mutableStateOf(false) }
    var activeFormulaSpec by remember { mutableStateOf<FormulaBreakdownSpec?>(null) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Live Detention Clock banner pinned at very top whenever a dock session is active
            if (detentionTimerState.hasActiveSession) {
                item(key = "overview_active_detention_banner") {
                    ActiveDetentionLiveBanner(
                        timerState = detentionTimerState,
                        onOpenDetention = { onOpenAccessorialsDock(AccessorialDockTab.DETENTION) },
                        onTogglePauseResume = onToggleDetentionClock,
                    )
                }
            }

            // In Road Mode, Quick-Launch Dock stays first for cab ergonomics
            if (isRoadView) {
                item(key = "overview_road_launch_banner") {
                    OverviewRoadLaunchBanner(
                        config = roadModeConfig,
                        isRoadView = true,
                        onToggleRoadView = onToggleRoadView,
                        onQuickActionClick = onRoadQuickAction,
                        onOpenToolsHub = onOpenToolsHub,
                        onOpenCustomize = onOpenCustomizeRoadMode,
                    )
                }
            }

            // Compact single-row Period selector
            item(key = "month_selector") {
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

            // Fleet truck filter chips (only shown when managing 2+ trucks or actively filtered)
            if (data.trucks.size > 1 || data.selectedTruckId != null) {
                item(key = "truck_filter") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        TruckFilterRow(
                            trucks = data.trucks,
                            selectedTruckId = data.selectedTruckId,
                            onSelectTruck = onSelectTruckFilter,
                        )
                        val activeTruckSummaries = remember(data.truckSummaries) {
                            data.truckSummaries.filter { !it.truck.archived }
                        }
                        val topUnit = remember(activeTruckSummaries) {
                            activeTruckSummaries.maxByOrNull { it.periodNetProfitCents }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenFleet)
                                .testTag("overview_open_fleet_pnl_button"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Fleet & Per-Unit P&L (${activeTruckSummaries.size} rigs)",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (topUnit != null) {
                                        val cpmStr = topUnit.periodCostPerMile?.let {
                                            String.format(Locale.US, " · $%.2f/mi", it)
                                        }.orEmpty()
                                        Text(
                                            text = "Top: ${topUnit.truck.name} (${formatSignedCurrency(topUnit.periodNetProfitCents)}$cpmStr)",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Compare",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = "Open Fleet and Per-Unit P&L",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Hero Asphalt KPI Spend & Profit Card
            if (!isRoadView || RoadHomeWidget.HERO_KPI in visibleRoadWidgets) {
                item(key = "hero_kpi") {
                    FleetHeroKpiCard(
                        data = data,
                        onOpenEarnings = onOpenEarnings,
                        onOpenAddEarning = onOpenAddEarning,
                        onOpenReports = onOpenReports,
                        onShowMath = { activeFormulaSpec = buildOverviewNetFormulaSpec(data) },
                    )
                }
            }

            // Cab Quick-Capture: 1-tap Fuel Stop OCR + Detention Clock / Layover / Lumper
            item(key = "overview_cab_quick_capture") {
                CabQuickCaptureStrip(
                    detentionTimerState = detentionTimerState,
                    onOpenExpressFuel = onOpenExpressFuel,
                    onOpenAccessorials = onOpenAccessorialsDock,
                )
            }

            // Compact Quick-Launch strip below the Hero card in standard Overview
            if (!isRoadView) {
                item(key = "overview_road_launch_banner") {
                    OverviewRoadLaunchBanner(
                        config = roadModeConfig,
                        isRoadView = false,
                        onToggleRoadView = onToggleRoadView,
                        onQuickActionClick = onRoadQuickAction,
                        onOpenToolsHub = onOpenToolsHub,
                        onOpenCustomize = onOpenCustomizeRoadMode,
                    )
                }
            }

            // Proactive Needs Attention strip (surfaces only active issues/deadlines)
            if (!isRoadView || RoadHomeWidget.NEEDS_ATTENTION in visibleRoadWidgets) {
                item(key = "overview_needs_attention") {
                    NeedsAttentionStrip(
                        data = data,
                        onOpenBills = onOpenBills,
                        onOpenEarnings = onOpenEarnings,
                        onOpenExpenses = onOpenAllExpenses,
                        onOpenReports = onOpenReports,
                        onOpenMaintenance = onOpenMaintenance,
                        onOpenBrokers = onOpenBrokers,
                        onOpenCabCardVault = onOpenCabCardVault,
                        onOpenDvir = onOpenDvir,
                        onOpenAddTruck = onOpenAddTruck,
                    )
                }
            }

            // Upcoming Monthly Bills due alert card (if any unpaid bills exist)
            if (data.unpaidBillsThisMonth.isNotEmpty() && (!isRoadView || RoadHomeWidget.UPCOMING_BILLS in visibleRoadWidgets)) {
                item(key = "upcoming_bills") {
                    UpcomingBillsAlertCard(
                        unpaidBills = data.unpaidBillsThisMonth,
                        unpaidTotalCents = data.unpaidBillsTotalCents,
                        onLogBillPaid = onLogBillPaid,
                        onViewAllBills = onOpenBills,
                    )
                }
            }

            if (isRoadView) {
                // Road Mode respects user's chosen individual widgets
                if (RoadHomeWidget.CPM_SUMMARY in visibleRoadWidgets) {
                    item(key = "overview_cpm_summary") {
                        BreakEvenCpmDashboardCard(
                            profile = data.costPerMileProfile,
                            onOpenLoadQuote = onOpenLoadQuote,
                            onOpenCostCalculator = onOpenCostCalculator,
                        )
                    }
                }
                if (RoadHomeWidget.RESERVES_GOAL in visibleRoadWidgets) {
                    item(key = "overview_reserves_goal") {
                        ReservesGoalOverviewCard(
                            data = data,
                            onOpenReserves = onOpenReserves,
                        )
                    }
                }
                if (RoadHomeWidget.BROKERS_AGING in visibleRoadWidgets) {
                    item(key = "overview_brokers_receivables") {
                        BrokerReceivablesOverviewCard(
                            data = data,
                            onOpenBrokers = onOpenBrokers,
                        )
                    }
                }
                if (RoadHomeWidget.CAB_CARD_VAULT in visibleRoadWidgets) {
                    item(key = "overview_cab_card_vault") {
                        ComplianceVaultOverviewCard(
                            data = data,
                            onOpenCabCardVault = onOpenCabCardVault,
                        )
                    }
                }
            } else {
                // Clean 2x2 Snapshot Grid replacing 4 towering cards
                item(key = "overview_module_snapshot_grid") {
                    OverviewModuleSnapshotGrid(
                        data = data,
                        onOpenLoadQuote = onOpenLoadQuote,
                        onOpenReserves = onOpenReserves,
                        onOpenBrokers = onOpenBrokers,
                        onOpenCabCardVault = onOpenCabCardVault,
                    )
                }
            }

            // Empty state OR Recent Expenses + Collapsible Deep Analytics
            if (data.expenses.isEmpty()) {
                item(key = "empty_overview") {
                    EmptyLedgerBanner(
                        title = "Start Your Truck Ledger",
                        subtitle = "Log diesel fill-ups, monthly truck payments, shop repairs, tires, tolls, or insurance. Everything syncs safely to your account.",
                        buttonLabel = "Log First Expense",
                        onActionClick = onOpenAddExpense,
                        buttonTestTag = "empty_overview_log_button",
                    )
                }
            } else {
                // Recent Expenses
                if (!isRoadView || RoadHomeWidget.RECENT_EXPENSES in visibleRoadWidgets) {
                    item(key = "recent_header") {
                        SectionHeader(
                            title = "Recent Expenses",
                            actionLabel = "See All",
                            onActionClick = onOpenAllExpenses,
                        )
                    }
                }

                val recent = if (!isRoadView || RoadHomeWidget.RECENT_EXPENSES in visibleRoadWidgets) {
                    data.filteredExpenses.take(if (isRoadView) 3 else 4)
                } else {
                    emptyList()
                }
                if (recent.isEmpty() && (!isRoadView || RoadHomeWidget.RECENT_EXPENSES in visibleRoadWidgets)) {
                    item(key = "no_period_expenses") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(12.dp),
                                ),
                        ) {
                            Text(
                                text = "No expenses logged for ${
                                    data.periodDisplayLabel.ifBlank {
                                        data.selectedMonthKey?.let { formatMonthLabel(it) } ?: "this filter"
                                    }
                                }.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                } else {
                    items(recent, key = { it.id }) { expense ->
                        ExpenseListCard(
                            expense = expense,
                            onClick = { onExpenseClick(expense) },
                            onCaptureReceiptClick = { onCaptureReceiptClick(expense) },
                            onViewReceiptClick = { onViewReceiptClick(expense) },
                        )
                    }
                }

                // Collapsible Deep Analytics Drawer (keeps home calm while charts/fuel remain 1 tap away)
                if (!isRoadView) {
                    item(key = "overview_deep_analytics_toggle") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(12.dp),
                                )
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showDeepAnalytics = !showDeepAnalytics }
                                .testTag("overview_toggle_deep_analytics"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Assessment,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = if (showDeepAnalytics) {
                                            "Hide Charts, Fuel & Fleet Details"
                                        } else {
                                            "Charts, Fuel & Fleet Details"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Icon(
                                    imageVector = if (showDeepAnalytics) {
                                        Icons.Rounded.ExpandLess
                                    } else {
                                        Icons.Rounded.ExpandMore
                                    },
                                    contentDescription = if (showDeepAnalytics) "Collapse analytics" else "Expand analytics",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    if (showDeepAnalytics) {
                        item(key = "monthly_trend") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 1.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant,
                                        RoundedCornerShape(12.dp),
                                    ),
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    SectionHeader(title = "6-Month Revenue vs. Expenses")
                                    Spacer(Modifier.height(12.dp))
                                    MonthlyTrendChart(
                                        points = data.sixMonthTrend,
                                        activeMonthKey = data.activeMonthKey,
                                    )
                                }
                            }
                        }

                        item(key = "category_breakdown") {
                            CategoryBreakdownCard(data = data)
                        }

                        item(key = "overview_health_gauges") {
                            FleetHealthGaugesCard(
                                data = data,
                                onOpenEarnings = onOpenEarnings,
                                onOpenReports = onOpenReports,
                                onOpenBills = onOpenBills,
                            )
                        }

                        item(key = "fuel_consumption_metrics") {
                            FuelConsumptionDashboardCard(
                                data = data,
                                onLogFuelClick = onOpenExpressFuel,
                                onOpenFuelCalculator = onOpenFuelCalculator,
                            )
                        }

                        item(key = "active_truck_statistics") {
                            ActiveFleetStatsDashboardCard(
                                data = data,
                                onSelectTruckFilter = onSelectTruckFilter,
                                onOpenFleet = onOpenFleet,
                                onAddTruck = onOpenAddTruck,
                            )
                        }
                    }
                }
            }

            if (isRoadView) {
                item(key = "road_view_expand_footer") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(12.dp),
                            )
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onToggleRoadView(false) }
                            .testTag("overview_expand_full_analytics"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Show Full Analytics & Charts",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "Health gauges, 6-month Revenue vs. Expenses, Fuel & AI Hub",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Switch to Full Analytics",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    activeFormulaSpec?.let { spec ->
        FormulaBreakdownDialog(
            spec = spec,
            onDismiss = { activeFormulaSpec = null },
        )
    }
}

private fun buildOverviewNetFormulaSpec(data: FleetUiData): FormulaBreakdownSpec {
    val periodLabel = data.periodDisplayLabel.ifBlank { "Selected Period" }
    val truckScope = data.selectedTruckId?.let { id ->
        data.trucks.firstOrNull { it.id == id }?.name ?: "Selected Unit"
    } ?: "All Fleet Units"
    val marginStr = data.profitMarginPercent?.let {
        String.format(Locale.US, "%.1f%% net margin", it)
    } ?: "No take-home revenue yet"

    return FormulaBreakdownSpec(
        title = "How Your Net Profit Is Calculated",
        subtitle = "$periodLabel · $truckScope",
        resultLabel = "Period Net Profit ($marginStr)",
        resultValue = formatSignedCurrency(data.periodNetProfitCents),
        isPositive = data.periodNetProfitCents >= 0L,
        formulaExpression = "Driver Take-Home (${formatCurrency(data.periodDriverTakeHomeCents)}) − Period Expenses (${formatCurrency(data.periodTotalCents)})",
        inputs = buildList {
            add(
                FormulaInputRow(
                    label = "Gross Load Revenue",
                    value = formatCurrency(data.periodEarningsCents),
                    detail = "${data.periodEarnings.size} load/income record${if (data.periodEarnings.size == 1) "" else "s"} in period",
                )
            )
            if (data.periodCarrierShareCents > 0L) {
                add(
                    FormulaInputRow(
                        label = "Carrier / Dispatch Share",
                        value = "-${formatCurrency(data.periodCarrierShareCents)}",
                        detail = "Deducted by load split %",
                        isDeduction = true,
                    )
                )
            }
            add(
                FormulaInputRow(
                    label = "Driver Take-Home",
                    value = formatCurrency(data.periodDriverTakeHomeCents),
                    detail = data.periodAvgDriverPercent?.let { "${formatPercent(it)} average driver split" },
                )
            )
            add(
                FormulaInputRow(
                    label = "Fixed / Recurring Expenses",
                    value = "-${formatCurrency(data.fixedSpendCents)}",
                    detail = "Truck notes, insurance, permits, ELD",
                    isDeduction = true,
                )
            )
            add(
                FormulaInputRow(
                    label = "Operating Expenses",
                    value = "-${formatCurrency(data.operatingSpendCents)}",
                    detail = "Fuel, repairs, tires, tolls & variable spend",
                    isDeduction = true,
                )
            )
            add(
                FormulaInputRow(
                    label = "Total Period Expenses",
                    value = "-${formatCurrency(data.periodTotalCents)}",
                    detail = "${data.periodExpenses.size} expense${if (data.periodExpenses.size == 1) "" else "s"} logged",
                    isDeduction = true,
                )
            )
        },
        note = "Every dollar and cent comes directly from your logged loads and expenses in $periodLabel — never rounded to whole dollars.",
    )
}

@Composable
private fun FleetHeroKpiCard(
    data: FleetUiData,
    onOpenEarnings: () -> Unit,
    onOpenAddEarning: () -> Unit,
    onOpenReports: () -> Unit,
    onShowMath: () -> Unit,
) {
    val fixedRatio = if (data.periodTotalCents > 0L) {
        (data.fixedSpendCents.toFloat() / data.periodTotalCents.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val hasEarnings = data.periodEarningsCents > 0L
    val netProfit = data.periodNetProfitCents
    val netColor = when {
        netProfit < 0L -> CrimsonAlertDark
        netProfit > 0L -> DieselEmeraldDark
        else -> Color(0xFFD5DFEA)
    }
    val splitLabel = data.periodAvgDriverPercent?.let { " · ${formatPercent(it)} SPLIT" }.orEmpty()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(AsphaltDeep, AsphaltSlate, AsphaltElevated)
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
            .padding(16.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Title-case month title + Math pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PeriodScopeHeaderLabel(
                    periodMode = data.periodMode,
                    activeMonthKey = data.activeMonthKey,
                    accentColor = Color(0xFFB4C3D4),
                    modifier = Modifier.weight(1f, fill = false),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = HighwayAmberBright.copy(alpha = 0.16f),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onShowMath)
                            .testTag("overview_hero_show_math_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Calculate,
                                contentDescription = "View net profit math breakdown",
                                tint = HighwayAmberBright,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "Math",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = HighwayAmberBright,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White.copy(alpha = 0.08f),
                    ) {
                        Text(
                            text = "${data.periodExpenses.size} items",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = Color(0xFFD5DFEA),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Single Hero Stat: Driver Take-Home (30sp bold, tabular numerals)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = if (hasEarnings) onOpenEarnings else onOpenAddEarning)
                    .testTag("overview_earnings_strip"),
            ) {
                Text(
                    text = "DRIVER TAKE-HOME$splitLabel",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        letterSpacing = 0.9.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = Color(0xFF9EB0C5),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = formatCurrency(data.periodDriverTakeHomeCents),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 30.sp,
                            lineHeight = 36.sp,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("hero_driver_take_home"),
                    )
                    data.monthOverMonthChangePercent?.let { delta ->
                        MonthDeltaBadge(changePercent = delta)
                    }
                }
                Spacer(Modifier.height(6.dp))
                if (hasEarnings) {
                    val marginSuffix = data.profitMarginPercent?.let {
                        String.format(Locale.US, " (%.1f%%)", it)
                    }.orEmpty()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TrendingUp,
                            contentDescription = null,
                            tint = netColor,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = Color(0xFFB4C3D4), fontWeight = FontWeight.Medium)) {
                                    append("Net ")
                                }
                                withStyle(SpanStyle(color = netColor, fontWeight = FontWeight.Bold)) {
                                    append("${formatSignedCurrency(netProfit)}$marginSuffix")
                                }
                            },
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = MonoFontFamily,
                                fontFeatureSettings = "tnum",
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("overview_net_profit_text"),
                        )
                    }
                } else {
                    Text(
                        text = "Tap to log loads & driver take-home %",
                        style = MaterialTheme.typography.labelMedium,
                        color = DieselEmeraldDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Secondary KPI Row: Small-caps labels over smaller tabular figures
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HeroSecondaryStat(
                    label = "EXPENSES",
                    value = formatCurrency(data.periodTotalCents),
                    valueColor = Color.White,
                    testTag = "hero_total_spend",
                    modifier = Modifier.weight(1f),
                )
                HeroSecondaryStat(
                    label = "GROSS LOADS",
                    value = formatCurrency(data.periodEarningsCents),
                    valueColor = DieselEmeraldDark,
                    modifier = Modifier.weight(1f),
                )
                HeroSecondaryStat(
                    label = "DEDUCTIBLE",
                    value = formatCurrency(data.taxDeductibleCents),
                    valueColor = Color(0xFFD5DFEA),
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(12.dp))

            // Fixed vs Operating progress split bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "FIXED · ${formatCurrency(data.fixedSpendCents)}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        letterSpacing = 0.5.sp,
                        fontFeatureSettings = "tnum",
                    ),
                    color = Color(0xFFB4C3D4),
                )
                Text(
                    text = "OPERATING · ${formatCurrency(data.operatingSpendCents)}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        letterSpacing = 0.5.sp,
                        fontFeatureSettings = "tnum",
                    ),
                    color = Color(0xFFB4C3D4),
                )
            }
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.14f)),
            ) {
                if (data.periodTotalCents > 0L) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fixedRatio.coerceAtLeast(0.03f))
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(DieselEmeraldDark),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Compact footer telemetry strip (1-Tap Tax & IFTA Reports link)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .clickable(onClick = onOpenReports)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("overview_open_reports_strip"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Assessment,
                        contentDescription = null,
                        tint = HighwayAmberBright,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Tax, Schedule C & IFTA Reports",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFE2E8F0),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Open Tax, IFTA and P&L Reports",
                    tint = HighwayAmberBright,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun HeroSecondaryStat(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
    testTag: String? = null,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.5.sp,
                letterSpacing = 0.7.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = Color(0xFF9EB0C5),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
            ),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier,
        )
    }
}

@Composable
private fun UpcomingBillsAlertCard(
    unpaidBills: List<RecurringBill>,
    unpaidTotalCents: Long,
    onLogBillPaid: (RecurringBill) -> Unit,
    onViewAllBills: () -> Unit,
) {
    val nextBill = unpaidBills.first()
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                WarningAmber.copy(alpha = 0.45f),
                RoundedCornerShape(12.dp),
            ),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = WarningAmber,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${unpaidBills.size} Monthly Bill${if (unpaidBills.size == 1) "" else "s"} Due",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Text(
                    text = formatCurrency(unpaidTotalCents),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = WarningAmber,
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = nextBill.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Due ${formatOrdinalDay(nextBill.dueDayOfMonth)} · ${nextBill.truckName} · ${formatCurrency(nextBill.amountCents)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { onLogBillPaid(nextBill) },
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("overview_pay_bill_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Log Paid", style = MaterialTheme.typography.labelMedium)
                }
            }
            if (unpaidBills.size > 1) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "View all ${unpaidBills.size} unpaid bills →",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onViewAllBills)
                        .padding(vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun CategoryBreakdownCard(data: FleetUiData) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            SectionHeader(title = "Spending by Category")
            Spacer(Modifier.height(12.dp))
            SegmentedCategoryBar(breakdown = data.categoryBreakdown)
            Spacer(Modifier.height(14.dp))

            if (data.categoryBreakdown.isEmpty()) {
                Text(
                    text = "No expenses in this period yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    data.categoryBreakdown.take(6).forEach { item ->
                        val pct = (item.shareFraction * 100f).toInt()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(item.category.accentColor),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = item.category.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "$pct%",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = formatCurrency(item.totalCents),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewModuleSnapshotGrid(
    data: FleetUiData,
    onOpenLoadQuote: () -> Unit,
    onOpenReserves: () -> Unit,
    onOpenBrokers: () -> Unit,
    onOpenCabCardVault: () -> Unit,
) {
    val cpmProfile = data.costPerMileProfile
    val cpmValue = if (cpmProfile.breakEvenCpm > 0.0) {
        String.format(Locale.US, "$%.2f/mi", cpmProfile.breakEvenCpm)
    } else {
        "Set rate"
    }
    val cpmSubtitle = cpmProfile.liveAvgTakeHomeRpm?.let {
        "Avg ${String.format(Locale.US, "$%.2f/mi", it)}"
    } ?: "Quote loads"

    val reserves = data.profitReservesSummary
    val reservesValue = formatCurrency(reserves.totalSavedReservesCents)
    val goalPct = (reserves.weeklyGoalProgressFraction * 100f).toInt().coerceIn(0, 999)
    val reservesSubtitle = "Weekly goal $goalPct%"

    val brokers = data.brokerLaneSummary
    val brokersValue = if (brokers.totalPendingReceivablesCents > 0L) {
        formatCurrency(brokers.totalPendingReceivablesCents)
    } else {
        "All Paid"
    }
    val brokersSubtitle = when {
        brokers.overdueInvoiceCount > 0 -> "${brokers.overdueInvoiceCount} overdue"
        brokers.pendingInvoiceCount > 0 -> "${brokers.pendingInvoiceCount} pending"
        else -> "No unpaid loads"
    }
    val brokersAccent = if (brokers.overdueInvoiceCount > 0) CrimsonAlert else CatDispatchColor

    val vault = data.complianceVaultSummary
    val vaultValue = if (vault.totalCount > 0) "${vault.totalCount} docs" else "Add docs"
    val vaultSubtitle = when {
        vault.expiredCount > 0 -> "${vault.expiredCount} expired"
        vault.expiringSoonCount > 0 -> "${vault.expiringSoonCount} expiring"
        vault.totalCount > 0 -> "DOT compliant"
        else -> "IFTA, ELD, reg"
    }
    val vaultAccent = when {
        vault.expiredCount > 0 -> CrimsonAlert
        vault.expiringSoonCount > 0 -> WarningAmber
        else -> CatPermitsColor
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OverviewSnapshotTile(
                title = "BREAK-EVEN CPM",
                value = cpmValue,
                subtitle = cpmSubtitle,
                icon = Icons.Rounded.Calculate,
                accentColor = CatDispatchColor,
                onClick = onOpenLoadQuote,
                testTag = "overview_snap_cpm",
                modifier = Modifier.weight(1f),
                bottomContent = if (cpmProfile.breakEvenCpm > 0.0) {
                    {
                        CpmSplitStackedBar(
                            profile = cpmProfile,
                            compact = true,
                        )
                    }
                } else {
                    null
                },
            )
            OverviewSnapshotTile(
                title = "RESERVES & GOAL",
                value = reservesValue,
                subtitle = reservesSubtitle,
                icon = Icons.Rounded.Savings,
                accentColor = DieselEmerald,
                onClick = onOpenReserves,
                testTag = "overview_snap_reserves",
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OverviewSnapshotTile(
                title = "BROKERS & AR",
                value = brokersValue,
                subtitle = brokersSubtitle,
                icon = Icons.Rounded.BusinessCenter,
                accentColor = brokersAccent,
                onClick = onOpenBrokers,
                testTag = "overview_snap_brokers",
                modifier = Modifier.weight(1f),
            )
            OverviewSnapshotTile(
                title = "CAB-CARD VAULT",
                value = vaultValue,
                subtitle = vaultSubtitle,
                icon = Icons.Rounded.FolderShared,
                accentColor = vaultAccent,
                onClick = onOpenCabCardVault,
                testTag = "overview_snap_vault",
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun OverviewSnapshotTile(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    bottomContent: (@Composable () -> Unit)? = null,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
            .heightIn(min = 96.dp)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        letterSpacing = 0.6.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (bottomContent != null) {
                bottomContent()
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = accentColor,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

