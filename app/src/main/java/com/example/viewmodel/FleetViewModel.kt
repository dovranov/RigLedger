package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Earning
import com.example.data.EarningCategory
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.ExpenseSortOrder
import com.example.data.FLEET_GENERAL_TRUCK_ID
import com.example.data.FleetRepository
import com.example.data.RecurringBill
import com.example.data.SettlementStatus
import com.example.data.Truck
import com.example.data.currentMonthKey
import com.example.data.monthKeyFromMillis
import com.example.data.shiftMonthKey
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class CategoryBreakdownItem(
    val category: ExpenseCategory,
    val totalCents: Long,
    val count: Int,
    val shareFraction: Float,
)

data class EarningCategoryBreakdownItem(
    val category: EarningCategory,
    val totalCents: Long,
    val count: Int,
    val shareFraction: Float,
)

data class MonthlyTrendPoint(
    val monthKey: String,
    val totalCents: Long,
    val earningsCents: Long = 0L,
)

data class FuelStateBreakdownItem(
    val stateCode: String,
    val gallons: Double,
    val spendCents: Long,
    val fillCount: Int,
)

data class TruckSpendSummary(
    val truck: Truck,
    val totalSpendCents: Long,
    val monthSpendCents: Long,
    val periodSpendCents: Long = 0L,
    val fuelSpendCents: Long,
    val fuelGallons: Double,
    val periodFuelGallons: Double = 0.0,
    val repairsSpendCents: Long,
    val expenseCount: Int,
    val totalEarningsCents: Long = 0L,
    val netProfitCents: Long = 0L,
)

data class FleetUiData(
    val trucks: List<Truck>,
    val expenses: List<Expense>,
    val periodExpenses: List<Expense>,
    val filteredExpenses: List<Expense>,
    val filteredExpensesTotalCents: Long,
    val periodExpenseCategoryCounts: Map<ExpenseCategory, Int>,
    val earnings: List<Earning>,
    val periodEarnings: List<Earning>,
    val filteredEarnings: List<Earning>,
    val filteredEarningsTotalCents: Long,
    val filteredDriverTakeHomeCents: Long,
    val filteredCarrierShareCents: Long,
    val filteredAvgDriverPercent: Double?,
    val periodEarningCategoryCounts: Map<EarningCategory, Int>,
    val recurringBills: List<RecurringBill>,
    val selectedMonthKey: String?, // null means All Time
    val activeMonthKey: String, // Concrete YYYY-MM used for bill status & trend anchor
    val selectedTruckId: String?,
    val selectedCategories: Set<ExpenseCategory>,
    val expenseSortOrder: ExpenseSortOrder,
    val searchQuery: String,
    val selectedEarningCategories: Set<EarningCategory>,
    val earningSortOrder: ExpenseSortOrder,
    val earningSearchQuery: String,
    val periodTotalCents: Long,
    val periodEarningsCents: Long,
    val periodDriverTakeHomeCents: Long,
    val periodCarrierShareCents: Long,
    val periodAvgDriverPercent: Double?,
    val paidEarningsCents: Long,
    val pendingEarningsCents: Long,
    val periodNetProfitCents: Long,
    val profitMarginPercent: Double?,
    val periodLoadedMiles: Long,
    val averageRatePerMile: Double?,
    val averageDriverRatePerMile: Double?,
    val fixedSpendCents: Long,
    val operatingSpendCents: Long,
    val taxDeductibleCents: Long,
    val fuelSpendCents: Long,
    val fuelTotalGallons: Double,
    val averageFuelPricePerGallon: Double?,
    val fuelFillUpCount: Int = 0,
    val fuelShareOfSpendPercent: Double? = null,
    val estimatedFleetMpg: Double? = null,
    val fuelCostPerMile: Double? = null,
    val fuelByState: List<FuelStateBreakdownItem> = emptyList(),
    val previousMonthTotalCents: Long = 0L,
    val monthOverMonthChangePercent: Double? = null,
    val activeTruckCount: Int = 0,
    val archivedTruckCount: Int = 0,
    val activeFleetOdometerMiles: Long = 0L,
    val activeFleetFixedMonthlyCents: Long = 0L,
    val avgSpendPerActiveTruckCents: Long? = null,
    val categoryBreakdown: List<CategoryBreakdownItem>,
    val earningCategoryBreakdown: List<EarningCategoryBreakdownItem>,
    val sixMonthTrend: List<MonthlyTrendPoint>,
    val monthlyCommitmentCents: Long,
    val unpaidBillsThisMonth: List<RecurringBill>,
    val paidBillsThisMonthCount: Int,
    val unpaidBillsTotalCents: Long,
    val truckSummaries: List<TruckSpendSummary>,
) {
    val selectedCategory: ExpenseCategory?
        get() = selectedCategories.singleOrNull()
}

class FleetViewModel(
    private val repository: FleetRepository,
    private val currentUserId: String,
) : ViewModel() {

    private val _selectedMonthKey = MutableStateFlow<String?>(currentMonthKey())
    private val _selectedTruckId = MutableStateFlow<String?>(null)
    private val _selectedCategories = MutableStateFlow<Set<ExpenseCategory>>(emptySet())
    private val _expenseSortOrder = MutableStateFlow(ExpenseSortOrder.NEWEST)
    private val _searchQuery = MutableStateFlow("")

    private val _selectedEarningCategories = MutableStateFlow<Set<EarningCategory>>(emptySet())
    private val _earningSortOrder = MutableStateFlow(ExpenseSortOrder.NEWEST)
    private val _earningSearchQuery = MutableStateFlow("")

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val expenseFilterFlow = combine(
        _selectedMonthKey,
        _selectedTruckId,
        _selectedCategories,
        _expenseSortOrder,
        _searchQuery,
    ) { monthKey, truckId, categories, sortOrder, query ->
        ExpenseFilterState(monthKey, truckId, categories, sortOrder, query)
    }

    private val earningFilterFlow = combine(
        _selectedEarningCategories,
        _earningSortOrder,
        _earningSearchQuery,
    ) { categories, sortOrder, query ->
        EarningFilterState(categories, sortOrder, query)
    }

    private val rawDataFlow = combine(
        repository.observeTrucks(currentUserId),
        repository.observeExpenses(currentUserId),
        repository.observeRecurringBills(currentUserId),
        repository.observeEarnings(currentUserId),
    ) { trucks, expenses, bills, earnings ->
        RawFleetData(trucks, expenses, bills, earnings)
    }

    val uiState: StateFlow<UiState<FleetUiData>> = combine(
        rawDataFlow,
        expenseFilterFlow,
        earningFilterFlow,
    ) { raw, expFilter, earnFilter ->
        val state: UiState<FleetUiData> = UiState.Success(
            buildFleetUiData(raw, expFilter, earnFilter)
        )
        state
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing fleet data", rootError)
            emit(UiState.Error(rootError.message ?: "Unable to sync your truck ledger."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    private fun buildFleetUiData(
        raw: RawFleetData,
        expFilter: ExpenseFilterState,
        earnFilter: EarningFilterState,
    ): FleetUiData {
        val trucks = raw.trucks
        val expenses = raw.expenses
        val bills = raw.bills
        val earnings = raw.earnings
        val anchorMonth = expFilter.monthKey ?: currentMonthKey()

        // Expenses matching truck + month filter
        val periodExpenses = expenses.filter { exp ->
            val matchesTruck = expFilter.truckId == null || exp.truckId == expFilter.truckId
            val matchesMonth = expFilter.monthKey == null ||
                monthKeyFromMillis(exp.expenseDateMillis) == expFilter.monthKey
            matchesTruck && matchesMonth
        }

        val periodExpenseCategoryCounts = periodExpenses.groupingBy { it.categoryEnum }.eachCount()

        val queryLower = expFilter.searchQuery.trim().lowercase()
        val filteredExpensesUnsorted = periodExpenses.filter { exp ->
            val matchesCat = expFilter.selectedCategories.isEmpty() ||
                exp.categoryEnum in expFilter.selectedCategories
            val matchesSearch = queryLower.isEmpty() ||
                exp.title.lowercase().contains(queryLower) ||
                (exp.vendor?.lowercase()?.contains(queryLower) == true) ||
                exp.truckName.lowercase().contains(queryLower) ||
                exp.categoryEnum.label.lowercase().contains(queryLower) ||
                (exp.notes?.lowercase()?.contains(queryLower) == true) ||
                (exp.stateCode?.lowercase()?.contains(queryLower) == true)
            matchesCat && matchesSearch
        }

        val filteredExpenses = when (expFilter.sortOrder) {
            ExpenseSortOrder.NEWEST -> filteredExpensesUnsorted.sortedByDescending { it.expenseDateMillis }
            ExpenseSortOrder.OLDEST -> filteredExpensesUnsorted.sortedBy { it.expenseDateMillis }
            ExpenseSortOrder.HIGHEST -> filteredExpensesUnsorted.sortedByDescending { it.amountCents }
            ExpenseSortOrder.LOWEST -> filteredExpensesUnsorted.sortedBy { it.amountCents }
        }
        val filteredExpensesTotal = filteredExpenses.sumOf { it.amountCents }

        // Earnings matching truck + month filter
        val periodEarnings = earnings.filter { earn ->
            val matchesTruck = expFilter.truckId == null || earn.truckId == expFilter.truckId
            val matchesMonth = expFilter.monthKey == null ||
                monthKeyFromMillis(earn.earningDateMillis) == expFilter.monthKey
            matchesTruck && matchesMonth
        }

        val periodEarningCategoryCounts = periodEarnings.groupingBy { it.categoryEnum }.eachCount()

        val earnQueryLower = earnFilter.searchQuery.trim().lowercase()
        val filteredEarningsUnsorted = periodEarnings.filter { earn ->
            val matchesCat = earnFilter.selectedCategories.isEmpty() ||
                earn.categoryEnum in earnFilter.selectedCategories
            val matchesSearch = earnQueryLower.isEmpty() ||
                earn.title.lowercase().contains(earnQueryLower) ||
                (earn.brokerOrClient?.lowercase()?.contains(earnQueryLower) == true) ||
                (earn.loadNumber?.lowercase()?.contains(earnQueryLower) == true) ||
                earn.truckName.lowercase().contains(earnQueryLower) ||
                earn.categoryEnum.label.lowercase().contains(earnQueryLower) ||
                (earn.originState?.lowercase()?.contains(earnQueryLower) == true) ||
                (earn.destinationState?.lowercase()?.contains(earnQueryLower) == true) ||
                (earn.notes?.lowercase()?.contains(earnQueryLower) == true)
            matchesCat && matchesSearch
        }

        val filteredEarnings = when (earnFilter.sortOrder) {
            ExpenseSortOrder.NEWEST -> filteredEarningsUnsorted.sortedByDescending { it.earningDateMillis }
            ExpenseSortOrder.OLDEST -> filteredEarningsUnsorted.sortedBy { it.earningDateMillis }
            ExpenseSortOrder.HIGHEST -> filteredEarningsUnsorted.sortedByDescending { it.amountCents }
            ExpenseSortOrder.LOWEST -> filteredEarningsUnsorted.sortedBy { it.amountCents }
        }
        val filteredEarningsTotal = filteredEarnings.sumOf { it.amountCents }
        val filteredDriverTakeHome = filteredEarnings.sumOf { it.driverTakeHomeCents }
        val filteredCarrierShare = (filteredEarningsTotal - filteredDriverTakeHome).coerceAtLeast(0L)
        val filteredAvgDriverPct = if (filteredEarningsTotal > 0L) {
            (filteredDriverTakeHome.toDouble() / filteredEarningsTotal.toDouble()) * 100.0
        } else {
            null
        }

        val periodTotal = periodExpenses.sumOf { it.amountCents }
        val periodEarningsTotal = periodEarnings.sumOf { it.amountCents }
        val periodDriverTakeHome = periodEarnings.sumOf { it.driverTakeHomeCents }
        val periodCarrierShare = (periodEarningsTotal - periodDriverTakeHome).coerceAtLeast(0L)
        val periodAvgDriverPct = if (periodEarningsTotal > 0L) {
            (periodDriverTakeHome.toDouble() / periodEarningsTotal.toDouble()) * 100.0
        } else {
            null
        }
        val paidEarnings = periodEarnings
            .filter { it.statusEnum == SettlementStatus.PAID || it.statusEnum == SettlementStatus.FACTORED }
            .sumOf { it.driverTakeHomeCents }
        val pendingEarnings = periodEarnings
            .filter { it.statusEnum == SettlementStatus.PENDING }
            .sumOf { it.driverTakeHomeCents }
        val periodNetProfit = periodDriverTakeHome - periodTotal
        val profitMargin = if (periodDriverTakeHome > 0L) {
            (periodNetProfit.toDouble() / periodDriverTakeHome.toDouble()) * 100.0
        } else {
            null
        }

        val periodLoadedMiles = periodEarnings.sumOf { it.loadedMiles ?: 0L }
        val ratedLoads = periodEarnings.filter { (it.loadedMiles ?: 0L) > 0L }
        val ratedMiles = ratedLoads.sumOf { it.loadedMiles ?: 0L }
        val ratedGrossCents = ratedLoads.sumOf { it.amountCents }
        val ratedDriverCents = ratedLoads.sumOf { it.driverTakeHomeCents }
        val avgRatePerMile = if (ratedMiles > 0L) {
            (ratedGrossCents / 100.0) / ratedMiles.toDouble()
        } else {
            null
        }
        val avgDriverRatePerMile = if (ratedMiles > 0L) {
            (ratedDriverCents / 100.0) / ratedMiles.toDouble()
        } else {
            null
        }

        val fixedSpend = periodExpenses.filter { it.recurring || it.categoryEnum.fixedByDefault }
            .sumOf { it.amountCents }
        val operatingSpend = (periodTotal - fixedSpend).coerceAtLeast(0L)
        val taxDeductible = periodExpenses.filter { it.taxDeductible }.sumOf { it.amountCents }

        val fuelExpenses = periodExpenses.filter { it.categoryEnum == ExpenseCategory.FUEL }
        val fuelSpend = fuelExpenses.sumOf { it.amountCents }
        val fuelGallons = fuelExpenses.sumOf { it.gallons ?: 0.0 }
        val fuelFillCount = fuelExpenses.size
        val pricedFuelExpenses = fuelExpenses.filter { (it.gallons ?: 0.0) > 0.0 }
        val pricedFuelGallons = pricedFuelExpenses.sumOf { it.gallons ?: 0.0 }
        val pricedFuelCents = pricedFuelExpenses.sumOf { it.amountCents }
        val avgFuelPpg = if (pricedFuelGallons > 0.0) {
            (pricedFuelCents / 100.0) / pricedFuelGallons
        } else {
            null
        }
        val fuelSharePct = if (periodTotal > 0L && fuelSpend > 0L) {
            (fuelSpend.toDouble() / periodTotal.toDouble()) * 100.0
        } else {
            null
        }
        val estMpg = if (periodLoadedMiles > 0L && fuelGallons > 0.0) {
            periodLoadedMiles.toDouble() / fuelGallons
        } else {
            null
        }
        val fuelCpm = if (periodLoadedMiles > 0L && fuelSpend > 0L) {
            (fuelSpend / 100.0) / periodLoadedMiles.toDouble()
        } else {
            null
        }
        val fuelByState = fuelExpenses
            .filter { !it.stateCode.isNullOrBlank() }
            .groupBy { it.stateCode!!.trim().uppercase() }
            .map { (state, list) ->
                FuelStateBreakdownItem(
                    stateCode = state,
                    gallons = list.sumOf { it.gallons ?: 0.0 },
                    spendCents = list.sumOf { it.amountCents },
                    fillCount = list.size,
                )
            }
            .sortedWith(compareByDescending<FuelStateBreakdownItem> { it.gallons }.thenByDescending { it.spendCents })
            .take(5)

        val breakdown = periodExpenses
            .groupBy { it.categoryEnum }
            .map { (cat, list) ->
                val sum = list.sumOf { it.amountCents }
                CategoryBreakdownItem(
                    category = cat,
                    totalCents = sum,
                    count = list.size,
                    shareFraction = if (periodTotal > 0L) sum.toFloat() / periodTotal.toFloat() else 0f,
                )
            }
            .sortedByDescending { it.totalCents }

        val earningBreakdown = periodEarnings
            .groupBy { it.categoryEnum }
            .map { (cat, list) ->
                val sum = list.sumOf { it.amountCents }
                EarningCategoryBreakdownItem(
                    category = cat,
                    totalCents = sum,
                    count = list.size,
                    shareFraction = if (periodEarningsTotal > 0L) sum.toFloat() / periodEarningsTotal.toFloat() else 0f,
                )
            }
            .sortedByDescending { it.totalCents }

        // 6-month trend ending at anchorMonth (respecting selectedTruckId)
        val truckScopedExpenses = expenses.filter { expFilter.truckId == null || it.truckId == expFilter.truckId }
        val truckScopedEarnings = earnings.filter { expFilter.truckId == null || it.truckId == expFilter.truckId }
        val expensesByMonth = truckScopedExpenses.groupBy { monthKeyFromMillis(it.expenseDateMillis) }
        val earningsByMonth = truckScopedEarnings.groupBy { monthKeyFromMillis(it.earningDateMillis) }
        val trend = (-5..0).map { offset ->
            val key = shiftMonthKey(anchorMonth, offset)
            MonthlyTrendPoint(
                monthKey = key,
                totalCents = expensesByMonth[key]?.sumOf { it.amountCents } ?: 0L,
                earningsCents = earningsByMonth[key]?.sumOf { it.amountCents } ?: 0L,
            )
        }

        val prevMonthKey = shiftMonthKey(anchorMonth, -1)
        val previousMonthTotal = expensesByMonth[prevMonthKey]?.sumOf { it.amountCents } ?: 0L
        val momChangePct = if (expFilter.monthKey != null && previousMonthTotal > 0L) {
            ((periodTotal - previousMonthTotal).toDouble() / previousMonthTotal.toDouble()) * 100.0
        } else {
            null
        }

        // Recurring bills status for the current calendar month
        val activeMonth = currentMonthKey()
        val activeBills = bills.filter { it.active }
        val monthlyCommitment = activeBills.sumOf {
            (it.amountCents * it.frequencyEnum.monthlyMultiplier).toLong()
        }
        val unpaidBills = activeBills.filter { !it.paidForMonth(activeMonth) }
        val paidCount = activeBills.count { it.paidForMonth(activeMonth) }
        val unpaidTotal = unpaidBills.sumOf { it.amountCents }

        // Active fleet statistics & per-truck rollups
        val activeTrucks = trucks.filter { !it.archived }
        val activeTruckCount = activeTrucks.size
        val archivedTruckCount = trucks.size - activeTruckCount
        val activeFleetOdo = activeTrucks.sumOf { it.odometerMiles }
        val activeFleetFixedMonthly = activeTrucks.sumOf { it.monthlyPaymentCents + it.monthlyInsuranceCents }
        val avgSpendPerActiveTruck = if (activeTruckCount > 0) {
            periodTotal / activeTruckCount.toLong()
        } else {
            null
        }

        val truckSummaries = trucks.map { truck ->
            val tExpenses = expenses.filter { it.truckId == truck.id }
            val tEarnings = earnings.filter { it.truckId == truck.id }
            val tMonthExpenses = tExpenses.filter { monthKeyFromMillis(it.expenseDateMillis) == anchorMonth }
            val tPeriodExpenses = if (expFilter.monthKey == null) tExpenses else tMonthExpenses
            val tFuel = tExpenses.filter { it.categoryEnum == ExpenseCategory.FUEL }
            val tPeriodFuel = tPeriodExpenses.filter { it.categoryEnum == ExpenseCategory.FUEL }
            val tRepairs = tExpenses.filter {
                it.categoryEnum == ExpenseCategory.REPAIRS ||
                    it.categoryEnum == ExpenseCategory.MAINTENANCE ||
                    it.categoryEnum == ExpenseCategory.TIRES
            }
            val totalSpend = tExpenses.sumOf { it.amountCents }
            val totalEarn = tEarnings.sumOf { it.amountCents }
            TruckSpendSummary(
                truck = truck,
                totalSpendCents = totalSpend,
                monthSpendCents = tMonthExpenses.sumOf { it.amountCents },
                periodSpendCents = tPeriodExpenses.sumOf { it.amountCents },
                fuelSpendCents = tFuel.sumOf { it.amountCents },
                fuelGallons = tFuel.sumOf { it.gallons ?: 0.0 },
                periodFuelGallons = tPeriodFuel.sumOf { it.gallons ?: 0.0 },
                repairsSpendCents = tRepairs.sumOf { it.amountCents },
                expenseCount = tExpenses.size,
                totalEarningsCents = totalEarn,
                netProfitCents = totalEarn - totalSpend,
            )
        }

        return FleetUiData(
            trucks = trucks,
            expenses = expenses,
            periodExpenses = periodExpenses,
            filteredExpenses = filteredExpenses,
            filteredExpensesTotalCents = filteredExpensesTotal,
            periodExpenseCategoryCounts = periodExpenseCategoryCounts,
            earnings = earnings,
            periodEarnings = periodEarnings,
            filteredEarnings = filteredEarnings,
            filteredEarningsTotalCents = filteredEarningsTotal,
            filteredDriverTakeHomeCents = filteredDriverTakeHome,
            filteredCarrierShareCents = filteredCarrierShare,
            filteredAvgDriverPercent = filteredAvgDriverPct,
            periodEarningCategoryCounts = periodEarningCategoryCounts,
            recurringBills = bills,
            selectedMonthKey = expFilter.monthKey,
            activeMonthKey = anchorMonth,
            selectedTruckId = expFilter.truckId,
            selectedCategories = expFilter.selectedCategories,
            expenseSortOrder = expFilter.sortOrder,
            searchQuery = expFilter.searchQuery,
            selectedEarningCategories = earnFilter.selectedCategories,
            earningSortOrder = earnFilter.sortOrder,
            earningSearchQuery = earnFilter.searchQuery,
            periodTotalCents = periodTotal,
            periodEarningsCents = periodEarningsTotal,
            periodDriverTakeHomeCents = periodDriverTakeHome,
            periodCarrierShareCents = periodCarrierShare,
            periodAvgDriverPercent = periodAvgDriverPct,
            paidEarningsCents = paidEarnings,
            pendingEarningsCents = pendingEarnings,
            periodNetProfitCents = periodNetProfit,
            profitMarginPercent = profitMargin,
            periodLoadedMiles = periodLoadedMiles,
            averageRatePerMile = avgRatePerMile,
            averageDriverRatePerMile = avgDriverRatePerMile,
            fixedSpendCents = fixedSpend,
            operatingSpendCents = operatingSpend,
            taxDeductibleCents = taxDeductible,
            fuelSpendCents = fuelSpend,
            fuelTotalGallons = fuelGallons,
            averageFuelPricePerGallon = avgFuelPpg,
            fuelFillUpCount = fuelFillCount,
            fuelShareOfSpendPercent = fuelSharePct,
            estimatedFleetMpg = estMpg,
            fuelCostPerMile = fuelCpm,
            fuelByState = fuelByState,
            previousMonthTotalCents = previousMonthTotal,
            monthOverMonthChangePercent = momChangePct,
            activeTruckCount = activeTruckCount,
            archivedTruckCount = archivedTruckCount,
            activeFleetOdometerMiles = activeFleetOdo,
            activeFleetFixedMonthlyCents = activeFleetFixedMonthly,
            avgSpendPerActiveTruckCents = avgSpendPerActiveTruck,
            categoryBreakdown = breakdown,
            earningCategoryBreakdown = earningBreakdown,
            sixMonthTrend = trend,
            monthlyCommitmentCents = monthlyCommitment,
            unpaidBillsThisMonth = unpaidBills,
            paidBillsThisMonthCount = paidCount,
            unpaidBillsTotalCents = unpaidTotal,
            truckSummaries = truckSummaries,
        )
    }

    // --- SHARED & EXPENSE FILTERS ---

    fun selectPreviousMonth() {
        val current = _selectedMonthKey.value ?: currentMonthKey()
        _selectedMonthKey.value = shiftMonthKey(current, -1)
    }

    fun selectNextMonth() {
        val current = _selectedMonthKey.value ?: currentMonthKey()
        _selectedMonthKey.value = shiftMonthKey(current, 1)
    }

    fun toggleAllTime() {
        _selectedMonthKey.value = if (_selectedMonthKey.value == null) currentMonthKey() else null
    }

    fun selectTruckFilter(truckId: String?) {
        _selectedTruckId.value = truckId
    }

    fun toggleExpenseCategoryFilter(category: ExpenseCategory?) {
        if (category == null) {
            _selectedCategories.value = emptySet()
            return
        }
        val current = _selectedCategories.value
        _selectedCategories.value = if (category in current) {
            current - category
        } else {
            current + category
        }
    }

    fun updateExpenseSortOrder(order: ExpenseSortOrder) {
        _expenseSortOrder.value = order
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearExpenseFilters() {
        _selectedCategories.value = emptySet()
        _selectedTruckId.value = null
        _searchQuery.value = ""
    }

    // --- EARNING FILTERS ---

    fun toggleEarningCategoryFilter(category: EarningCategory?) {
        if (category == null) {
            _selectedEarningCategories.value = emptySet()
            return
        }
        val current = _selectedEarningCategories.value
        _selectedEarningCategories.value = if (category in current) {
            current - category
        } else {
            current + category
        }
    }

    fun updateEarningSortOrder(order: ExpenseSortOrder) {
        _earningSortOrder.value = order
    }

    fun updateEarningSearchQuery(query: String) {
        _earningSearchQuery.value = query
    }

    fun clearEarningFilters() {
        _selectedEarningCategories.value = emptySet()
        _selectedTruckId.value = null
        _earningSearchQuery.value = ""
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    // --- MUTATIONS ---

    fun saveExpense(expense: Expense, isEdit: Boolean, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = if (isEdit) {
                repository.updateExpense(currentUserId, expense)
            } else {
                repository.addExpense(currentUserId, expense).map { Unit }
            }
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _snackbarMessage.value = if (isEdit) "Expense updated" else "Expense logged"
                    onSuccess()
                },
                onFailure = { e ->
                    _snackbarMessage.value = e.localizedMessage ?: "Failed to save expense"
                },
            )
        }
    }

    fun deleteExpense(expenseId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.deleteExpense(currentUserId, expenseId)
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _snackbarMessage.value = "Expense deleted"
                    onSuccess()
                },
                onFailure = { e ->
                    _snackbarMessage.value = e.localizedMessage ?: "Failed to delete expense"
                },
            )
        }
    }

    fun saveEarning(earning: Earning, isEdit: Boolean, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = if (isEdit) {
                repository.updateEarning(currentUserId, earning)
            } else {
                repository.addEarning(currentUserId, earning).map { Unit }
            }
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _snackbarMessage.value = if (isEdit) "Earning updated" else "Earning logged"
                    onSuccess()
                },
                onFailure = { e ->
                    _snackbarMessage.value = e.localizedMessage ?: "Failed to save earning"
                },
            )
        }
    }

    fun markEarningPaid(earningId: String) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.updateEarningStatus(currentUserId, earningId, SettlementStatus.PAID)
            _isSaving.value = false
            result.fold(
                onSuccess = { _snackbarMessage.value = "Settlement marked as paid" },
                onFailure = { e -> _snackbarMessage.value = e.localizedMessage ?: "Failed to update status" },
            )
        }
    }

    fun deleteEarning(earningId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.deleteEarning(currentUserId, earningId)
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _snackbarMessage.value = "Earning deleted"
                    onSuccess()
                },
                onFailure = { e ->
                    _snackbarMessage.value = e.localizedMessage ?: "Failed to delete earning"
                },
            )
        }
    }

    fun saveTruck(truck: Truck, isEdit: Boolean, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = if (isEdit) {
                repository.updateTruck(currentUserId, truck)
            } else {
                repository.addTruck(currentUserId, truck).map { Unit }
            }
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _snackbarMessage.value = if (isEdit) "Truck updated" else "Truck added to fleet"
                    onSuccess()
                },
                onFailure = { e ->
                    _snackbarMessage.value = e.localizedMessage ?: "Failed to save truck"
                },
            )
        }
    }

    fun updateTruckOdometer(truckId: String, odometerMiles: Long) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.updateTruckOdometer(currentUserId, truckId, odometerMiles)
            _isSaving.value = false
            result.fold(
                onSuccess = { _snackbarMessage.value = "Odometer updated" },
                onFailure = { e -> _snackbarMessage.value = e.localizedMessage ?: "Failed to update odometer" },
            )
        }
    }

    fun deleteTruck(truckId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.deleteTruck(currentUserId, truckId)
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    if (_selectedTruckId.value == truckId) _selectedTruckId.value = null
                    _snackbarMessage.value = "Truck removed"
                    onSuccess()
                },
                onFailure = { e ->
                    _snackbarMessage.value = e.localizedMessage ?: "Failed to delete truck"
                },
            )
        }
    }

    fun saveRecurringBill(bill: RecurringBill, isEdit: Boolean, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = if (isEdit) {
                repository.updateRecurringBill(currentUserId, bill)
            } else {
                repository.addRecurringBill(currentUserId, bill).map { Unit }
            }
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _snackbarMessage.value = if (isEdit) "Monthly bill updated" else "Recurring bill scheduled"
                    onSuccess()
                },
                onFailure = { e ->
                    _snackbarMessage.value = e.localizedMessage ?: "Failed to save bill"
                },
            )
        }
    }

    fun deleteRecurringBill(billId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.deleteRecurringBill(currentUserId, billId)
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _snackbarMessage.value = "Recurring bill deleted"
                    onSuccess()
                },
                onFailure = { e ->
                    _snackbarMessage.value = e.localizedMessage ?: "Failed to delete bill"
                },
            )
        }
    }

    fun logBillPaid(bill: RecurringBill, trucks: List<Truck>) {
        viewModelScope.launch {
            _isSaving.value = true
            val monthKey = currentMonthKey()
            val truckExists = bill.truckId != FLEET_GENERAL_TRUCK_ID && trucks.any { it.id == bill.truckId }
            val result = repository.logBillAsPaid(currentUserId, bill, monthKey, truckExists)
            _isSaving.value = false
            result.fold(
                onSuccess = { _snackbarMessage.value = "Logged ${bill.title} as paid for this month" },
                onFailure = { e -> _snackbarMessage.value = e.localizedMessage ?: "Failed to log payment" },
            )
        }
    }

    private data class RawFleetData(
        val trucks: List<Truck>,
        val expenses: List<Expense>,
        val bills: List<RecurringBill>,
        val earnings: List<Earning>,
    )

    private data class ExpenseFilterState(
        val monthKey: String?,
        val truckId: String?,
        val selectedCategories: Set<ExpenseCategory>,
        val sortOrder: ExpenseSortOrder,
        val searchQuery: String,
    )

    private data class EarningFilterState(
        val selectedCategories: Set<EarningCategory>,
        val sortOrder: ExpenseSortOrder,
        val searchQuery: String,
    )

    private companion object {
        const val TAG = "FleetViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
