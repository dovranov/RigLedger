package com.example

import com.example.data.CabQuickCaptureHelpers
import com.example.data.DetentionTimerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CabQuickCaptureTest {

    @Test
    fun detentionTimer_duringFreeHours_reportsZeroBillableAndRemainingFreeTime() {
        val base = 1_700_000_000_000L
        val running = DetentionTimerState(
            freeHours = 2.0,
            hourlyRateDollars = 75.0,
        ).start(base)

        val ninetyMinutesLater = base + 90L * 60_000L

        assertTrue(running.hasActiveSession)
        assertEquals(90L * 60_000L, running.elapsedMillis(ninetyMinutesLater))
        assertEquals(30L * 60_000L, running.freeTimeRemainingMillis(ninetyMinutesLater))
        assertFalse(running.isBillable(ninetyMinutesLater))
        assertEquals(0L, running.billableAmountCents(ninetyMinutesLater))
    }

    @Test
    fun detentionTimer_pastFreeHours_calculatesExactBillableCents() {
        val base = 1_700_000_000_000L
        val running = DetentionTimerState(
            freeHours = 2.0,
            hourlyRateDollars = 75.0,
        ).start(base)

        // 3 hours 30 minutes elapsed -> 1.5 billable hours * $75/hr = $112.50 (11,250 cents)
        val threeAndHalfHoursLater = base + 210L * 60_000L

        assertTrue(running.isBillable(threeAndHalfHoursLater))
        assertEquals(0L, running.freeTimeRemainingMillis(threeAndHalfHoursLater))
        assertEquals(90L * 60_000L, running.billableMillis(threeAndHalfHoursLater))
        assertEquals(1.5, running.billableHours(threeAndHalfHoursLater), 0.0001)
        assertEquals(11_250L, running.billableAmountCents(threeAndHalfHoursLater))
    }

    @Test
    fun detentionTimer_pauseResumeAndReset_preservesAccumulatedTimeAndSettings() {
        val t0 = 1_700_000_000_000L
        val started = DetentionTimerState(
            facilityName = "Walmart DC #6024",
            truckId = "truck_1",
            freeHours = 1.0,
            hourlyRateDollars = 100.0,
        ).start(t0)

        // Pause after 45 minutes
        val t1 = t0 + 45L * 60_000L
        val paused = started.pause(t1)
        assertFalse(paused.isRunning)
        assertTrue(paused.hasActiveSession)
        assertEquals(45L * 60_000L, paused.elapsedMillis(t1 + 60_000L))

        // Resume 15 minutes later and run another 45 minutes -> 90 min total (30 min billable @ $100/hr = $50.00)
        val t2 = t1 + 15L * 60_000L
        val resumed = paused.start(t2)
        val t3 = t2 + 45L * 60_000L
        assertEquals(90L * 60_000L, resumed.elapsedMillis(t3))
        assertEquals(5_000L, resumed.billableAmountCents(t3))

        // Reset keeping settings clears elapsed session but preserves free hours, rate, and truckId
        val reset = resumed.reset(keepSettings = true)
        assertFalse(reset.hasActiveSession)
        assertFalse(reset.isRunning)
        assertEquals(0L, reset.accumulatedMillis)
        assertEquals("truck_1", reset.truckId)
        assertEquals(1.0, reset.freeHours, 0.0001)
        assertEquals(100.0, reset.hourlyRateDollars, 0.0001)
        assertEquals("", reset.facilityName)
    }

    @Test
    fun durationFormatters_formatHoursMinutesSecondsAndShortStrings() {
        assertEquals("00:00:00", CabQuickCaptureHelpers.formatDurationHms(0L))
        assertEquals("01:01:01", CabQuickCaptureHelpers.formatDurationHms(3_661_000L))
        assertEquals("1h 30m", CabQuickCaptureHelpers.formatDurationShort(90L * 60_000L))
        assertEquals("2h", CabQuickCaptureHelpers.formatDurationShort(120L * 60_000L))
        assertEquals("45m", CabQuickCaptureHelpers.formatDurationShort(45L * 60_000L))
    }

    @Test
    fun inferFuelCardFromVendor_matchesKnownTruckStopsAndFuelCards() {
        assertEquals("Pilot Flying J", CabQuickCaptureHelpers.inferFuelCardFromVendor("Pilot Travel Center #418"))
        assertEquals("Pilot Flying J", CabQuickCaptureHelpers.inferFuelCardFromVendor("Flying J #612"))
        assertEquals("Love's", CabQuickCaptureHelpers.inferFuelCardFromVendor("Love's Travel Stop #209"))
        assertEquals("TA / Petro", CabQuickCaptureHelpers.inferFuelCardFromVendor("Petro Stopping Center"))
        assertEquals("TA / Petro", CabQuickCaptureHelpers.inferFuelCardFromVendor("TA Dallas South"))
        assertEquals("RTS Fuel Card", CabQuickCaptureHelpers.inferFuelCardFromVendor("RTS Carrier Services"))
        assertEquals("Mudflap", CabQuickCaptureHelpers.inferFuelCardFromVendor("Mudflap Fuel"))
        assertNull(CabQuickCaptureHelpers.inferFuelCardFromVendor("Joe's Corner Diesel"))
        assertNull(CabQuickCaptureHelpers.inferFuelCardFromVendor(""))
    }

    @Test
    fun fuelStopTaxSummary_computesCatalogTaxRatePaidTaxAndNetBasePrice() {
        // 120.0 gal @ $4.20/gal = $504.00 in PA ($0.741/gal IFTA diesel tax)
        val summary = CabQuickCaptureHelpers.calculateFuelStopTaxSummary(
            stateCodeRaw = "pa",
            gallons = 120.0,
            amountCents = 50_400L,
        )!!

        assertEquals("PA", summary.stateCode)
        assertEquals("Pennsylvania", summary.stateName)
        assertEquals(0.741, summary.taxRatePerGallon, 0.0001)
        assertEquals(8_892L, summary.estimatedStateTaxCents) // 120 * 0.741 = $88.92
        assertEquals(4.20, summary.pumpPricePerGallon!!, 0.001)
        assertEquals(3.459, summary.preTaxBasePricePerGallon!!, 0.001)
        assertFalse(summary.isFromReceiptOcr)
    }

    @Test
    fun fuelStopTaxSummary_honorsReceiptOcrTaxAndRejectsInvalidState() {
        assertNull(
            CabQuickCaptureHelpers.calculateFuelStopTaxSummary(
                stateCodeRaw = "XA",
                gallons = 100.0,
                amountCents = 38_000L,
            )
        )

        val ocrSummary = CabQuickCaptureHelpers.calculateFuelStopTaxSummary(
            stateCodeRaw = "TX",
            gallons = 100.0,
            amountCents = 38_500L,
            explicitPricePerGallon = 3.85,
            receiptTaxRatePerGallon = 0.215,
            receiptTaxPaidCents = 2_150L,
        )!!

        assertTrue(ocrSummary.isFromReceiptOcr)
        assertEquals(0.215, ocrSummary.taxRatePerGallon, 0.0001)
        assertEquals(2_150L, ocrSummary.estimatedStateTaxCents)
        assertEquals(3.635, ocrSummary.preTaxBasePricePerGallon!!, 0.001)

        val note = CabQuickCaptureHelpers.buildFuelStopIftaNote(
            gallons = 100.0,
            pricePerGallon = 3.85,
            taxSummary = ocrSummary,
            defGallons = 8.5,
        )!!
        assertTrue(note.contains("100.00 gal @ $3.850/gal"))
        assertTrue(note.contains("TX IFTA tax $0.215/gal ($21.50 paid)"))
        assertTrue(note.contains("Net base $3.635/gal"))
        assertTrue(note.contains("DEF 8.5 gal"))
    }
}
