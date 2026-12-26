package com.example.ui.earnings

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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FilterListOff
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.example.ui.components.MonthSelectorBar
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
) {
    val filteredCount = data.filteredEarnings.size
    val hasActiveFilters = data.selectedEarningCategories.isNotEmpty() ||
        data.selectedTruckId != null ||
        data.earningSearchQuery.isNotBlank()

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
                )
            }

            // Search bar
            item(key = "earnings_search") {
                OutlinedTextField(
                    value = data.earningSearchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Search broker, load #, lane, state, notes…") },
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
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("earning_search_input"),
                )
            }

            // Truck filter row
            if (data.trucks.isNotEmpty()) {
                item(key = "earnings_trucks") {
                    TruckFilterRow(
                        trucks = data.trucks,
                        selectedTruckId = data.selectedTruckId,
                        onSelectTruck = onSelectTruckFilter,
                    )
                }
            }

            // Earning Category Filter Chips with counts
            item(key = "earnings_categories") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Filter by Income Type",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (data.selectedEarningCategories.isNotEmpty()) {
                            Text(
                                text = "${data.selectedEarningCategories.size} selected",
                                style = MaterialTheme.typography.labelSmall,
                                color = DieselEmerald,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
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

            // Sort chips
            item(key = "earnings_sort_row") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Sort,
                        contentDescription = "Sort earnings",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    ExpenseSortOrder.entries.forEach { order ->
                        FilterChip(
                            selected = data.earningSortOrder == order,
                            onClick = { onSelectSortOrder(order) },
                            label = { Text(order.label, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier.testTag("sort_earning_${order.name.lowercase()}"),
                        )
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
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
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
}

@Composable
private fun EarningsHeroCard(
    data: FleetUiData,
    filteredCount: Int,
    hasActiveFilters: Boolean,
    onClearFilters: () -> Unit,
) {
    val periodLabel = data.periodDisplayLabel.ifBlank {
        data.selectedMonthKey?.let { formatMonthLabel(it) } ?: "All Time"
    }
    val scopeTitle = when {
        data.selectedEarningCategories.isEmpty() -> "$periodLabel · Driver Take-Home"
        data.selectedEarningCategories.size == 1 -> "$periodLabel · ${data.selectedEarningCategories.first().label}"
        else -> "$periodLabel · ${data.selectedEarningCategories.size} Types Selected"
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
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(AsphaltDeep, AsphaltSlate, AsphaltElevated)
                )
            )
            .border(1.dp, DieselEmeraldDark.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
            .padding(18.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = scopeTitle.uppercase(Locale.US),
                    style = MaterialTheme.typography.labelSmall,
                    color = DieselEmeraldDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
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
                    ),
                    color = Color.White,
                    modifier = Modifier.testTag("earnings_filtered_total"),
                )
                data.filteredAvgDriverPercent?.let { avgPct ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = DieselEmeraldDark.copy(alpha = 0.18f),
                    ) {
                        Text(
                            text = "${formatPercent(avgPct)} avg",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = DieselEmeraldDark,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(2.dp))

            Text(
                text = "$filteredCount load${if (filteredCount == 1) "" else "s"} · " +
                    "Net after expenses ${formatSignedCurrency(netProfit)}" +
                    (data.profitMarginPercent?.let {
                        String.format(Locale.US, " (%.0f%%)", it)
                    }.orEmpty()),
                style = MaterialTheme.typography.labelSmall,
                color = if (netPositive) DieselEmeraldDark else CrimsonAlertDark,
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
                    modifier = Modifier.weight(1f),
                )
                EarningsMiniStat(
                    icon = Icons.Rounded.Route,
                    iconTint = HighwayAmberBright,
                    label = "Driver Rate / Mi",
                    value = data.averageDriverRatePerMile?.let {
                        String.format(Locale.US, "$%.2f/mi", it)
                    } ?: "—",
                    detail = if (data.periodLoadedMiles > 0L && data.averageRatePerMile != null) {
                        String.format(
                            Locale.US,
                            "Gross $%.2f · %s mi",
                            data.averageRatePerMile,
                            formatNumber(data.periodLoadedMiles),
                        )
                    } else {
                        "Add miles for $/mi"
                    },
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
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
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
                        SettlementStatus.PAID -> MaterialTheme.colorScheme.secondaryContainer
                        SettlementStatus.FACTORED -> MaterialTheme.colorScheme.primaryContainer
                        SettlementStatus.PENDING -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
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
                                SettlementStatus.PAID -> MaterialTheme.colorScheme.onSecondaryContainer
                                SettlementStatus.FACTORED -> MaterialTheme.colorScheme.onPrimaryContainer
                                SettlementStatus.PENDING -> MaterialTheme.colorScheme.onErrorContainer
                            },
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = earning.statusEnum.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = when (earning.statusEnum) {
                                SettlementStatus.PAID -> MaterialTheme.colorScheme.onSecondaryContainer
                                SettlementStatus.FACTORED -> MaterialTheme.colorScheme.onPrimaryContainer
                                SettlementStatus.PENDING -> MaterialTheme.colorScheme.onErrorContainer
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
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ),
                        modifier = Modifier.testTag("mark_earning_paid_${earning.id}"),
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
