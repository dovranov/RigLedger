package com.example

import com.example.data.DEMO_USER_ID
import com.example.data.DemoFleetRepository
import com.example.data.DvirInspection
import com.example.data.DvirInspectionType
import com.example.data.DvirStatus
import com.example.data.Earning
import com.example.data.EarningCategory
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.ExpenseSortOrder
import com.example.data.LedgerPeriodMode
import com.example.data.ReserveBucketType
import com.example.data.SettlementStatus
import com.example.data.Truck
import com.example.data.shiftMonthKey
import com.example.viewmodel.FleetUiData
import com.example.viewmodel.FleetViewModel
import com.example.viewmodel.UiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.math.roundToLong

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore

@OptIn(ExperimentalCoroutinesApi::class)
class FleetViewModelAuditTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var viewModelStore: ViewModelStore

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModelStore = ViewModelStore()
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        testDispatcher.scheduler.advanceUntilIdle()
        Thread.sleep(30)
        testDispatcher.scheduler.advanceUntilIdle()
        Dispatchers.resetMain()
    }

    private fun createViewModel(repo: DemoFleetRepository = DemoFleetRepository()): FleetViewModel {
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return FleetViewModel(repo, DEMO_USER_ID) as T
            }
        }
        return ViewModelProvider(viewModelStore, factory)[FleetViewModel::class.java]
    }

    private suspend fun TestScope.awaitSuccess(
        vm: FleetViewModel,
        predicate: (FleetUiData) -> Boolean = { true },
    ): FleetUiData {
        advanceUntilIdle()
        return (vm.uiState.first { state ->
            state is UiState.Success && predicate(state.data)
        } as UiState.Success).data
    }

    @Test
    fun initialDemoData_allFinancialAggregationsAndIdentitiesAreExact() = runTest(testDispatcher) {
        val repo = DemoFleetRepository()
        val vm = createViewModel(repo)
        val collector = backgroundScope.launch { vm.uiState.collect {} }

        val data = awaitSuccess(vm)

        // Core P&L accounting identities
        assertEquals(
            "Net profit must equal Driver Take-Home minus Total Period Expenses",
            data.periodDriverTakeHomeCents - data.periodTotalCents,
            data.periodNetProfitCents,
        )
        assertEquals(
            "Fixed + Operating spend must equal Total Period Expenses",
            data.periodTotalCents,
            data.fixedSpendCents + data.operatingSpendCents,
        )
        assertEquals(
            "Driver take-home + Carrier share must equal Gross Earnings",
            data.periodEarningsCents,
            data.periodDriverTakeHomeCents + data.periodCarrierShareCents,
        )
        assertEquals(
            "Tax deductible + Non-deductible must equal Total Period Expenses",
            data.periodTotalCents,
            data.taxReportSummary.taxDeductibleExpensesCents + data.taxReportSummary.nonDeductibleExpensesCents,
        )

        // Profit margin identity
        if (data.periodDriverTakeHomeCents > 0L) {
            val expectedMargin = (data.periodNetProfitCents.toDouble() / data.periodDriverTakeHomeCents.toDouble()) * 100.0
            assertEquals(expectedMargin, data.profitMarginPercent!!, 0.0001)
        }

        // IRS Schedule SE 15.3% of 92.35% of taxable income
        val expectedSeTax = (data.taxReportSummary.estimatedTaxableIncomeCents.toDouble() * 0.9235 * 0.153).roundToLong()
        assertEquals(expectedSeTax, data.taxReportSummary.estimatedSelfEmploymentTaxCents)

        // Per-truck P&L sum check across active trucks
        assertTrue("Demo fleet should have active trucks", data.activeTruckCount >= 2)
        data.truckSummaries.forEach { ts ->
            assertEquals(
                "Truck period net must equal take-home minus spend for ${ts.truck.name}",
                ts.periodDriverTakeHomeCents - ts.periodSpendCents,
                ts.periodNetProfitCents,
            )
        }

        collector.cancel()
    }

    @Test
    fun monthNavigationAndFilters_updatePeriodLabelSearchSortAndTotals() = runTest(testDispatcher) {
        val repo = DemoFleetRepository()
        val vm = createViewModel(repo)
        val collector = backgroundScope.launch { vm.uiState.collect {} }

        val initial = awaitSuccess(vm)
        val startMonth = initial.activeMonthKey

        // Navigate back one month
        vm.selectPreviousMonth()
        val prev = awaitSuccess(vm) { it.activeMonthKey == shiftMonthKey(startMonth, -1) }
        assertNotEquals(initial.periodDisplayLabel, prev.periodDisplayLabel)

        // Navigate forward back to original month
        vm.selectNextMonth()
        val restored = awaitSuccess(vm) { it.activeMonthKey == startMonth }
        assertEquals(initial.periodDisplayLabel, restored.periodDisplayLabel)

        // Switch to ALL_TIME
        vm.toggleAllTime()
        val allTime = awaitSuccess(vm) { it.periodMode == LedgerPeriodMode.ALL_TIME }
        assertEquals("All Time", allTime.periodDisplayLabel)
        assertTrue(allTime.periodExpenses.size >= initial.periodExpenses.size)

        // Filter to FUEL only and sort HIGHEST first
        vm.toggleExpenseCategoryFilter(ExpenseCategory.FUEL)
        vm.updateExpenseSortOrder(ExpenseSortOrder.HIGHEST)
        val fuelSorted = awaitSuccess(vm) {
            it.selectedCategories == setOf(ExpenseCategory.FUEL) &&
                it.expenseSortOrder == ExpenseSortOrder.HIGHEST
        }
        assertTrue(fuelSorted.filteredExpenses.all { it.categoryEnum == ExpenseCategory.FUEL })
        val amounts = fuelSorted.filteredExpenses.map { it.amountCents }
        assertEquals(amounts.sortedDescending(), amounts)
        assertEquals(amounts.sum(), fuelSorted.filteredExpensesTotalCents)

        // Clear filters
        vm.clearExpenseFilters()
        val cleared = awaitSuccess(vm) { it.selectedCategories.isEmpty() }
        assertEquals(allTime.periodExpenses.size, cleared.filteredExpenses.size)

        collector.cancel()
    }

    @Test
    fun expenseCrudAndOdometerSync_updatesLedgerAndTruckOdometer() = runTest(testDispatcher) {
        val repo = DemoFleetRepository()
        val vm = createViewModel(repo)
        val collector = backgroundScope.launch { vm.uiState.collect {} }

        val before = awaitSuccess(vm)
        val truck = before.trucks.first()
        val newOdo = truck.odometerMiles + 1_250L

        var savedCallbackFired = false
        vm.saveExpense(
            expense = Expense(
                truckId = truck.id,
                truckName = truck.name,
                category = ExpenseCategory.FUEL.name,
                title = "Audit Test Diesel TX",
                amountCents = 48_550L,
                expenseDateMillis = System.currentTimeMillis(),
                gallons = 126.4,
                stateCode = "TX",
                odometerMiles = newOdo,
                fuelCardProgram = "Pilot Flying J",
                taxDeductible = true,
            ),
            isEdit = false,
            onSuccess = { savedCallbackFired = true },
        )

        val afterAdd = awaitSuccess(vm) { state ->
            state.expenses.any { it.title == "Audit Test Diesel TX" } &&
                state.trucks.firstOrNull { it.id == truck.id }?.odometerMiles == newOdo
        }
        assertTrue(savedCallbackFired)
        assertEquals(before.periodTotalCents + 48_550L, afterAdd.periodTotalCents)
        assertEquals(before.periodNetProfitCents - 48_550L, afterAdd.periodNetProfitCents)
        val updatedTruck = afterAdd.trucks.first { it.id == truck.id }
        assertEquals(newOdo, updatedTruck.odometerMiles)

        // Delete the test expense and confirm total restores
        val addedId = afterAdd.expenses.first { it.title == "Audit Test Diesel TX" }.id
        vm.deleteExpense(addedId)
        val afterDelete = awaitSuccess(vm) { state ->
            state.expenses.none { it.id == addedId }
        }
        assertEquals(before.periodTotalCents, afterDelete.periodTotalCents)

        collector.cancel()
    }

    @Test
    fun earningCrudMarkPaidAndReserves_updateReceivablesAndBalances() = runTest(testDispatcher) {
        val repo = DemoFleetRepository()
        val vm = createViewModel(repo)
        val collector = backgroundScope.launch { vm.uiState.collect {} }

        val before = awaitSuccess(vm)
        val truck = before.trucks.first()

        // Add pending load with 80% driver split ($3,000 gross -> $2,400 take-home)
        vm.saveEarning(
            earning = Earning(
                truckId = truck.id,
                truckName = truck.name,
                category = EarningCategory.FREIGHT_LOAD.name,
                title = "Audit Load DAL -> ATL",
                amountCents = 300_000L,
                earningDateMillis = System.currentTimeMillis(),
                brokerOrClient = "Audit Broker LLC",
                loadedMiles = 800L,
                driverSharePercent = 80.0,
                status = SettlementStatus.PENDING.name,
            ),
            isEdit = false,
            onSuccess = {},
        )

        val afterAdd = awaitSuccess(vm) { state ->
            state.earnings.any { it.title == "Audit Load DAL -> ATL" }
        }
        assertEquals(before.periodEarningsCents + 300_000L, afterAdd.periodEarningsCents)
        assertEquals(before.periodDriverTakeHomeCents + 240_000L, afterAdd.periodDriverTakeHomeCents)
        assertEquals(before.pendingEarningsCents + 240_000L, afterAdd.pendingEarningsCents)

        // Mark paid -> moves from pending to paid
        val addedEarning = afterAdd.earnings.first { it.title == "Audit Load DAL -> ATL" }
        vm.markEarningPaid(addedEarning.id)
        val afterPaid = awaitSuccess(vm) { state ->
            state.earnings.firstOrNull { it.id == addedEarning.id }?.statusEnum == SettlementStatus.PAID
        }
        assertEquals(before.pendingEarningsCents, afterPaid.pendingEarningsCents)
        assertEquals(before.paidEarningsCents + 240_000L, afterPaid.paidEarningsCents)

        // Adjust reserve bucket balance
        val startTaxSaved = afterPaid.profitReservesSummary.goal.taxSavedCents
        vm.adjustReserveBucket(
            currentGoal = afterPaid.profitReservesSummary.goal,
            bucket = ReserveBucketType.TAX,
            deltaCents = 50_000L,
        )
        val afterReserve = awaitSuccess(vm) { state ->
            state.profitReservesSummary.goal.taxSavedCents == startTaxSaved + 50_000L
        }
        assertEquals(startTaxSaved + 50_000L, afterReserve.profitReservesSummary.goal.taxSavedCents)

        collector.cancel()
    }

    @Test
    fun dvirDefectLogAndSignOff_updatesOpenDefectCountsAccurately() = runTest(testDispatcher) {
        val repo = DemoFleetRepository()
        val vm = createViewModel(repo)
        val collector = backgroundScope.launch { vm.uiState.collect {} }

        val before = awaitSuccess(vm)
        val truck = before.trucks.first()

        var savedDvirId: String? = null
        vm.saveDvirInspection(
            inspection = DvirInspection(
                truckId = truck.id,
                truckName = truck.name,
                inspectionType = DvirInspectionType.PRE_TRIP.name,
                odometerMiles = truck.odometerMiles,
                driverName = "Test Driver",
                checkedItemIds = listOf("tires"),
                defectItemIds = listOf("brakes_service"),
                outOfServiceDefect = true,
                status = DvirStatus.DEFECTS_NOTED.name,
                defectNotes = "Air leak on drive axle chamber",
                driverCertified = true,
            ),
            onSuccess = { savedDvirId = it },
        )

        val afterDefect = awaitSuccess(vm) { state ->
            state.dvirInspections.any { it.defectNotes == "Air leak on drive axle chamber" }
        }
        assertNotNull(savedDvirId)
        assertEquals(before.dvirSummary.openDefectCount + 1, afterDefect.dvirSummary.openDefectCount)

        // Sign off defects as corrected
        vm.markDvirDefectsCorrected(
            inspectionId = savedDvirId!!,
            correctiveActionNotes = "Replaced brake chamber & tested pressure",
            mechanicSignOff = "Shop Tech #14",
        )
        val afterCorrected = awaitSuccess(vm) { state ->
            state.dvirInspections.firstOrNull { it.id == savedDvirId }?.statusEnum == DvirStatus.DEFECTS_CORRECTED
        }
        assertEquals(before.dvirSummary.openDefectCount, afterCorrected.dvirSummary.openDefectCount)

        collector.cancel()
    }
}
