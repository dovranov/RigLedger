package com.example

import com.example.data.BrokerLaneSummary
import com.example.data.CarrierInvoiceProfile
import com.example.data.ComplianceDoc
import com.example.data.ComplianceDocCategory
import com.example.data.ComplianceDocUrgency
import com.example.data.DriverPayStructure
import com.example.data.DriverSettlement
import com.example.data.Earning
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.InvoiceAgingBucket
import com.example.data.LedgerPeriodMode
import com.example.data.SettlementStatus
import com.example.data.TRUCKING_COST_PRESETS
import com.example.data.TRUCKING_MAINTENANCE_PRESETS
import com.example.data.Truck
import com.example.data.TruckingCostProfile
import com.example.data.addMonthsToMillis
import com.example.data.buildMaintenanceItemFromPreset
import com.example.data.computeBrokerLaneSummary
import com.example.data.computeComplianceVaultSummary
import com.example.data.computeDriverSettlementMath
import com.example.data.computeTruckingCostBreakdown
import com.example.data.currentWeekWindowInfo
import com.example.data.defaultSettlementWeekRange
import com.example.data.deriveInvoiceNumber
import com.example.data.evaluateComplianceDocStatus
import com.example.data.formatCompactCurrency
import com.example.data.formatCurrency
import com.example.data.formatPercent
import com.example.data.formatPeriodLabel
import com.example.data.formatSignedCurrency
import com.example.data.matchesLedgerPeriod
import com.example.data.monthKeyFromMillis
import com.example.data.nextIrsEstimatedTaxDeadline
import com.example.data.parseDollarsToCents
import com.example.data.shiftMonthKey
import com.example.data.shiftSettlementWeek
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.concurrent.TimeUnit

class CoreCalculatorsAndModelsTest {

    // -------------------------------------------------------------------------
    // Models.kt — Currency parsing, formatting, Earning/Expense math & periods
    // -------------------------------------------------------------------------

    @Test
    fun parseDollarsToCents_handlesValidInvalidAndRoundingInputs() {
        assertEquals(48550L, parseDollarsToCents("485.50"))
        assertEquals(1212500L, parseDollarsToCents("$12,125.00"))
        assertEquals(1235L, parseDollarsToCents(" 12.345 "))
        assertEquals(0L, parseDollarsToCents("0"))
        assertNull(parseDollarsToCents(""))
        assertNull(parseDollarsToCents("   "))
        assertNull(parseDollarsToCents("-50.00"))
        assertNull(parseDollarsToCents("12.3.4"))
        assertNull(parseDollarsToCents("abc"))
    }

    @Test
    fun formatSignedCurrency_derivesSignStrictlyFromValue() {
        assertEquals("+$6,001.86", formatSignedCurrency(600_186L))
        assertEquals("-$6,001.86", formatSignedCurrency(-600_186L))
        assertEquals("$0.00", formatSignedCurrency(0L))
        assertEquals("+$0.01", formatSignedCurrency(1L))
        assertEquals("-$0.01", formatSignedCurrency(-1L))
    }

    @Test
    fun formatCompactCurrency_handlesPositiveAndNegativeLargeValues() {
        assertEquals("$950.00", formatCompactCurrency(95_000L))
        assertEquals("$12.5k", formatCompactCurrency(1_250_000L))
        assertEquals("$125k", formatCompactCurrency(12_500_000L))
        assertEquals("-$950.00", formatCompactCurrency(-95_000L))
        assertEquals("-$15.0k", formatCompactCurrency(-1_500_000L))
        assertEquals("-$125k", formatCompactCurrency(-12_500_000L))
    }

    @Test
    fun earningMath_clampsSplitAndComputesTakeHomeAndRpmAccurately() {
        val load = Earning(
            amountCents = 250_000L,
            loadedMiles = 1_000L,
            driverSharePercent = 82.0,
            originState = "TX",
            destinationState = "GA",
        )
        assertEquals(205_000L, load.driverTakeHomeCents)
        assertEquals(45_000L, load.companyCarrierShareCents)
        assertEquals(18.0, load.companyCarrierPercent, 0.001)
        assertEquals(2.50, load.ratePerMile!!, 0.0001)
        assertEquals(2.05, load.driverRatePerMile!!, 0.0001)
        assertEquals("TX → GA", load.laneLabel)

        val nanSplit = load.copy(driverSharePercent = Double.NaN)
        assertEquals(100.0, nanSplit.clampedDriverPercent, 0.001)
        assertEquals(250_000L, nanSplit.driverTakeHomeCents)

        val zeroMiles = load.copy(loadedMiles = 0L)
        assertNull(zeroMiles.ratePerMile)
        assertNull(zeroMiles.driverRatePerMile)
    }

    @Test
    fun expenseMath_computesPricePerGallonSafely() {
        val fuel = Expense(category = ExpenseCategory.FUEL.name, amountCents = 48_550L, gallons = 126.4)
        assertEquals(485.50 / 126.4, fuel.pricePerGallon!!, 0.0001)

        val zeroGal = fuel.copy(gallons = 0.0)
        assertNull(zeroGal.pricePerGallon)
    }

    @Test
    fun periodNavigation_shiftsAcrossYearBoundariesAndMatchesModes() {
        assertEquals("2025-12", shiftMonthKey("2026-01", -1))
        assertEquals("2027-01", shiftMonthKey("2026-12", 1))
        assertEquals("2026-09", shiftMonthKey("2026-12", -3))

        val oct15 = dateMillis(2026, Calendar.OCTOBER, 15)
        val dec10 = dateMillis(2026, Calendar.DECEMBER, 10)
        val jan15 = dateMillis(2026, Calendar.JANUARY, 15)
        val dec2025 = dateMillis(2025, Calendar.DECEMBER, 20)

        assertTrue(matchesLedgerPeriod(dec10, LedgerPeriodMode.MONTH, "2026-12"))
        assertFalse(matchesLedgerPeriod(oct15, LedgerPeriodMode.MONTH, "2026-12"))

        // Q4 2026 includes Oct, Nov, Dec 2026, excludes Jan 2026 & Dec 2025
        assertTrue(matchesLedgerPeriod(oct15, LedgerPeriodMode.QUARTER, "2026-12"))
        assertTrue(matchesLedgerPeriod(dec10, LedgerPeriodMode.QUARTER, "2026-12"))
        assertFalse(matchesLedgerPeriod(jan15, LedgerPeriodMode.QUARTER, "2026-12"))
        assertFalse(matchesLedgerPeriod(dec2025, LedgerPeriodMode.QUARTER, "2026-12"))

        // YTD anchored at 2026-12 includes Jan..Dec 2026, excludes Dec 2025
        assertTrue(matchesLedgerPeriod(jan15, LedgerPeriodMode.YTD, "2026-12"))
        assertFalse(matchesLedgerPeriod(dec2025, LedgerPeriodMode.YTD, "2026-12"))

        // ALL_TIME includes everything
        assertTrue(matchesLedgerPeriod(dec2025, LedgerPeriodMode.ALL_TIME, "2026-12"))
        assertEquals("Q4 2026", formatPeriodLabel(LedgerPeriodMode.QUARTER, "2026-12"))
    }

    // -------------------------------------------------------------------------
    // TruckingCostModels.kt — CPM, break-even floor, tax reserve & shocks
    // -------------------------------------------------------------------------

    @Test
    fun truckingCostCalculator_presetsSatisfyAllAccountingIdentities() {
        TRUCKING_COST_PRESETS.forEach { preset ->
            val r = computeTruckingCostBreakdown(preset.profile)
            assertEquals(
                "All-in CPM must equal Fixed + Variable for ${preset.key}",
                r.fixedCpm + r.totalVariableCpm,
                r.allInOperatingCpm,
                0.0001,
            )
            assertEquals(
                "Loaded + Deadhead must equal Total miles for ${preset.key}",
                r.monthlyMiles,
                r.loadedMilesPerMonth + r.deadheadMilesPerMonth,
                0.01,
            )
            assertEquals(
                "Net revenue must equal Gross minus Fees for ${preset.key}",
                r.monthlyGrossRevenueDollars - r.monthlyFeesDollars,
                r.monthlyNetRevenueDollars,
                0.01,
            )
            assertEquals(
                "Net profit must equal Net Revenue minus Operating Cost for ${preset.key}",
                r.monthlyNetRevenueDollars - r.monthlyTotalOperatingCostDollars,
                r.monthlyNetProfitDollars,
                0.01,
            )
            assertEquals(
                "After-tax must equal Net Profit minus Tax Reserve for ${preset.key}",
                r.monthlyNetProfitDollars - r.monthlyTaxReserveDollars,
                r.monthlyAfterTaxDollars,
                0.01,
            )
            assertTrue(
                "Minimum gross floor must be >= all-in operating CPM for ${preset.key}",
                r.minimumGrossFloorRpm >= r.allInOperatingCpm - 0.0001,
            )

            // Baseline shock scenario should have delta ~= 0
            val fuelBase = r.fuelShockScenarios.first { it.isBaseline }
            assertEquals(0.0, fuelBase.deltaMonthlyProfitDollars, 0.01)
            val mileBase = r.mileageShockScenarios.first { it.isBaseline }
            assertEquals(0.0, mileBase.deltaMonthlyProfitDollars, 0.01)
        }
    }

    @Test
    fun truckingCostCalculator_negativeProfitHasZeroTaxReserve() {
        val losingProfile = TruckingCostProfile(
            monthlyMiles = 6_000.0,
            deadheadPercent = 25.0,
            expectedGrossRpm = 1.20,
            truckPaymentMonthly = 3_000.0,
            insuranceMonthly = 1_500.0,
            fuelPricePerGallon = 4.50,
            truckMpg = 5.5,
            estimatedTaxPercent = 25.0,
        )
        val result = computeTruckingCostBreakdown(losingProfile)
        assertTrue("Expected negative profit", result.monthlyNetProfitDollars < 0.0)
        assertEquals("Tax reserve must be 0 when losing money", 0.0, result.monthlyTaxReserveDollars, 0.0001)
        assertEquals(result.monthlyNetProfitDollars, result.monthlyAfterTaxDollars, 0.0001)
    }

    // -------------------------------------------------------------------------
    // DriverSettlementModels.kt — Pay structures & week range across all 7 days
    // -------------------------------------------------------------------------

    @Test
    fun driverSettlementMath_allThreePayStructuresAccurate() {
        // 1. Percent of Gross
        val pctMath = computeDriverSettlementMath(
            payStructure = DriverPayStructure.PERCENT_OF_GROSS,
            grossRevenueCents = 500_000L, // $5,000
            driverPercent = 30.0,
            loadedMiles = 2_000L,
            ratePerMileCents = 65L,
            flatPayCents = 0L,
            bonusAccessorialCents = 40_000L,
            reimbursementCents = 10_000L,
            fuelAdvanceCents = 30_000L,
            escrowDeductionCents = 0L,
            insuranceDeductionCents = 20_000L,
            otherDeductionCents = 5_000L,
        )
        assertEquals(150_000L, pctMath.basePayCents)
        assertEquals(200_000L, pctMath.grossPayBeforeDeductionsCents)
        assertEquals(55_000L, pctMath.totalDeductionsCents)
        assertEquals(145_000L, pctMath.netPayCents)
        assertEquals(0.725, pctMath.effectiveNetPerMile!!, 0.0001)
        assertEquals(355_000L, pctMath.carrierRetainedCents)

        // 2. Cents Per Mile
        val cpmMath = computeDriverSettlementMath(
            payStructure = DriverPayStructure.CENTS_PER_MILE,
            grossRevenueCents = 0L,
            driverPercent = 0.0,
            loadedMiles = 2_500L,
            ratePerMileCents = 65L, // $0.65/mi -> $1,625.00
            flatPayCents = 0L,
            bonusAccessorialCents = 0L,
            reimbursementCents = 0L,
            fuelAdvanceCents = 0L,
            escrowDeductionCents = 12_500L,
            insuranceDeductionCents = 0L,
            otherDeductionCents = 0L,
        )
        assertEquals(162_500L, cpmMath.basePayCents)
        assertEquals(150_000L, cpmMath.netPayCents)

        // 3. Flat Weekly + Deductions exceeding pay -> Negative net
        val flatMath = computeDriverSettlementMath(
            payStructure = DriverPayStructure.FLAT_WEEKLY,
            grossRevenueCents = 0L,
            driverPercent = 0.0,
            loadedMiles = 0L,
            ratePerMileCents = 0L,
            flatPayCents = 100_000L,
            bonusAccessorialCents = 0L,
            reimbursementCents = 0L,
            fuelAdvanceCents = 120_000L,
            escrowDeductionCents = 0L,
            insuranceDeductionCents = 0L,
            otherDeductionCents = 0L,
        )
        assertEquals(-20_000L, flatMath.netPayCents)
    }

    @Test
    fun defaultSettlementWeekRange_alwaysReturnsMondayThroughSundayContainingAnchor() {
        // Test every single day of a Monday..Sunday week (Dec 21, 2026 Mon .. Dec 27, 2026 Sun)
        for (dayOfMonth in 21..27) {
            val anchor = dateMillis(2026, Calendar.DECEMBER, dayOfMonth, hour = 14)
            val (start, end) = defaultSettlementWeekRange(anchor)

            val startCal = Calendar.getInstance().apply { timeInMillis = start }
            val endCal = Calendar.getInstance().apply { timeInMillis = end }

            assertEquals("Day $dayOfMonth must start on Monday", Calendar.MONDAY, startCal.get(Calendar.DAY_OF_WEEK))
            assertEquals("Day $dayOfMonth must start on Dec 21", 21, startCal.get(Calendar.DAY_OF_MONTH))
            assertEquals("Day $dayOfMonth must end on Sunday", Calendar.SUNDAY, endCal.get(Calendar.DAY_OF_WEEK))
            assertEquals("Day $dayOfMonth must end on Dec 27", 27, endCal.get(Calendar.DAY_OF_MONTH))
            assertTrue("Anchor day $dayOfMonth must be within [start, end]", anchor in start..end)
            assertEquals(999, endCal.get(Calendar.MILLISECOND))
        }

        // Verify shiftSettlementWeek moves cleanly by +1 and -1 week
        val (monStart, _) = defaultSettlementWeekRange(dateMillis(2026, Calendar.DECEMBER, 23))
        val (nextStart, nextEnd) = shiftSettlementWeek(monStart, 1)
        val nextStartCal = Calendar.getInstance().apply { timeInMillis = nextStart }
        val nextEndCal = Calendar.getInstance().apply { timeInMillis = nextEnd }
        assertEquals(Calendar.MONDAY, nextStartCal.get(Calendar.DAY_OF_WEEK))
        assertEquals(28, nextStartCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(Calendar.SUNDAY, nextEndCal.get(Calendar.DAY_OF_WEEK))
        assertEquals(Calendar.JANUARY, nextEndCal.get(Calendar.MONTH))
        assertEquals(3, nextEndCal.get(Calendar.DAY_OF_MONTH))
    }

    // -------------------------------------------------------------------------
    // FinancialGoalModels.kt — Week window & IRS 1040-ES deadlines
    // -------------------------------------------------------------------------

    @Test
    fun currentWeekWindowInfo_accurateOnMondayAndSunday() {
        val mon = dateMillis(2026, Calendar.DECEMBER, 21, hour = 9)
        val monInfo = currentWeekWindowInfo(mon)
        assertEquals(1, monInfo.dayOfWeekIndex)
        assertTrue(mon in monInfo.startMillis..monInfo.endMillis)

        val sun = dateMillis(2026, Calendar.DECEMBER, 27, hour = 18)
        val sunInfo = currentWeekWindowInfo(sun)
        assertEquals(7, sunInfo.dayOfWeekIndex)
        assertTrue(sun in sunInfo.startMillis..sunInfo.endMillis)
        assertEquals(monInfo.startMillis, sunInfo.startMillis)
    }

    @Test
    fun nextIrsEstimatedTaxDeadline_picksUpcomingQuarterCorrectly() {
        val mar1 = dateMillis(2026, Calendar.MARCH, 1)
        val q1 = nextIrsEstimatedTaxDeadline(mar1)
        assertEquals("Q1 IRS 1040-ES", q1.label)
        assertTrue(q1.daysRemaining in 44L..46L)

        val nov1 = dateMillis(2026, Calendar.NOVEMBER, 1)
        val q4 = nextIrsEstimatedTaxDeadline(nov1)
        assertEquals("Q4 IRS 1040-ES", q4.label)
        assertTrue(q4.dueDateLabel.contains("2027"))
    }

    // -------------------------------------------------------------------------
    // BrokerLaneModels.kt — Aging buckets, Net-30 vs Net-60, Lane profitability
    // -------------------------------------------------------------------------

    @Test
    fun brokerLaneSummary_agingBucketsRespectCustomPaymentTermsAndNetRpm() {
        val now = dateMillis(2026, Calendar.DECEMBER, 26, hour = 12)
        val fresh = Earning(
            id = "e1",
            amountCents = 200_000L,
            loadedMiles = 800L,
            driverSharePercent = 100.0,
            brokerOrClient = "TQL",
            loadNumber = "LD-101",
            originState = "TX",
            destinationState = "OH",
            status = SettlementStatus.PENDING.name,
            earningDateMillis = now - TimeUnit.DAYS.toMillis(10),
        )
        val fiftyDaysOld = Earning(
            id = "e2",
            amountCents = 300_000L,
            loadedMiles = 1_000L,
            driverSharePercent = 100.0,
            brokerOrClient = "CH Robinson",
            loadNumber = "LD-202",
            originState = "TX",
            destinationState = "OH",
            status = SettlementStatus.PENDING.name,
            earningDateMillis = now - TimeUnit.DAYS.toMillis(50),
        )

        // Under Net-30: 50 days old is overdue & CRITICAL_45_PLUS
        val net30 = computeBrokerLaneSummary(
            allEarnings = listOf(fresh, fiftyDaysOld),
            periodEarnings = listOf(fresh, fiftyDaysOld),
            selectedTruckId = null,
            fleetBreakEvenCpm = 1.50,
            paymentTermsDays = 30,
            nowMillis = now,
        )
        assertEquals(500_000L, net30.totalPendingReceivablesCents)
        assertEquals(1, net30.overdueInvoiceCount)
        assertEquals(300_000L, net30.overdueReceivablesCents)
        val inv50Net30 = net30.pendingInvoices.first { it.earning.id == "e2" }
        assertTrue(inv50Net30.isOverdue)
        assertEquals(InvoiceAgingBucket.CRITICAL_45_PLUS, inv50Net30.agingBucket)

        // Under Net-60: 50 days old is NOT overdue, so bucket must NOT be an overdue bucket
        val net60 = computeBrokerLaneSummary(
            allEarnings = listOf(fresh, fiftyDaysOld),
            periodEarnings = listOf(fresh, fiftyDaysOld),
            selectedTruckId = null,
            fleetBreakEvenCpm = 1.50,
            paymentTermsDays = 60,
            nowMillis = now,
        )
        assertEquals(0, net60.overdueInvoiceCount)
        val inv50Net60 = net60.pendingInvoices.first { it.earning.id == "e2" }
        assertFalse(inv50Net60.isOverdue)
        assertFalse("50d invoice on Net-60 should not be placed in overdue bucket", inv50Net60.agingBucket.isOverdueBucket)

        // Lane profitability: TX -> OH gross $5,000, 1,800 mi * $1.50 = $2,700 cost -> $2,300 net
        val lane = net30.laneRankings.single()
        assertEquals("TX → OH", lane.laneKey)
        assertEquals(270_000L, lane.estimatedTripCostCents)
        assertEquals(230_000L, lane.estimatedNetProfitCents)
        assertEquals(2300.0 / 1800.0, lane.estimatedNetRpm!!, 0.001)
        assertEquals("INV-LD-101", deriveInvoiceNumber(fresh))
    }

    // -------------------------------------------------------------------------
    // MaintenanceModels.kt & ComplianceVaultModels.kt
    // -------------------------------------------------------------------------

    @Test
    fun maintenanceAndComplianceModels_evaluateStatusesAndReadinessAccurately() {
        val now = dateMillis(2026, Calendar.DECEMBER, 26, hour = 12)
        val oilPreset = TRUCKING_MAINTENANCE_PRESETS.first { it.key == "oil_pm" }
        val oilItem = buildMaintenanceItemFromPreset(
            preset = oilPreset,
            truckId = "t1",
            truckName = "Rig 1",
            liveOdometerMiles = 410_000L,
            nowMillis = now,
        )
        assertEquals(425_000L, oilItem.nextDueOdometer)

        val expiredDoc = ComplianceDoc(
            id = "d1",
            title = "Expired CDL",
            category = ComplianceDocCategory.CDL_LICENSE.name,
            expirationDateMillis = now - TimeUnit.DAYS.toMillis(5),
            roadsideRequired = true,
            hasPhoto = true,
        )
        val soonDoc = ComplianceDoc(
            id = "d2",
            title = "Expiring Med Card",
            category = ComplianceDocCategory.MEDICAL_CARD.name,
            expirationDateMillis = now + TimeUnit.DAYS.toMillis(15),
            roadsideRequired = true,
            hasPhoto = false,
        )
        val validDoc = ComplianceDoc(
            id = "d3",
            title = "Valid COI",
            category = ComplianceDocCategory.INSURANCE_COI.name,
            expirationDateMillis = now + TimeUnit.DAYS.toMillis(180),
            roadsideRequired = true,
            hasPhoto = true,
        )

        assertEquals(ComplianceDocUrgency.EXPIRED, evaluateComplianceDocStatus(expiredDoc, now).urgency)
        assertEquals(ComplianceDocUrgency.EXPIRING_SOON, evaluateComplianceDocStatus(soonDoc, now).urgency)
        assertEquals(ComplianceDocUrgency.CURRENT, evaluateComplianceDocStatus(validDoc, now).urgency)

        val summary = computeComplianceVaultSummary(
            docs = listOf(expiredDoc, soonDoc, validDoc),
            selectedTruckId = null,
            nowMillis = now,
        )
        assertEquals(1, summary.expiredCount)
        assertEquals(1, summary.expiringSoonCount)
        assertEquals(1, summary.roadsideMissingPhotoCount)
        // Only validDoc is both roadside-ready (hasPhoto && !expired): 1/3 = 33%
        assertEquals(1, summary.roadsideReadyCount)
        assertEquals(33, summary.readinessScorePercent)
    }

    private fun dateMillis(year: Int, monthZeroBased: Int, day: Int, hour: Int = 12): Long =
        Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
}
