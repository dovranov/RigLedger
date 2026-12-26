package com.example.data

import com.example.viewmodel.FleetUiData
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToLong

data class TruckingCostProfile(
    val presetKey: String = "solo_dry_van",
    // Volume & utilization
    val monthlyMiles: Double = 10_000.0,
    val deadheadPercent: Double = 10.0,
    val workingDaysPerMonth: Int = 22,
    val expectedGrossRpm: Double = 2.45,
    // Itemized Fixed Monthly Costs ($)
    val truckPaymentMonthly: Double = 1_850.0,
    val trailerPaymentMonthly: Double = 650.0,
    val insuranceMonthly: Double = 1_150.0,
    val permitsPlatesMonthly: Double = 240.0,
    val softwareEldMonthly: Double = 180.0,
    val parkingAccountingMonthly: Double = 280.0,
    // Itemized Variable Operating Costs
    val fuelPricePerGallon: Double = 3.85,
    val truckMpg: Double = 6.5,
    val defCpm: Double = 0.02,
    val maintenanceReserveCpm: Double = 0.16,
    val tiresReserveCpm: Double = 0.05,
    val tollsScalesCpm: Double = 0.06,
    val driverPayCpm: Double = 0.0, // $0.00 = Owner-Op draw from net profit; > 0 = Hired Driver pay
    // Settlement deductions & targets
    val dispatchCarrierFeePercent: Double = 0.0,
    val factoringFeePercent: Double = 0.0,
    val estimatedTaxPercent: Double = 25.0,
    val targetNetProfitCpm: Double = 0.75,
)

data class TruckingCostPreset(
    val key: String,
    val name: String,
    val shortLabel: String,
    val subtitle: String,
    val profile: TruckingCostProfile,
)

val TRUCKING_COST_PRESETS: List<TruckingCostPreset> = listOf(
    TruckingCostPreset(
        key = "solo_dry_van",
        name = "Solo Dry Van",
        shortLabel = "Dry Van",
        subtitle = "10k mi/mo · 6.8 MPG · $4,350 fixed",
        profile = TruckingCostProfile(
            presetKey = "solo_dry_van",
            monthlyMiles = 10_000.0,
            deadheadPercent = 10.0,
            workingDaysPerMonth = 22,
            expectedGrossRpm = 2.45,
            truckPaymentMonthly = 1_850.0,
            trailerPaymentMonthly = 650.0,
            insuranceMonthly = 1_150.0,
            permitsPlatesMonthly = 240.0,
            softwareEldMonthly = 180.0,
            parkingAccountingMonthly = 280.0,
            fuelPricePerGallon = 3.85,
            truckMpg = 6.8,
            defCpm = 0.02,
            maintenanceReserveCpm = 0.16,
            tiresReserveCpm = 0.05,
            tollsScalesCpm = 0.06,
            driverPayCpm = 0.0,
            dispatchCarrierFeePercent = 0.0,
            factoringFeePercent = 0.0,
            estimatedTaxPercent = 25.0,
            targetNetProfitCpm = 0.75,
        ),
    ),
    TruckingCostPreset(
        key = "reefer_owner_op",
        name = "Reefer Owner-Op",
        shortLabel = "Reefer",
        subtitle = "10.5k mi/mo · 6.2 MPG · Higher trailer & fuel",
        profile = TruckingCostProfile(
            presetKey = "reefer_owner_op",
            monthlyMiles = 10_500.0,
            deadheadPercent = 11.0,
            workingDaysPerMonth = 23,
            expectedGrossRpm = 2.75,
            truckPaymentMonthly = 2_050.0,
            trailerPaymentMonthly = 1_150.0,
            insuranceMonthly = 1_350.0,
            permitsPlatesMonthly = 260.0,
            softwareEldMonthly = 200.0,
            parkingAccountingMonthly = 300.0,
            fuelPricePerGallon = 3.95,
            truckMpg = 6.2,
            defCpm = 0.03,
            maintenanceReserveCpm = 0.20,
            tiresReserveCpm = 0.06,
            tollsScalesCpm = 0.08,
            driverPayCpm = 0.0,
            dispatchCarrierFeePercent = 0.0,
            factoringFeePercent = 2.5,
            estimatedTaxPercent = 25.0,
            targetNetProfitCpm = 0.85,
        ),
    ),
    TruckingCostPreset(
        key = "flatbed_open_deck",
        name = "Flatbed / Open Deck",
        shortLabel = "Flatbed",
        subtitle = "9k mi/mo · 6.0 MPG · Specialized gear",
        profile = TruckingCostProfile(
            presetKey = "flatbed_open_deck",
            monthlyMiles = 9_000.0,
            deadheadPercent = 12.0,
            workingDaysPerMonth = 21,
            expectedGrossRpm = 2.85,
            truckPaymentMonthly = 1_950.0,
            trailerPaymentMonthly = 820.0,
            insuranceMonthly = 1_400.0,
            permitsPlatesMonthly = 310.0,
            softwareEldMonthly = 190.0,
            parkingAccountingMonthly = 280.0,
            fuelPricePerGallon = 3.90,
            truckMpg = 6.0,
            defCpm = 0.02,
            maintenanceReserveCpm = 0.19,
            tiresReserveCpm = 0.06,
            tollsScalesCpm = 0.07,
            driverPayCpm = 0.0,
            dispatchCarrierFeePercent = 0.0,
            factoringFeePercent = 0.0,
            estimatedTaxPercent = 25.0,
            targetNetProfitCpm = 0.90,
        ),
    ),
    TruckingCostPreset(
        key = "paid_off_rig",
        name = "Paid-Off Rig",
        shortLabel = "Paid-Off",
        subtitle = "$0 truck/trailer notes · Lean break-even",
        profile = TruckingCostProfile(
            presetKey = "paid_off_rig",
            monthlyMiles = 9_500.0,
            deadheadPercent = 10.0,
            workingDaysPerMonth = 21,
            expectedGrossRpm = 2.40,
            truckPaymentMonthly = 0.0,
            trailerPaymentMonthly = 0.0,
            insuranceMonthly = 1_050.0,
            permitsPlatesMonthly = 240.0,
            softwareEldMonthly = 170.0,
            parkingAccountingMonthly = 240.0,
            fuelPricePerGallon = 3.85,
            truckMpg = 6.6,
            defCpm = 0.02,
            maintenanceReserveCpm = 0.22,
            tiresReserveCpm = 0.05,
            tollsScalesCpm = 0.06,
            driverPayCpm = 0.0,
            dispatchCarrierFeePercent = 0.0,
            factoringFeePercent = 0.0,
            estimatedTaxPercent = 25.0,
            targetNetProfitCpm = 0.85,
        ),
    ),
)

data class CostBreakdownLine(
    val label: String,
    val categoryGroup: String,
    val costPerMile: Double,
    val monthlyDollars: Double,
    val shareFraction: Float,
)

data class PeriodProjectionRow(
    val label: String,
    val miles: Double,
    val grossRevenueDollars: Double,
    val totalOperatingCostDollars: Double,
    val netProfitBeforeTaxDollars: Double,
    val taxReserveDollars: Double,
    val afterTaxTakeHomeDollars: Double,
)

data class SensitivityScenario(
    val label: String,
    val sublabel: String,
    val allInCpm: Double,
    val loadedBreakEvenRpm: Double,
    val monthlyNetProfitDollars: Double,
    val deltaMonthlyProfitDollars: Double,
    val isBaseline: Boolean = false,
)

data class TruckingCostResult(
    val profile: TruckingCostProfile,
    val monthlyMiles: Double,
    val loadedMilesPerMonth: Double,
    val deadheadMilesPerMonth: Double,
    val totalFixedMonthlyDollars: Double,
    val fixedCpm: Double,
    val fuelCpm: Double,
    val maintAndTiresCpm: Double,
    val otherVariableCpm: Double,
    val driverPayCpm: Double,
    val totalVariableCpm: Double,
    val allInOperatingCpm: Double,
    val loadedBreakEvenOperatingRpm: Double,
    val minimumGrossFloorRpm: Double,
    val targetGrossRpm: Double,
    val monthlyFuelGallons: Double,
    val monthlyFuelDollars: Double,
    val monthlyVariableNonFuelDollars: Double,
    val monthlyTotalOperatingCostDollars: Double,
    val monthlyGrossRevenueDollars: Double,
    val monthlyFeesDollars: Double,
    val monthlyNetRevenueDollars: Double,
    val monthlyNetProfitDollars: Double,
    val monthlyTaxReserveDollars: Double,
    val monthlyAfterTaxDollars: Double,
    val netMarginPercent: Double,
    val costLines: List<CostBreakdownLine>,
    val projections: List<PeriodProjectionRow>,
    val fuelShockScenarios: List<SensitivityScenario>,
    val mileageShockScenarios: List<SensitivityScenario>,
    val deadheadShockScenarios: List<SensitivityScenario>,
) {
    /** Combined non-fuel variable CPM (Maint + Tires + DEF + Tolls + Driver Pay) for passing into Load Quote */
    val combinedNonFuelVariableCpm: Double
        get() = maintAndTiresCpm + otherVariableCpm + driverPayCpm

    val netDriverSharePercentForQuote: Double
        get() = (100.0 - profile.dispatchCarrierFeePercent.coerceIn(0.0, 40.0)).coerceIn(50.0, 100.0)
}

/**
 * Snapshot passed when the user clicks "Use in Load Quote" from the Trucking Cost Calculator.
 */
data class CostCalculatorQuoteHandoff(
    val mpg: Double,
    val fuelPricePerGallon: Double,
    val fixedCpm: Double,
    val variableMaintCpm: Double,
    val driverSharePercent: Double,
    val factoringFeePercent: Double,
    val targetProfitPerMile: Double,
    val timestampMillis: Long = System.currentTimeMillis(),
)

fun computeTruckingCostBreakdown(raw: TruckingCostProfile): TruckingCostResult {
    val monthlyMiles = raw.monthlyMiles.coerceIn(500.0, 40_000.0)
    val deadheadPct = raw.deadheadPercent.coerceIn(0.0, 45.0)
    val workingDays = raw.workingDaysPerMonth.coerceIn(1, 31)
    val mpg = raw.truckMpg.coerceIn(2.0, 20.0)
    val ppg = raw.fuelPricePerGallon.coerceIn(0.50, 15.0)

    val truckPmt = raw.truckPaymentMonthly.coerceAtLeast(0.0)
    val trailerPmt = raw.trailerPaymentMonthly.coerceAtLeast(0.0)
    val insurance = raw.insuranceMonthly.coerceAtLeast(0.0)
    val permits = raw.permitsPlatesMonthly.coerceAtLeast(0.0)
    val software = raw.softwareEldMonthly.coerceAtLeast(0.0)
    val parkingMisc = raw.parkingAccountingMonthly.coerceAtLeast(0.0)

    val totalFixedMonthly = truckPmt + trailerPmt + insurance + permits + software + parkingMisc
    val fixedCpm = totalFixedMonthly / monthlyMiles

    val fuelCpm = ppg / mpg
    val defCpm = raw.defCpm.coerceAtLeast(0.0)
    val maintCpm = raw.maintenanceReserveCpm.coerceAtLeast(0.0)
    val tiresCpm = raw.tiresReserveCpm.coerceAtLeast(0.0)
    val tollsCpm = raw.tollsScalesCpm.coerceAtLeast(0.0)
    val driverCpm = raw.driverPayCpm.coerceAtLeast(0.0)

    val maintAndTiresCpm = maintCpm + tiresCpm
    val otherVarCpm = defCpm + tollsCpm
    val totalVarCpm = fuelCpm + maintAndTiresCpm + otherVarCpm + driverCpm
    val allInCpm = fixedCpm + totalVarCpm

    val loadedFraction = (1.0 - (deadheadPct / 100.0)).coerceIn(0.40, 1.0)
    val loadedMiles = monthlyMiles * loadedFraction
    val deadheadMiles = monthlyMiles - loadedMiles

    val dispatchPct = raw.dispatchCarrierFeePercent.coerceIn(0.0, 45.0)
    val factoringPct = raw.factoringFeePercent.coerceIn(0.0, 15.0)
    val netRevFactor = ((1.0 - dispatchPct / 100.0) * (1.0 - factoringPct / 100.0)).coerceIn(0.25, 1.0)

    val loadedBreakEvenOpRpm = allInCpm / loadedFraction
    val minGrossFloorRpm = loadedBreakEvenOpRpm / netRevFactor
    val targetGrossRpm = ((allInCpm + raw.targetNetProfitCpm.coerceAtLeast(0.0)) / loadedFraction) / netRevFactor

    val expectedGrossRpm = raw.expectedGrossRpm.coerceAtLeast(0.0)
    val monthlyGrossRev = loadedMiles * expectedGrossRpm
    val monthlyNetRev = monthlyGrossRev * netRevFactor
    val monthlyFees = (monthlyGrossRev - monthlyNetRev).coerceAtLeast(0.0)

    val monthlyFuelGallons = monthlyMiles / mpg
    val monthlyFuelCost = monthlyFuelGallons * ppg
    val monthlyVarNonFuel = monthlyMiles * (maintAndTiresCpm + otherVarCpm + driverCpm)
    val monthlyTotalOpCost = totalFixedMonthly + monthlyFuelCost + monthlyVarNonFuel

    val monthlyNetProfit = monthlyNetRev - monthlyTotalOpCost
    val taxPct = raw.estimatedTaxPercent.coerceIn(0.0, 50.0)
    val monthlyTaxReserve = if (monthlyNetProfit > 0.0) monthlyNetProfit * (taxPct / 100.0) else 0.0
    val monthlyAfterTax = monthlyNetProfit - monthlyTaxReserve
    val netMargin = if (monthlyNetRev > 0.0) (monthlyNetProfit / monthlyNetRev) * 100.0 else 0.0

    val denomCpm = max(allInCpm, 0.0001)
    val costLines = listOf(
        CostBreakdownLine("Diesel Fuel", "Fuel", fuelCpm, monthlyFuelCost, (fuelCpm / denomCpm).toFloat()),
        CostBreakdownLine("Truck Payment", "Fixed", truckPmt / monthlyMiles, truckPmt, ((truckPmt / monthlyMiles) / denomCpm).toFloat()),
        CostBreakdownLine("Trailer Payment", "Fixed", trailerPmt / monthlyMiles, trailerPmt, ((trailerPmt / monthlyMiles) / denomCpm).toFloat()),
        CostBreakdownLine("Commercial Insurance", "Fixed", insurance / monthlyMiles, insurance, ((insurance / monthlyMiles) / denomCpm).toFloat()),
        CostBreakdownLine("Maintenance & Repairs", "Maint", maintCpm, maintCpm * monthlyMiles, (maintCpm / denomCpm).toFloat()),
        CostBreakdownLine("Tires Reserve", "Maint", tiresCpm, tiresCpm * monthlyMiles, (tiresCpm / denomCpm).toFloat()),
        CostBreakdownLine("Tolls, Scales & Lumpers", "Variable", tollsCpm, tollsCpm * monthlyMiles, (tollsCpm / denomCpm).toFloat()),
        CostBreakdownLine("Permits, Plates & 2290", "Fixed", permits / monthlyMiles, permits, ((permits / monthlyMiles) / denomCpm).toFloat()),
        CostBreakdownLine("Parking, CPA & Misc", "Fixed", parkingMisc / monthlyMiles, parkingMisc, ((parkingMisc / monthlyMiles) / denomCpm).toFloat()),
        CostBreakdownLine("ELD, Load Boards & Tech", "Fixed", software / monthlyMiles, software, ((software / monthlyMiles) / denomCpm).toFloat()),
        CostBreakdownLine("DEF Fluid", "Variable", defCpm, defCpm * monthlyMiles, (defCpm / denomCpm).toFloat()),
        CostBreakdownLine("Driver Wages / Pay", "Driver", driverCpm, driverCpm * monthlyMiles, (driverCpm / denomCpm).toFloat()),
    ).filter { it.monthlyDollars > 0.005 }.sortedByDescending { it.costPerMile }

    val weeksPerMonth = 4.333
    val projections = listOf(
        PeriodProjectionRow(
            label = "Per Mile",
            miles = 1.0,
            grossRevenueDollars = monthlyGrossRev / monthlyMiles,
            totalOperatingCostDollars = allInCpm,
            netProfitBeforeTaxDollars = monthlyNetProfit / monthlyMiles,
            taxReserveDollars = monthlyTaxReserve / monthlyMiles,
            afterTaxTakeHomeDollars = monthlyAfterTax / monthlyMiles,
        ),
        PeriodProjectionRow(
            label = "Per Day",
            miles = monthlyMiles / workingDays.toDouble(),
            grossRevenueDollars = monthlyGrossRev / workingDays.toDouble(),
            totalOperatingCostDollars = monthlyTotalOpCost / workingDays.toDouble(),
            netProfitBeforeTaxDollars = monthlyNetProfit / workingDays.toDouble(),
            taxReserveDollars = monthlyTaxReserve / workingDays.toDouble(),
            afterTaxTakeHomeDollars = monthlyAfterTax / workingDays.toDouble(),
        ),
        PeriodProjectionRow(
            label = "Per Week",
            miles = monthlyMiles / weeksPerMonth,
            grossRevenueDollars = monthlyGrossRev / weeksPerMonth,
            totalOperatingCostDollars = monthlyTotalOpCost / weeksPerMonth,
            netProfitBeforeTaxDollars = monthlyNetProfit / weeksPerMonth,
            taxReserveDollars = monthlyTaxReserve / weeksPerMonth,
            afterTaxTakeHomeDollars = monthlyAfterTax / weeksPerMonth,
        ),
        PeriodProjectionRow(
            label = "Per Month",
            miles = monthlyMiles,
            grossRevenueDollars = monthlyGrossRev,
            totalOperatingCostDollars = monthlyTotalOpCost,
            netProfitBeforeTaxDollars = monthlyNetProfit,
            taxReserveDollars = monthlyTaxReserve,
            afterTaxTakeHomeDollars = monthlyAfterTax,
        ),
        PeriodProjectionRow(
            label = "Per Year",
            miles = monthlyMiles * 12.0,
            grossRevenueDollars = monthlyGrossRev * 12.0,
            totalOperatingCostDollars = monthlyTotalOpCost * 12.0,
            netProfitBeforeTaxDollars = monthlyNetProfit * 12.0,
            taxReserveDollars = monthlyTaxReserve * 12.0,
            afterTaxTakeHomeDollars = monthlyAfterTax * 12.0,
        ),
    )

    fun evaluateScenario(
        label: String,
        sublabel: String,
        sPpg: Double = ppg,
        sMiles: Double = monthlyMiles,
        sDeadheadPct: Double = deadheadPct,
        isBaseline: Boolean = false,
    ): SensitivityScenario {
        val safeMiles = sMiles.coerceAtLeast(1_000.0)
        val safePpg = sPpg.coerceAtLeast(1.0)
        val safeDh = sDeadheadPct.coerceIn(0.0, 45.0)
        val sFixedCpm = totalFixedMonthly / safeMiles
        val sFuelCpm = safePpg / mpg
        val sAllIn = sFixedCpm + sFuelCpm + maintAndTiresCpm + otherVarCpm + driverCpm
        val sLoadedFrac = (1.0 - safeDh / 100.0).coerceIn(0.4, 1.0)
        val sLoadedFloor = (sAllIn / sLoadedFrac) / netRevFactor
        val sGross = (safeMiles * sLoadedFrac) * expectedGrossRpm
        val sNetRev = sGross * netRevFactor
        val sTotalCost = safeMiles * sAllIn
        val sNetProfit = sNetRev - sTotalCost
        return SensitivityScenario(
            label = label,
            sublabel = sublabel,
            allInCpm = sAllIn,
            loadedBreakEvenRpm = sLoadedFloor,
            monthlyNetProfitDollars = sNetProfit,
            deltaMonthlyProfitDollars = sNetProfit - monthlyNetProfit,
            isBaseline = isBaseline,
        )
    }

    val fuelShocks = listOf(-0.50, 0.0, 0.50, 1.00).map { delta ->
        val p = (ppg + delta).coerceAtLeast(1.50)
        val lbl = when {
            abs(delta) < 0.01 -> "Current ($${String.format(java.util.Locale.US, "%.2f", p)}/gal)"
            delta > 0 -> "+$${String.format(java.util.Locale.US, "%.2f", delta)} ($${String.format(java.util.Locale.US, "%.2f", p)}/gal)"
            else -> "-$${String.format(java.util.Locale.US, "%.2f", abs(delta))} ($${String.format(java.util.Locale.US, "%.2f", p)}/gal)"
        }
        evaluateScenario(
            label = lbl,
            sublabel = if (abs(delta) < 0.01) "Baseline diesel" else "Fuel price shift",
            sPpg = p,
            isBaseline = abs(delta) < 0.01,
        )
    }

    val mileShocks = listOf(-2_500.0, 0.0, 2_000.0).map { delta ->
        val m = (monthlyMiles + delta).coerceIn(2_500.0, 25_000.0)
        val lbl = "${formatNumber(m.roundToLong())} mi / mo"
        val sub = when {
            abs(delta) < 1.0 -> "Current utilization"
            delta < 0 -> "Slow month (${formatNumber(delta.roundToLong())} mi)"
            else -> "Peak month (+${formatNumber(delta.roundToLong())} mi)"
        }
        evaluateScenario(
            label = lbl,
            sublabel = sub,
            sMiles = m,
            isBaseline = abs(delta) < 1.0,
        )
    }

    val deadheadShocks = listOf(5.0, 10.0, 15.0, 20.0).map { dh ->
        val isBase = abs(dh - deadheadPct) < 1.0
        evaluateScenario(
            label = "${dh.toInt()}% Empty Miles",
            sublabel = "${formatNumber((monthlyMiles * (1.0 - dh / 100.0)).roundToLong())} loaded mi/mo",
            sDeadheadPct = dh,
            isBaseline = isBase,
        )
    }

    return TruckingCostResult(
        profile = raw,
        monthlyMiles = monthlyMiles,
        loadedMilesPerMonth = loadedMiles,
        deadheadMilesPerMonth = deadheadMiles,
        totalFixedMonthlyDollars = totalFixedMonthly,
        fixedCpm = fixedCpm,
        fuelCpm = fuelCpm,
        maintAndTiresCpm = maintAndTiresCpm,
        otherVariableCpm = otherVarCpm,
        driverPayCpm = driverCpm,
        totalVariableCpm = totalVarCpm,
        allInOperatingCpm = allInCpm,
        loadedBreakEvenOperatingRpm = loadedBreakEvenOpRpm,
        minimumGrossFloorRpm = minGrossFloorRpm,
        targetGrossRpm = targetGrossRpm,
        monthlyFuelGallons = monthlyFuelGallons,
        monthlyFuelDollars = monthlyFuelCost,
        monthlyVariableNonFuelDollars = monthlyVarNonFuel,
        monthlyTotalOperatingCostDollars = monthlyTotalOpCost,
        monthlyGrossRevenueDollars = monthlyGrossRev,
        monthlyFeesDollars = monthlyFees,
        monthlyNetRevenueDollars = monthlyNetRev,
        monthlyNetProfitDollars = monthlyNetProfit,
        monthlyTaxReserveDollars = monthlyTaxReserve,
        monthlyAfterTaxDollars = monthlyAfterTax,
        netMarginPercent = netMargin,
        costLines = costLines,
        projections = projections,
        fuelShockScenarios = fuelShocks,
        mileageShockScenarios = mileShocks,
        deadheadShockScenarios = deadheadShocks,
    )
}

/**
 * Syncs live RigLedger fleet trucks, recurring monthly bills, diesel averages, and
 * variable cost-per-mile data directly into a pre-filled TruckingCostProfile.
 */
fun buildTruckingCostProfileFromLiveFleet(
    data: FleetUiData,
    current: TruckingCostProfile,
): TruckingCostProfile {
    val activeTrucks = data.trucks.filter { !it.archived }
    val filteredTrucks = if (data.selectedTruckId != null) {
        activeTrucks.filter { it.id == data.selectedTruckId }
    } else {
        activeTrucks
    }

    val activeBills = data.recurringBills.filter { bill ->
        bill.active && (data.selectedTruckId == null || bill.truckId == data.selectedTruckId || bill.truckId == FLEET_GENERAL_TRUCK_ID)
    }

    fun monthlyBillSum(vararg cats: ExpenseCategory): Double {
        val set = cats.toSet()
        return activeBills
            .filter { it.categoryEnum in set }
            .sumOf { (it.amountCents.toDouble() * it.frequencyEnum.monthlyMultiplier) / 100.0 }
    }

    val truckNotesFromTrucks = filteredTrucks.sumOf { it.monthlyPaymentCents } / 100.0
    val truckNotesFromBills = monthlyBillSum(ExpenseCategory.MONTHLY_PAYMENT)
    val resolvedTruckPmt = max(truckNotesFromTrucks, truckNotesFromBills)
        .takeIf { it > 0.0 } ?: current.truckPaymentMonthly

    val insFromTrucks = filteredTrucks.sumOf { it.monthlyInsuranceCents } / 100.0
    val insFromBills = monthlyBillSum(ExpenseCategory.INSURANCE)
    val resolvedInsurance = max(insFromTrucks, insFromBills)
        .takeIf { it > 0.0 } ?: current.insuranceMonthly

    val permitsBills = monthlyBillSum(ExpenseCategory.PERMITS_TAXES)
        .takeIf { it > 0.0 } ?: current.permitsPlatesMonthly

    val parkingBills = monthlyBillSum(ExpenseCategory.PARKING_LUMPER, ExpenseCategory.OTHER, ExpenseCategory.DRIVER_LODGING)
        .takeIf { it > 0.0 } ?: current.parkingAccountingMonthly

    val softwareBills = monthlyBillSum(ExpenseCategory.DISPATCH_SOFTWARE)
        .takeIf { it > 0.0 } ?: current.softwareEldMonthly

    val cpm = data.costPerMileProfile
    val resolvedMiles = if (cpm.hasLiveMilesData) {
        cpm.estimatedMonthlyMiles.toDouble().coerceIn(2_000.0, 25_000.0)
    } else {
        current.monthlyMiles
    }
    val resolvedMpg = if (cpm.hasLiveFuelData) cpm.fuelMpg else current.truckMpg
    val resolvedPpg = if (cpm.hasLiveFuelData) cpm.fuelPricePerGallon else current.fuelPricePerGallon

    // Split live non-fuel variable CPM across maint/tires/tolls if live data exists
    val resolvedMaintCpm = if (cpm.hasLiveMaintData) {
        (cpm.maintenanceVariableCpm * 0.65).coerceIn(0.04, 1.00)
    } else {
        current.maintenanceReserveCpm
    }
    val resolvedTiresCpm = if (cpm.hasLiveMaintData) {
        (cpm.maintenanceVariableCpm * 0.20).coerceIn(0.02, 0.30)
    } else {
        current.tiresReserveCpm
    }
    val resolvedTollsCpm = if (cpm.hasLiveMaintData) {
        (cpm.maintenanceVariableCpm * 0.15).coerceIn(0.01, 0.30)
    } else {
        current.tollsScalesCpm
    }

    val resolvedExpectedRpm = cpm.liveAvgGrossRpm?.takeIf { it in 0.80..12.0 } ?: current.expectedGrossRpm
    val resolvedDispatchPct = (100.0 - cpm.defaultDriverSharePercent).coerceIn(0.0, 40.0)

    return current.copy(
        presetKey = "live_synced",
        monthlyMiles = resolvedMiles,
        expectedGrossRpm = resolvedExpectedRpm,
        truckPaymentMonthly = resolvedTruckPmt,
        insuranceMonthly = resolvedInsurance,
        permitsPlatesMonthly = permitsBills,
        softwareEldMonthly = softwareBills,
        parkingAccountingMonthly = parkingBills,
        fuelPricePerGallon = resolvedPpg,
        truckMpg = resolvedMpg,
        maintenanceReserveCpm = resolvedMaintCpm,
        tiresReserveCpm = resolvedTiresCpm,
        tollsScalesCpm = resolvedTollsCpm,
        dispatchCarrierFeePercent = resolvedDispatchPct,
        estimatedTaxPercent = data.profitReservesSummary.goal.taxReservePercent.coerceIn(0.0, 50.0),
    )
}
