package com.example.ui.fleet

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Truck
import com.example.data.formatCurrency
import com.example.data.formatNumber
import com.example.data.formatSignedCurrency
import com.example.ui.components.EmptyLedgerBanner
import com.example.ui.components.FormulaBreakdownDialog
import com.example.ui.components.FormulaBreakdownSpec
import com.example.ui.components.FormulaInputRow
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DieselEmerald
import com.example.ui.theme.DieselEmeraldDark
import com.example.ui.theme.HighwayAmber
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.FleetUiData
import com.example.viewmodel.TruckSpendSummary
import java.util.Locale

@Composable
fun FleetScreen(
    data: FleetUiData,
    onAddTruckClick: () -> Unit,
    onEditTruckClick: (Truck) -> Unit,
    onUpdateOdometer: (truckId: String, miles: Long) -> Unit,
    onLogExpenseForTruck: (Truck) -> Unit,
) {
    var odometerDialogTruck by remember { mutableStateOf<Truck?>(null) }
    var activeFormulaSpec by remember { mutableStateOf<FormulaBreakdownSpec?>(null) }

    val activeSummaries = remember(data.truckSummaries) {
        data.truckSummaries.filter { !it.truck.archived }
    }

    fun buildTruckPnlFormula(summary: TruckSpendSummary): FormulaBreakdownSpec {
        val marginStr = summary.periodProfitMarginPercent?.let {
            String.format(Locale.US, "%.1f%%", it)
        } ?: "—"
        val cpmStr = summary.periodCostPerMile?.let {
            String.format(Locale.US, "$%.2f/mi", it)
        } ?: "—"
        val rpmStr = summary.periodRevenuePerMile?.let {
            String.format(Locale.US, "$%.2f/mi", it)
        } ?: "—"
        val milesDetail = if (summary.periodMiles > 0L && summary.periodMilesSourceLabel.isNotBlank()) {
            "${formatNumber(summary.periodMiles)} mi (${summary.periodMilesSourceLabel})"
        } else {
            "No miles logged for this truck in ${data.periodDisplayLabel}"
        }
        return FormulaBreakdownSpec(
            title = "${summary.truck.name} · Unit P&L",
            subtitle = data.periodDisplayLabel,
            resultLabel = "Period Net Profit",
            resultValue = formatSignedCurrency(summary.periodNetProfitCents),
            isPositive = summary.periodNetProfitCents >= 0L,
            formulaExpression = "Driver Take-Home − Unit Expenses = Net Profit",
            inputs = listOf(
                FormulaInputRow(
                    label = "Gross Load Revenue",
                    value = formatCurrency(summary.periodEarningsCents),
                    detail = "${summary.periodLoadCount} load${if (summary.periodLoadCount == 1) "" else "s"} assigned to unit",
                ),
                FormulaInputRow(
                    label = "Driver Take-Home",
                    value = formatCurrency(summary.periodDriverTakeHomeCents),
                    detail = "After carrier/dispatch share",
                ),
                FormulaInputRow(
                    label = "Unit Operating Expenses",
                    value = "−${formatCurrency(summary.periodSpendCents)}",
                    detail = "${summary.periodExpenseCount} expense${if (summary.periodExpenseCount == 1) "" else "s"} in period",
                    isDeduction = true,
                ),
                FormulaInputRow(
                    label = "Profit Margin",
                    value = marginStr,
                    detail = "Net Profit ÷ Driver Take-Home",
                ),
                FormulaInputRow(
                    label = "Unit Cost / Mile",
                    value = cpmStr,
                    detail = milesDetail,
                ),
                FormulaInputRow(
                    label = "Unit Take-Home / Mile",
                    value = rpmStr,
                    detail = if (summary.periodMiles > 0L) "Driver Take-Home ÷ ${formatNumber(summary.periodMiles)} mi" else "Log loaded miles or fuel odometer readings",
                ),
            ),
            note = "Fleet-general expenses (not assigned to a specific truck) are excluded from individual unit P&L so you can compare rigs apples-to-apples.",
        )
    }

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
            item(key = "fleet_header") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ACTIVE FLEET · ${data.periodDisplayLabel.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(2.dp))
                            val activeCount = activeSummaries.size
                            Text(
                                text = "$activeCount Truck${if (activeCount == 1) "" else "s"} Tracked",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            val totalMonthlyNotes = data.trucks
                                .filter { !it.archived }
                                .sumOf { it.monthlyPaymentCents + it.monthlyInsuranceCents }
                            if (totalMonthlyNotes > 0L) {
                                Text(
                                    text = "Notes + Ins: ${formatCurrency(totalMonthlyNotes)}/mo",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = MonoFontFamily,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Button(
                            onClick = onAddTruckClick,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("add_truck_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.action_add_truck))
                        }
                    }
                }
            }

            if (activeSummaries.size >= 2) {
                item(key = "fleet_unit_comparison") {
                    PerUnitPnlComparisonCard(
                        summaries = activeSummaries,
                        periodLabel = data.periodDisplayLabel,
                        onInspectUnit = { summary -> activeFormulaSpec = buildTruckPnlFormula(summary) },
                    )
                }
            }

            if (data.truckSummaries.isEmpty()) {
                item(key = "fleet_empty") {
                    EmptyLedgerBanner(
                        title = "Add Your First Rig",
                        subtitle = "Track each truck's odometer, monthly payment, insurance cost, fuel totals, and per-unit P&L in one place.",
                        buttonLabel = stringResource(R.string.action_add_truck),
                        onActionClick = onAddTruckClick,
                        buttonTestTag = "empty_fleet_add_truck_button",
                    )
                }
            } else {
                items(data.truckSummaries, key = { it.truck.id }) { summary ->
                    TruckProfileCard(
                        summary = summary,
                        periodLabel = data.periodDisplayLabel,
                        onEdit = { onEditTruckClick(summary.truck) },
                        onUpdateMilesClick = { odometerDialogTruck = summary.truck },
                        onLogExpenseClick = { onLogExpenseForTruck(summary.truck) },
                        onInspectPnlMath = { activeFormulaSpec = buildTruckPnlFormula(summary) },
                    )
                }
            }
        }
    }

    odometerDialogTruck?.let { truck ->
        QuickOdometerDialog(
            truck = truck,
            onDismiss = { odometerDialogTruck = null },
            onConfirm = { newMiles ->
                onUpdateOdometer(truck.id, newMiles)
                odometerDialogTruck = null
            },
        )
    }

    activeFormulaSpec?.let { spec ->
        FormulaBreakdownDialog(
            spec = spec,
            onDismiss = { activeFormulaSpec = null },
        )
    }
}

@Composable
private fun PerUnitPnlComparisonCard(
    summaries: List<TruckSpendSummary>,
    periodLabel: String,
    onInspectUnit: (TruckSpendSummary) -> Unit,
) {
    val ranked = remember(summaries) {
        summaries.sortedByDescending { it.periodNetProfitCents }
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("fleet_unit_comparison_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.TrendingUp,
                        contentDescription = null,
                        tint = HighwayAmber,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Per-Unit P&L Ranking",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = periodLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            ranked.forEachIndexed { index, summary ->
                if (index > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                }
                val isPositive = summary.periodNetProfitCents >= 0L
                val netColor = if (isPositive) DieselEmeraldDark else CrimsonAlert
                val marginText = summary.periodProfitMarginPercent?.let {
                    String.format(Locale.US, "%.1f%% margin", it)
                } ?: "No revenue"
                val cpmText = summary.periodCostPerMile?.let {
                    String.format(Locale.US, "$%.2f/mi cost", it)
                } ?: "Cost/mi —"

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onInspectUnit(summary) }
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                        .testTag("fleet_rank_row_${summary.truck.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "#${index + 1} · ${summary.truck.name}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "$marginText · $cpmText",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = formatSignedCurrency(summary.periodNetProfitCents),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = netColor,
                        )
                        Text(
                            text = "Tap for math",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TruckProfileCard(
    summary: TruckSpendSummary,
    periodLabel: String,
    onEdit: () -> Unit,
    onUpdateMilesClick: () -> Unit,
    onLogExpenseClick: () -> Unit,
    onInspectPnlMath: () -> Unit,
) {
    val truck = summary.truck
    val periodNetColor = if (summary.periodNetProfitCents >= 0L) DieselEmeraldDark else CrimsonAlert
    val marginStr = summary.periodProfitMarginPercent?.let {
        String.format(Locale.US, "%.1f%%", it)
    } ?: "—"
    val cpmStr = summary.periodCostPerMile?.let {
        String.format(Locale.US, "$%.2f/mi", it)
    } ?: "—"
    val rpmStr = summary.periodRevenuePerMile?.let {
        String.format(Locale.US, "$%.2f/mi", it)
    } ?: "—"

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onEdit)
            .testTag("truck_card_${truck.id}"),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalShipping,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = truck.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        truck.unitNumber?.takeIf { it.isNotBlank() }?.let { unit ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                            ) {
                                Text(
                                    text = unit,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = MonoFontFamily,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                    val subtitle = buildList {
                        truck.specLine.takeIf { it.isNotBlank() }?.let { add(it) }
                        truck.plateNumber?.takeIf { it.isNotBlank() }?.let { add("Plate $it") }
                    }.joinToString(" · ")
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("truck_edit_${truck.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.action_edit),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Per-Unit Period P&L Panel (tappable to inspect exact math)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onInspectPnlMath)
                    .testTag("truck_pnl_card_${truck.id}"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "UNIT P&L · ${periodLabel.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = formatSignedCurrency(summary.periodNetProfitCents),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = periodNetColor,
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = periodNetColor.copy(alpha = 0.13f),
                                ) {
                                    Text(
                                        text = "Margin $marginStr",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = periodNetColor,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                        TextButton(
                            onClick = onInspectPnlMath,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("truck_pnl_math_${truck.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Calculate,
                                contentDescription = "Show unit P&L math",
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Math",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TruckStatTile(
                            label = "Take-Home",
                            value = formatCurrency(summary.periodDriverTakeHomeCents),
                            valueColor = DieselEmerald,
                            modifier = Modifier.weight(1f),
                        )
                        TruckStatTile(
                            label = "Period Exp.",
                            value = formatCurrency(summary.periodSpendCents),
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TruckStatTile(
                            label = "Cost / Mi",
                            value = cpmStr,
                            modifier = Modifier.weight(1f),
                        )
                        TruckStatTile(
                            label = "Rev / Mi",
                            value = rpmStr,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    if (summary.periodMiles > 0L) {
                        Text(
                            text = "Unit miles: ${formatNumber(summary.periodMiles)} mi (${summary.periodMilesSourceLabel})",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // 3 Lifetime Telemetry stat tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TruckStatTile(
                    label = "All-Time Spend",
                    value = formatCurrency(summary.totalSpendCents),
                    modifier = Modifier.weight(1f),
                )
                TruckStatTile(
                    label = "Fuel Spend",
                    value = formatCurrency(summary.fuelSpendCents),
                    modifier = Modifier.weight(1f),
                )
                TruckStatTile(
                    label = "Repairs / PM",
                    value = formatCurrency(summary.repairsSpendCents),
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(10.dp))

            // Odometer + Monthly Payment reference bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${formatNumber(truck.odometerMiles)} mi",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (truck.monthlyPaymentCents > 0L) {
                    Text(
                        text = "Note: ${formatCurrency(truck.monthlyPaymentCents)}/mo",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onUpdateMilesClick,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("truck_odometer_button_${truck.id}"),
                ) {
                    Text("Update Miles", style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = onLogExpenseClick,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("truck_log_expense_button_${truck.id}"),
                ) {
                    Text("Log Expense", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun TruckStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
            ),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun QuickOdometerDialog(
    truck: Truck,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
) {
    var milesText by remember { mutableStateOf(truck.odometerMiles.toString()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update Odometer · ${truck.name}") },
        text = {
            Column {
                OutlinedTextField(
                    value = milesText,
                    onValueChange = {
                        milesText = it.filter { ch -> ch.isDigit() }
                        error = null
                    },
                    label = { Text("Current Odometer (miles)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = error != null,
                    supportingText = error?.let { msg -> { Text(msg) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("odometer_dialog_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = milesText.toLongOrNull()
                    if (parsed == null || parsed !in 0L..5_000_000L) {
                        error = "Enter a valid reading (0 – 5,000,000)"
                    } else {
                        onConfirm(parsed)
                    }
                },
                modifier = Modifier.testTag("odometer_dialog_save"),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
