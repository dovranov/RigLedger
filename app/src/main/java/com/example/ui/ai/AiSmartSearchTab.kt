package com.example.ui.ai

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.ManageSearch
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.SmartMatchRecordType
import com.example.ai.SmartSearchMatch
import com.example.data.Earning
import com.example.data.Expense
import com.example.data.RecurringBill
import com.example.data.Truck
import com.example.data.formatCurrency
import com.example.data.formatDateChip
import com.example.data.formatPercent
import com.example.ui.theme.DieselEmerald
import com.example.ui.theme.HighwayAmber
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.FleetUiData
import com.example.viewmodel.SmartSearchUiState

private val SMART_SEARCH_EXAMPLES = listOf(
    "Brake & tire repairs",
    "Best paying loads",
    "Unpaid settlements",
    "Diesel fuel stops",
    "Monthly fixed bills",
)

@Composable
fun AiSmartSearchTab(
    fleetData: FleetUiData,
    searchState: SmartSearchUiState,
    onQueryChange: (String) -> Unit,
    onRunSearch: (String) -> Unit,
    onClearSearch: () -> Unit,
    onOpenExpense: (Expense) -> Unit,
    onOpenEarning: (Earning) -> Unit,
    onOpenBill: (RecurringBill) -> Unit,
    onOpenTruck: (Truck) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        // Semantic Search Input Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = searchState.query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search by meaning (e.g., roadside work, TX loads)…") },
                singleLine = true,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.ManageSearch,
                        contentDescription = null,
                    )
                },
                trailingIcon = {
                    if (searchState.query.isNotEmpty()) {
                        IconButton(onClick = onClearSearch) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onRunSearch(searchState.query) }),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_smart_search_input"),
            )
            FilledIconButton(
                onClick = { onRunSearch(searchState.query) },
                enabled = searchState.query.isNotBlank() && !searchState.isSearching,
                modifier = Modifier
                    .size(52.dp)
                    .testTag("ai_smart_search_submit"),
            ) {
                Icon(Icons.Rounded.Search, contentDescription = "Run Smart Search")
            }
        }

        Spacer(Modifier.height(8.dp))

        // Example Semantic Queries
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SMART_SEARCH_EXAMPLES.forEach { example ->
                SuggestionChip(
                    onClick = { onRunSearch(example) },
                    enabled = !searchState.isSearching,
                    label = { Text(example, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.testTag("ai_smart_chip_${example.lowercase().replace(" ", "_")}"),
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        if (searchState.isSearching) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(12.dp),
            ) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Matching records semantically across your fleet…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        searchState.errorMessage?.let { err ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
            ) {
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val result = searchState.result
            if (result == null && !searchState.isSearching) {
                item(key = "smart_search_intro") {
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
                                text = "Smart Search & Similarity Match",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Search across all logged expenses, per-load earnings, monthly bills, and trucks using natural language — Gemini ranks matches by meaning, not just exact spelling.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${fleetData.expenses.size} expenses · ${fleetData.earnings.size} loads · ${fleetData.recurringBills.size} bills · ${fleetData.trucks.size} trucks indexed",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            } else if (result != null) {
                item(key = "smart_search_summary") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.padding(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = result.summaryInsight,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }

                if (result.matches.isEmpty()) {
                    item(key = "smart_search_empty") {
                        Text(
                            text = "No matching records found for \"${result.query}\". Try broadening your search.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                } else {
                    items(result.matches, key = { "${it.recordType.name}_${it.recordId}" }) { match ->
                        SmartSearchMatchCard(
                            match = match,
                            fleetData = fleetData,
                            onOpenExpense = onOpenExpense,
                            onOpenEarning = onOpenEarning,
                            onOpenBill = onOpenBill,
                            onOpenTruck = onOpenTruck,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartSearchMatchCard(
    match: SmartSearchMatch,
    fleetData: FleetUiData,
    onOpenExpense: (Expense) -> Unit,
    onOpenEarning: (Earning) -> Unit,
    onOpenBill: (RecurringBill) -> Unit,
    onOpenTruck: (Truck) -> Unit,
) {
    val resolved: ResolvedMatchDisplay = when (match.recordType) {
        SmartMatchRecordType.EXPENSE -> {
            val exp = fleetData.expenses.firstOrNull { it.id == match.recordId } ?: return
            ResolvedMatchDisplay(
                title = exp.title,
                subtitle = "${exp.categoryEnum.shortLabel} · ${exp.truckName} · ${formatDateChip(exp.expenseDateMillis)}",
                amountLabel = formatCurrency(exp.amountCents),
                accentColor = MaterialTheme.colorScheme.primary,
                icon = Icons.Rounded.ReceiptLong,
                onClick = { onOpenExpense(exp) },
            )
        }
        SmartMatchRecordType.EARNING -> {
            val er = fleetData.earnings.firstOrNull { it.id == match.recordId } ?: return
            ResolvedMatchDisplay(
                title = er.title,
                subtitle = "Take-home ${formatPercent(er.clampedDriverPercent)} (${formatCurrency(er.driverTakeHomeCents)}) · ${er.statusEnum.label}",
                amountLabel = formatCurrency(er.amountCents),
                accentColor = DieselEmerald,
                icon = Icons.Rounded.TrendingUp,
                onClick = { onOpenEarning(er) },
            )
        }
        SmartMatchRecordType.BILL -> {
            val bill = fleetData.recurringBills.firstOrNull { it.id == match.recordId } ?: return
            ResolvedMatchDisplay(
                title = bill.title,
                subtitle = "${bill.frequencyEnum.label} · ${bill.truckName}",
                amountLabel = formatCurrency(bill.amountCents),
                accentColor = HighwayAmber,
                icon = Icons.Rounded.CalendarMonth,
                onClick = { onOpenBill(bill) },
            )
        }
        SmartMatchRecordType.TRUCK -> {
            val truck = fleetData.trucks.firstOrNull { it.id == match.recordId } ?: return
            ResolvedMatchDisplay(
                title = truck.name,
                subtitle = truck.specLine.ifBlank { "${truck.odometerMiles} mi" },
                amountLabel = if (truck.monthlyPaymentCents > 0L) "${formatCurrency(truck.monthlyPaymentCents)}/mo" else "Unit",
                accentColor = MaterialTheme.colorScheme.secondary,
                icon = Icons.Rounded.LocalShipping,
                onClick = { onOpenTruck(truck) },
            )
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = resolved.onClick)
            .testTag("smart_match_${match.recordType.name.lowercase()}_${match.recordId}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(resolved.accentColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = resolved.icon,
                            contentDescription = null,
                            tint = resolved.accentColor,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Text(
                        text = match.recordType.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = resolved.accentColor,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = resolved.accentColor.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = "${match.relevanceScore}% match",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = resolved.accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = resolved.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = resolved.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = resolved.amountLabel,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }

            Text(
                text = match.matchReason,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

private data class ResolvedMatchDisplay(
    val title: String,
    val subtitle: String,
    val amountLabel: String,
    val accentColor: androidx.compose.ui.graphics.Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val onClick: () -> Unit,
)
