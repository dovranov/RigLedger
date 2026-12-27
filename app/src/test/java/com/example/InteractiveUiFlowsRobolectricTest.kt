package com.example

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.example.ai.ParsedExpenseDraft
import com.example.data.AccessorialDockTab
import com.example.data.DetentionTimerState
import com.example.data.DriverProfile
import com.example.data.DvirInspection
import com.example.data.DvirInspectionType
import com.example.data.DvirStatus
import com.example.data.Earning
import com.example.data.EarningCategory
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.ExpenseSortOrder
import com.example.data.LedgerPeriodMode
import com.example.data.PaymentMethod
import com.example.data.QuickFuelDefaults
import com.example.data.SettlementStatus
import com.example.data.Truck
import com.example.data.computeDvirSummary
import com.example.data.formatMonthLabel
import com.example.ui.dashboard.OverviewScreen
import com.example.ui.dvir.DvirInspectionScreen
import com.example.ui.earnings.EarningsScreen
import com.example.ui.expenses.ExpensesLedgerScreen
import com.example.ui.fuel.FuelCalculatorScreen
import com.example.ui.quote.LoadQuoteScreen
import com.example.ui.sheets.AccessorialsDockSheet
import com.example.ui.sheets.ExpenseFormSheet
import com.example.ui.sheets.ExpressFuelStopSheet
import com.example.ui.theme.RigLedgerTheme
import com.example.viewmodel.CostPerMileProfile
import com.example.viewmodel.DvirTipsUiState
import com.example.viewmodel.FleetUiData
import com.example.viewmodel.ReceiptParseState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class InteractiveUiFlowsRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val sampleTrucks = listOf(
        Truck(
            id = "truck_1",
            name = "Unit 101 · Cascadia",
            year = 2022,
            make = "Freightliner",
            model = "Cascadia",
            odometerMiles = 412_500L,
        ),
        Truck(
            id = "truck_2",
            name = "Unit 204 · Kenworth",
            year = 2023,
            make = "Kenworth",
            model = "T680",
            odometerMiles = 188_900L,
        ),
    )

    private fun testFleetUiData(
        activeMonthKey: String = "2026-12",
        periodMode: LedgerPeriodMode = LedgerPeriodMode.MONTH,
        periodTotalCents: Long = 0L,
        periodEarningsCents: Long = 0L,
        periodDriverTakeHomeCents: Long = periodEarningsCents,
        periodNetProfitCents: Long = periodDriverTakeHomeCents - periodTotalCents,
        profitMarginPercent: Double? = if (periodDriverTakeHomeCents > 0L) {
            (periodNetProfitCents.toDouble() / periodDriverTakeHomeCents.toDouble()) * 100.0
        } else {
            null
        },
        costPerMileProfile: CostPerMileProfile = CostPerMileProfile(),
        driverProfile: DriverProfile = DriverProfile(),
        dvirInspections: List<DvirInspection> = emptyList(),
    ): FleetUiData = FleetUiData(
        trucks = sampleTrucks,
        expenses = emptyList(),
        periodExpenses = emptyList(),
        filteredExpenses = emptyList(),
        filteredExpensesTotalCents = periodTotalCents,
        periodExpenseCategoryCounts = emptyMap(),
        earnings = emptyList(),
        periodEarnings = emptyList(),
        filteredEarnings = emptyList(),
        filteredEarningsTotalCents = periodEarningsCents,
        filteredDriverTakeHomeCents = periodDriverTakeHomeCents,
        filteredCarrierShareCents = (periodEarningsCents - periodDriverTakeHomeCents).coerceAtLeast(0L),
        filteredAvgDriverPercent = if (periodEarningsCents > 0L) 100.0 else null,
        periodEarningCategoryCounts = emptyMap(),
        recurringBills = emptyList(),
        periodMode = periodMode,
        periodDisplayLabel = formatMonthLabel(activeMonthKey),
        periodSubtitle = "",
        selectedMonthKey = activeMonthKey,
        activeMonthKey = activeMonthKey,
        selectedTruckId = null,
        selectedCategories = emptySet(),
        expenseSortOrder = ExpenseSortOrder.NEWEST,
        searchQuery = "",
        selectedEarningCategories = emptySet(),
        earningSortOrder = ExpenseSortOrder.NEWEST,
        earningSearchQuery = "",
        periodTotalCents = periodTotalCents,
        periodEarningsCents = periodEarningsCents,
        periodDriverTakeHomeCents = periodDriverTakeHomeCents,
        periodCarrierShareCents = (periodEarningsCents - periodDriverTakeHomeCents).coerceAtLeast(0L),
        periodAvgDriverPercent = if (periodEarningsCents > 0L) 100.0 else null,
        paidEarningsCents = periodDriverTakeHomeCents,
        pendingEarningsCents = 0L,
        periodNetProfitCents = periodNetProfitCents,
        profitMarginPercent = profitMarginPercent,
        periodLoadedMiles = 0L,
        averageRatePerMile = null,
        averageDriverRatePerMile = null,
        fixedSpendCents = 0L,
        operatingSpendCents = periodTotalCents,
        taxDeductibleCents = periodTotalCents,
        fuelSpendCents = 0L,
        fuelTotalGallons = 0.0,
        averageFuelPricePerGallon = null,
        categoryBreakdown = emptyList(),
        earningCategoryBreakdown = emptyList(),
        sixMonthTrend = emptyList(),
        monthlyCommitmentCents = 0L,
        unpaidBillsThisMonth = emptyList(),
        paidBillsThisMonthCount = 0,
        unpaidBillsTotalCents = 0L,
        truckSummaries = emptyList(),
        costPerMileProfile = costPerMileProfile,
        driverProfile = driverProfile,
        dvirInspections = dvirInspections,
        dvirSummary = computeDvirSummary(dvirInspections),
    )

    @Test
    fun expressFuelStopSheet_linkedMath_decimalGuard_iftaValidation_andSavePayload() {
        var savedExpense: Expense? = null
        var savedFuelCard: String? = null
        var savedState: String? = null

        composeTestRule.setContent {
            RigLedgerTheme(darkTheme = false) {
                ExpressFuelStopSheet(
                    trucks = sampleTrucks,
                    initialTruckId = "truck_1",
                    quickDefaults = QuickFuelDefaults(autoLogCleanOcr = false),
                    isSaving = false,
                    receiptParseState = ReceiptParseState.Idle,
                    onScanReceiptBitmap = {},
                    onConsumeParseState = {},
                    onOpenFullExpenseForm = {},
                    onDismiss = {},
                    onSaveFuelStop = { expense, card, state, _ ->
                        savedExpense = expense
                        savedFuelCard = card
                        savedState = state
                    },
                )
            }
        }
        composeTestRule.waitForIdle()

        // Tap Pilot preset chip
        composeTestRule.onNodeWithTag("express_fuel_preset_pilot").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Enter Total and Gallons -> verify 3-way linked $/Gal auto-computes to 3.841
        composeTestRule.onNodeWithTag("express_fuel_amount_input").performScrollTo().performTextInput("485.50")
        composeTestRule.onNodeWithTag("express_fuel_gallons_input").performScrollTo().performTextInput("126.4")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("express_fuel_ppg_input").assertTextContains("3.841")

        // Typing a second decimal dot must NOT corrupt the valid amount
        composeTestRule.onNodeWithTag("express_fuel_amount_input").performTextInput(".9")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("express_fuel_amount_input").assertTextContains("485.50")

        // Enter invalid IFTA state "XA" and attempt save -> must block and show guidance
        composeTestRule.onNodeWithTag("express_fuel_state_input").performScrollTo().performTextReplacement("XA")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("express_fuel_save_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Use a 2-letter state like TX").assertIsDisplayed()
        assertNull("Invalid state XA must block save", savedExpense)

        // Replace with valid IFTA state "TX" -> verify live state tax math card
        composeTestRule.onNodeWithTag("express_fuel_state_input").performScrollTo().performTextReplacement("TX")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("express_fuel_tax_rate_value").performScrollTo().assertTextContains("$0.200/gal")
        composeTestRule.onNodeWithTag("express_fuel_tax_paid_value").assertTextContains("$25.28")
        composeTestRule.onNodeWithTag("express_fuel_net_base_ppg").assertTextContains("$3.641")

        // Save valid fuel stop
        composeTestRule.onNodeWithTag("express_fuel_save_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        val result = requireNotNull(savedExpense) { "Valid fuel stop should invoke onSaveFuelStop" }
        assertEquals(48_550L, result.amountCents)
        assertEquals(126.4, result.gallons ?: 0.0, 0.001)
        assertEquals("TX", result.stateCode)
        assertEquals("Pilot Flying J", result.fuelCardProgram)
        assertEquals("Pilot Flying J", savedFuelCard)
        assertEquals("TX", savedState)
        assertTrue(
            "Saved note should record IFTA state fuel tax breakdown, actual: ${result.notes}",
            result.notes.orEmpty().contains("TX IFTA tax $0.200/gal ($25.28 paid)"),
        )
    }

    @Test
    fun expressFuelStopSheet_autoLogCleanOcr_savesAutomatically() {
        var savedExpense: Expense? = null
        var consumedCount = 0

        val cleanDraft = ParsedExpenseDraft(
            title = "Love's #312 Diesel",
            amountCents = 412_00L,
            category = ExpenseCategory.FUEL,
            vendor = "Love's Travel Stop #312",
            gallons = 110.0,
            odometerMiles = 413_100L,
            stateCode = "OK",
            paymentMethod = PaymentMethod.FUEL_CARD,
            notes = "Diesel #2",
            taxDeductible = true,
            recurring = false,
            pricePerGallon = 3.745,
            fuelCardProgram = "Love's / TCS",
        )

        composeTestRule.setContent {
            RigLedgerTheme(darkTheme = false) {
                ExpressFuelStopSheet(
                    trucks = sampleTrucks,
                    initialTruckId = "truck_1",
                    quickDefaults = QuickFuelDefaults(autoLogCleanOcr = true),
                    isSaving = false,
                    receiptParseState = ReceiptParseState.Success(cleanDraft),
                    onScanReceiptBitmap = {},
                    onConsumeParseState = { consumedCount++ },
                    onOpenFullExpenseForm = {},
                    onDismiss = {},
                    onSaveFuelStop = { expense, _, _, _ -> savedExpense = expense },
                )
            }
        }
        composeTestRule.waitForIdle()

        val saved = requireNotNull(savedExpense) { "Clean OCR draft with autoLogCleanOcr=true should auto-save" }
        assertEquals(41_200L, saved.amountCents)
        assertEquals(110.0, saved.gallons ?: 0.0, 0.001)
        assertEquals("OK", saved.stateCode)
        assertEquals(413_100L, saved.odometerMiles)
        assertTrue(consumedCount >= 1)
    }

    @Test
    fun accessorialsDockSheet_detentionLayoverAndLumperFlows_produceAccurateLedgerEntries() {
        var loggedDetention: Earning? = null
        var resetTimerAfterDetention: DetentionTimerState? = null
        var loggedLayover: Earning? = null
        var loggedLumperExpense: Expense? = null
        var loggedLumperReimbursement: Earning? = null
        var updatedTimer: DetentionTimerState? = null

        val activeTimer = DetentionTimerState(
            isRunning = false,
            startedAtMillis = null,
            accumulatedMillis = 45L * 60_000L,
            freeHours = 2.0,
            hourlyRateDollars = 75.0,
            truckId = "truck_1",
            facilityName = "Sysco Dallas",
        )

        composeTestRule.setContent {
            RigLedgerTheme(darkTheme = false) {
                AccessorialsDockSheet(
                    initialTab = AccessorialDockTab.DETENTION,
                    timerState = activeTimer,
                    trucks = sampleTrucks,
                    initialTruckId = "truck_1",
                    defaultDriverSplitPercent = 85.0,
                    isSaving = false,
                    receiptParseState = ReceiptParseState.Idle,
                    onUpdateTimerState = { updatedTimer = it },
                    onScanLumperReceiptBitmap = {},
                    onConsumeParseState = {},
                    onLogDetentionEarning = { earning, reset ->
                        loggedDetention = earning
                        resetTimerAfterDetention = reset
                    },
                    onLogLayoverEarning = { loggedLayover = it },
                    onLogLumperFee = { exp, earn ->
                        loggedLumperExpense = exp
                        loggedLumperReimbursement = earn
                    },
                    onDismiss = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        // Scroll outer vertical container down to override/log area so truck chip row is fully visible
        composeTestRule.onNodeWithTag("detention_log_earning_button").performScrollTo()
        composeTestRule.waitForIdle()

        // Detention tab: switch active session truck and verify timer persistence callback
        composeTestRule.onNodeWithText("Unit 204 · Kenworth").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals("truck_2", updatedTimer?.truckId)

        // Enter facility + manual approved detention override, test multi-dot guard
        composeTestRule.onNodeWithTag("detention_facility_input").performScrollTo().performTextReplacement("Sysco Dallas DC")
        composeTestRule.onNodeWithTag("detention_amount_override_input").performScrollTo().performTextInput("150.00")
        composeTestRule.onNodeWithTag("detention_amount_override_input").performTextInput(".5")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("detention_amount_override_input").assertTextContains("150.00")

        composeTestRule.onNodeWithTag("detention_log_earning_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        val detention = requireNotNull(loggedDetention)
        assertEquals(EarningCategory.DETENTION_LAYOVER.name, detention.category)
        assertEquals(15_000L, detention.amountCents)
        assertEquals(100.0, detention.driverSharePercent, 0.001)
        assertEquals(SettlementStatus.PENDING.name, detention.status)
        assertEquals("truck_2", detention.truckId)
        assertEquals(0L, resetTimerAfterDetention?.accumulatedMillis)

        // Switch to Layover tab: tap $450 and 2 Days, log earning
        composeTestRule.onNodeWithTag("accessorial_tab_layover").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("$450").performScrollTo().performClick()
        composeTestRule.onNodeWithText("2 Days").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("layover_log_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        val layover = requireNotNull(loggedLayover)
        assertEquals(45_000L, layover.amountCents)
        assertTrue(layover.title.contains("2 Days"))

        // Switch to Lumper tab: enter $275 and facility -> logs BOTH expense & reimbursement earning
        composeTestRule.onNodeWithTag("accessorial_tab_lumper").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("lumper_amount_input").performScrollTo().performTextInput("275.00")
        composeTestRule.onNodeWithTag("lumper_facility_input").performScrollTo().performTextInput("Capstone Logistics")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("lumper_save_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        val lumperExp = requireNotNull(loggedLumperExpense)
        assertEquals(ExpenseCategory.PARKING_LUMPER.name, lumperExp.category)
        assertEquals(27_500L, lumperExp.amountCents)
        val lumperReimb = requireNotNull(loggedLumperReimbursement)
        assertEquals(EarningCategory.ACCESSORIAL_BONUS.name, lumperReimb.category)
        assertEquals(27_500L, lumperReimb.amountCents)
        assertEquals(100.0, lumperReimb.driverSharePercent, 0.001)
        assertEquals(SettlementStatus.PENDING.name, lumperReimb.status)
    }

    @Test
    fun expenseFormSheet_iftaStateValidation_andFuelCardCategoryGating() {
        var savedExpense: Expense? = null

        composeTestRule.setContent {
            RigLedgerTheme(darkTheme = false) {
                ExpenseFormSheet(
                    existingExpense = null,
                    initialCategory = ExpenseCategory.FUEL,
                    initialTruckId = "truck_1",
                    trucks = sampleTrucks,
                    isSaving = false,
                    receiptParseState = ReceiptParseState.Idle,
                    onScanReceiptBitmap = {},
                    onQuickParseNote = {},
                    onConsumeParseState = {},
                    onDismiss = {},
                    onSave = { expense, _, _ -> savedExpense = expense },
                    onDelete = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        // Fuel category shows Fuel Card / Loyalty section
        composeTestRule.onNodeWithTag("expense_fuel_card_input").performScrollTo().assertIsDisplayed()

        // Enter amount and invalid IFTA state "XA" -> blocked with guidance message
        composeTestRule.onNodeWithTag("expense_amount_input").performScrollTo().performTextInput("200.00")
        composeTestRule.onNodeWithTag("expense_state_input").performScrollTo().performTextInput("XA")
        composeTestRule.waitForIdle()
        // Save button is in sticky bottom bar (outside scroll container)
        composeTestRule.onNodeWithTag("expense_form_save_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("expense_state_input")
            .assertTextContains("Use a 2-letter state like TX", substring = true)
        composeTestRule.onNodeWithTag("expense_form_validation_error")
            .assertTextContains("Use a 2-letter state like TX", substring = true)
        assertNull("Invalid state XA must block expense save", savedExpense)

        // Switching to Monthly Payment hides Fuel Card / Loyalty field (no category leak)
        composeTestRule.onNodeWithText("Category").performScrollTo()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("form_cat_monthly_payment").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(
            0,
            composeTestRule.onAllNodesWithText("Fuel Card / Loyalty Program", substring = true)
                .fetchSemanticsNodes().size,
        )

        // Switch back to Fuel, enter valid Canadian province "ON", and save
        composeTestRule.onNodeWithTag("form_cat_fuel").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("expense_state_input").performScrollTo().performTextReplacement("ON")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("expense_form_save_button").performClick()
        composeTestRule.waitForIdle()

        val saved = requireNotNull(savedExpense) { "Valid state ON should allow save" }
        assertEquals(20_000L, saved.amountCents)
        assertEquals("ON", saved.stateCode)
    }

    @Test
    fun fuelCalculatorScreen_interactiveMath_odometerValidation_andSaveExpense() {
        var savedFuelExpense: Expense? = null

        composeTestRule.setContent {
            RigLedgerTheme(darkTheme = false) {
                FuelCalculatorScreen(
                    data = testFleetUiData(activeMonthKey = "2026-12"),
                    isSaving = false,
                    onPreviousMonth = {},
                    onNextMonth = {},
                    onToggleAllTime = {},
                    onSaveCalculatedFuelExpense = { savedFuelExpense = it },
                    onLogFuelForTruck = {},
                    onAddTruckClick = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        // Miles mode: 650 mi, 100 gal, $4.00/gal -> 6.50 mpg, $0.615/mi, $400.00
        composeTestRule.onNodeWithTag("fuel_calc_miles_input").performScrollTo().performTextReplacement("650")
        composeTestRule.onNodeWithTag("fuel_calc_gallons_input").performScrollTo().performTextReplacement("100")
        composeTestRule.onNodeWithTag("fuel_calc_ppg_input").performScrollTo().performTextReplacement("4.00")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("calc_result_mpg")
            .performScrollTo()
            .assert(hasAnyDescendant(hasText("6.50 mpg")))
        composeTestRule.onNodeWithTag("calc_result_cpm")
            .assert(hasAnyDescendant(hasText("$0.615/mi")))
        composeTestRule.onNodeWithTag("calc_result_total_cost")
            .assert(hasAnyDescendant(hasText("$400.00")))

        // Odometer mode: End < Start shows validation error
        composeTestRule.onNodeWithTag("fuel_calc_mode_odometer").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("fuel_calc_start_odo_input").performScrollTo().performTextReplacement("412500")
        composeTestRule.onNodeWithTag("fuel_calc_end_odo_input").performScrollTo().performTextReplacement("412000")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("End odometer must be greater than start odometer.")
            .performScrollTo()
            .assertIsDisplayed()

        // Valid End odometer 413150 -> 650 miles -> Save logs $400.00, 100 gal, 413150 odometer
        composeTestRule.onNodeWithTag("fuel_calc_end_odo_input").performScrollTo().performTextReplacement("413150")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("fuel_calc_save_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        val saved = requireNotNull(savedFuelExpense) { "Fuel calculator save should emit Expense" }
        assertEquals(40_000L, saved.amountCents)
        assertEquals(100.0, saved.gallons ?: 0.0, 0.001)
        assertEquals(413_150L, saved.odometerMiles)
    }

    @Test
    fun loadQuoteScreen_profitableAndLosingLoadVerdicts_preserveSignedMargin() {
        val deterministicProfile = CostPerMileProfile(
            fuelMpg = 7.0,
            fuelPricePerGallon = 3.50, // $0.50/mi fuel
            fuelCostPerMile = 0.50,
            fixedCostPerMile = 0.50,
            maintenanceVariableCpm = 0.25,
            breakEvenCpm = 1.25,
            defaultDriverSharePercent = 100.0,
        )

        composeTestRule.setContent {
            RigLedgerTheme(darkTheme = false) {
                LoadQuoteScreen(
                    data = testFleetUiData(
                        activeMonthKey = "2026-12",
                        costPerMileProfile = deterministicProfile,
                    ),
                    onSelectPeriodMode = {},
                    onPreviousPeriod = {},
                    onNextPeriod = {},
                    onToggleAllTime = {},
                    onSelectTruckFilter = {},
                    onAcceptAndLogLoad = {},
                    onShowMessage = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        // Profitable load: $2,500 gross, 800 loaded + 50 deadhead = 850 mi * $1.25 = $1,062.50 cost -> +$1,437.50 net -> ACCEPT
        composeTestRule.onNodeWithTag("load_quote_gross_input").performScrollTo().performTextReplacement("2500")
        composeTestRule.onNodeWithTag("load_quote_loaded_miles_input").performScrollTo().performTextReplacement("800")
        composeTestRule.onNodeWithTag("load_quote_deadhead_input").performScrollTo().performTextReplacement("50")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("ACCEPT LOAD").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("load_quote_net_profit").assertTextContains("+$1,437.50")

        // Losing load: $500 gross, 800 loaded + 0 deadhead = $1,000 cost -> -$500.00 net (-100% margin) -> PASS
        composeTestRule.onNodeWithTag("load_quote_gross_input").performScrollTo().performTextReplacement("500")
        composeTestRule.onNodeWithTag("load_quote_deadhead_input").performScrollTo().performTextClearance()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("PASS · BELOW COST").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("load_quote_net_profit").assertTextContains("-$500.00")
        composeTestRule.onNodeWithText("-100% margin", substring = true).assertIsDisplayed()
    }

    @Test
    fun overviewScreen_positiveNetProfitShowsPlusSign() {
        val positiveData = testFleetUiData(
            activeMonthKey = "2026-12",
            periodEarningsCents = 1_212_500L,
            periodDriverTakeHomeCents = 1_212_500L,
            periodTotalCents = 612_314L,
            periodNetProfitCents = 600_186L,
            profitMarginPercent = 49.5,
        )

        composeTestRule.setContent {
            RigLedgerTheme(darkTheme = false) {
                OverviewScreen(
                    data = positiveData,
                    onPreviousMonth = {},
                    onNextMonth = {},
                    onToggleAllTime = {},
                    onSelectTruckFilter = {},
                    onQuickAddCategory = {},
                    onExpenseClick = {},
                    onCaptureReceiptClick = {},
                    onViewReceiptClick = {},
                    onLogBillPaid = {},
                    onOpenAllExpenses = {},
                    onOpenEarnings = {},
                    onOpenBills = {},
                    onOpenFleet = {},
                    onOpenAddExpense = {},
                    onOpenAddEarning = {},
                    onOpenAddTruck = {},
                    onOpenAiHub = { _, _ -> },
                )
            }
        }
        composeTestRule.waitForIdle()

        // Positive net profit must display "+$6,001.86" (never "-$6,001.86")
        composeTestRule.onNodeWithTag("overview_net_profit_text", useUnmergedTree = true)
            .assertTextContains("+$6,001.86", substring = true)
    }

    @Test
    fun expensesScreen_bindsPeriodHeaderToActiveMonth_neverHardcoded2024() {
        val augustData = testFleetUiData(
            activeMonthKey = "2026-08",
            periodEarningsCents = 300_000L,
            periodTotalCents = 450_000L,
        )

        composeTestRule.setContent {
            RigLedgerTheme(darkTheme = false) {
                ExpensesLedgerScreen(
                    data = augustData,
                    onPreviousMonth = {},
                    onNextMonth = {},
                    onToggleAllTime = {},
                    onSelectTruckFilter = {},
                    onToggleCategoryFilter = {},
                    onSelectSortOrder = {},
                    onClearFilters = {},
                    onSearchQueryChange = {},
                    onExpenseClick = {},
                    onCaptureReceiptClick = {},
                    onViewReceiptClick = {},
                    onAddExpenseClick = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("expenses_period_header")
            .assert(hasAnyDescendant(hasText("August 2026", substring = true)))
        assertEquals(
            0,
            composeTestRule.onAllNodesWithText("DECEMBER 2024", substring = true)
                .fetchSemanticsNodes().size,
        )
    }

    @Test
    fun earningsScreen_rendersNegativeNetWithRealMinus_andDynamicMonthHeader() {
        val lossMonthData = testFleetUiData(
            activeMonthKey = "2026-08",
            periodEarningsCents = 300_000L,
            periodDriverTakeHomeCents = 300_000L,
            periodTotalCents = 450_000L,
            periodNetProfitCents = -150_000L,
            profitMarginPercent = -50.0,
        )

        composeTestRule.setContent {
            RigLedgerTheme(darkTheme = false) {
                EarningsScreen(
                    data = lossMonthData,
                    onPreviousMonth = {},
                    onNextMonth = {},
                    onToggleAllTime = {},
                    onSelectTruckFilter = {},
                    onToggleCategoryFilter = {},
                    onSelectSortOrder = {},
                    onClearFilters = {},
                    onSearchQueryChange = {},
                    onEarningClick = {},
                    onMarkEarningPaid = {},
                    onAddEarningClick = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("earnings_period_header")
            .assert(hasAnyDescendant(hasText("August 2026", substring = true)))
        composeTestRule.onNodeWithTag("earnings_net_profit_text")
            .assertTextContains("-$1,500.00", substring = true)
    }

    @Test
    fun dvirInspectionScreen_displaysCleanLabels_fmcsaOnce_andReadableStatusChips() {
        val now = System.currentTimeMillis()
        val sampleDvir = DvirInspection(
            id = "dvir_today_pre",
            truckId = "truck_1",
            truckName = "Unit 101 · Cascadia",
            inspectionType = DvirInspectionType.PRE_TRIP.name,
            inspectionDateMillis = now,
            status = DvirStatus.SATISFACTORY.name,
            driverName = "Alex Mercer",
            driverCertified = true,
            checkedItemIds = listOf("engine_fluids", "air_brakes", "steer_tires"),
        )

        composeTestRule.setContent {
            RigLedgerTheme(darkTheme = false) {
                DvirInspectionScreen(
                    data = testFleetUiData(
                        driverProfile = DriverProfile(fullName = "Alex Mercer"),
                        dvirInspections = listOf(sampleDvir),
                    ),
                    dvirTipsState = DvirTipsUiState(),
                    isSaving = false,
                    isExportingPdf = false,
                    onSaveDvir = { _, _ -> },
                    onMarkCorrected = { _, _, _, _ -> },
                    onDeleteDvir = {},
                    onCreatePmTask = {},
                    onSharePdf = { _, _ -> },
                    onRunAiTips = { _, _, _ -> },
                    onClearAiTips = {},
                    onShowMessage = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        // Status chips must be full readable words (never garbled OKO/OKD)
        composeTestRule.onNodeWithText("Pre-Trip Done", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Post-Trip Pending", substring = true).assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithText("OKO", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithText("OKD", substring = true).fetchSemanticsNodes().size)

        // Driver Name label has proper space
        composeTestRule.onNodeWithTag("dvir_screen_list")
            .performScrollToNode(hasText("Driver Name"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Driver Name").assertExists()
        assertEquals(0, composeTestRule.onAllNodesWithText("DriverName").fetchSemanticsNodes().size)

        // Certification line has single FMCSA 49 CFR 396.11 (never doubled FMCSA/FMCSA)
        composeTestRule.onNodeWithTag("dvir_screen_list")
            .performScrollToNode(hasText("per FMCSA 49 CFR 396.11", substring = true))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("per FMCSA 49 CFR 396.11", substring = true).assertExists()
        assertEquals(0, composeTestRule.onAllNodesWithText("FMCSA/FMCSA", substring = true).fetchSemanticsNodes().size)
    }
}
