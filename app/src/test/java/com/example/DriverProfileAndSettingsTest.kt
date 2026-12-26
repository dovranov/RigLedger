package com.example

import com.example.data.AppSettingsPreferences
import com.example.data.CdlClass
import com.example.data.DistanceUnit
import com.example.data.DriverProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DriverProfileAndSettingsTest {

    @Test
    fun cdlClassParsingHandlesCaseAndFallback() {
        assertEquals(CdlClass.CLASS_A, CdlClass.fromRaw("class_a"))
        assertEquals(CdlClass.CLASS_B, CdlClass.fromRaw("CLASS_B"))
        assertEquals(CdlClass.NON_CDL, CdlClass.fromRaw("NON_CDL"))
        assertEquals(CdlClass.CLASS_A, CdlClass.fromRaw("unknown_value"))
        assertEquals(CdlClass.CLASS_A, CdlClass.fromRaw(null))
    }

    @Test
    fun driverProfileEndorsementsAndCompletenessComputeAccurately() {
        val empty = DriverProfile()
        assertEquals(0, empty.completenessPercent)
        assertFalse(empty.hasAvatarPhoto)
        assertTrue(empty.endorsementSet.isEmpty())

        val full = DriverProfile(
            fullName = "Marcus Lane",
            phone = "555-0199",
            companyName = "Lane Freight LLC",
            cdlNumber = "TX1234567",
            cdlEndorsements = "h, n, twic",
            cdlExpirationMillis = 1_800_000_000_000L,
            medicalCardExpirationMillis = 1_780_000_000_000L,
            homeBaseCityState = "Dallas, TX",
            emergencyContactName = "Elena Lane",
            emergencyContactPhone = "555-0144",
            photoBase64 = "ZmFrZQ==",
        )
        assertEquals(100, full.completenessPercent)
        assertTrue(full.hasAvatarPhoto)
        assertEquals(setOf("H", "N", "TWIC"), full.endorsementSet)
    }

    @Test
    fun distanceUnitAndDefaultSettingsAreSafe() {
        assertEquals(DistanceUnit.MILES, DistanceUnit.fromRaw(null))
        assertEquals(DistanceUnit.KILOMETERS, DistanceUnit.fromRaw("kilometers"))
        val defaults = AppSettingsPreferences()
        assertEquals(80.0, defaults.defaultDriverSplitPercent, 0.001)
        assertEquals(30, defaults.alertLeadDays)
        assertTrue(defaults.autoOpenScanSheet)
        assertTrue(defaults.confirmBeforeDelete)
    }
}
