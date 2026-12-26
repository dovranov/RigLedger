package com.example.ui.earnings

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FilterListOff
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.AttachedDocument
import com.example.data.Earning
import com.example.data.EarningCategory
import com.example.data.ExpenseSortOrder
import com.example.data.LedgerPeriodMode
import com.example.data.SettlementStatus
import com.example.data.formatCurrency
import com.example.data.formatDateChip
import com.example.data.formatMonthLabel
import com.example.data.formatNumber
import com.example.data.formatPercent
import com.example.data.formatSignedCurrency
import com.example.ui.components.EmptyLedgerBanner
import com.example.ui.components.FormulaBreakdownDialog
import com.example.ui.components.FormulaBreakdownSpec
import com.example.ui.components.FormulaInputRow
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.PeriodScopeHeaderLabel
import com.example.ui.components.TruckFilterRow
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.AsphaltElevated
import com.example.ui.theme.AsphaltSlate
import com.example.ui.theme.CrimsonAlertDark
import com.example.ui.theme.DieselEmerald
import com.example.ui.theme.DieselEmeraldDark
import com.example.ui.theme.HighwayAmber
import com.example.ui.theme.HighwayAmberBright
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.EarningParseState
import com.example.viewmodel.FleetUiData
import java.util.Locale

@Composable
fun EarningsScreen(
    data: FleetUiData,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onToggleAllTime: () -> Unit,
    onSelectPeriodMode: (LedgerPeriodMode) -> Unit = {},
    onSelectTruckFilter: (String?) -> Unit,
    onToggleCategoryFilter: (EarningCategory?) -> Unit,
    onSelectSortOrder: (ExpenseSortOrder) -> Unit,
    onClearFilters: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onEarningClick: (Earning) -> Unit,
    onMarkEarningPaid: (Earning) -> Unit,
    onAddEarningClick: () -> Unit,
    onLoadMoreEarnings: () -> Unit = {},
    earningParseState: EarningParseState = EarningParseState.Idle,
    onScanEarningBitmap: (Bitmap) -> Unit = {},
    onScanEarningDocument: (AttachedDocument) -> Unit = {},
    onQuickParseEarningNote: (String) -> Unit = {},
    onClearEarningParseError: () -> Unit = {},
) {
    val filteredCount = data.filteredEarnings.size
    val hasActiveFilters = data.selectedEarningCategories.isNotEmpty() ||
        data.selectedTruckId != null ||
        data.earningSearchQuery.isNotBlank()
    val activeFilterBadgeCount = data.selectedEarningCategories.size +
        if (data.selectedTruckId != null) 1 else 0
    var filtersExpanded by rememberSaveable { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var activeFormulaSpec by remember { mutableStateOf<FormulaBreakdownSpec?>(null) }
    val showFilterDrawer = filtersExpanded || activeFilterBadgeCount > 0

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("earnings_scrollable_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "earnings_month") {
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

            // Hero Per-Load Earnings & Driver Take-Home Summary Card
            item(key = "earnings_hero") {
                EarningsHeroCard(
                    data = data,
                    filteredCount = filteredCount,
                    hasActiveFilters = hasActiveFilters,
                    onClearFilters = onClearFilters,
                    onShowTakeHomeMath = {
                        activeFormulaSpec = buildEarningsTakeHomeFormulaSpec(data, filteredCount, hasActiveFilters)
                    },
                    onShowRatePerMileMath = {
                        activeFormulaSpec = buildDriverRatePerMileFormulaSpec(data, filteredCount)
                    },
                )
            }

            // Per-load Gross vs Net visual bar comparison (tap any bar to reveal exact amounts)
            if (data.filteredEarnings.isNotEmpty()) {
                item(key = "earnings_loads_bar_chart") {
                    EarningsLoadsBarChartCard(
                        earnings = data.filteredEarnings,
                    )
                }
            }

            // Compact AI Scan & Auto-Entry Strip (Rate Con / Settlement / BOL / Quick Note)
            item(key = "earnings_scan_auto_entry") {
                EarningsScanAutoEntryCard(
                    earningParseState = earningParseState,
                    onScanBitmap = onScanEarningBitmap,
                    onScanDocument = onScanEarningDocument,
                    onQuickParseNote = onQuickParseEarningNote,
                    onClearError = onClearEarningParseError,
                    compact = true,
                    testTagPrefix = "earnings_scan",
                )
            }

            // Unified Search + Filters Toggle + Sort Dropdown
            item(key = "earnings_controls") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = data.earningSearchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text("Search broker, load #, lane, notes…") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                            )
                        },
                        trailingIcon = {
                            if (data.earningSearchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onSearchQueryChange("") },
                                    modifier = Modifier.testTag("clear_earning_search_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.cd_clear_search),
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("earning_search_input"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilterChip(
                            selected = showFilterDrawer,
                            onClick = { filtersExpanded = !filtersExpanded },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            label = {
                                Text(
                                    text = if (activeFilterBadgeCount > 0) {
                                        "Filters ($activeFilterBadgeCount)"
                                    } else {
                                        "Filters"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("earnings_filters_toggle"),
                        )

                        Box {
                            FilterChip(
                                selected = data.earningSortOrder != ExpenseSortOrder.NEWEST,
                                onClick = { showSortMenu = true },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Sort,
                                        contentDescription = "Sort earnings",
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                label = {
                                    Text(
                                        text = data.earningSortOrder.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("earnings_sort_dropdown"),
                            )
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false },
                            ) {
                                ExpenseSortOrder.entries.forEach { order ->
                                    val selected = data.earningSortOrder == order
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = order.label,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            )
                                        },
                                        trailingIcon = if (selected) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = DieselEmerald,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        } else {
                                            null
                                        },
                                        onClick = {
                                            showSortMenu = false
                                            onSelectSortOrder(order)
                                        },
                                        modifier = Modifier.testTag("sort_earning_${order.name.lowercase()}"),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.weight(1f))

                        if (hasActiveFilters) {
                            TextButton(
                                onClick = {
                                    onClearFilters()
                                    filtersExpanded = false
                                },
                                modifier = Modifier.testTag("earnings_inline_clear_filters"),
                            ) {
                                Text("Clear", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    AnimatedVisibility(visible = showFilterDrawer) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(12.dp),
                                ),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (data.trucks.size > 1 || data.selectedTruckId != null) {
                                    TruckFilterRow(
                                        trucks = data.trucks,
                                        selectedTruckId = data.selectedTruckId,
                                        onSelectTruck = onSelectTruckFilter,
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    FilterChip(
                                        selected = data.selectedEarningCategories.isEmpty(),
                                        onClick = { onToggleCategoryFilter(null) },
                                        label = {
                                            Text(
                                                "${stringResource(R.string.all_categories)} (${data.periodEarnings.size})"
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        ),
                                        modifier = Modifier.testTag("filter_earning_cat_all"),
                                    )
                                    EarningCategory.entries.forEach { cat ->
                                        val isSelected = cat in data.selectedEarningCategories
                                        val count = data.periodEarningCategoryCounts[cat] ?: 0
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { onToggleCategoryFilter(cat) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = cat.icon,
                                                    contentDescription = null,
                                                    tint = if (isSelected) {
                                                        MaterialTheme.colorScheme.onSecondaryContainer
                                                    } else {
                                                        cat.accentColor
                                                    },
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            },
                                            label = {
                                                Text(if (count > 0) "${cat.shortLabel} ($count)" else cat.shortLabel)
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                            ),
                                            modifier = Modifier.testTag("filter_earning_cat_${cat.name.lowercase()}"),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (data.filteredEarnings.isEmpty()) {
                item(key = "earnings_empty") {
                    Spacer(Modifier.height(4.dp))
                    EmptyLedgerBanner(
                        title = if (data.earnings.isEmpty()) {
                            "Track Per-Load Earnings & Split"
                        } else {
                            "No Matching Loads"
                        },
                        subtitle = if (data.earnings.isEmpty()) {
                            "Log each load's gross rate and driver take-home percentage to track exact settlements, carrier splits, and net profit."
                        } else {
                            "Try clearing filters, switching months, or tapping All Time to see older loads."
                        },
                        buttonLabel = if (hasActiveFilters) {
                            stringResource(R.string.action_clear_filters)
                        } else {
                            stringResource(R.string.action_log_earning)
                        },
                        onActionClick = if (hasActiveFilters) onClearFilters else onAddEarningClick,
                        buttonTestTag = "empty_earnings_add_button",
                    )
                }
            } else {
                items(data.filteredEarnings, key = { it.id }) { earning ->
                    EarningListCard(
                        earning = earning,
                        onClick = { onEarningClick(earning) },
                        onMarkPaid = { onMarkEarningPaid(earning) },
                    )
                }
            }

            if (data.hasMoreEarnings) {
                item(key = "earnings_load_more") {
                    OutlinedButton(
                        onClick = onLoadMoreEarnings,
                        enabled = !data.isLoadingMoreEarnings,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .padding(top = 4.dp)
                            .testTag("earnings_load_more_button"),
                    ) {
                        if (data.isLoadingMoreEarnings) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Loading older loads…")
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Load Older Loads")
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

private fun buildEarningsTakeHomeFormulaSpec(
    data: FleetUiData,
    filteredCount: Int,
    hasActiveFilters: Boolean,
): FormulaBreakdownSpec {
    val periodLabel = data.periodDisplayLabel.ifBlank { "Selected Period" }
    val scopeNote = if (hasActiveFilters) {
        "Driver Take-Home reflects the $filteredCount filtered record(s). Net Profit after expenses compares full-period take-home (${formatCurrency(data.periodDriverTakeHomeCents)}) against period expenses (${formatCurrency(data.periodTotalCents)})."
    } else {
        "All amounts are calculated to exact cents from your $filteredCount logged load/income record(s) and ${data.periodExpenses.size} expense(s)."
    }
    return FormulaBreakdownSpec(
        title = "Take-Home & Net Profit Math",
        subtitle = periodLabel,
        resultLabel = "Period Net After Expenses",
        resultValue = formatSignedCurrency(data.periodNetProfitCents),
        isPositive = data.periodNetProfitCents >= 0L,
        formulaExpression = "${formatCurrency(data.periodDriverTakeHomeCents)} take-home − ${formatCurrency(data.periodTotalCents)} expenses",
        inputs = buildList {
            add(
                FormulaInputRow(
                    label = if (hasActiveFilters) "Filtered Gross Revenue" else "Gross Load Revenue",
                    value = formatCurrency(data.filteredEarningsTotalCents),
                    detail = "$filteredCount record${if (filteredCount == 1) "" else "s"} shown",
                )
            )
            if (data.filteredCarrierShareCents > 0L) {
                add(
                    FormulaInputRow(
                        label = "Carrier / Dispatch Split",
                        value = "-${formatCurrency(data.filteredCarrierShareCents)}",
                        isDeduction = true,
                    )
                )
            }
            add(
                FormulaInputRow(
                    label = if (hasActiveFilters) "Filtered Driver Take-Home" else "Driver Take-Home",
                    value = formatCurrency(data.filteredDriverTakeHomeCents),
                    detail = data.filteredAvgDriverPercent?.let { "${formatPercent(it)} avg driver share" },
                )
            )
            add(
                FormulaInputRow(
                    label = "Period Expenses",
                    value = "-${formatCurrency(data.periodTotalCents)}",
                    detail = "${data.periodExpenses.size} expense${if (data.periodExpenses.size == 1) "" else "s"} in $periodLabel",
                    isDeduction = true,
                )
            )
            data.profitMarginPercent?.let { margin ->
                add(
                    FormulaInputRow(
                        label = "Net Profit Margin",
                        value = String.format(Locale.US, "%.1f%%", margin),
                        detail = "Net Profit ÷ Period Driver Take-Home",
                    )
                )
            }
        },
        note = scopeNote,
    )
}

private fun buildDriverRatePerMileFormulaSpec(
    data: FleetUiData,
    filteredCount: Int,
): FormulaBreakdownSpec {
    val periodLabel = data.periodDisplayLabel.ifBlank { "Selected Period" }
    val driverRpm = data.filteredAverageDriverRatePerMile
    val grossRpm = data.filteredAverageRatePerMile
    val unratedCount = (filteredCount - data.filteredRatedLoadCount).coerceAtLeast(0)
    val unratedCents = (data.filteredDriverTakeHomeCents - data.filteredRatedDriverCents).coerceAtLeast(0L)

    return FormulaBreakdownSpec(
        title = "Driver Rate / Loaded Mi Math",
        subtitle = "$periodLabel · Paid Loaded Miles Only",
        resultLabel = "Driver Rate per Loaded Mile",
        resultValue = driverRpm?.let { String.format(Locale.US, "$%.2f/mi", it) } ?: "No loaded miles logged",
        isPositive = driverRpm != null,
        formulaExpression = if (data.filteredLoadedMiles > 0L) {
            "${formatCurrency(data.filteredRatedDriverCents)} ÷ ${formatNumber(data.filteredLoadedMiles)} loaded mi"
        } else {
            "Add Loaded Miles on freight loads to compute $/mi"
        },
        inputs = buildList {
            add(
                FormulaInputRow(
                    label = "Loads With Loaded Miles",
                    value = "${data.filteredRatedLoadCount} of $filteredCount",
                    detail = "Only entries with miles > 0 are included in $/mi",
                )
            )
            add(
                FormulaInputRow(
                    label = "Driver Pay on Rated Loads",
                    value = formatCurrency(data.filteredRatedDriverCents),
                    detail = "Gross on rated loads: ${formatCurrency(data.filteredRatedGrossCents)}",
                )
            )
            add(
                FormulaInputRow(
                    label = "Total Loaded Miles",
                    value = "${formatNumber(data.filteredLoadedMiles)} mi",
                    detail = "Sum of loaded miles across rated loads",
                )
            )
            if (grossRpm != null) {
                add(
                    FormulaInputRow(
                        label = "Gross Rate / Loaded Mi",
                        value = String.format(Locale.US, "$%.2f/mi", grossRpm),
                        detail = "${formatCurrency(data.filteredRatedGrossCents)} ÷ ${formatNumber(data.filteredLoadedMiles)} mi",
                    )
                )
            }
            if (unratedCount > 0) {
                add(
                    FormulaInputRow(
                        label = "Excluded Non-Mileage Items",
                        value = formatCurrency(unratedCents),
                        detail = "$unratedCount entry without miles (e.g., detention/bonus) excluded so $/mi stays accurate",
                    )
                )
            }
        },
        note = "Non-mileage pay (such as detention or accessorials without miles) is excluded from the numerator so your per-mile rate reflects true loaded freight runs.",
    )
}

@Composable
private fun EarningsHeroCard(
    data: FleetUiData,
    filteredCount: Int,
    hasActiveFilters: Boolean,
    onClearFilters: () -> Unit,
    onShowTakeHomeMath: () -> Unit,
    onShowRatePerMileMath: () -> Unit,
) {
    val scopeSuffix = when {
        data.selectedEarningCategories.isEmpty() -> "Driver Take-Home"
        data.selectedEarningCategories.size == 1 -> data.selectedEarningCategories.first().label
        else -> "${data.selectedEarningCategories.size} Types Selected"
    }
    val netProfit = data.periodNetProfitCents
    val netPositive = netProfit >= 0L
    val driverRatio = if (data.filteredEarningsTotalCents > 0L) {
        (data.filteredDriverTakeHomeCents.toFloat() / data.filteredEarningsTotalCents.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(AsphaltDeep, AsphaltSlate, AsphaltElevated)
                )
            )
            .border(1.dp, DieselEmeraldDark.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(16.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PeriodScopeHeaderLabel(
                    periodMode = data.periodMode,
                    activeMonthKey = data.activeMonthKey,
                    scopeSuffix = scopeSuffix,
                    accentColor = DieselEmeraldDark,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("earnings_period_header"),
                )
                AnimatedVisibility(visible = hasActiveFilters) {
                    TextButton(
                        onClick = onClearFilters,
                        modifier = Modifier.testTag("earnings_clear_filters_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FilterListOff,
                            contentDescription = null,
                            tint = DieselEmeraldDark,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Reset",
                            style = MaterialTheme.typography.labelMedium,
                            color = DieselEmeraldDark,
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = formatCurrency(data.filteredDriverTakeHomeCents),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = Color.White,
                    modifier = Modifier.testTag("earnings_filtered_total"),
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
                            .clickable(onClick = onShowTakeHomeMath)
                            .testTag("earnings_show_math_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Calculate,
                                contentDescription = "View take-home and net profit math",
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
                    data.filteredAvgDriverPercent?.let { avgPct ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = DieselEmeraldDark.copy(alpha = 0.18f),
                        ) {
                            Text(
                                text = "${formatPercent(avgPct)} avg",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = DieselEmeraldDark,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(2.dp))

            val netColor = if (netPositive) DieselEmeraldDark else CrimsonAlertDark
            val marginSuffix = data.profitMarginPercent?.let {
                String.format(Locale.US, " (%.1f%%)", it)
            }.orEmpty()
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = Color(0xFFD5DFEA), fontWeight = FontWeight.Medium)) {
                        append("$filteredCount load${if (filteredCount == 1) "" else "s"} · Net after expenses ")
                    }
                    withStyle(
                        SpanStyle(
                            color = netColor,
                            fontWeight = FontWeight.Bold,
                            fontFamily = MonoFontFamily,
                        )
                    ) {
                        append("${formatSignedCurrency(netProfit)}$marginSuffix")
                    }
                },
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onShowTakeHomeMath)
                    .padding(vertical = 2.dp)
                    .testTag("earnings_net_profit_text"),
            )

            // Aggregate Driver vs Carrier Split Bar
            if (data.filteredEarningsTotalCents > 0L) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Driver · ${formatCurrency(data.filteredDriverTakeHomeCents)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFB4C3D4),
                    )
                    Text(
                        text = "Carrier/Dispatch · ${formatCurrency(data.filteredCarrierShareCents)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFB4C3D4),
                    )
                }
                Spacer(Modifier.height(5.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(50))
                        .background(HighwayAmberBright.copy(alpha = 0.35f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(driverRatio.coerceAtLeast(0.02f))
                            .height(7.dp)
                            .clip(RoundedCornerShape(50))
                            .background(DieselEmeraldDark),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                EarningsMiniStat(
                    icon = Icons.Rounded.Payments,
                    iconTint = DieselEmeraldDark,
                    label = "Gross Load Total",
                    value = formatCurrency(data.filteredEarningsTotalCents),
                    detail = if (data.pendingEarningsCents > 0L) {
                        "Pending ${formatCurrency(data.pendingEarningsCents)}"
                    } else {
                        "Paid ${formatCurrency(data.paidEarningsCents)}"
                    },
                    onClick = onShowTakeHomeMath,
                    testTag = "earnings_gross_stat_tile",
                    modifier = Modifier.weight(1f),
                )
                EarningsMiniStat(
                    icon = Icons.Rounded.Route,
                    iconTint = HighwayAmberBright,
                    label = "Rate / Loaded Mi",
                    value = data.filteredAverageDriverRatePerMile?.let {
                        String.format(Locale.US, "$%.2f/mi", it)
                    } ?: "—",
                    detail = if (data.filteredLoadedMiles > 0L && data.filteredAverageRatePerMile != null) {
                        String.format(
                            Locale.US,
                            "%s mi (%d/%d) · Tap math",
                            formatNumber(data.filteredLoadedMiles),
                            data.filteredRatedLoadCount,
                            filteredCount,
                        )
                    } else {
                        "Add miles · Tap math"
                    },
                    onClick = onShowRatePerMileMath,
                    testTag = "earnings_rpm_stat_tile",
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun EarningsMiniStat(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    detail: String,
    onClick: (() -> Unit)? = null,
    testTag: String? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(10.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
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
                fontFeatureSettings = "tnum",
            ),
            color = Color.White,
            maxLines = 1,
        )
        Text(
            text = detail,
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = Color(0xFF93A5B8),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun EarningsLoadsBarChartCard(
    earnings: List<Earning>,
) {
    val visibleLoads = remember(earnings) { earnings.take(8) }
    val maxGrossCents = remember(visibleLoads) {
        visibleLoads.maxOfOrNull { it.amountCents }.takeIf { (it ?: 0L) > 0L } ?: 1L
    }
    var selectedLoadId by rememberSaveable(visibleLoads.map { it.id }) {
        mutableStateOf<String?>(null)
    }
    val selectedLoad = visibleLoads.firstOrNull { it.id == selectedLoadId }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .testTag("earnings_gross_vs_net_chart"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "LOADS · GROSS VS. NET",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Tap any load bar for exact amounts",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        )
                        Text(
                            text = "Gross",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(DieselEmerald),
                        )
                        Text(
                            text = "Net",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                visibleLoads.forEach { load ->
                    val isSelected = selectedLoadId == load.id
                    val grossFraction = (load.amountCents.toFloat() / maxGrossCents.toFloat()).coerceIn(0.06f, 1f)
                    val netFraction = (load.driverTakeHomeCents.toFloat() / maxGrossCents.toFloat()).coerceIn(0.03f, grossFraction)
                    val shortLabel = load.laneLabel?.takeIf { it.isNotBlank() } ?: load.title

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isSelected) {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                } else {
                                    Color.Transparent
                                }
                            )
                            .clickable {
                                selectedLoadId = if (isSelected) null else load.id
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("earnings_chart_bar_${load.id}"),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = shortLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = formatDateChip(load.earningDateMillis),
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(5.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                        ) {
                            // Gross bar
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(grossFraction)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.42f)),
                            )
                            // Net (Driver Take-Home) bar overlay
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(netFraction)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(DieselEmerald),
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = selectedLoad != null) {
                selectedLoad?.let { load ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .border(1.dp, DieselEmerald.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("earnings_chart_selected_callout"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = load.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Split ${formatPercent(load.clampedDriverPercent)} · ${load.truckName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Gross ${formatCurrency(load.amountCents)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "Net ${formatCurrency(load.driverTakeHomeCents)}",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = DieselEmeraldDark,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EarningListCard(
    earning: Earning,
    onClick: () -> Unit,
    onMarkPaid: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val category = earning.categoryEnum
    val isPending = earning.statusEnum == SettlementStatus.PENDING
    val driverFraction = (earning.clampedDriverPercent / 100.0).toFloat().coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("earning_card_${earning.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Top Load Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(category.accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = category.icon,
                        contentDescription = category.label,
                        tint = category.accentColor,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = earning.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    val metaParts = buildList {
                        add(earning.truckName)
                        earning.brokerOrClient?.takeIf { it.isNotBlank() }?.let { add(it) }
                        add(formatDateChip(earning.earningDateMillis))
                    }
                    Text(
                        text = metaParts.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    val loadTelemetry = buildList {
                        earning.laneLabel?.let { add(it) }
                        earning.loadNumber?.takeIf { it.isNotBlank() }?.let { add("#$it") }
                        earning.loadedMiles?.takeIf { it > 0L }?.let { miles ->
                            val rpm = earning.driverRatePerMile?.let {
                                String.format(Locale.US, "$%.2f/mi net", it)
                            }
                            add(if (rpm != null) "${formatNumber(miles)} mi ($rpm)" else "${formatNumber(miles)} mi")
                        }
                    }
                    if (loadTelemetry.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = loadTelemetry.joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = category.accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = when (earning.statusEnum) {
                        SettlementStatus.PAID -> DieselEmerald.copy(alpha = 0.14f)
                        SettlementStatus.FACTORED -> MaterialTheme.colorScheme.primaryContainer
                        SettlementStatus.PENDING -> WarningAmber.copy(alpha = 0.16f)
                    },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Icon(
                            imageVector = if (isPending) Icons.Rounded.Schedule else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = when (earning.statusEnum) {
                                SettlementStatus.PAID -> DieselEmeraldDark
                                SettlementStatus.FACTORED -> MaterialTheme.colorScheme.onPrimaryContainer
                                SettlementStatus.PENDING -> WarningAmber
                            },
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = earning.statusEnum.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = when (earning.statusEnum) {
                                SettlementStatus.PAID -> DieselEmeraldDark
                                SettlementStatus.FACTORED -> MaterialTheme.colorScheme.onPrimaryContainer
                                SettlementStatus.PENDING -> WarningAmber
                            },
                        )
                    }
                }
            }

            // Per-Load Split Subsection: Gross Earnings + Driver Take-Home % & Amount
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f),
                        RoundedCornerShape(12.dp),
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("load_split_subsection_${earning.id}"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "LOAD SPLIT",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = DieselEmerald.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = "Driver ${formatPercent(earning.clampedDriverPercent)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = DieselEmerald,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }

                // Split proportion bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(HighwayAmber.copy(alpha = 0.28f)),
                ) {
                    if (driverFraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(driverFraction)
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(DieselEmerald),
                        )
                    }
                }

                // Gross Load vs Driver Take-Home (and Carrier Cut if < 100%)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Gross Load",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = formatCurrency(earning.amountCents),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    Column(
                        horizontalAlignment = if (earning.companyCarrierShareCents > 0L) {
                            Alignment.CenterHorizontally
                        } else {
                            Alignment.End
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = "Driver (${formatPercent(earning.clampedDriverPercent)})",
                            style = MaterialTheme.typography.labelSmall,
                            color = DieselEmerald,
                        )
                        Text(
                            text = "+${formatCurrency(earning.driverTakeHomeCents)}",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = DieselEmerald,
                        )
                    }

                    if (earning.companyCarrierShareCents > 0L) {
                        Column(
                            horizontalAlignment = Alignment.End,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = "Carrier (${formatPercent(earning.companyCarrierPercent)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = formatCurrency(earning.companyCarrierShareCents),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (isPending) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    FilledTonalButton(
                        onClick = onMarkPaid,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("mark_earning_paid_${earning.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_mark_paid),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        }
    }
}
