package com.example.ui.fuel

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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.FLEET_GENERAL_TRUCK_ID
import com.example.data.FLEET_GENERAL_TRUCK_NAME
import com.example.data.LedgerPeriodMode
import com.example.data.PaymentMethod
import com.example.data.Truck
import com.example.data.formatCurrency
import com.example.data.formatMonthLabel
import com.example.data.formatNumber
import com.example.ui.components.EmptyLedgerBanner
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.AsphaltElevated
import com.example.ui.theme.AsphaltSlate
import com.example.ui.theme.CatFuelColor
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DieselEmerald
import com.example.ui.theme.DieselEmeraldDark
import com.example.ui.theme.HighwayAmber
import com.example.ui.theme.HighwayAmberBright
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.FleetUiData
import com.example.viewmodel.FuelMilesSource
import com.example.viewmodel.TruckFuelEfficiency
import java.util.Locale
import kotlin.math.roundToLong
import kotlinx.coroutines.launch

private enum class DistanceInputMode { MILES, ODOMETER }
private enum class CostInputMode { PRICE_PER_GALLON, TOTAL_SPEND }

private data class FuelCalcComputation(
    val effectiveMiles: Double?,
    val odometerError: String?,
    val gallons: Double?,
    val effectivePpg: Double?,
    val totalCostDollars: Double?,
    val totalCostCents: Long?,
    val mpg: Double?,
    val costPerMile: Double?,
    val projected10kGallons: Double?,
    val projected10kCostCents: Long?,
    val tankRangeMiles: Double?,
)

@Composable
fun FuelCalculatorScreen(
    data: FleetUiData,
    isSaving: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onToggleAllTime: () -> Unit,
    onSelectPeriodMode: (LedgerPeriodMode) -> Unit = {},
    onSaveCalculatedFuelExpense: (Expense) -> Unit,
    onLogFuelForTruck: (Truck) -> Unit,
    onAddTruckClick: () -> Unit,
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val activeTruckStats = data.activeTruckFuelStats
    var selectedCalcTruckId by rememberSaveable { mutableStateOf<String?>(null) }
    var distanceMode by rememberSaveable { mutableStateOf(DistanceInputMode.MILES) }
    var costMode by rememberSaveable { mutableStateOf(CostInputMode.PRICE_PER_GALLON) }

    var milesText by rememberSaveable { mutableStateOf("") }
    var startOdoText by rememberSaveable { mutableStateOf("") }
    var endOdoText by rememberSaveable { mutableStateOf("") }
    var gallonsText by rememberSaveable { mutableStateOf("") }
    var pricePerGalText by rememberSaveable {
        mutableStateOf(
            data.activeFleetAvgFuelPpg?.let { String.format(Locale.US, "%.2f", it) } ?: ""
        )
    }
    var totalSpendText by rememberSaveable { mutableStateOf("") }

    val selectedTruckStat = remember(activeTruckStats, selectedCalcTruckId) {
        selectedCalcTruckId?.let { id -> activeTruckStats.firstOrNull { it.truck.id == id } }
    }

    val loadTruckIntoCalculator: (TruckFuelEfficiency) -> Unit = { stat ->
        selectedCalcTruckId = stat.truck.id
        if (stat.trackedMiles > 0L) {
            distanceMode = DistanceInputMode.MILES
            milesText = stat.trackedMiles.toString()
        } else if (stat.latestOdometerMiles > 0L) {
            startOdoText = stat.latestOdometerMiles.toString()
            endOdoText = ""
        }
        if (stat.totalGallons > 0.0) {
            gallonsText = String.format(Locale.US, "%.1f", stat.totalGallons)
        }
        val ppg = stat.avgPricePerGallon ?: data.activeFleetAvgFuelPpg
        if (ppg != null && ppg > 0.0) {
            costMode = CostInputMode.PRICE_PER_GALLON
            pricePerGalText = String.format(Locale.US, "%.2f", ppg)
            totalSpendText = if (stat.totalFuelSpendCents > 0L) {
                String.format(Locale.US, "%.2f", stat.totalFuelSpendCents / 100.0)
            } else {
                ""
            }
        } else if (stat.totalFuelSpendCents > 0L) {
            costMode = CostInputMode.TOTAL_SPEND
            totalSpendText = String.format(Locale.US, "%.2f", stat.totalFuelSpendCents / 100.0)
        }
    }

    val calculation = remember(
        distanceMode,
        costMode,
        milesText,
        startOdoText,
        endOdoText,
        gallonsText,
        pricePerGalText,
        totalSpendText,
        selectedTruckStat,
    ) {
        computeFuelCalculation(
            distanceMode = distanceMode,
            costMode = costMode,
            milesText = milesText,
            startOdoText = startOdoText,
            endOdoText = endOdoText,
            gallonsText = gallonsText,
            pricePerGalText = pricePerGalText,
            totalSpendText = totalSpendText,
            fuelTankGallons = selectedTruckStat?.truck?.fuelTankGallons,
        )
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Period selector for Active Fleet MPG & $/mi stats
            item(key = "fuel_calc_month_selector") {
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

            // Hero Card: Active Fleet Blended MPG & Fuel Cost/Mile
            item(key = "fuel_calc_fleet_hero") {
                ActiveFleetEfficiencyHeroCard(data = data)
            }

            // Interactive MPG & Fuel Cost/Mile Calculator
            item(key = "fuel_calc_interactive") {
                InteractiveMpgCalculatorCard(
                    activeTruckStats = activeTruckStats,
                    selectedTruckStat = selectedTruckStat,
                    distanceMode = distanceMode,
                    costMode = costMode,
                    milesText = milesText,
                    startOdoText = startOdoText,
                    endOdoText = endOdoText,
                    gallonsText = gallonsText,
                    pricePerGalText = pricePerGalText,
                    totalSpendText = totalSpendText,
                    calculation = calculation,
                    isSaving = isSaving,
                    onSelectCustom = { selectedCalcTruckId = null },
                    onSelectTruck = loadTruckIntoCalculator,
                    onDistanceModeChange = { distanceMode = it },
                    onCostModeChange = { costMode = it },
                    onMilesChange = { milesText = filterDecimalInput(it) },
                    onStartOdoChange = { startOdoText = it.filter(Char::isDigit).take(7) },
                    onEndOdoChange = { endOdoText = it.filter(Char::isDigit).take(7) },
                    onGallonsChange = { gallonsText = filterDecimalInput(it) },
                    onPricePerGalChange = { pricePerGalText = filterDecimalInput(it) },
                    onTotalSpendChange = { totalSpendText = filterDecimalInput(it) },
                    onReset = {
                        milesText = ""
                        startOdoText = selectedTruckStat?.latestOdometerMiles?.takeIf { it > 0L }?.toString().orEmpty()
                        endOdoText = ""
                        gallonsText = ""
                        pricePerGalText = data.activeFleetAvgFuelPpg?.let {
                            String.format(Locale.US, "%.2f", it)
                        }.orEmpty()
                        totalSpendText = ""
                    },
                    onSaveFillUp = {
                        val gallons = calculation.gallons ?: return@InteractiveMpgCalculatorCard
                        val totalCents = calculation.totalCostCents ?: return@InteractiveMpgCalculatorCard
                        if (gallons <= 0.0 || totalCents <= 0L) return@InteractiveMpgCalculatorCard

                        val truck = selectedTruckStat?.truck
                        val endOdo = if (distanceMode == DistanceInputMode.ODOMETER) {
                            endOdoText.toLongOrNull()
                        } else {
                            null
                        }
                        val mpgLabel = calculation.mpg?.let { String.format(Locale.US, "%.2f MPG", it) }
                        val cpmLabel = calculation.costPerMile?.let { String.format(Locale.US, "$%.3f/mi", it) }
                        val milesVal = calculation.effectiveMiles?.roundToLong()

                        val title = if (mpgLabel != null) {
                            "Diesel Fill-Up · $mpgLabel"
                        } else {
                            "Diesel Fill-Up"
                        }
                        val notes = buildList {
                            if (milesVal != null && milesVal > 0L) add("${formatNumber(milesVal)} mi driven")
                            if (mpgLabel != null) add(mpgLabel)
                            if (cpmLabel != null) add("Fuel $cpmLabel")
                        }.joinToString(" · ").takeIf { it.isNotBlank() }

                        onSaveCalculatedFuelExpense(
                            Expense(
                                truckId = truck?.id ?: FLEET_GENERAL_TRUCK_ID,
                                truckName = truck?.name ?: FLEET_GENERAL_TRUCK_NAME,
                                category = ExpenseCategory.FUEL.name,
                                title = title,
                                amountCents = totalCents,
                                expenseDateMillis = System.currentTimeMillis(),
                                paymentMethod = PaymentMethod.FUEL_CARD.name,
                                taxDeductible = true,
                                gallons = gallons,
                                odometerMiles = endOdo,
                                notes = notes,
                            )
                        )
                    },
                )
            }

            // Section Header: Per-Truck Active Fleet Efficiency Breakdown
            item(key = "fuel_calc_fleet_header") {
                SectionHeader(
                    title = "Active Fleet MPG & Cost / Mile",
                    actionLabel = "${activeTruckStats.size} Active",
                )
            }

            if (activeTruckStats.isEmpty()) {
                item(key = "fuel_calc_no_trucks") {
                    EmptyLedgerBanner(
                        title = "No Active Trucks Yet",
                        subtitle = "Add your fleet trucks to automatically track per-truck MPG, fuel cost per mile, and tank range across every fill-up.",
                        buttonLabel = stringResource(R.string.action_add_truck),
                        onActionClick = onAddTruckClick,
                        buttonTestTag = "fuel_calc_add_truck_button",
                    )
                }
            } else {
                val fleetMaxMpg = activeTruckStats.mapNotNull { it.mpg }.maxOrNull()?.coerceAtLeast(8.0) ?: 10.0
                items(activeTruckStats, key = { it.truck.id }) { stat ->
                    ActiveTruckEfficiencyCard(
                        stat = stat,
                        maxMpgScale = fleetMaxMpg,
                        isSelectedInCalc = selectedCalcTruckId == stat.truck.id,
                        onLoadIntoCalculator = {
                            loadTruckIntoCalculator(stat)
                            scope.launch { listState.animateScrollToItem(2) }
                        },
                        onLogFuelClick = { onLogFuelForTruck(stat.truck) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveFleetEfficiencyHeroCard(data: FleetUiData) {
    val periodLabel = data.periodDisplayLabel.ifBlank {
        data.selectedMonthKey?.let { formatMonthLabel(it) } ?: "All-Time Fleet Efficiency"
    }
    val bestTruck = data.activeTruckFuelStats.firstOrNull { it.mpg != null }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(AsphaltDeep, AsphaltSlate, AsphaltElevated)
                )
            )
            .border(1.dp, HighwayAmberBright.copy(alpha = 0.28f), RoundedCornerShape(24.dp))
            .padding(20.dp)
            .testTag("fuel_calc_hero_card"),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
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
                        text = "${data.activeTruckCount} active truck${if (data.activeTruckCount == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFD5DFEA),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            // Primary Dual KPI: Blended Fleet MPG & Fuel Cost / Mile
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                        .padding(14.dp),
                ) {
                    Text(
                        text = "FLEET MPG",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF9EB0C4),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = data.activeFleetBlendedMpg?.let {
                            String.format(Locale.US, "%.2f", it)
                        } ?: "—",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = if (data.activeFleetBlendedMpg != null) DieselEmeraldDark else Color.White,
                        modifier = Modifier.testTag("hero_fleet_mpg_value"),
                    )
                    Text(
                        text = if (data.activeFleetTrackedMiles > 0L) {
                            "${formatNumber(data.activeFleetTrackedMiles)} tracked mi"
                        } else {
                            "Log miles & gallons"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF9EB0C4),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                        .padding(14.dp),
                ) {
                    Text(
                        text = "FUEL COST / MI",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF9EB0C4),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = data.activeFleetFuelCostPerMile?.let {
                            String.format(Locale.US, "$%.3f", it)
                        } ?: "—",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = HighwayAmberBright,
                        modifier = Modifier.testTag("hero_fleet_cpm_value"),
                    )
                    Text(
                        text = data.activeFleetAvgFuelPpg?.let {
                            String.format(Locale.US, "Avg $%.2f / gal", it)
                        } ?: "Avg diesel price",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF9EB0C4),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Secondary telemetry footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = String.format(
                        Locale.US,
                        "Fuel: %s · %.1f gal",
                        formatCurrency(data.activeFleetFuelSpendCents),
                        data.activeFleetFuelGallons,
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = Color(0xFFB4C3D4),
                )
                if (bestTruck != null && bestTruck.mpg != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = DieselEmeraldDark,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = String.format(
                                Locale.US,
                                "%s · %.1f mpg",
                                bestTruck.truck.name,
                                bestTruck.mpg,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = DieselEmeraldDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveMpgCalculatorCard(
    activeTruckStats: List<TruckFuelEfficiency>,
    selectedTruckStat: TruckFuelEfficiency?,
    distanceMode: DistanceInputMode,
    costMode: CostInputMode,
    milesText: String,
    startOdoText: String,
    endOdoText: String,
    gallonsText: String,
    pricePerGalText: String,
    totalSpendText: String,
    calculation: FuelCalcComputation,
    isSaving: Boolean,
    onSelectCustom: () -> Unit,
    onSelectTruck: (TruckFuelEfficiency) -> Unit,
    onDistanceModeChange: (DistanceInputMode) -> Unit,
    onCostModeChange: (CostInputMode) -> Unit,
    onMilesChange: (String) -> Unit,
    onStartOdoChange: (String) -> Unit,
    onEndOdoChange: (String) -> Unit,
    onGallonsChange: (String) -> Unit,
    onPricePerGalChange: (String) -> Unit,
    onTotalSpendChange: (String) -> Unit,
    onReset: () -> Unit,
    onSaveFillUp: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
            .testTag("interactive_mpg_calculator_card"),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Calculate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.fuel_calc_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.fuel_calc_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Active Truck Selector Chips
            if (activeTruckStats.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Truck Context (tap to pre-fill)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = selectedTruckStat == null,
                            onClick = onSelectCustom,
                            label = { Text("Custom") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                            modifier = Modifier.testTag("fuel_calc_truck_custom"),
                        )
                        activeTruckStats.forEach { stat ->
                            val isSelected = selectedTruckStat?.truck?.id == stat.truck.id
                            FilterChip(
                                selected = isSelected,
                                onClick = { onSelectTruck(stat) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalShipping,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                label = { Text(stat.truck.name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                modifier = Modifier.testTag("fuel_calc_truck_${stat.truck.id}"),
                            )
                        }
                    }
                }
            }

            // Distance Mode Selector: Miles Driven vs Start/End Odometer
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = distanceMode == DistanceInputMode.MILES,
                    onClick = { onDistanceModeChange(DistanceInputMode.MILES) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("fuel_calc_mode_miles"),
                ) {
                    Text(stringResource(R.string.fuel_calc_mode_miles))
                }
                SegmentedButton(
                    selected = distanceMode == DistanceInputMode.ODOMETER,
                    onClick = { onDistanceModeChange(DistanceInputMode.ODOMETER) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("fuel_calc_mode_odometer"),
                ) {
                    Text(stringResource(R.string.fuel_calc_mode_odometer))
                }
            }

            // Distance Inputs
            if (distanceMode == DistanceInputMode.MILES) {
                OutlinedTextField(
                    value = milesText,
                    onValueChange = onMilesChange,
                    label = { Text("Miles Driven") },
                    placeholder = { Text("e.g. 640") },
                    suffix = { Text("mi") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fuel_calc_miles_input"),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(500, 1000, 2500, 10000).forEach { preset ->
                        AssistChip(
                            onClick = { onMilesChange(preset.toString()) },
                            label = { Text("${formatNumber(preset.toLong())} mi") },
                            modifier = Modifier.testTag("fuel_calc_preset_$preset"),
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = startOdoText,
                        onValueChange = onStartOdoChange,
                        label = { Text("Start Odo") },
                        placeholder = { Text("412000") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fuel_calc_start_odo_input"),
                    )
                    OutlinedTextField(
                        value = endOdoText,
                        onValueChange = onEndOdoChange,
                        label = { Text("End Odo") },
                        placeholder = { Text("412640") },
                        singleLine = true,
                        isError = calculation.odometerError != null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fuel_calc_end_odo_input"),
                    )
                }
                if (calculation.odometerError != null) {
                    Text(
                        text = calculation.odometerError,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                } else if (calculation.effectiveMiles != null) {
                    Text(
                        text = "Trip distance: ${formatNumber(calculation.effectiveMiles.roundToLong())} miles",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            // Cost Input Mode Toggle: $/Gal vs Total Spend
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = costMode == CostInputMode.PRICE_PER_GALLON,
                    onClick = { onCostModeChange(CostInputMode.PRICE_PER_GALLON) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("fuel_calc_cost_mode_ppg"),
                ) {
                    Text(stringResource(R.string.fuel_calc_cost_ppg))
                }
                SegmentedButton(
                    selected = costMode == CostInputMode.TOTAL_SPEND,
                    onClick = { onCostModeChange(CostInputMode.TOTAL_SPEND) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("fuel_calc_cost_mode_total"),
                ) {
                    Text(stringResource(R.string.fuel_calc_cost_total))
                }
            }

            // Gallons + Price/Total Inputs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = gallonsText,
                    onValueChange = onGallonsChange,
                    label = { Text("Gallons") },
                    placeholder = { Text("95.5") },
                    suffix = { Text("gal") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("fuel_calc_gallons_input"),
                )
                if (costMode == CostInputMode.PRICE_PER_GALLON) {
                    OutlinedTextField(
                        value = pricePerGalText,
                        onValueChange = onPricePerGalChange,
                        label = { Text("Price / Gal") },
                        placeholder = { Text("3.89") },
                        prefix = { Text("$") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fuel_calc_ppg_input"),
                    )
                } else {
                    OutlinedTextField(
                        value = totalSpendText,
                        onValueChange = onTotalSpendChange,
                        label = { Text("Total Spend") },
                        placeholder = { Text("371.50") },
                        prefix = { Text("$") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fuel_calc_total_spend_input"),
                    )
                }
            }

            // Live Calculated Results Box
            LiveCalculationResultsPanel(
                calculation = calculation,
                tankGallons = selectedTruckStat?.truck?.fuelTankGallons,
            )

            // Action Buttons: Reset + Save as Fuel Expense
            val canSaveFuel = (calculation.gallons ?: 0.0) > 0.0 && (calculation.totalCostCents ?: 0L) > 0L
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onReset,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("fuel_calc_reset_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.fuel_calc_reset_button))
                }
                Button(
                    onClick = onSaveFillUp,
                    enabled = canSaveFuel && !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("fuel_calc_save_button"),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Save,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (selectedTruckStat != null) {
                            "Log to ${selectedTruckStat.truck.name}"
                        } else {
                            stringResource(R.string.fuel_calc_log_button)
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveCalculationResultsPanel(
    calculation: FuelCalcComputation,
    tankGallons: Double?,
) {
    val mpg = calculation.mpg
    val tierColor = when {
        mpg == null -> MaterialTheme.colorScheme.onSurfaceVariant
        mpg >= 7.0 -> DieselEmerald
        mpg >= 5.5 -> HighwayAmber
        else -> CrimsonAlert
    }
    val tierLabel = when {
        mpg == null -> "Enter miles & gallons"
        mpg >= 7.5 -> "Excellent Class 8 Efficiency"
        mpg >= 6.2 -> "Solid Highway MPG"
        mpg >= 5.0 -> "Heavy Haul / Urban Range"
        else -> "High Consumption — Check Idle/Load"
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (mpg != null) tierColor.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(18.dp),
            )
            .testTag("fuel_calc_result_panel"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "LIVE CALCULATION",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = tierColor.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = tierLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = tierColor,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CalcResultTile(
                    label = "Miles / Gallon",
                    value = mpg?.let { String.format(Locale.US, "%.2f mpg", it) } ?: "—",
                    accent = tierColor,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("calc_result_mpg"),
                )
                CalcResultTile(
                    label = "Fuel Cost / Mile",
                    value = calculation.costPerMile?.let {
                        String.format(Locale.US, "$%.3f/mi", it)
                    } ?: "—",
                    accent = CatFuelColor,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("calc_result_cpm"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CalcResultTile(
                    label = "Total Fuel Cost",
                    value = calculation.totalCostCents?.let { formatCurrency(it) } ?: "—",
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("calc_result_total_cost"),
                )
                CalcResultTile(
                    label = "Effective $/Gal",
                    value = calculation.effectivePpg?.let {
                        String.format(Locale.US, "$%.2f/gal", it)
                    } ?: "—",
                    accent = HighwayAmber,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("calc_result_ppg"),
                )
            }

            if (calculation.projected10kCostCents != null || calculation.tankRangeMiles != null) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (calculation.projected10kCostCents != null && calculation.projected10kGallons != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "10,000 mi Monthly Projection",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "%s · %s gal",
                                    formatCurrency(calculation.projected10kCostCents),
                                    formatNumber(calculation.projected10kGallons.roundToLong()),
                                ),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    if (calculation.tankRangeMiles != null && tankGallons != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = String.format(Locale.US, "Full Tank Range (%.0f gal)", tankGallons),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${formatNumber(calculation.tankRangeMiles.roundToLong())} mi",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = DieselEmerald,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalcResultTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
            ),
            color = if (value == "—") MaterialTheme.colorScheme.onSurfaceVariant else accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ActiveTruckEfficiencyCard(
    stat: TruckFuelEfficiency,
    maxMpgScale: Double,
    isSelectedInCalc: Boolean,
    onLoadIntoCalculator: () -> Unit,
    onLogFuelClick: () -> Unit,
) {
    val mpg = stat.mpg
    val mpgColor = when {
        mpg == null -> MaterialTheme.colorScheme.onSurfaceVariant
        mpg >= 7.0 -> DieselEmerald
        mpg >= 5.5 -> HighwayAmber
        else -> CrimsonAlert
    }
    val barFraction = if (mpg != null && maxMpgScale > 0.0) {
        (mpg / maxMpgScale).toFloat().coerceIn(0.08f, 1f)
    } else {
        0f
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isSelectedInCalc) 1.5.dp else 1.dp,
                color = if (isSelectedInCalc) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
                shape = RoundedCornerShape(20.dp),
            )
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onLoadIntoCalculator)
            .testTag("truck_mpg_card_${stat.truck.id}"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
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
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stat.truck.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        stat.truck.unitNumber?.takeIf { it.isNotBlank() }?.let { unit ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                            ) {
                                Text(
                                    text = unit,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = "${formatNumber(stat.latestOdometerMiles)} mi · ${stat.fillUpCount} fill${if (stat.fillUpCount == 1) "" else "s"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = mpg?.let { String.format(Locale.US, "%.2f mpg", it) } ?: "— mpg",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = mpgColor,
                    )
                    Text(
                        text = stat.fuelCostPerMile?.let {
                            String.format(Locale.US, "$%.3f / mi", it)
                        } ?: "Need miles",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = if (stat.fuelCostPerMile != null) CatFuelColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Efficiency Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                if (barFraction > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(barFraction)
                            .height(7.dp)
                            .clip(RoundedCornerShape(50))
                            .background(mpgColor),
                    )
                }
            }

            // 3 Telemetry Pills: Gallons, Avg $/Gal, Tracked Miles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MiniEfficiencyStat(
                    label = "Gallons",
                    value = if (stat.totalGallons > 0.0) {
                        String.format(Locale.US, "%.1f gal", stat.totalGallons)
                    } else {
                        "—"
                    },
                    modifier = Modifier.weight(1f),
                )
                MiniEfficiencyStat(
                    label = "Avg $/Gal",
                    value = stat.avgPricePerGallon?.let {
                        String.format(Locale.US, "$%.2f", it)
                    } ?: "—",
                    modifier = Modifier.weight(1f),
                )
                MiniEfficiencyStat(
                    label = if (stat.milesSource == FuelMilesSource.NONE) "Miles" else stat.milesSource.label,
                    value = if (stat.trackedMiles > 0L) {
                        "${formatNumber(stat.trackedMiles)} mi"
                    } else {
                        "—"
                    },
                    modifier = Modifier.weight(1f),
                )
            }

            // Action row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onLoadIntoCalculator,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("truck_mpg_load_calc_${stat.truck.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Calculate,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Use in Calc", style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = onLogFuelClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CatFuelColor,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("truck_mpg_log_fuel_${stat.truck.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalGasStation,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Log Fuel", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun MiniEfficiencyStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun filterDecimalInput(raw: String): String {
    var seenDot = false
    val sb = StringBuilder(raw.length)
    for (ch in raw) {
        if (ch.isDigit()) {
            sb.append(ch)
        } else if (ch == '.' && !seenDot) {
            seenDot = true
            sb.append(ch)
        }
    }
    return sb.toString().take(10)
}

private fun computeFuelCalculation(
    distanceMode: DistanceInputMode,
    costMode: CostInputMode,
    milesText: String,
    startOdoText: String,
    endOdoText: String,
    gallonsText: String,
    pricePerGalText: String,
    totalSpendText: String,
    fuelTankGallons: Double?,
): FuelCalcComputation {
    var odometerError: String? = null
    val effectiveMiles: Double? = when (distanceMode) {
        DistanceInputMode.MILES -> milesText.toDoubleOrNull()?.takeIf { it > 0.0 }
        DistanceInputMode.ODOMETER -> {
            val start = startOdoText.toLongOrNull()
            val end = endOdoText.toLongOrNull()
            when {
                start == null || end == null -> null
                end <= start -> {
                    odometerError = "End odometer must be greater than start odometer."
                    null
                }
                else -> (end - start).toDouble()
            }
        }
    }

    val gallons = gallonsText.toDoubleOrNull()?.takeIf { it > 0.0 }
    val ppgInput = pricePerGalText.toDoubleOrNull()?.takeIf { it > 0.0 }
    val totalInput = totalSpendText.toDoubleOrNull()?.takeIf { it > 0.0 }

    val effectivePpg: Double?
    val totalCostDollars: Double?

    when (costMode) {
        CostInputMode.PRICE_PER_GALLON -> {
            effectivePpg = ppgInput
            totalCostDollars = if (gallons != null && ppgInput != null) gallons * ppgInput else null
        }
        CostInputMode.TOTAL_SPEND -> {
            totalCostDollars = totalInput
            effectivePpg = if (gallons != null && totalInput != null) totalInput / gallons else null
        }
    }

    val totalCostCents = totalCostDollars?.let { (it * 100.0).roundToLong() }?.takeIf { it > 0L }
    val mpg = if (effectiveMiles != null && gallons != null) effectiveMiles / gallons else null
    val costPerMile = if (effectiveMiles != null && totalCostDollars != null) {
        totalCostDollars / effectiveMiles
    } else if (mpg != null && effectivePpg != null) {
        effectivePpg / mpg
    } else {
        null
    }

    val projected10kGallons = mpg?.let { 10_000.0 / it }
    val projected10kCostCents = costPerMile?.let { (it * 10_000.0 * 100.0).roundToLong() }
    val tankRangeMiles = if (mpg != null && fuelTankGallons != null && fuelTankGallons > 0.0) {
        mpg * fuelTankGallons
    } else {
        null
    }

    return FuelCalcComputation(
        effectiveMiles = effectiveMiles,
        odometerError = odometerError,
        gallons = gallons,
        effectivePpg = effectivePpg,
        totalCostDollars = totalCostDollars,
        totalCostCents = totalCostCents,
        mpg = mpg,
        costPerMile = costPerMile,
        projected10kGallons = projected10kGallons,
        projected10kCostCents = projected10kCostCents,
        tankRangeMiles = tankRangeMiles,
    )
}
