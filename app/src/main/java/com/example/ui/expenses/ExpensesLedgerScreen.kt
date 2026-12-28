package com.example.ui.expenses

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FilterListOff
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.ExpenseSortOrder
import com.example.data.LedgerPeriodMode
import com.example.data.formatCurrency
import com.example.data.formatMonthLabel
import com.example.ui.components.EmptyLedgerBanner
import com.example.ui.components.ExpenseListCard
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.MonthlyExpenseCategoryBarChartCard
import com.example.ui.components.PeriodScopeHeaderLabel
import com.example.ui.components.TruckFilterRow
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.AsphaltElevated
import com.example.ui.theme.AsphaltSlate
import com.example.ui.theme.HighwayAmberBright
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.FleetUiData
import java.util.Locale

@Composable
fun ExpensesLedgerScreen(
    data: FleetUiData,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onToggleAllTime: () -> Unit,
    onSelectPeriodMode: (LedgerPeriodMode) -> Unit = {},
    onSelectTruckFilter: (String?) -> Unit,
    onToggleCategoryFilter: (ExpenseCategory?) -> Unit,
    onSelectSortOrder: (ExpenseSortOrder) -> Unit,
    onClearFilters: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onExpenseClick: (Expense) -> Unit,
    onCaptureReceiptClick: (Expense) -> Unit,
    onViewReceiptClick: (Expense) -> Unit,
    onAddExpenseClick: () -> Unit,
    onOneTapFuelOcr: () -> Unit = onAddExpenseClick,
    onOpenExpressFuelSheet: () -> Unit = onAddExpenseClick,
    onLoadMoreExpenses: () -> Unit = {},
) {
    val filteredCount = data.filteredExpenses.size
    val filteredTotal = data.filteredExpensesTotalCents
    val averageExpenseCents = if (filteredCount > 0) filteredTotal / filteredCount else 0L
    val hasActiveFilters = data.selectedCategories.isNotEmpty() ||
        data.selectedTruckId != null ||
        data.searchQuery.isNotBlank()
    val activeFilterBadgeCount = data.selectedCategories.size +
        if (data.selectedTruckId != null) 1 else 0
    var filtersExpanded by rememberSaveable { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    val showFilterDrawer = filtersExpanded || activeFilterBadgeCount > 0
    val shareOfPeriodPct = if (data.periodTotalCents > 0L && hasActiveFilters) {
        ((filteredTotal.toDouble() / data.periodTotalCents.toDouble()) * 100.0).toInt().coerceIn(0, 100)
    } else {
        null
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("expenses_scrollable_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "ledger_month") {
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

            // Live Total Sum Calculation Hero Card
            item(key = "ledger_total_hero") {
                ExpenseTotalSummaryCard(
                    periodMode = data.periodMode,
                    activeMonthKey = data.activeMonthKey,
                    selectedCategories = data.selectedCategories,
                    filteredTotalCents = filteredTotal,
                    filteredCount = filteredCount,
                    averageExpenseCents = averageExpenseCents,
                    shareOfPeriodPct = shareOfPeriodPct,
                    hasActiveFilters = hasActiveFilters,
                    onClearFilters = onClearFilters,
                )
            }

            // Visual Monthly Expense Breakdown Bar Chart (By Category & 6-Month Stacked Trend)
            item(key = "ledger_category_bar_chart") {
                MonthlyExpenseCategoryBarChartCard(
                    breakdown = data.categoryBreakdown,
                    sixMonthTrend = data.sixMonthTrend,
                    periodMode = data.periodMode,
                    activeMonthKey = data.activeMonthKey,
                    selectedCategories = data.selectedCategories,
                    onToggleCategoryFilter = onToggleCategoryFilter,
                    collapsible = true,
                    initiallyExpanded = true,
                )
            }

            // 1-Tap Fuel Receipt OCR Quick-Capture Bar
            item(key = "ledger_one_tap_fuel_ocr") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                            RoundedCornerShape(12.dp),
                        )
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOneTapFuelOcr)
                        .testTag("expenses_one_tap_fuel_ocr_button"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoCamera,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "1-Tap Fuel Receipt OCR",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Auto-log gallons, $/gal & state IFTA tax",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = onOpenExpressFuelSheet,
                            modifier = Modifier.testTag("expenses_open_fuel_manual_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalGasStation,
                                contentDescription = "Open Fuel Stop form",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            // Unified Search + Filters Toggle + Sort Dropdown
            item(key = "ledger_controls") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = data.searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text("Search fuel, shop, vendor, state…") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                            )
                        },
                        trailingIcon = {
                            if (data.searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onSearchQueryChange("") },
                                    modifier = Modifier.testTag("clear_search_button"),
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
                            .testTag("expense_search_input"),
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
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("expense_filters_toggle"),
                        )

                        Box {
                            FilterChip(
                                selected = data.expenseSortOrder != ExpenseSortOrder.NEWEST,
                                onClick = { showSortMenu = true },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Sort,
                                        contentDescription = "Sort expenses",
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
                                        text = data.expenseSortOrder.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("expense_sort_dropdown"),
                            )
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false },
                            ) {
                                ExpenseSortOrder.entries.forEach { order ->
                                    val selected = data.expenseSortOrder == order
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
                                                    tint = MaterialTheme.colorScheme.primary,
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
                                        modifier = Modifier.testTag("sort_expense_${order.name.lowercase()}"),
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
                                modifier = Modifier.testTag("expense_inline_clear_filters"),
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
                                        selected = data.selectedCategories.isEmpty(),
                                        onClick = { onToggleCategoryFilter(null) },
                                        shape = RoundedCornerShape(8.dp),
                                        label = {
                                            Text(
                                                "${stringResource(R.string.all_categories)} (${data.periodExpenses.size})"
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("filter_cat_all"),
                                    )
                                    ExpenseCategory.entries.forEach { cat ->
                                        val isSelected = cat in data.selectedCategories
                                        val catCount = data.periodExpenseCategoryCounts[cat] ?: 0
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { onToggleCategoryFilter(cat) },
                                            shape = RoundedCornerShape(8.dp),
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = cat.icon,
                                                    contentDescription = null,
                                                    tint = if (isSelected) {
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                    } else {
                                                        cat.accentColor
                                                    },
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            },
                                            label = {
                                                Text(
                                                    if (catCount > 0) "${cat.shortLabel} ($catCount)" else cat.shortLabel
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("filter_cat_${cat.name.lowercase()}"),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (data.filteredExpenses.isEmpty()) {
                item(key = "ledger_empty") {
                    Spacer(Modifier.height(4.dp))
                    EmptyLedgerBanner(
                        title = if (data.expenses.isEmpty()) "No Expenses Logged Yet" else "No Matching Expenses",
                        subtitle = if (data.expenses.isEmpty()) {
                            "Record fuel stops, monthly truck notes, breakdown repairs, tires, tolls, or insurance."
                        } else {
                            "Try clearing category filters, switching months, or tapping All Time to view older receipts."
                        },
                        buttonLabel = if (hasActiveFilters) {
                            stringResource(R.string.action_clear_filters)
                        } else {
                            stringResource(R.string.action_log_expense)
                        },
                        onActionClick = if (hasActiveFilters) onClearFilters else onAddExpenseClick,
                        buttonTestTag = "empty_ledger_add_button",
                    )
                }
            } else {
                items(data.filteredExpenses, key = { it.id }) { expense ->
                    ExpenseListCard(
                        expense = expense,
                        onClick = { onExpenseClick(expense) },
                        onCaptureReceiptClick = { onCaptureReceiptClick(expense) },
                        onViewReceiptClick = { onViewReceiptClick(expense) },
                    )
                }
            }

            if (data.hasMoreExpenses) {
                item(key = "expenses_load_more") {
                    OutlinedButton(
                        onClick = onLoadMoreExpenses,
                        enabled = !data.isLoadingMoreExpenses,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .padding(top = 4.dp)
                            .testTag("expenses_load_more_button"),
                    ) {
                        if (data.isLoadingMoreExpenses) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Loading older expenses…")
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Load Older Expenses")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpenseTotalSummaryCard(
    periodMode: LedgerPeriodMode,
    activeMonthKey: String,
    selectedCategories: Set<ExpenseCategory>,
    filteredTotalCents: Long,
    filteredCount: Int,
    averageExpenseCents: Long,
    shareOfPeriodPct: Int?,
    hasActiveFilters: Boolean,
    onClearFilters: () -> Unit,
) {
    val scopeSuffix = when {
        selectedCategories.isEmpty() -> "All Categories"
        selectedCategories.size == 1 -> selectedCategories.first().label
        else -> "${selectedCategories.size} Categories Selected"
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
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
            .padding(16.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PeriodScopeHeaderLabel(
                    periodMode = periodMode,
                    activeMonthKey = activeMonthKey,
                    scopeSuffix = scopeSuffix,
                    accentColor = Color(0xFFB4C3D4),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("expenses_period_header"),
                )
                AnimatedVisibility(visible = hasActiveFilters) {
                    TextButton(
                        onClick = onClearFilters,
                        modifier = Modifier.testTag("expenses_clear_filters_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FilterListOff,
                            contentDescription = null,
                            tint = HighwayAmberBright,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Reset",
                            style = MaterialTheme.typography.labelMedium,
                            color = HighwayAmberBright,
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column {
                    Text(
                        text = formatCurrency(filteredTotalCents),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = Color.White,
                        modifier = Modifier.testTag("ledger_filtered_total"),
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = buildString {
                            append("$filteredCount expense")
                            if (filteredCount != 1) append("s")
                            if (filteredCount > 0) {
                                append(" · Avg ${formatCurrency(averageExpenseCents)}")
                            }
                            if (shareOfPeriodPct != null) {
                                append(" · $shareOfPeriodPct% of period")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = Color(0xFFB4C3D4),
                    )
                }

                if (shareOfPeriodPct != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = HighwayAmberBright.copy(alpha = 0.18f),
                    ) {
                        Text(
                            text = "$shareOfPeriodPct%",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = HighwayAmberBright,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}
