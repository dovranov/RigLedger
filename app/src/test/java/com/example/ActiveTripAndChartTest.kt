package com.example

import com.example.data.ActiveTripEngine
import com.example.data.ActiveTripState
import com.example.data.DuplicateExpenseDetector
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.IftaStateEntry
import com.example.data.StateCrossingResult
import com.example.ui.components.buildStackedSeries
import com.example.ui.components.computeNiceChartMaxCents
import com.example.ui.components.formatAxisCurrency
import com.example.viewmodel.MonthlyTrendPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ActiveTripAndChartTest {

    @Test
    fun activeTripEngine_logsStateCrossings_computesLiveProfit_andMergesIftaMiles() {
        val tripStart = 1_750_000_000_000L
        var trip = ActiveTripEngine.startTrip(
            truckId = "truck_1",
            truckName = "Unit 101 · Cascadia",
            loadTitle = "Dallas to Atlanta",
            brokerName = "TQL",
            loadNumber = "LD-9042",
            originState = "tx",
            destinationState = "ga",
            grossRateCents = 300_000L, // $3,000.00
            driverSharePercent = 80.0, // $2,400.00 take-home
            deadheadMiles = 40L,
            startOdometerMiles = 412_500L,
            startedAtMillis = tripStart,
        )

        assertTrue(trip.isActive)
        assertEquals("TX", trip.originState)
        assertEquals("GA", trip.destinationState)
        assertEquals("TX", trip.effectiveCurrentState)
        assertEquals("TX → GA", trip.routeBadge)

        // Reject invalid state code
        val badState = ActiveTripEngine.logStateCrossing(
            trip = trip,
            stateCodeRaw = "ZZ",
            manualMiles = 100.0,
        )
        assertTrue(badState is StateCrossingResult.Error)

        // Reject odometer <= baseline
        val badOdo = ActiveTripEngine.logStateCrossing(
            trip = trip,
            stateCodeRaw = "TX",
            odometerReading = 412_400L,
        )
        assertTrue(badOdo is StateCrossingResult.Error)

        // Valid crossing #1 via odometer: 412,500 -> 412,714 = 214 mi in TX, entering LA
        val leg1 = ActiveTripEngine.logStateCrossing(
            trip = trip,
            stateCodeRaw = "TX",
            nextStateCodeRaw = "LA",
            odometerReading = 412_714L,
            nowMillis = tripStart + 3_600_000L,
        )
        assertTrue(leg1 is StateCrossingResult.Success)
        trip = (leg1 as StateCrossingResult.Success).updatedTrip
        assertEquals("LA", trip.effectiveCurrentState)
        assertEquals(412_714L, trip.currentOdometerMiles)
        assertEquals(1, trip.stateLegs.size)
        assertEquals(214.0, trip.stateLegs[0].miles, 0.01)

        // Valid crossing #2 via manual miles: 142.5 mi in LA, entering MS
        val leg2 = ActiveTripEngine.logStateCrossing(
            trip = trip,
            stateCodeRaw = "LA",
            nextStateCodeRaw = "MS",
            manualMiles = 142.5,
            nowMillis = tripStart + 7_200_000L,
        )
        assertTrue(leg2 is StateCrossingResult.Success)
        trip = (leg2 as StateCrossingResult.Success).updatedTrip
        assertEquals("MS", trip.effectiveCurrentState)
        assertEquals(2, trip.stateLegs.size)

        // Link fuel & trip tolls after tripStart; pre-trip fuel and monthly truck payment must be excluded
        val expenses = listOf(
            Expense(
                id = "pre_trip_fuel",
                title = "Old Fuel",
                amountCents = 50_000L,
                category = ExpenseCategory.FUEL.name,
                truckId = "truck_1",
                gallons = 120.0,
                expenseDateMillis = tripStart - 60_000L,
            ),
            Expense(
                id = "trip_fuel",
                title = "Love's Diesel",
                amountCents = 24_000L, // $240.00
                category = ExpenseCategory.FUEL.name,
                truckId = "truck_1",
                gallons = 60.0,
                stateCode = "LA",
                expenseDateMillis = tripStart + 1_800_000L,
            ),
            Expense(
                id = "trip_toll",
                title = "Bridge Toll",
                amountCents = 4_000L, // $40.00
                category = ExpenseCategory.TOLLS_SCALES.name,
                truckId = "truck_1",
                expenseDateMillis = tripStart + 2_400_000L,
            ),
            Expense(
                id = "monthly_truck_pmt",
                title = "Monthly Rig Note",
                amountCents = 220_000L,
                category = ExpenseCategory.MONTHLY_PAYMENT.name,
                truckId = "truck_1",
                expenseDateMillis = tripStart + 2_500_000L,
            ),
            Expense(
                id = "other_truck_fuel",
                title = "Unit 204 Fuel",
                amountCents = 35_000L,
                category = ExpenseCategory.FUEL.name,
                truckId = "truck_2",
                gallons = 90.0,
                expenseDateMillis = tripStart + 2_600_000L,
            ),
        )

        val summary = ActiveTripEngine.computeLiveSummary(trip, expenses)
        assertEquals(240_000L, summary.driverTakeHomeCents) // 80% of $3,000
        assertEquals(24_000L, summary.linkedFuelCents)
        assertEquals(60.0, summary.linkedFuelGallons, 0.001)
        assertEquals(4_000L, summary.linkedOtherTripExpensesCents)
        assertEquals(28_000L, summary.totalTripCostsCents)
        assertEquals(212_000L, summary.netTripProfitCents) // $2,400 - $280 = $2,120.00
        assertEquals(356.5, summary.loggedStateMiles, 0.01) // 214 + 142.5
        assertEquals(2, summary.stateTotals.size)
        assertNotNull(summary.estimatedTripMpg)
        assertEquals(356.5 / 60.0, summary.estimatedTripMpg ?: 0.0, 0.05)

        // Merge into existing quarterly IFTA worksheet: TX already has 100 mi & 80 gal; LA is new
        val existingIfta = listOf(
            IftaStateEntry(
                stateCode = "TX",
                taxableMiles = 100.0,
                taxPaidGallons = 80.0,
                taxRatePerGallon = 0.20,
            ),
        )
        val mergedIfta = ActiveTripEngine.mergeTripMilesIntoIftaEntries(existingIfta, trip)
        assertEquals(2, mergedIfta.size)
        val txRow = mergedIfta.first { it.normalizedCode == "TX" }
        val laRow = mergedIfta.first { it.normalizedCode == "LA" }
        assertEquals(314.0, txRow.taxableMiles, 0.01) // 100 + 214
        assertEquals(80.0, txRow.taxPaidGallons, 0.001) // preserved!
        assertEquals(142.5, laRow.taxableMiles, 0.01)

        // Settlement earning captures gross, driver %, loaded miles, and IFTA state notes
        val earning = ActiveTripEngine.buildSettlementEarning(trip, summary, tripStart + 10_000_000L)
        assertEquals(300_000L, earning.amountCents)
        assertEquals(80.0, earning.driverSharePercent, 0.001)
        assertEquals("truck_1", earning.truckId)
        assertEquals(317L, earning.loadedMiles) // round(356.5) - 40 deadhead = 317
        assertTrue(earning.notes.orEmpty().contains("TX 214 mi"))
        assertTrue(earning.notes.orEmpty().contains("LA 143 mi"))

        // Remove state leg rolls back odometer
        val afterRemove = ActiveTripEngine.removeStateLeg(trip, leg2.addedLeg.id)
        assertEquals(1, afterRemove.stateLegs.size)
        assertEquals(412_714L, afterRemove.currentOdometerMiles)
    }

    @Test
    fun activeTripEngine_encodeDecodeRoundTrip_preservesAllFieldsAndLegs() {
        val started = ActiveTripEngine.startTrip(
            truckId = "truck_2",
            truckName = "Unit 204 · Kenworth",
            loadTitle = "Chicago to Memphis",
            brokerName = "CH Robinson",
            loadNumber = "CHR-778",
            originState = "IL",
            destinationState = "TN",
            grossRateCents = 215_000L,
            driverSharePercent = 85.0,
            deadheadMiles = 25L,
            startOdometerMiles = 188_900L,
            notes = "Reefer 34F",
            startedAtMillis = 1_750_001_000_000L,
        )
        val withLeg = (
            ActiveTripEngine.logStateCrossing(
                trip = started,
                stateCodeRaw = "IL",
                nextStateCodeRaw = "KY",
                manualMiles = 288.5,
                nowMillis = 1_750_005_000_000L,
            ) as StateCrossingResult.Success
        ).updatedTrip

        val encoded = ActiveTripEngine.encode(withLeg)
        assertTrue(encoded.isNotBlank())
        val decoded = ActiveTripEngine.decode(encoded)

        assertTrue(decoded.isActive)
        assertEquals(withLeg.id, decoded.id)
        assertEquals("truck_2", decoded.truckId)
        assertEquals("IL", decoded.originState)
        assertEquals("TN", decoded.destinationState)
        assertEquals("KY", decoded.currentStateCode)
        assertEquals(215_000L, decoded.grossRateCents)
        assertEquals(85.0, decoded.driverSharePercent, 0.001)
        assertEquals(1, decoded.stateLegs.size)
        assertEquals("IL", decoded.stateLegs[0].stateCode)
        assertEquals(288.5, decoded.stateLegs[0].miles, 0.01)

        // Inactive trip encodes to empty string and decodes safely
        assertEquals("", ActiveTripEngine.encode(ActiveTripState(isActive = false)))
        assertFalse(ActiveTripEngine.decode("").isActive)
        assertFalse(ActiveTripEngine.decode("not-valid-json").isActive)
    }

    @Test
    fun expenseCategoryBarChartHelpers_computeCleanAxisBoundsAndStackedSeries() {
        // Nice Y-axis upper bounds
        assertEquals(50_000L, computeNiceChartMaxCents(42_000L)) // $420 * 1.12 = $470.4 -> $500
        assertEquals(250_000L, computeNiceChartMaxCents(210_000L)) // $2,100 * 1.12 = $2,352 -> $2,500
        assertEquals(1_000L, computeNiceChartMaxCents(0L)) // Floor at $10

        // Axis currency formatting
        assertEquals("$0", formatAxisCurrency(0L))
        assertEquals("$500", formatAxisCurrency(50_000L))
        assertEquals("$2k", formatAxisCurrency(200_000L))
        assertEquals("$2.5k", formatAxisCurrency(250_000L))
        assertEquals("$120k", formatAxisCurrency(12_000_000L))

        // Stacked series selects top N categories and buckets remainder into Other
        val points = listOf(
            MonthlyTrendPoint(
                monthKey = "2026-12",
                totalCents = 100_000L,
                earningsCents = 200_000L,
                categoryTotals = mapOf(
                    ExpenseCategory.FUEL to 50_000L,
                    ExpenseCategory.REPAIRS to 20_000L,
                    ExpenseCategory.TOLLS_SCALES to 12_000L,
                    ExpenseCategory.INSURANCE to 8_000L,
                    ExpenseCategory.TIRES to 6_000L,
                    ExpenseCategory.MAINTENANCE to 4_000L,
                ),
            ),
        )
        val series = buildStackedSeries(points, otherLabel = "Other", maxNamedCategories = 5)
        assertEquals(6, series.size)
        assertEquals(ExpenseCategory.FUEL, series[0].category)
        assertEquals(ExpenseCategory.REPAIRS, series[1].category)
        assertNull("6th bucket should be aggregated Other series", series.last().category)
        assertEquals("Other", series.last().label)
    }

    @Test
    fun duplicateExpenseDetector_catchesRecentMatches_andRespectsExclusionsAndTimeWindow() {
        val now = 1_750_000_000_000L
        val existingFuel = Expense(
            id = "exp_fuel_1",
            title = "Love's #412 Diesel",
            vendor = "Love's",
            amountCents = 41_850L,
            category = ExpenseCategory.FUEL.name,
            gallons = 110.0,
            expenseDateMillis = now - 2 * 60 * 60 * 1000L, // 2h ago
        )
        val oldFuel = Expense(
            id = "exp_fuel_old",
            title = "Love's #412 Diesel",
            vendor = "Love's",
            amountCents = 41_850L,
            category = ExpenseCategory.FUEL.name,
            gallons = 110.0,
            expenseDateMillis = now - 72 * 60 * 60 * 1000L, // 72h ago (outside 48h window)
        )

        // Exact recent match (within $0.05 tolerance & 48h)
        val match = DuplicateExpenseDetector.findPotentialDuplicate(
            existingExpenses = listOf(existingFuel),
            category = ExpenseCategory.FUEL,
            amountCents = 41_854L, // +$0.04 tolerance
            dateMillis = now,
            vendorOrTitle = "Love's",
            gallons = 110.0,
        )
        assertNotNull(match)
        assertEquals("exp_fuel_1", match!!.existing.id)
        assertTrue(match.summary.contains("$418.50"))

        // Self-exclusion when editing the same expense
        val excluded = DuplicateExpenseDetector.findPotentialDuplicate(
            existingExpenses = listOf(existingFuel),
            category = ExpenseCategory.FUEL,
            amountCents = 41_850L,
            dateMillis = now,
            vendorOrTitle = "Love's",
            gallons = 110.0,
            excludeExpenseId = "exp_fuel_1",
        )
        assertNull(excluded)

        // Outside 48h window should not trigger
        val tooOld = DuplicateExpenseDetector.findPotentialDuplicate(
            existingExpenses = listOf(oldFuel),
            category = ExpenseCategory.FUEL,
            amountCents = 41_850L,
            dateMillis = now,
            vendorOrTitle = "Love's",
            gallons = 110.0,
        )
        assertNull(tooOld)

        // Different category should not trigger
        val diffCat = DuplicateExpenseDetector.findPotentialDuplicate(
            existingExpenses = listOf(existingFuel),
            category = ExpenseCategory.REPAIRS,
            amountCents = 41_850L,
            dateMillis = now,
            vendorOrTitle = "Love's",
        )
        assertNull(diffCat)
    }
}
