package com.example.ui.dashboard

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.ManageSearch
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.AiChatRole
import com.example.ai.AiHubTab
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.RecurringBill
import com.example.data.formatCurrency
import com.example.data.formatMonthLabel
import com.example.data.formatOrdinalDay
import com.example.data.formatPercent
import com.example.data.formatSignedCurrency
import com.example.ui.components.EmptyLedgerBanner
import com.example.ui.components.ExpenseListCard
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.MonthlyTrendChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.SegmentedCategoryBar
import com.example.ui.components.TruckFilterRow
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.AsphaltElevated
import com.example.ui.theme.AsphaltSlate
import com.example.ui.theme.CrimsonAlertDark
import com.example.ui.theme.DieselEmerald
import com.example.ui.theme.DieselEmeraldDark
import com.example.ui.theme.HighwayAmberBright
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.FleetUiData
import java.util.Locale

private val QUICK_ADD_CATEGORIES = listOf(
    ExpenseCategory.FUEL,
    ExpenseCategory.MONTHLY_PAYMENT,
    ExpenseCategory.REPAIRS,
    ExpenseCategory.MAINTENANCE,
    ExpenseCategory.TIRES,
    ExpenseCategory.TOLLS_SCALES,
    ExpenseCategory.INSURANCE,
    ExpenseCategory.PARKING_LUMPER,
)

@Composable
fun OverviewScreen(
    data: FleetUiData,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onToggleAllTime: () -> Unit,
    onSelectTruckFilter: (String?) -> Unit,
    onQuickAddCategory: (ExpenseCategory) -> Unit,
    onExpenseClick: (Expense) -> Unit,
    onLogBillPaid: (RecurringBill) -> Unit,
    onOpenAllExpenses: () -> Unit,
    onOpenEarnings: () -> Unit,
    onOpenBills: () -> Unit,
    onOpenAddExpense: () -> Unit,
    onOpenAddEarning: () -> Unit,
    onOpenAiHub: (AiHubTab, AiChatRole?) -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Month selector + All Time toggle
            item(key = "month_selector") {
                MonthSelectorBar(
                    selectedMonthKey = data.selectedMonthKey,
                    activeMonthKey = data.activeMonthKey,
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth,
                    onToggleAllTime = onToggleAllTime,
                )
            }

            // Fleet truck filter chips
            if (data.trucks.isNotEmpty()) {
                item(key = "truck_filter") {
                    TruckFilterRow(
                        trucks = data.trucks,
                        selectedTruckId = data.selectedTruckId,
                        onSelectTruck = onSelectTruckFilter,
                    )
                }
            }

            // Hero Asphalt KPI Spend & Profit Card
            item(key = "hero_kpi") {
                FleetHeroKpiCard(
                    data = data,
                    onOpenEarnings = onOpenEarnings,
                    onOpenAddEarning = onOpenAddEarning,
                )
            }

            // Quick-Log Category Shortcuts
            item(key = "quick_log") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = "Quick Log Expense")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        QUICK_ADD_CATEGORIES.forEach { category ->
                            QuickCategoryShortcutChip(
                                category = category,
                                onClick = { onQuickAddCategory(category) },
                            )
                        }
                    }
                }
            }

            // Gemini RigLedger AI Hub Card (Chat + Search + Maps + Docs + Smart Search)
            item(key = "ai_advisor_banner") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                            RoundedCornerShape(18.dp),
                        )
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onOpenAiHub(AiHubTab.CHAT, AiChatRole.FLEET_ADVISOR) }
                        .testTag("overview_ai_advisor_card"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "RigLedger AI Hub",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "AI Chat with Search & Maps, PDF/DOCX/XLSX Analyzer & Smart Ledger Search",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Open RigLedger AI Hub",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AssistChip(
                                onClick = { onOpenAiHub(AiHubTab.CHAT, AiChatRole.FLEET_ADVISOR) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Forum, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text("AI Chat") },
                                modifier = Modifier.testTag("overview_ai_shortcut_chat"),
                            )
                            AssistChip(
                                onClick = { onOpenAiHub(AiHubTab.CHAT, AiChatRole.ROUTE_AND_STOPS) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text("Stops & Maps") },
                                modifier = Modifier.testTag("overview_ai_shortcut_maps"),
                            )
                            AssistChip(
                                onClick = { onOpenAiHub(AiHubTab.DOCS, null) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text("Analyze Docs") },
                                modifier = Modifier.testTag("overview_ai_shortcut_docs"),
                            )
                            AssistChip(
                                onClick = { onOpenAiHub(AiHubTab.SMART_SEARCH, null) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.ManageSearch, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text("Smart Search") },
                                modifier = Modifier.testTag("overview_ai_shortcut_search"),
                            )
                        }
                    }
                }
            }

            // Upcoming Monthly Bills due alert card (if any unpaid bills exist)
            if (data.unpaidBillsThisMonth.isNotEmpty()) {
                item(key = "upcoming_bills") {
                    UpcomingBillsAlertCard(
                        unpaidBills = data.unpaidBillsThisMonth,
                        unpaidTotalCents = data.unpaidBillsTotalCents,
                        onLogBillPaid = onLogBillPaid,
                        onViewAllBills = onOpenBills,
                    )
                }
            }

            // Empty state OR Charts & Recent Ledger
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
                // Category Spend Breakdown
                item(key = "category_breakdown") {
                    CategoryBreakdownCard(data = data)
                }

                // 6-Month Spend Trend
                item(key = "monthly_trend") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(20.dp),
                            ),
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            SectionHeader(title = "6-Month Spend Trend")
                            Spacer(Modifier.height(12.dp))
                            MonthlyTrendChart(
                                points = data.sixMonthTrend,
                                activeMonthKey = data.activeMonthKey,
                            )
                        }
                    }
                }

                // Recent Expenses
                item(key = "recent_header") {
                    SectionHeader(
                        title = "Recent Expenses",
                        actionLabel = "See All",
                        onActionClick = onOpenAllExpenses,
                    )
                }

                val recent = data.filteredExpenses.take(6)
                if (recent.isEmpty()) {
                    item(key = "no_period_expenses") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(16.dp),
                                ),
                        ) {
                            Text(
                                text = "No expenses logged for ${
                                    data.selectedMonthKey?.let { formatMonthLabel(it) } ?: "this filter"
                                }.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(18.dp),
                            )
                        }
                    }
                } else {
                    items(recent, key = { it.id }) { expense ->
                        ExpenseListCard(
                            expense = expense,
                            onClick = { onExpenseClick(expense) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FleetHeroKpiCard(
    data: FleetUiData,
    onOpenEarnings: () -> Unit,
    onOpenAddEarning: () -> Unit,
) {
    val periodLabel = data.selectedMonthKey?.let { formatMonthLabel(it) } ?: "All-Time Fleet Total"
    val fixedRatio = if (data.periodTotalCents > 0L) {
        (data.fixedSpendCents.toFloat() / data.periodTotalCents.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val hasEarnings = data.periodEarningsCents > 0L
    val netProfit = data.periodNetProfitCents

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(AsphaltDeep, AsphaltSlate, AsphaltElevated)
                )
            )
            .border(1.dp, HighwayAmberBright.copy(alpha = 0.25f), RoundedCornerShape(24.dp))
            .padding(20.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = periodLabel.uppercase(Locale.US),
                    style = MaterialTheme.typography.labelMedium,
                    color = HighwayAmberBright,
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.1f),
                ) {
                    Text(
                        text = "${data.periodExpenses.size} expenses",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFD5DFEA),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = formatCurrency(data.periodTotalCents),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = Color.White,
                modifier = Modifier.testTag("hero_total_spend"),
            )

            Spacer(Modifier.height(12.dp))

            // Earnings & Net Profit telemetry strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(DieselEmerald.copy(alpha = 0.18f))
                    .border(1.dp, DieselEmeraldDark.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                    .clickable(onClick = if (hasEarnings) onOpenEarnings else onOpenAddEarning)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("overview_earnings_strip"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TrendingUp,
                        contentDescription = null,
                        tint = DieselEmeraldDark,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (hasEarnings) {
                                val pctLabel = data.periodAvgDriverPercent?.let { " (${formatPercent(it)})" }.orEmpty()
                                "Driver Take-Home · ${formatCurrency(data.periodDriverTakeHomeCents)}$pctLabel"
                            } else {
                                "Per-Load Earnings & Split"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (hasEarnings) {
                                "Gross ${formatCurrency(data.periodEarningsCents)} · Net ${formatSignedCurrency(netProfit)}"
                            } else {
                                "Tap to log loads & driver take-home %"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = if (!hasEarnings || netProfit >= 0L) DieselEmeraldDark else CrimsonAlertDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Open Earnings",
                    tint = DieselEmeraldDark,
                    modifier = Modifier.size(18.dp),
                )
            }

            Spacer(Modifier.height(14.dp))

            // Fixed vs Operating progress split bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Fixed / Payments · ${formatCurrency(data.fixedSpendCents)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFB4C3D4),
                )
                Text(
                    text = "Operating · ${formatCurrency(data.operatingSpendCents)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFB4C3D4),
                )
            }
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.14f)),
            ) {
                if (data.periodTotalCents > 0L) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fixedRatio.coerceAtLeast(0.03f))
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(HighwayAmberBright),
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Two bottom telemetry pills: Fuel Metrics + Tax Deductible
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HeroMiniStat(
                    icon = Icons.Rounded.LocalGasStation,
                    label = "Diesel / Fuel",
                    value = formatCurrency(data.fuelSpendCents),
                    detail = if (data.fuelTotalGallons > 0.0 && data.averageFuelPricePerGallon != null) {
                        String.format(
                            Locale.US,
                            "%.0f gal · $%.2f/gal",
                            data.fuelTotalGallons,
                            data.averageFuelPricePerGallon,
                        )
                    } else {
                        "Log gallons for $/gal"
                    },
                    modifier = Modifier.weight(1f),
                )
                HeroMiniStat(
                    icon = Icons.Rounded.ReceiptLong,
                    label = "Tax Deductible",
                    value = formatCurrency(data.taxDeductibleCents),
                    detail = if (data.monthlyCommitmentCents > 0L) {
                        "Fixed/mo ${formatCurrency(data.monthlyCommitmentCents)}"
                    } else {
                        "Business write-offs"
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun HeroMiniStat(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    detail: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = HighwayAmberBright,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFB4C3D4),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
            ),
            color = Color.White,
            maxLines = 1,
        )
        Text(
            text = detail,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF93A5B8),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun QuickCategoryShortcutChip(
    category: ExpenseCategory,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("quick_add_${category.name.lowercase()}"),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .width(84.dp)
                .padding(vertical = 12.dp, horizontal = 8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(category.accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = category.icon,
                    contentDescription = category.shortLabel,
                    tint = category.accentColor,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = category.shortLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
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
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                RoundedCornerShape(20.dp),
            ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${unpaidBills.size} Monthly Bill${if (unpaidBills.size == 1) "" else "s"} Due",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Text(
                    text = formatCurrency(unpaidTotalCents),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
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
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier.testTag("overview_pay_bill_button"),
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
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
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
