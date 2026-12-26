package com.example

import com.example.data.DEMO_USER_ID
import com.example.data.DemoFleetRepository
import com.example.data.DvirInspection
import com.example.data.DvirInspectionType
import com.example.data.DvirStatus
import com.example.data.Earning
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.FLEET_GENERAL_TRUCK_ID
import com.example.data.SettlementStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DemoFleetRepositoryTest {

    @Test
    fun preSeededDemoData_emitsImmediatelyWithoutFirebase() = runBlocking {
        val repo = DemoFleetRepository()

        val trucks = repo.observeTrucks(DEMO_USER_ID).first()
        val expenses = repo.observeExpenses(DEMO_USER_ID).first()
        val earnings = repo.observeEarnings(DEMO_USER_ID).first()
        val bills = repo.observeRecurringBills(DEMO_USER_ID).first()
        val maintenance = repo.observeMaintenanceItems(DEMO_USER_ID).first()
        val docs = repo.observeComplianceDocs(DEMO_USER_ID).first()
        val dvirs = repo.observeDvirInspections(DEMO_USER_ID).first()
        val settlements = repo.observeDriverSettlements(DEMO_USER_ID).first()
        val (goal, goalExists) = repo.observeFinancialGoalState(DEMO_USER_ID).first()
        val (profile, profileExists) = repo.observeDriverProfileState(DEMO_USER_ID).first()

        assertTrue(trucks.size >= 2)
        assertTrue(expenses.isNotEmpty())
        assertTrue(earnings.isNotEmpty())
        assertTrue(bills.isNotEmpty())
        assertTrue(maintenance.isNotEmpty())
        assertTrue(docs.isNotEmpty())
        assertTrue(dvirs.size >= 2)
        assertTrue(settlements.isNotEmpty())
        assertTrue(goalExists)
        assertTrue(goal.totalSavedReservesCents > 0L)
        assertTrue(profileExists)
        assertTrue(profile.fullName.isNotBlank())
    }

    @Test
    fun addExpense_updatesLedgerAndAdvancesTruckOdometer() = runBlocking {
        val repo = DemoFleetRepository()
        val truck = repo.observeTrucks(DEMO_USER_ID).first().first()
        val newOdometer = truck.odometerMiles + 450L

        val result = repo.addExpense(
            userId = DEMO_USER_ID,
            expense = Expense(
                truckId = truck.id,
                truckName = truck.name,
                category = ExpenseCategory.FUEL.name,
                title = "Demo I-10 Fuel Stop",
                amountCents = 42_500L,
                gallons = 112.0,
                odometerMiles = newOdometer,
                stateCode = "AZ",
            ),
            currentTruckOdometer = truck.odometerMiles,
        )

        assertTrue(result.isSuccess)
        val createdId = result.getOrThrow()
        val updatedExpenses = repo.observeExpenses(DEMO_USER_ID).first()
        assertNotNull(updatedExpenses.firstOrNull { it.id == createdId })

        val updatedTruck = repo.observeTrucks(DEMO_USER_ID).first().first { it.id == truck.id }
        assertEquals(newOdometer, updatedTruck.odometerMiles)
    }

    @Test
    fun addEarningAndMarkPaid_updatesStatusImmediately() = runBlocking {
        val repo = DemoFleetRepository()
        val truck = repo.observeTrucks(DEMO_USER_ID).first().first()

        val addResult = repo.addEarning(
            userId = DEMO_USER_ID,
            earning = Earning(
                truckId = truck.id,
                truckName = truck.name,
                title = "Houston -> Nashville Spot Load",
                amountCents = 295_000L,
                brokerOrClient = "Echo Global",
                loadedMiles = 785L,
                status = SettlementStatus.PENDING.name,
            ),
        )
        assertTrue(addResult.isSuccess)
        val earningId = addResult.getOrThrow()

        val statusResult = repo.updateEarningStatus(
            userId = DEMO_USER_ID,
            earningId = earningId,
            status = SettlementStatus.PAID,
        )
        assertTrue(statusResult.isSuccess)

        val updated = repo.observeEarnings(DEMO_USER_ID).first().first { it.id == earningId }
        assertEquals(SettlementStatus.PAID, updated.statusEnum)
    }

    @Test
    fun dvirLogAndDefectCorrection_andTruckDeleteCascadeWorkLocally() = runBlocking {
        val repo = DemoFleetRepository()
        val truck = repo.observeTrucks(DEMO_USER_ID).first().first()

        val addDvir = repo.addDvirInspection(
            userId = DEMO_USER_ID,
            inspection = DvirInspection(
                truckId = truck.id,
                truckName = truck.name,
                inspectionType = DvirInspectionType.POST_TRIP.name,
                odometerMiles = truck.odometerMiles + 120L,
                driverName = "Demo Driver",
                checkedItemIds = listOf("air_brakes", "lights_signals"),
                defectItemIds = listOf("lights_signals"),
                outOfServiceDefect = true,
                status = DvirStatus.DEFECTS_NOTED.name,
                defectNotes = "Right marker bulb out",
            ),
            currentTruckOdometer = truck.odometerMiles,
        )
        assertTrue(addDvir.isSuccess)
        val dvirId = addDvir.getOrThrow()

        val fixResult = repo.markDvirDefectsCorrected(
            userId = DEMO_USER_ID,
            inspectionId = dvirId,
            correctiveActionNotes = "Replaced LED clearance marker",
            mechanicSignOff = "Shop Tech #4",
        )
        assertTrue(fixResult.isSuccess)

        val fixed = repo.observeDvirInspections(DEMO_USER_ID).first().first { it.id == dvirId }
        assertEquals(DvirStatus.DEFECTS_CORRECTED, fixed.statusEnum)
        assertFalse(fixed.hasOpenDefects)

        val deleteResult = repo.deleteTruck(userId = DEMO_USER_ID, truckId = truck.id)
        assertTrue(deleteResult.isSuccess)

        val remainingTrucks = repo.observeTrucks(DEMO_USER_ID).first()
        assertTrue(remainingTrucks.none { it.id == truck.id })

        val reassignedDvir = repo.observeDvirInspections(DEMO_USER_ID).first().first { it.id == dvirId }
        assertEquals(FLEET_GENERAL_TRUCK_ID, reassignedDvir.truckId)
    }

    @Test
    fun demoLedgerMath_isCentAccurateAndRealisticOtrRate() = runBlocking {
        val repo = DemoFleetRepository()
        val expenses = repo.observeExpenses(DEMO_USER_ID).first()
        val earnings = repo.observeEarnings(DEMO_USER_ID).first()

        val totalGrossCents = earnings.sumOf { it.amountCents }
        val totalExpenseCents = expenses.sumOf { it.amountCents }
        val exactNetCents = totalGrossCents - totalExpenseCents

        assertEquals(1_212_500L, totalGrossCents)
        assertEquals(607_520L, totalExpenseCents)
        assertEquals(604_980L, exactNetCents)

        val ratedLoads = earnings.filter { (it.loadedMiles ?: 0L) > 0L }
        val ratedMiles = ratedLoads.sumOf { it.loadedMiles ?: 0L }
        val ratedGrossCents = ratedLoads.sumOf { it.amountCents }
        val avgRpm = (ratedGrossCents / 100.0) / ratedMiles.toDouble()
        assertTrue("Expected realistic OTR rate ($2.00-$3.50/mi), got $avgRpm", avgRpm in 2.0..3.5)

        val fuelWithPrograms = expenses.filter {
            it.categoryEnum == ExpenseCategory.FUEL && !it.fuelCardProgram.isNullOrBlank()
        }
        assertTrue("Expected seeded fuel card / loyalty programs", fuelWithPrograms.size >= 3)
    }
}

