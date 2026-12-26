package com.example.ui.calculator

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CarrierInvoiceProfile
import com.example.data.CostCalculatorQuoteHandoff
import com.example.data.TRUCKING_COST_PRESETS
import com.example.data.TruckingCostExporter
import com.example.data.TruckingCostProfile
import com.example.data.buildTruckingCostProfileFromLiveFleet
import com.example.data.computeTruckingCostBreakdown
import com.example.data.formatCurrency
import com.example.data.formatNumber
import com.example.ui.theme.CatFuelColor
import com.example.ui.theme.CatPaymentColor
import com.example.ui.theme.DieselEmerald
import com.example.ui.theme.HighwayAmber
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.FleetUiData
import java.util.Locale
import kotlin.math.roundToLong

private enum class CostCalcSectionTab(val label: String) {
    INPUTS("Cost Inputs"),
    PROJECTIONS("Projections"),
    STRESS_TEST("What-If"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TruckingCostCalculatorScreen(
    data: FleetUiData,
    savedProfile: TruckingCostProfile,
    carrierProfile: CarrierInvoiceProfile,
    onSaveProfile: (TruckingCostProfile) -> Unit,
    onUseInLoadQuote: (CostCalculatorQuoteHandoff) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var activeSection by rememberSaveable { mutableStateOf(CostCalcSectionTab.INPUTS) }

    // Text input states initialized from persisted TruckingCostProfile
    var presetKey by remember { mutableStateOf(savedProfile.presetKey) }
    var milesText by remember { mutableStateOf(fmtWhole(savedProfile.monthlyMiles)) }
    var deadheadText by remember { mutableStateOf(fmtTrim(savedProfile.deadheadPercent)) }
    var workDaysText by remember { mutableStateOf(savedProfile.workingDaysPerMonth.toString()) }
    var expectedRpmText by remember { mutableStateOf(fmtTwo(savedProfile.expectedGrossRpm)) }

    var truckPmtText by remember { mutableStateOf(fmtWhole(savedProfile.truckPaymentMonthly)) }
    var trailerPmtText by remember { mutableStateOf(fmtWhole(savedProfile.trailerPaymentMonthly)) }
    var insuranceText by remember { mutableStateOf(fmtWhole(savedProfile.insuranceMonthly)) }
    var permitsText by remember { mutableStateOf(fmtWhole(savedProfile.permitsPlatesMonthly)) }
    var softwareText by remember { mutableStateOf(fmtWhole(savedProfile.softwareEldMonthly)) }
    var parkingMiscText by remember { mutableStateOf(fmtWhole(savedProfile.parkingAccountingMonthly)) }

    var fuelPpgText by remember { mutableStateOf(fmtTwo(savedProfile.fuelPricePerGallon)) }
    var mpgText by remember { mutableStateOf(fmtTwo(savedProfile.truckMpg)) }
    var defCpmText by remember { mutableStateOf(fmtTwo(savedProfile.defCpm)) }
    var maintCpmText by remember { mutableStateOf(fmtTwo(savedProfile.maintenanceReserveCpm)) }
    var tiresCpmText by remember { mutableStateOf(fmtTwo(savedProfile.tiresReserveCpm)) }
    var tollsCpmText by remember { mutableStateOf(fmtTwo(savedProfile.tollsScalesCpm)) }
    var driverPayCpmText by remember { mutableStateOf(fmtTwo(savedProfile.driverPayCpm)) }

    var dispatchPctText by remember { mutableStateOf(fmtTrim(savedProfile.dispatchCarrierFeePercent)) }
    var factoringPctText by remember { mutableStateOf(fmtTrim(savedProfile.factoringFeePercent)) }
    var taxPctText by remember { mutableStateOf(fmtTrim(savedProfile.estimatedTaxPercent)) }
    var targetProfitText by remember { mutableStateOf(fmtTwo(savedProfile.targetNetProfitCpm)) }

    var initializedFromStore by remember { mutableStateOf(false) }
    LaunchedEffect(savedProfile) {
        if (!initializedFromStore) {
            initializedFromStore = true
            presetKey = savedProfile.presetKey
            milesText = fmtWhole(savedProfile.monthlyMiles)
            deadheadText = fmtTrim(savedProfile.deadheadPercent)
            workDaysText = savedProfile.workingDaysPerMonth.toString()
            expectedRpmText = fmtTwo(savedProfile.expectedGrossRpm)
            truckPmtText = fmtWhole(savedProfile.truckPaymentMonthly)
            trailerPmtText = fmtWhole(savedProfile.trailerPaymentMonthly)
            insuranceText = fmtWhole(savedProfile.insuranceMonthly)
            permitsText = fmtWhole(savedProfile.permitsPlatesMonthly)
            softwareText = fmtWhole(savedProfile.softwareEldMonthly)
            parkingMiscText = fmtWhole(savedProfile.parkingAccountingMonthly)
            fuelPpgText = fmtTwo(savedProfile.fuelPricePerGallon)
            mpgText = fmtTwo(savedProfile.truckMpg)
            defCpmText = fmtTwo(savedProfile.defCpm)
            maintCpmText = fmtTwo(savedProfile.maintenanceReserveCpm)
            tiresCpmText = fmtTwo(savedProfile.tiresReserveCpm)
            tollsCpmText = fmtTwo(savedProfile.tollsScalesCpm)
            driverPayCpmText = fmtTwo(savedProfile.driverPayCpm)
            dispatchPctText = fmtTrim(savedProfile.dispatchCarrierFeePercent)
            factoringPctText = fmtTrim(savedProfile.factoringFeePercent)
            taxPctText = fmtTrim(savedProfile.estimatedTaxPercent)
            targetProfitText = fmtTwo(savedProfile.targetNetProfitCpm)
        }
    }

    fun applyProfileToInputs(p: TruckingCostProfile) {
        presetKey = p.presetKey
        milesText = fmtWhole(p.monthlyMiles)
        deadheadText = fmtTrim(p.deadheadPercent)
        workDaysText = p.workingDaysPerMonth.toString()
        expectedRpmText = fmtTwo(p.expectedGrossRpm)
        truckPmtText = fmtWhole(p.truckPaymentMonthly)
        trailerPmtText = fmtWhole(p.trailerPaymentMonthly)
        insuranceText = fmtWhole(p.insuranceMonthly)
        permitsText = fmtWhole(p.permitsPlatesMonthly)
        softwareText = fmtWhole(p.softwareEldMonthly)
        parkingMiscText = fmtWhole(p.parkingAccountingMonthly)
        fuelPpgText = fmtTwo(p.fuelPricePerGallon)
        mpgText = fmtTwo(p.truckMpg)
        defCpmText = fmtTwo(p.defCpm)
        maintCpmText = fmtTwo(p.maintenanceReserveCpm)
        tiresCpmText = fmtTwo(p.tiresReserveCpm)
        tollsCpmText = fmtTwo(p.tollsScalesCpm)
        driverPayCpmText = fmtTwo(p.driverPayCpm)
        dispatchPctText = fmtTrim(p.dispatchCarrierFeePercent)
        factoringPctText = fmtTrim(p.factoringFeePercent)
        taxPctText = fmtTrim(p.estimatedTaxPercent)
        targetProfitText = fmtTwo(p.targetNetProfitCpm)
        onSaveProfile(p)
    }

    val currentProfile = remember(
        presetKey,
        milesText, deadheadText, workDaysText, expectedRpmText,
        truckPmtText, trailerPmtText, insuranceText, permitsText, softwareText, parkingMiscText,
        fuelPpgText, mpgText, defCpmText, maintCpmText, tiresCpmText, tollsCpmText, driverPayCpmText,
        dispatchPctText, factoringPctText, taxPctText, targetProfitText,
    ) {
        TruckingCostProfile(
            presetKey = presetKey,
            monthlyMiles = milesText.toDoubleOrNull()?.coerceIn(500.0, 40_000.0) ?: 10_000.0,
            deadheadPercent = deadheadText.toDoubleOrNull()?.coerceIn(0.0, 45.0) ?: 10.0,
            workingDaysPerMonth = workDaysText.toIntOrNull()?.coerceIn(1, 31) ?: 22,
            expectedGrossRpm = expectedRpmText.toDoubleOrNull()?.coerceIn(0.0, 25.0) ?: 2.45,
            truckPaymentMonthly = truckPmtText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
            trailerPaymentMonthly = trailerPmtText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
            insuranceMonthly = insuranceText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
            permitsPlatesMonthly = permitsText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
            softwareEldMonthly = softwareText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
            parkingAccountingMonthly = parkingMiscText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
            fuelPricePerGallon = fuelPpgText.toDoubleOrNull()?.coerceIn(0.5, 15.0) ?: 3.85,
            truckMpg = mpgText.toDoubleOrNull()?.coerceIn(2.0, 20.0) ?: 6.5,
            defCpm = defCpmText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
            maintenanceReserveCpm = maintCpmText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
            tiresReserveCpm = tiresCpmText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
            tollsScalesCpm = tollsCpmText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
            driverPayCpm = driverPayCpmText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
            dispatchCarrierFeePercent = dispatchPctText.toDoubleOrNull()?.coerceIn(0.0, 45.0) ?: 0.0,
            factoringFeePercent = factoringPctText.toDoubleOrNull()?.coerceIn(0.0, 15.0) ?: 0.0,
            estimatedTaxPercent = taxPctText.toDoubleOrNull()?.coerceIn(0.0, 50.0) ?: 25.0,
            targetNetProfitCpm = targetProfitText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.75,
        )
    }

    // Persist changes smoothly
    LaunchedEffect(currentProfile) {
        if (initializedFromStore && currentProfile != savedProfile) {
            onSaveProfile(currentProfile)
        }
    }

    val result = remember(currentProfile) {
        computeTruckingCostBreakdown(currentProfile)
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("trucking_cost_calculator_screen"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Asphalt Hero CPM Card
            item(key = "cost_hero") {
                TruckingCostHeroCard(
                    result = result,
                    isLiveSynced = presetKey == "live_synced",
                    onSyncLiveFleet = {
                        val synced = buildTruckingCostProfileFromLiveFleet(data, currentProfile)
                        applyProfileToInputs(synced)
                        onShowMessage("Synced live truck notes, bills, MPG & fuel averages")
                    },
                    onUseInLoadQuote = {
                        onUseInLoadQuote(
                            CostCalculatorQuoteHandoff(
                                mpg = currentProfile.truckMpg,
                                fuelPricePerGallon = currentProfile.fuelPricePerGallon,
                                fixedCpm = result.fixedCpm,
                                variableMaintCpm = result.combinedNonFuelVariableCpm,
                                driverSharePercent = result.netDriverSharePercentForQuote,
                                factoringFeePercent = currentProfile.factoringFeePercent,
                                targetProfitPerMile = currentProfile.targetNetProfitCpm,
                            )
                        )
                    },
                    onExportPdf = {
                        TruckingCostExporter.exportAndShareCostSheetPdf(
                            context = context,
                            result = result,
                            carrierProfile = carrierProfile,
                        ).fold(
                            onSuccess = { name -> onShowMessage("Cost sheet PDF ready: $name") },
                            onFailure = { e -> onShowMessage(e.localizedMessage ?: "Failed to export cost sheet") },
                        )
                    },
                    onCopySummary = {
                        val text = TruckingCostExporter.buildTextSummary(result, carrierProfile.displayCompanyName)
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText("Trucking Cost Sheet", text))
                        onShowMessage("Trucking Cost-Per-Mile summary copied")
                    },
                )
            }

            // 1-Tap Rig Presets Strip
            item(key = "cost_presets") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Quick Rig Presets",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TRUCKING_COST_PRESETS.forEach { preset ->
                            FilterChip(
                                selected = presetKey == preset.key,
                                onClick = {
                                    applyProfileToInputs(preset.profile)
                                    onShowMessage("Loaded ${preset.name} cost template")
                                },
                                label = { Text(preset.shortLabel) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                modifier = Modifier.testTag("cost_preset_${preset.key}"),
                            )
                        }
                    }
                }
            }

            // 3-Tab Sub-Switcher: Cost Inputs | Projections | What-If
            item(key = "cost_section_tabs") {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cost_calc_section_switcher"),
                ) {
                    CostCalcSectionTab.entries.forEachIndexed { idx, tab ->
                        SegmentedButton(
                            selected = activeSection == tab,
                            onClick = { activeSection = tab },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = idx,
                                count = CostCalcSectionTab.entries.size,
                            ),
                            icon = {
                                Icon(
                                    imageVector = when (tab) {
                                        CostCalcSectionTab.INPUTS -> Icons.Rounded.Tune
                                        CostCalcSectionTab.PROJECTIONS -> Icons.Rounded.Analytics
                                        CostCalcSectionTab.STRESS_TEST -> Icons.Rounded.WarningAmber
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("cost_section_${tab.name.lowercase()}"),
                        ) {
                            Text(
                                text = tab.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            when (activeSection) {
                CostCalcSectionTab.INPUTS -> {
                    // Card 1: Monthly Mileage, Deadhead & Expected Rate
                    item(key = "input_mileage_card") {
                        CostInputSectionCard(
                            title = "Mileage, Deadhead & Rate",
                            badge = "${formatNumber(result.loadedMilesPerMonth.roundToLong())} loaded mi",
                            icon = Icons.Rounded.Speed,
                            accent = DieselEmerald,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CostNumberField(
                                    value = milesText,
                                    onValueChange = {
                                        presetKey = "custom"
                                        milesText = filterCostNumeric(it, allowDecimal = false)
                                    },
                                    label = "Monthly Miles",
                                    suffix = "mi",
                                    testTag = "cost_input_monthly_miles",
                                    modifier = Modifier.weight(1f),
                                )
                                CostNumberField(
                                    value = deadheadText,
                                    onValueChange = {
                                        presetKey = "custom"
                                        deadheadText = filterCostNumeric(it, allowDecimal = true)
                                    },
                                    label = "Deadhead %",
                                    suffix = "%",
                                    testTag = "cost_input_deadhead",
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                listOf(7_500, 9_000, 10_000, 12_000).forEach { mi ->
                                    AssistChip(
                                        onClick = {
                                            presetKey = "custom"
                                            milesText = mi.toString()
                                        },
                                        label = { Text("${mi / 1000}${if (mi % 1000 != 0) ".5" else ""}k mi") },
                                        modifier = Modifier.testTag("cost_miles_chip_$mi"),
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CostNumberField(
                                    value = expectedRpmText,
                                    onValueChange = {
                                        presetKey = "custom"
                                        expectedRpmText = filterCostNumeric(it, allowDecimal = true)
                                    },
                                    label = "Avg Gross Rate",
                                    prefix = "$",
                                    suffix = "/mi",
                                    testTag = "cost_input_expected_rpm",
                                    modifier = Modifier.weight(1f),
                                )
                                CostNumberField(
                                    value = workDaysText,
                                    onValueChange = {
                                        presetKey = "custom"
                                        workDaysText = filterCostNumeric(it, allowDecimal = false).take(2)
                                    },
                                    label = "Work Days / Mo",
                                    suffix = "days",
                                    testTag = "cost_input_work_days",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    // Card 2: Fixed Monthly Overhead
                    item(key = "input_fixed_card") {
                        CostInputSectionCard(
                            title = "Fixed Monthly Overhead",
                            badge = "${formatCurrency((result.totalFixedMonthlyDollars * 100).roundToLong())} · ${fmtRpm(result.fixedCpm)}/mi",
                            icon = Icons.Rounded.AccountBalance,
                            accent = CatPaymentColor,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CostNumberField(
                                    value = truckPmtText,
                                    onValueChange = {
                                        presetKey = "custom"
                                        truckPmtText = filterCostNumeric(it, allowDecimal = true)
                                    },
                                    label = "Truck Note / Lease",
                                    prefix = "$",
                                    testTag = "cost_input_truck_pmt",
                                    modifier = Modifier.weight(1f),
                                )
                                CostNumberField(
                                    value = trailerPmtText,
                                    onValueChange = {
                                        presetKey = "custom"
                                        trailerPmtText = filterCostNumeric(it, allowDecimal = true)
                                    },
                                    label = "Trailer Payment",
                                    prefix = "$",
                                    testTag = "cost_input_trailer_pmt",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CostNumberField(
                                    value = insuranceText,
                                    onValueChange = {
                                        presetKey = "custom"
                                        insuranceText = filterCostNumeric(it, allowDecimal = true)
                                    },
                                    label = "Insurance / Mo",
                                    prefix = "$",
                                    testTag = "cost_input_insurance",
                                    modifier = Modifier.weight(1f),
                                )
                                CostNumberField(
                                    value = permitsText,
                                    onValueChange = {
                                        presetKey = "custom"
                                        permitsText = filterCostNumeric(it, allowDecimal = true)
                                    },
                                    label = "Permits / IRP / 2290",
                                    prefix = "$",
                                    testTag = "cost_input_permits",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CostNumberField(
                                    value = softwareText,
                                    onValueChange = {
                                        presetKey = "custom"
                                        softwareText = filterCostNumeric(it, allowDecimal = true)
                                    },
                                    label = "ELD / Load Boards",
                                    prefix = "$",
                                    testTag = "cost_input_software",
                                    modifier = Modifier.weight(1f),
                                )
                                CostNumberField(
                                    value = parkingMiscText,
                                    onValueChange = {
                                        presetKey = "custom"
                                        parkingMiscText = filterCostNumeric(it, allowDecimal = true)
                                    },
                                    label = "Parking / CPA / Misc",
                                    prefix = "$",
                                    testTag = "cost_input_parking_misc",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    // Card 3: Variable Operating Costs (Fuel, PM, Tires, Tolls, DEF, Driver Pay)
                    item(key = "input_variable_card") {
                        CostInputSectionCard(
                            title = "Variable Costs Per Mile",
                            badge = "${fmtRpm(result.totalVariableCpm)}/mi",
                            icon = Icons.Rounded.Build,
                            accent = CatFuelColor,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CostNumberField(
                                    value = fuelPpgText,
                                    onValueChange = {
                                        presetKey = "custom"
                                        fuelPpgText = filterCostNumeric(it, allowDecimal = true)
                                    },
                                    label = "Diesel Price / Gal",
                                    prefix = "$",
                                    testTag = "cost_input_fuel_ppg",
                                    modifier = Modifier.weight(1f),
                                )
                                CostNumberField(
                                    value = mpgText,
                                    onValueChange = {
                                        presetKey = "custom"
                                        mpgText = filterCostNumeric(it, allowDecimal = true)
                                    },
                                    label = "Truck Avg MPG",
                                    suffix = "mpg",
                                    testTag = "cost_input_mpg",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CostNumberField(
                                    value = maintCpmText,
                                    onValueChange = {
                                        presetKey = "custom"
                                        maintCpmText = filterCostNumeric(it, allowDecimal = true)
                                    },
                                    label = "Maint Reserve / Mi",
                                    prefix = "$",
                                    testTag = "cost_input_maint_cpm",
                                    modifier = Modifier.weight(1f),
                                )
                                CostNumberField(
                                    value = tiresCpmText,
                                    onValueChange = {
                                        presetKey = "custom"
                                        tiresCpmText = filterCostNumeric(it, allowDecimal = true)
                                    },
                                    label = "Tires Reserve / Mi",
                                    prefix = "$",
                                    testTag = "cost_input_tires_cpm",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CostNumberField(
                                    value = tollsCpmText,
                                    onValueChange = {
                                        presetKey = "custom"
                                        tollsCpmText = filterCostNumeric(it, allowDecimal = true)
                                    },
                                    label = "Tolls & Scales / Mi",
                                    prefix = "$",
                                    testTag = "cost_input_tolls_cpm",
                                    modifier = Modifier.weight(1f),
                                )
                                CostNumberField(
                                    value = defCpmText,
                                    onValueChange = {
                                        presetKey = "custom"
                                        defCpmText = filterCostNumeric(it, allowDecimal = true)
                                    },
                                    label = "DEF Fluid / Mi",
                                    prefix = "$",
                                    testTag = "cost_input_def_cpm",
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            CostNumberField(
                                value = driverPayCpmText,
                                onValueChange = {
                                    presetKey = "custom"
                                    driverPayCpmText = filterCostNumeric(it, allowDecimal = true)
                                },
                                label = "Driver Wages / Mi ($0 = Owner-Op Net Draw)",
                                prefix = "$",
                                suffix = "/mi",
                                testTag = "cost_input_driver_pay_cpm",
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                listOf(0.0 to "Owner-Op ($0)", 0.55 to "Driver $0.55", 0.65 to "Driver $0.65").forEach { (rate, lbl) ->
                                    AssistChip(
                                        onClick = {
                                            presetKey = "custom"
                                            driverPayCpmText = fmtTwo(rate)
                                        },
                                        label = { Text(lbl) },
                                    )
                                }
                            }
                        }
                    }

                    // Card 4: Carrier / Dispatch Fees, Factoring, Taxes & Target Profit
                    item(key = "input_fees_card") {
                        CostInputSectionCard(
                            title = "Fees, Taxes & Profit Target",
                            badge = "Target ${fmtRpm(result.targetGrossRpm)}/mi",
                            icon = Icons.Rounded.Tune,
                            accent = HighwayAmber,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CostNumberField(
                                    value = dispatchPctText,
                                    onValueChange = {
                                        presetKey = "custom"
                                        dispatchPctText = filterCostNumeric(it, allowDecimal = true)
                                    },
                                    label = "Carrier / Dispatch %",
                                    suffix = "%",
                                    testTag = "cost_input_dispatch_pct",
                                    modifier = Modifier.weight(1f),
                                )
                                CostNumberField(
                                    value = factoringPctText,
                                    onValueChange = {
                                        presetKey = "custom"
                                        factoringPctText = filterCostNumeric(it, allowDecimal = true)
                                    },
                                    label = "Factoring Fee %",
                                    suffix = "%",
                                    testTag = "cost_input_factoring_pct",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CostNumberField(
                                    value = taxPctText,
                                    onValueChange = {
                                        presetKey = "custom"
                                        taxPctText = filterCostNumeric(it, allowDecimal = true)
                                    },
                                    label = "Est. Tax Reserve %",
                                    suffix = "%",
                                    testTag = "cost_input_tax_pct",
                                    modifier = Modifier.weight(1f),
                                )
                                CostNumberField(
                                    value = targetProfitText,
                                    onValueChange = {
                                        presetKey = "custom"
                                        targetProfitText = filterCostNumeric(it, allowDecimal = true)
                                    },
                                    label = "Target Profit / Mi",
                                    prefix = "$",
                                    testTag = "cost_input_target_profit",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                CostCalcSectionTab.PROJECTIONS -> {
                    item(key = "projections_table") {
                        CostProjectionsCard(result = result)
                    }
                    item(key = "itemized_ledger") {
                        ItemizedCpmBreakdownCard(
                            lines = result.costLines,
                            totalCpm = result.allInOperatingCpm,
                            totalMonthlyDollars = result.monthlyTotalOperatingCostDollars,
                        )
                    }
                }

                CostCalcSectionTab.STRESS_TEST -> {
                    item(key = "shock_fuel") {
                        SensitivityCard(
                            title = "Diesel Price Shock",
                            subtitle = "Impact of fuel swings at ${fmtTwo(currentProfile.truckMpg)} MPG",
                            icon = Icons.Rounded.LocalGasStation,
                            accentColor = CatFuelColor,
                            scenarios = result.fuelShockScenarios,
                            testTag = "cost_shock_fuel_card",
                        )
                    }
                    item(key = "shock_miles") {
                        SensitivityCard(
                            title = "Monthly Utilization Swing",
                            subtitle = "How slow vs peak miles move fixed overhead CPM",
                            icon = Icons.Rounded.Speed,
                            accentColor = CatPaymentColor,
                            scenarios = result.mileageShockScenarios,
                            testTag = "cost_shock_miles_card",
                        )
                    }
                    item(key = "shock_deadhead") {
                        SensitivityCard(
                            title = "Deadhead Penalty Matrix",
                            subtitle = "Minimum loaded-mile gross floor as empty miles rise",
                            icon = Icons.Rounded.Route,
                            accentColor = HighwayAmber,
                            scenarios = result.deadheadShockScenarios,
                            testTag = "cost_shock_deadhead_card",
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CostInputSectionCard(
    title: String,
    badge: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: androidx.compose.ui.graphics.Color,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(19.dp),
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accent.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun CostNumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    testTag: String,
    prefix: String? = null,
    suffix: String? = null,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        prefix = prefix?.let { { Text(it) } },
        suffix = suffix?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier.testTag(testTag),
    )
}

private fun filterCostNumeric(raw: String, allowDecimal: Boolean): String {
    val sb = StringBuilder()
    var hasDot = false
    for (ch in raw) {
        if (ch.isDigit()) {
            sb.append(ch)
        } else if (allowDecimal && ch == '.' && !hasDot) {
            hasDot = true
            sb.append(ch)
        }
    }
    return sb.toString().take(10)
}

private fun fmtWhole(v: Double): String {
    val r = v.roundToLong()
    return if (kotlin.math.abs(v - r.toDouble()) < 0.01) r.toString() else String.format(Locale.US, "%.2f", v)
}

private fun fmtTwo(v: Double): String = String.format(Locale.US, "%.2f", v)

private fun fmtTrim(v: Double): String {
    val r = v.roundToLong()
    return if (kotlin.math.abs(v - r.toDouble()) < 0.01) r.toString() else String.format(Locale.US, "%.1f", v)
}
