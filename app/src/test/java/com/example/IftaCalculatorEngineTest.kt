package com.example

import com.example.data.IFTA_CORRIDOR_PRESETS
import com.example.data.IftaCalculatorEngine
import com.example.data.IftaJurisdictionValidator
import com.example.data.IftaRateCatalog
import com.example.data.IftaStateEntry
import com.example.data.LedgerPeriodMode
import com.example.data.formatPeriodLabel
import com.example.data.formatSignedCurrency
import com.example.data.shiftMonthKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IftaCalculatorEngineTest {

    @Test
    fun catalog_coversAll48ContiguousIftaStatesWithOregonExempt() {
        assertEquals(48, IftaRateCatalog.jurisdictions.size)
        val oregon = IftaRateCatalog.find("OR")
        assertNotNull(oregon)
        assertEquals(0.0, oregon!!.dieselTaxRatePerGallon, 0.0001)
        assertTrue(IftaRateCatalog.defaultRate("CA") > IftaRateCatalog.defaultRate("TX"))
    }

    @Test
    fun calculate_computesOfficialIftaFleetMpgAndNetTaxDueAndCredits() {
        // Total miles = 1,400 mi; Total fuel bought = 200 gal -> Fleet MPG = 7.00
        // TX: 700 mi -> 100 gal consumed - 150 gal bought = -50 gal @ $0.20 = -$10.00 credit (-1000 cents)
        // PA: 700 mi -> 100 gal consumed -  50 gal bought = +50 gal @ $0.741 = +$37.05 due (+3705 cents)
        // Net IFTA balance = +$27.05 (+2705 cents)
        val summary = IftaCalculatorEngine.calculate(
            entries = listOf(
                IftaStateEntry("TX", taxableMiles = 700.0, taxPaidGallons = 150.0, taxRatePerGallon = 0.20),
                IftaStateEntry("PA", taxableMiles = 700.0, taxPaidGallons = 50.0, taxRatePerGallon = 0.741),
            ),
        )

        assertEquals(1_400.0, summary.totalMiles, 0.01)
        assertEquals(200.0, summary.totalTaxPaidGallons, 0.01)
        assertEquals(7.0, summary.effectiveMpgUsed, 0.001)
        assertFalse(summary.isManualMpgOverride)
        assertEquals(3_705L, summary.totalTaxOwedCents)
        assertEquals(1_000L, summary.totalTaxCreditsCents)
        assertEquals(2_705L, summary.netTaxBalanceCents)
        assertFalse(summary.isNetRefundCredit)
    }

    @Test
    fun calculate_supportsManualMpgOverrideAndRefundCreditBalance() {
        // Manual MPG = 6.0 -> 600 mi in CA consumes 100 gal; bought 140 gal -> -40 gal @ $0.962 = -$38.48 credit
        val summary = IftaCalculatorEngine.calculate(
            entries = listOf(
                IftaStateEntry("CA", taxableMiles = 600.0, taxPaidGallons = 140.0, taxRatePerGallon = 0.962),
            ),
            manualMpgOverride = 6.0,
        )

        assertTrue(summary.isManualMpgOverride)
        assertEquals(6.0, summary.effectiveMpgUsed, 0.001)
        assertEquals(-3_848L, summary.netTaxBalanceCents)
        assertTrue(summary.isNetRefundCredit)
    }

    @Test
    fun mergeFuelLedgerStates_preservesEnteredMilesAndSyncsGallons() {
        val existing = listOf(
            IftaStateEntry("TX", taxableMiles = 520.0, taxPaidGallons = 40.0, taxRatePerGallon = 0.205),
        )
        val merged = IftaCalculatorEngine.mergeFuelLedgerStates(
            existingEntries = existing,
            ledgerStates = listOf(
                Triple("TX", 152.0, 3.84),
                Triple("OK", 141.5, 3.76),
            ),
        )

        assertEquals(2, merged.size)
        val tx = merged.first { it.normalizedCode == "TX" }
        assertEquals(520.0, tx.taxableMiles, 0.01)
        assertEquals(152.0, tx.taxPaidGallons, 0.01)
        assertEquals(0.205, tx.taxRatePerGallon, 0.0001)
        assertEquals(152.0, tx.ledgerSyncedGallons ?: 0.0, 0.01)

        val ok = merged.first { it.normalizedCode == "OK" }
        assertEquals(141.5, ok.taxPaidGallons, 0.01)
        assertEquals(0.0, ok.taxableMiles, 0.01)
    }

    @Test
    fun encodeAndDecodeEntries_roundTripsStateWorksheetCleanly() {
        val original = IFTA_CORRIDOR_PRESETS.first().entries
        val encoded = IftaCalculatorEngine.encodeEntries(original)
        val decoded = IftaCalculatorEngine.decodeEntries(encoded)

        assertEquals(original.size, decoded.size)
        original.zip(decoded).forEach { (expected, actual) ->
            assertEquals(expected.normalizedCode, actual.normalizedCode)
            assertEquals(expected.taxableMiles, actual.taxableMiles, 0.1)
            assertEquals(expected.taxPaidGallons, actual.taxPaidGallons, 0.05)
            assertEquals(expected.taxRatePerGallon, actual.taxRatePerGallon, 0.0005)
        }
    }

    @Test
    fun iftaJurisdictionValidator_rejectsJunkAndAcceptsUsStatesAndCanadianProvinces() {
        assertFalse(IftaJurisdictionValidator.isValid("W"))
        assertFalse(IftaJurisdictionValidator.isValid("XA"))
        assertFalse(IftaJurisdictionValidator.isValid("ZZ"))
        assertFalse(IftaJurisdictionValidator.isValid("12"))
        assertFalse(IftaJurisdictionValidator.isValid(""))
        assertNull(IftaJurisdictionValidator.normalizeValidOrNull("W"))
        assertNull(IftaJurisdictionValidator.normalizeValidOrNull("XA"))

        assertTrue(IftaJurisdictionValidator.isValid("TX"))
        assertTrue(IftaJurisdictionValidator.isValid("tx"))
        assertTrue(IftaJurisdictionValidator.isValid("ON"))
        assertTrue(IftaJurisdictionValidator.isValid("on"))
        assertTrue(IftaJurisdictionValidator.isValid("QC"))
        assertTrue(IftaJurisdictionValidator.isValid("DC"))
        assertEquals("TX", IftaJurisdictionValidator.normalizeValidOrNull(" tx "))
        assertEquals("ON", IftaJurisdictionValidator.normalizeValidOrNull("on"))
        assertEquals("Texas", IftaJurisdictionValidator.fullName("TX"))
        assertEquals("Ontario", IftaJurisdictionValidator.fullName("ON"))

        val suggestionsForO = IftaJurisdictionValidator.search("O").map { it.first }
        assertTrue("OH" in suggestionsForO)
        assertTrue("OK" in suggestionsForO)
        assertTrue("ON" in suggestionsForO)
    }

    @Test
    fun formatSignedCurrency_derivesSignStrictlyFromValue() {
        val grossCents = 1_212_500L // $12,125.00
        val expensesCents = 612_314L // $6,123.14
        val positiveNet = grossCents - expensesCents // +$6,001.86
        assertEquals("+$6,001.86", formatSignedCurrency(positiveNet))

        val negativeNet = 400_000L - 612_314L // -$2,123.14
        assertEquals("-$2,123.14", formatSignedCurrency(negativeNet))
        assertEquals("$0.00", formatSignedCurrency(0L))
    }

    @Test
    fun formatPeriodLabel_tracksActiveMonthArrowsDynamically() {
        assertEquals("December 2026", formatPeriodLabel(LedgerPeriodMode.MONTH, "2026-12"))
        assertEquals("November 2026", formatPeriodLabel(LedgerPeriodMode.MONTH, shiftMonthKey("2026-12", -1)))
        assertEquals("January 2027", formatPeriodLabel(LedgerPeriodMode.MONTH, shiftMonthKey("2026-12", 1)))
        assertEquals("Q4 2026", formatPeriodLabel(LedgerPeriodMode.QUARTER, "2026-12"))
        assertEquals("All Time", formatPeriodLabel(LedgerPeriodMode.ALL_TIME, "2026-12"))
    }
}
