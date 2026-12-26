package com.example.data

import kotlinx.coroutines.flow.Flow

/**
 * Abstraction over fleet data persistence so authenticated sessions can stream from
 * Cloud Firestore ([FleetRepository]) while Demo / Guest Mode sessions run completely
 * offline in memory ([DemoFleetRepository]) without requiring an account or sign-in.
 */
interface FleetDataSource {

    fun observeTrucks(userId: String): Flow<List<Truck>>

    fun observeExpenses(
        userId: String,
        minDateMillis: Long? = null,
        limit: Long = LEDGER_PAGE_SIZE,
    ): Flow<List<Expense>>

    suspend fun fetchOlderExpensesPage(
        userId: String,
        lastExpenseDateMillis: Long,
        minDateMillis: Long? = null,
        pageSize: Long = LEDGER_PAGE_SIZE,
    ): Result<List<Expense>>

    suspend fun getExpenseReceipt(userId: String, expenseId: String): Result<String?>

    fun observeRecurringBills(userId: String): Flow<List<RecurringBill>>

    fun observeEarnings(
        userId: String,
        minDateMillis: Long? = null,
        limit: Long = LEDGER_PAGE_SIZE,
    ): Flow<List<Earning>>

    suspend fun fetchOlderEarningsPage(
        userId: String,
        lastEarningDateMillis: Long,
        minDateMillis: Long? = null,
        pageSize: Long = LEDGER_PAGE_SIZE,
    ): Result<List<Earning>>

    fun observeMaintenanceItems(userId: String): Flow<List<MaintenanceItem>>

    fun observeFinancialGoalState(userId: String): Flow<Pair<FinancialGoal, Boolean>>

    fun observeComplianceDocs(userId: String): Flow<List<ComplianceDoc>>

    suspend fun getComplianceDocPhoto(userId: String, docId: String): Result<String?>

    fun observeDriverSettlements(userId: String): Flow<List<DriverSettlement>>

    fun observeDriverProfileState(userId: String): Flow<Pair<DriverProfile, Boolean>>

    fun observeDvirInspections(userId: String): Flow<List<DvirInspection>>

    suspend fun addTruck(userId: String, truck: Truck): Result<String>

    suspend fun updateTruck(
        userId: String,
        truck: Truck,
        previousName: String? = null,
        linkedBillIds: List<String> = emptyList(),
        linkedMaintenanceIds: List<String> = emptyList(),
        linkedComplianceDocIds: List<String> = emptyList(),
        linkedSettlementIds: List<String> = emptyList(),
        linkedDvirIds: List<String> = emptyList(),
    ): Result<Unit>

    suspend fun updateTruckOdometer(
        userId: String,
        truckId: String,
        odometerMiles: Long,
    ): Result<Unit>

    suspend fun deleteTruck(
        userId: String,
        truckId: String,
        linkedBillIds: List<String> = emptyList(),
        linkedMaintenanceIds: List<String> = emptyList(),
        linkedComplianceDocIds: List<String> = emptyList(),
        linkedSettlementIds: List<String> = emptyList(),
        linkedDvirIds: List<String> = emptyList(),
    ): Result<Unit>

    suspend fun addExpense(
        userId: String,
        expense: Expense,
        currentTruckOdometer: Long? = null,
    ): Result<String>

    suspend fun updateExpense(
        userId: String,
        expense: Expense,
        currentTruckOdometer: Long? = null,
        receiptUpdated: Boolean = true,
    ): Result<Unit>

    suspend fun deleteExpense(userId: String, expenseId: String): Result<Unit>

    suspend fun attachExpenseReceipt(
        userId: String,
        expenseId: String,
        receiptPhotoBase64: String?,
    ): Result<Unit>

    suspend fun addRecurringBill(userId: String, bill: RecurringBill): Result<String>

    suspend fun updateRecurringBill(userId: String, bill: RecurringBill): Result<Unit>

    suspend fun deleteRecurringBill(userId: String, billId: String): Result<Unit>

    suspend fun logBillAsPaid(
        userId: String,
        bill: RecurringBill,
        monthKey: String,
        truckExists: Boolean,
    ): Result<Unit>

    suspend fun addEarning(userId: String, earning: Earning): Result<String>

    suspend fun updateEarning(userId: String, earning: Earning): Result<Unit>

    suspend fun updateEarningStatus(
        userId: String,
        earningId: String,
        status: SettlementStatus,
    ): Result<Unit>

    suspend fun markEarningsPaidBatch(
        userId: String,
        earningIds: List<String>,
    ): Result<Int>

    suspend fun deleteEarning(userId: String, earningId: String): Result<Unit>

    suspend fun addMaintenanceItem(userId: String, item: MaintenanceItem): Result<String>

    suspend fun addMaintenanceItemsBatch(userId: String, items: List<MaintenanceItem>): Result<Int>

    suspend fun updateMaintenanceItem(userId: String, item: MaintenanceItem): Result<Unit>

    suspend fun deleteMaintenanceItem(userId: String, itemId: String): Result<Unit>

    suspend fun completeMaintenanceItem(
        userId: String,
        item: MaintenanceItem,
        serviceDateMillis: Long,
        serviceOdometer: Long?,
        costCents: Long,
        vendor: String?,
        notes: String?,
        logToExpenses: Boolean,
        truckExists: Boolean,
        currentTruckOdometer: Long,
    ): Result<Unit>

    suspend fun saveFinancialGoal(
        userId: String,
        goal: FinancialGoal,
        documentExists: Boolean? = null,
    ): Result<Unit>

    suspend fun updateReserveBalances(
        userId: String,
        currentGoal: FinancialGoal,
        taxSavedCents: Long,
        maintenanceSavedCents: Long,
        emergencySavedCents: Long,
        documentExists: Boolean? = null,
    ): Result<Unit>

    suspend fun addComplianceDoc(
        userId: String,
        doc: ComplianceDoc,
        photoBase64: String? = null,
    ): Result<String>

    suspend fun addComplianceDocsBatch(userId: String, docs: List<ComplianceDoc>): Result<Int>

    suspend fun updateComplianceDoc(
        userId: String,
        doc: ComplianceDoc,
        photoBase64: String? = null,
        photoModified: Boolean = false,
    ): Result<Unit>

    suspend fun attachComplianceDocPhoto(
        userId: String,
        docId: String,
        photoBase64: String?,
    ): Result<Unit>

    suspend fun deleteComplianceDoc(userId: String, docId: String): Result<Unit>

    suspend fun addDriverSettlement(userId: String, settlement: DriverSettlement): Result<String>

    suspend fun updateDriverSettlement(userId: String, settlement: DriverSettlement): Result<Unit>

    suspend fun updateDriverSettlementStatus(
        userId: String,
        settlementId: String,
        status: DriverSettlementStatus,
    ): Result<Unit>

    suspend fun deleteDriverSettlement(userId: String, settlementId: String): Result<Unit>

    suspend fun saveDriverProfile(
        userId: String,
        profile: DriverProfile,
        documentExists: Boolean? = null,
    ): Result<Unit>

    suspend fun addDvirInspection(
        userId: String,
        inspection: DvirInspection,
        currentTruckOdometer: Long? = null,
    ): Result<String>

    suspend fun updateDvirInspection(userId: String, inspection: DvirInspection): Result<Unit>

    suspend fun markDvirDefectsCorrected(
        userId: String,
        inspectionId: String,
        correctiveActionNotes: String,
        mechanicSignOff: String,
    ): Result<Unit>

    suspend fun deleteDvirInspection(userId: String, inspectionId: String): Result<Unit>
}
