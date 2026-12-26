package com.example

import com.example.data.DvirChecklistCatalog
import com.example.data.DvirInspection
import com.example.data.DvirInspectionType
import com.example.data.DvirStatus
import com.example.data.DvirVehiclePreset
import com.example.data.computeDvirSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class DvirInspectionModelsTest {

    @Test
    fun vehiclePresetsReturnExpectedChecklists() {
        val vanItems = DvirChecklistCatalog.itemsForPreset(DvirVehiclePreset.TRACTOR_TRAILER)
        assertTrue(vanItems.any { it.id == "trailer_tires_brakes" })
        assertFalse(vanItems.any { it.id == "reefer_unit" })
        assertFalse(vanItems.any { it.id == "flatbed_securement" })

        val reeferItems = DvirChecklistCatalog.itemsForPreset(DvirVehiclePreset.REEFER_COMBO)
        assertTrue(reeferItems.any { it.id == "reefer_unit" })
        assertFalse(reeferItems.any { it.id == "flatbed_securement" })

        val flatbedItems = DvirChecklistCatalog.itemsForPreset(DvirVehiclePreset.FLATBED_COMBO)
        assertTrue(flatbedItems.any { it.id == "flatbed_securement" })
        assertFalse(flatbedItems.any { it.id == "reefer_unit" })

        val bobtailItems = DvirChecklistCatalog.itemsForPreset(DvirVehiclePreset.BOBTAIL_SOLO)
        assertTrue(bobtailItems.none { it.trailerItem })

        val quickItems = DvirChecklistCatalog.itemsForPreset(DvirVehiclePreset.QUICK_ROADSIDE)
        assertEquals(8, quickItems.size)
    }

    @Test
    fun computeDvirSummaryTracksTodayStatusAndOpenOosDefects() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.JUNE, 15, 14, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val yesterday = now - 24L * 60L * 60L * 1000L

        val todayPreTripPass = DvirInspection(
            id = "dvir_1",
            truckId = "truck_1",
            truckName = "Unit 101",
            inspectionType = DvirInspectionType.PRE_TRIP.name,
            inspectionDateMillis = now - 2L * 60L * 60L * 1000L,
            status = DvirStatus.SATISFACTORY.name,
            checkedItemIds = listOf("air_brakes", "steer_tires"),
        )
        val yesterdayOosDefect = DvirInspection(
            id = "dvir_2",
            truckId = "truck_1",
            truckName = "Unit 101",
            inspectionType = DvirInspectionType.POST_TRIP.name,
            inspectionDateMillis = yesterday,
            status = DvirStatus.DEFECTS_NOTED.name,
            defectItemIds = listOf("air_brakes"),
            outOfServiceDefect = true,
        )
        val correctedDefect = DvirInspection(
            id = "dvir_3",
            truckId = "truck_1",
            truckName = "Unit 101",
            inspectionType = DvirInspectionType.POST_TRIP.name,
            inspectionDateMillis = yesterday - 3_600_000L,
            status = DvirStatus.DEFECTS_CORRECTED.name,
            defectItemIds = listOf("lights_signals"),
            outOfServiceDefect = false,
            correctiveActionNotes = "Replaced marker bulb",
            mechanicSignOff = "Joe Mechanic",
        )

        val summary = computeDvirSummary(
            inspections = listOf(todayPreTripPass, yesterdayOosDefect, correctedDefect),
            nowMillis = now,
        )

        assertEquals(3, summary.totalInspections)
        assertTrue(summary.todayPreTripDone)
        assertFalse(summary.todayPostTripDone)
        assertTrue(summary.completedToday)
        assertEquals(1, summary.openDefectCount)
        assertEquals(1, summary.outOfServiceCount)
        assertEquals("dvir_1", summary.latestInspection?.id)
        assertTrue(yesterdayOosDefect.hasOpenDefects)
        assertFalse(correctedDefect.hasOpenDefects)
        assertEquals(listOf("Air Brakes, Lines, Glad Hands & Psi"), yesterdayOosDefect.defectLabels)
    }
}
