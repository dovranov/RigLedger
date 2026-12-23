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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.formatCompactCurrency
import com.example.data.formatCurrency
import com.example.data.formatNumber
import com.example.ui.theme.CatFuelColor
import com.example.ui.theme.CrimsonAlertDark
import com.example.ui.theme.DieselEmerald
import com.example.ui.theme.DieselEmeraldDark
import com.example.ui.theme.HighwayAmber
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.FleetUiData
import com.example.viewmodel.TruckSpendSummary
import java.util.Locale
import kotlin.math.abs

@Composable
fun MonthDeltaBadge(
    changePercent: Double,
    modifier: Modifier = Modifier,
) {
    val isIncrease = changePercent > 0.0
    val tint = if (isIncrease) CrimsonAlertDark else DieselEmeraldDark
    val bg = tint.copy(alpha = 0.16f)
    val icon = if (isIncrease) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown
    val sign = if (isIncrease) "+" else "-"

    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        modifier = modifier.testTag("dashboard_mom_delta_badge"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(13.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = String.format(Locale.US, "%s%.0f%% vs last mo", sign, abs(changePercent)),
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                color = tint,
            )
        }
    }
}

/**
 * Dedicated Fuel Consumption Metrics dashboard card aggregating diesel spend,
 * total gallons, average $/gal, estimated MPG, fuel $/mi, and top IFTA state purchases.
 */
@Composable
fun FuelConsumptionDashboardCard(
    data: FleetUiData,
    onLogFuelClick: () -> Unit,
    onOpenFuelCalculator: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            .testTag("dashboard_fuel_metrics_card"),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Card Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(CatFuelColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalGasStation,
                            contentDescription = null,
                            tint = CatFuelColor,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Fuel Consumption Metrics",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        val fillLabel = when (data.fuelFillUpCount) {
                            0 -> "No fuel fill-ups logged in period"
                            1 -> "1 diesel fill-up logged"
                            else -> "${data.fuelFillUpCount} diesel fill-ups logged"
                        }
                        Text(
                            text = fillLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                FilledTonalButton(
                    onClick = onLogFuelClick,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = CatFuelColor.copy(alpha = 0.14f),
                        contentColor = CatFuelColor,
                    ),
                    modifier = Modifier.testTag("dashboard_log_fuel_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Fuel", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                }
            }

            // 2x2 Telemetry Grid: Total Gallons, Avg $/Gal, Fuel Spend & Share, Est. MPG / $/mi
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TelemetryMetricTile(
                    label = "Total Gallons",
                    value = if (data.fuelTotalGallons > 0.0) {
                        String.format(Locale.US, "%.1f gal", data.fuelTotalGallons)
                    } else {
                        "—"
                    },
                    detail = if (data.fuelFillUpCount > 0 && data.fuelTotalGallons > 0.0) {
                        String.format(Locale.US, "Avg %.0f gal / fill", data.fuelTotalGallons / data.fuelFillUpCount)
                    } else {
                        "Log gallons on fill-ups"
                    },
                    accent = CatFuelColor,
                    modifier = Modifier.weight(1f),
                )
                TelemetryMetricTile(
                    label = "Avg Price / Gal",
                    value = data.averageFuelPricePerGallon?.let {
                        String.format(Locale.US, "$%.2f", it)
                    } ?: "—",
                    detail = data.fuelShareOfSpendPercent?.let {
                        String.format(Locale.US, "%.0f%% of period spend", it)
                    } ?: "Diesel share of budget",
                    accent = HighwayAmber,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TelemetryMetricTile(
                    label = "Diesel Spend",
                    value = formatCurrency(data.fuelSpendCents),
                    detail = data.fuelCostPerMile?.let {
                        String.format(Locale.US, "$%.2f fuel / loaded mi", it)
                    } ?: "Total fuel & DEF",
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                TelemetryMetricTile(
                    label = "Est. Fleet MPG",
                    value = data.estimatedFleetMpg?.let {
                        String.format(Locale.US, "%.1f mpg", it)
                    } ?: "—",
                    detail = if (data.activeFleetTrackedMiles > 0L) {
                        "${formatNumber(data.activeFleetTrackedMiles)} tracked mi"
                    } else {
                        "Open calc or log miles"
                    },
                    accent = DieselEmerald,
                    modifier = Modifier.weight(1f),
                )
            }

            OutlinedButton(
                onClick = onOpenFuelCalculator,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("dashboard_open_fuel_calc_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Calculate,
                    contentDescription = null,
                    tint = CatFuelColor,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Open MPG & Fuel Cost / Mile Calculator",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            // IFTA Fuel Purchases by State (when state codes are logged)
            if (data.fuelByState.isNotEmpty()) {
                val maxGallons = data.fuelByState.maxOf { it.gallons }.coerceAtLeast(1.0)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "IFTA Fuel by State",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    data.fuelByState.forEach { stateItem ->
                        val fraction = if (stateItem.gallons > 0.0) {
                            (stateItem.gallons / maxGallons).toFloat().coerceIn(0.08f, 1f)
                        } else {
                            0.12f
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${stateItem.stateCode} · ${stateItem.fillCount} fill${if (stateItem.fillCount == 1) "" else "s"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "%.1f gal · %s",
                                        stateItem.gallons,
                                        formatCurrency(stateItem.spendCents),
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraction)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(CatFuelColor),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Dedicated Active Truck Statistics dashboard card aggregating active/archived truck count,
 * combined fleet odometer, fixed monthly truck commitments, and per-truck comparative spend rows.
 */
@Composable
fun ActiveFleetStatsDashboardCard(
    data: FleetUiData,
    onSelectTruckFilter: (String?) -> Unit,
    onOpenFleet: () -> Unit,
    onAddTruck: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeSummaries = data.truckSummaries
        .filter { !it.truck.archived }
        .sortedByDescending { it.periodSpendCents }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            .testTag("dashboard_active_trucks_card"),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalShipping,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Active Truck Statistics",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        val sub = buildString {
                            append("${data.activeTruckCount} active")
                            if (data.archivedTruckCount > 0) {
                                append(" · ${data.archivedTruckCount} archived")
                            }
                        }
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                TextButton(
                    onClick = if (data.activeTruckCount == 0) onAddTruck else onOpenFleet,
                    modifier = Modifier.testTag("dashboard_manage_fleet_button"),
                ) {
                    Text(if (data.activeTruckCount == 0) "Add Truck" else "Manage")
                }
            }

            // Fleet-Wide Active Summary Strip (3 compact KPIs)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TelemetryMetricTile(
                    label = "Active Units",
                    value = data.activeTruckCount.toString(),
                    detail = data.avgSpendPerActiveTruckCents?.let {
                        "${formatCompactCurrency(it)}/truck"
                    } ?: "No units yet",
                    accent = DieselEmerald,
                    modifier = Modifier.weight(1f),
                )
                TelemetryMetricTile(
                    label = "Fleet Odometer",
                    value = if (data.activeFleetOdometerMiles > 0L) {
                        formatCompactMiles(data.activeFleetOdometerMiles)
                    } else {
                        "0 mi"
                    },
                    detail = "Combined miles",
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                TelemetryMetricTile(
                    label = "Fixed Notes",
                    value = formatCompactCurrency(data.activeFleetFixedMonthlyCents),
                    detail = "Notes + Ins / mo",
                    accent = HighwayAmber,
                    modifier = Modifier.weight(1f),
                )
            }

            if (activeSummaries.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "Add your first truck to unlock per-unit stats",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "Track odometer readings, monthly truck notes, insurance, diesel gallons, and cost per truck.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                val maxPeriodSpend = activeSummaries.maxOf { it.periodSpendCents }.coerceAtLeast(1L)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    activeSummaries.take(5).forEach { summary ->
                        ActiveTruckStatRow(
                            summary = summary,
                            maxPeriodSpendCents = maxPeriodSpend,
                            isSelected = data.selectedTruckId == summary.truck.id,
                            onClick = {
                                val next = if (data.selectedTruckId == summary.truck.id) null else summary.truck.id
                                onSelectTruckFilter(next)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveTruckStatRow(
    summary: TruckSpendSummary,
    maxPeriodSpendCents: Long,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val barFraction = if (summary.periodSpendCents > 0L) {
        (summary.periodSpendCents.toFloat() / maxPeriodSpendCents.toFloat()).coerceIn(0.06f, 1f)
    } else {
        0f
    }

    val containerBg = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val borderColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(containerBg)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
            .testTag("dashboard_truck_row_${summary.truck.id}"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = summary.truck.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = buildString {
                            append("${formatNumber(summary.truck.odometerMiles)} mi")
                            if (summary.periodFuelGallons > 0.0) {
                                append(String.format(Locale.US, " · %.0f gal", summary.periodFuelGallons))
                            }
                            if (summary.truck.monthlyPaymentCents > 0L) {
                                append(" · Note ${formatCompactCurrency(summary.truck.monthlyPaymentCents)}")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatCurrency(summary.periodSpendCents),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Text(
                    text = if (isSelected) "Filtered" else "Period spend",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            if (barFraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(barFraction)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.primary),
                )
            }
        }
    }
}

@Composable
private fun TelemetryMetricTile(
    label: String,
    value: String,
    detail: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = detail,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun formatCompactMiles(miles: Long): String {
    return when {
        miles >= 1_000_000L -> String.format(Locale.US, "%.1fM mi", miles / 1_000_000.0)
        miles >= 10_000L -> String.format(Locale.US, "%.0fk mi", miles / 1_000.0)
        else -> "${formatNumber(miles)} mi"
    }
}
