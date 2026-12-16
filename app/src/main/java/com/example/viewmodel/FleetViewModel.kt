package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.FLEET_GENERAL_TRUCK_ID
import com.example.data.FleetRepository
import com.example.data.RecurringBill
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

data class MonthlyTrendPoint(
    val monthKey: String,
    val totalCents: Long,
)

data class TruckSpendSummary(
    val truck: Truck,
    val totalSpendCents: Long,
    val monthSpendCents: Long,
    val fuelSpendCents: Long,
    val fuelGallons: Double,
    val repairsSpendCents: Long,
    val expenseCount: Int,
)

data class FleetUiData(
    val trucks: List<Truck>,
    val expenses: List<Expense>,
    val filteredExpenses: List<Expense>,
    val recurringBills: List<RecurringBill>,
    val selectedMonthKey: String?, // null means All Time
    val activeMonthKey: String, // Concrete YYYY-MM used for bill status & trend anchor
    val selectedTruckId: String?,
    val selectedCategory: ExpenseCategory?,
    val searchQuery: String,
    val periodTotalCents: Long,
    val fixedSpendCents: Long,
    val operatingSpendCents: Long,
    val taxDeductibleCents: Long,
    val fuelSpendCents: Long,
    val fuelTotalGallons: Double,
    val averageFuelPricePerGallon: Double?,
    val categoryBreakdown: List<CategoryBreakdownItem>,
    val sixMonthTrend: List<MonthlyTrendPoint>,
    val monthlyCommitmentCents: Long,
    val unpaidBillsThisMonth: List<RecurringBill>,
    val paidBillsThisMonthCount: Int,
    val unpaidBillsTotalCents: Long,
    val truckSummaries: List<TruckSpendSummary>,
)

class FleetViewModel(
    private val repository: FleetRepository,
    private val currentUserId: String,
) : ViewModel() {

    private val _selectedMonthKey = MutableStateFlow<String?>(currentMonthKey())
    private val _selectedTruckId = MutableStateFlow<String?>(null)
    private val _selectedCategory = MutableStateFlow<ExpenseCategory?>(null)
    private val _searchQuery = MutableStateFlow("")

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val filtersFlow = combine(
        _selectedMonthKey,
        _selectedTruckId,
        _selectedCategory,
        _searchQuery,
    ) { monthKey, truckId, category, query ->
        FilterState(monthKey, truckId, category, query)
    }

    private val rawDataFlow = combine(
        repository.observeTrucks(currentUserId),
        repository.observeExpenses(currentUserId),
        repository.observeRecurringBills(currentUserId),
    ) { trucks, expenses, bills ->
        Triple(trucks, expenses, bills)
    }

    val uiState: StateFlow<UiState<FleetUiData>> = combine(
        rawDataFlow,
        filtersFlow,
    ) { (trucks, expenses, bills), filter ->
        val state: UiState<FleetUiData> = UiState.Success(buildFleetUiData(trucks, expenses, bills, filter))
        state
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing fleet data", rootError)
            emit(UiState.Error(rootError.message ?: "Unable to sync your truck expense ledger."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    private fun buildFleetUiData(
        trucks: List<Truck>,
        expenses: List<Expense>,
        bills: List<RecurringBill>,
        filter: FilterState,
    ): FleetUiData {
        val anchorMonth = filter.monthKey ?: currentMonthKey()

        // Expenses matching truck + month filter (used for Overview summary & charts)
        val periodExpenses = expenses.filter { exp ->
            val matchesTruck = filter.truckId == null || exp.truckId == filter.truckId
            val matchesMonth = filter.monthKey == null || monthKeyFromMillis(exp.expenseDateMillis) == filter.monthKey
            matchesTruck && matchesMonth
        }

        // Expenses matching all filters including category + search query (used for Ledger screen)
        val queryLower = filter.searchQuery.trim().lowercase()
        val filteredExpenses = periodExpenses.filter { exp ->
            val matchesCat = filter.selectedCategory == null || exp.categoryEnum == filter.selectedCategory
            val matchesSearch = queryLower.isEmpty() ||
                exp.title.lowercase().contains(queryLower) ||
                (exp.vendor?.lowercase()?.contains(queryLower) == true) ||
                exp.truckName.lowercase().contains(queryLower) ||
                exp.categoryEnum.label.lowercase().contains(queryLower) ||
                (exp.notes?.lowercase()?.contains(queryLower) == true) ||
                (exp.stateCode?.lowercase()?.contains(queryLower) == true)
            matchesCat && matchesSearch
        }

        val periodTotal = periodExpenses.sumOf { it.amountCents }
        val fixedSpend = periodExpenses.filter { it.recurring || it.categoryEnum.fixedByDefault }
            .sumOf { it.amountCents }
        val operatingSpend = (periodTotal - fixedSpend).coerceAtLeast(0L)
        val taxDeductible = periodExpenses.filter { it.taxDeductible }.sumOf { it.amountCents }

        val fuelExpenses = periodExpenses.filter { it.categoryEnum == ExpenseCategory.FUEL }
        val fuelSpend = fuelExpenses.sumOf { it.amountCents }
        val fuelGallons = fuelExpenses.sumOf { it.gallons ?: 0.0 }
        val pricedFuelExpenses = fuelExpenses.filter { (it.gallons ?: 0.0) > 0.0 }
        val pricedFuelGallons = pricedFuelExpenses.sumOf { it.gallons ?: 0.0 }
        val pricedFuelCents = pricedFuelExpenses.sumOf { it.amountCents }
        val avgFuelPpg = if (pricedFuelGallons > 0.0) {
            (pricedFuelCents / 100.0) / pricedFuelGallons
        } else {
            null
        }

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

        // 6-month trend ending at anchorMonth (respecting selectedTruckId)
        val truckScopedExpenses = expenses.filter { filter.truckId == null || it.truckId == filter.truckId }
        val byMonth = truckScopedExpenses.groupBy { monthKeyFromMillis(it.expenseDateMillis) }
        val trend = (-5..0).map { offset ->
            val key = shiftMonthKey(anchorMonth, offset)
            val sum = byMonth[key]?.sumOf { it.amountCents } ?: 0L
            MonthlyTrendPoint(monthKey = key, totalCents = sum)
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

        // Per-truck rollups
        val truckSummaries = trucks.map { truck ->
            val tExpenses = expenses.filter { it.truckId == truck.id }
            val tMonthExpenses = tExpenses.filter { monthKeyFromMillis(it.expenseDateMillis) == anchorMonth }
            val tFuel = tExpenses.filter { it.categoryEnum == ExpenseCategory.FUEL }
            val tRepairs = tExpenses.filter {
                it.categoryEnum == ExpenseCategory.REPAIRS ||
                    it.categoryEnum == ExpenseCategory.MAINTENANCE ||
                    it.categoryEnum == ExpenseCategory.TIRES
            }
            TruckSpendSummary(
                truck = truck,
                totalSpendCents = tExpenses.sumOf { it.amountCents },
                monthSpendCents = tMonthExpenses.sumOf { it.amountCents },
                fuelSpendCents = tFuel.sumOf { it.amountCents },
                fuelGallons = tFuel.sumOf { it.gallons ?: 0.0 },
                repairsSpendCents = tRepairs.sumOf { it.amountCents },
                expenseCount = tExpenses.size,
            )
        }

        return FleetUiData(
            trucks = trucks,
            expenses = expenses,
            filteredExpenses = filteredExpenses,
            recurringBills = bills,
            selectedMonthKey = filter.monthKey,
            activeMonthKey = anchorMonth,
            selectedTruckId = filter.truckId,
            selectedCategory = filter.selectedCategory,
            searchQuery = filter.searchQuery,
            periodTotalCents = periodTotal,
            fixedSpendCents = fixedSpend,
            operatingSpendCents = operatingSpend,
            taxDeductibleCents = taxDeductible,
            fuelSpendCents = fuelSpend,
            fuelTotalGallons = fuelGallons,
            averageFuelPricePerGallon = avgFuelPpg,
            categoryBreakdown = breakdown,
            sixMonthTrend = trend,
            monthlyCommitmentCents = monthlyCommitment,
            unpaidBillsThisMonth = unpaidBills,
            paidBillsThisMonthCount = paidCount,
            unpaidBillsTotalCents = unpaidTotal,
            truckSummaries = truckSummaries,
        )
    }

    // --- FILTERS ---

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

    fun selectCategoryFilter(category: ExpenseCategory?) {
        _selectedCategory.value = category
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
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

    private data class FilterState(
        val monthKey: String?,
        val truckId: String?,
        val selectedCategory: ExpenseCategory?,
        val searchQuery: String,
    )

    private companion object {
        const val TAG = "FleetViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
