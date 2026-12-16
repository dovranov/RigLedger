package com.example.ui.expenses

import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.formatCurrency
import com.example.ui.components.EmptyLedgerBanner
import com.example.ui.components.ExpenseListCard
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.TruckFilterRow
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.FleetUiData

@Composable
fun ExpensesLedgerScreen(
    data: FleetUiData,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onToggleAllTime: () -> Unit,
    onSelectTruckFilter: (String?) -> Unit,
    onSelectCategoryFilter: (ExpenseCategory?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onExpenseClick: (Expense) -> Unit,
    onAddExpenseClick: () -> Unit,
) {
    val filteredTotal = data.filteredExpenses.sumOf { it.amountCents }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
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
                )
            }

            item(key = "ledger_search") {
                OutlinedTextField(
                    value = data.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Search fuel, shop, vendor, state, notes…") },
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
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_search_input"),
                )
            }

            if (data.trucks.isNotEmpty()) {
                item(key = "ledger_trucks") {
                    TruckFilterRow(
                        trucks = data.trucks,
                        selectedTruckId = data.selectedTruckId,
                        onSelectTruck = onSelectTruckFilter,
                    )
                }
            }

            item(key = "ledger_categories") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = data.selectedCategory == null,
                        onClick = { onSelectCategoryFilter(null) },
                        label = { Text(stringResource(R.string.all_categories)) },
                        modifier = Modifier.testTag("filter_cat_all"),
                    )
                    ExpenseCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = data.selectedCategory == cat,
                            onClick = {
                                onSelectCategoryFilter(if (data.selectedCategory == cat) null else cat)
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = cat.icon,
                                    contentDescription = null,
                                    tint = if (data.selectedCategory == cat) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        cat.accentColor
                                    },
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            label = { Text(cat.shortLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                            modifier = Modifier.testTag("filter_cat_${cat.name.lowercase()}"),
                        )
                    }
                }
            }

            // Filtered Subtotal Strip
            item(key = "ledger_subtotal") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(14.dp),
                        ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${data.filteredExpenses.size} expense${if (data.filteredExpenses.size == 1) "" else "s"} shown",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = formatCurrency(filteredTotal),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("ledger_filtered_total"),
                        )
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
                            "Try switching months, clearing search, or tapping All Time to view older receipts."
                        },
                        buttonLabel = stringResource(R.string.action_log_expense),
                        onActionClick = onAddExpenseClick,
                        buttonTestTag = "empty_ledger_add_button",
                    )
                }
            } else {
                items(data.filteredExpenses, key = { it.id }) { expense ->
                    ExpenseListCard(
                        expense = expense,
                        onClick = { onExpenseClick(expense) },
                    )
                }
            }
        }
    }
}
