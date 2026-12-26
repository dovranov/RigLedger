package com.example.data

import com.google.firebase.Timestamp
import java.util.Calendar
import java.util.Date
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

const val DEMO_USER_ID = "demo_guest_user"
const val DEMO_DISPLAY_NAME = "Demo Driver"
const val DEMO_EMAIL_SUBTITLE = "Demo Mode · Sample fleet (local only)"

/**
 * Fully interactive, 100% local in-memory [FleetDataSource] for Guest / Demo Mode.
 *
 * Pre-seeded with realistic owner-operator trucking data (trucks, IFTA fuel fill-ups,
 * broker loads, recurring bills, PM/DOT alerts, cab-card compliance vault, DVIR logs,
 * weekly driver settlements, profit/tax reserves, and a driver profile) so prospective
 * users can explore and test every core Truck Ledger feature immediately without
 * signing in or touching Firestore.
 */
class DemoFleetRepository(
    nowMillis: Long = System.currentTimeMillis(),
) : FleetDataSource {

    private val seed = buildDemoSeed(nowMillis)

    private val trucksFlow = MutableStateFlow(seed.trucks)
    private val expensesFlow = MutableStateFlow(seed.expenses)
    private val recurringBillsFlow = MutableStateFlow(seed.recurringBills)
    private val earningsFlow = MutableStateFlow(seed.earnings)
    private val maintenanceFlow = MutableStateFlow(seed.maintenanceItems)
    private val financialGoalFlow = MutableStateFlow(seed.financialGoal to true)
    private val complianceDocsFlow = MutableStateFlow(seed.complianceDocs)
    private val driverSettlementsFlow = MutableStateFlow(seed.driverSettlements)
    private val driverProfileFlow = MutableStateFlow(seed.driverProfile to true)
    private val dvirInspectionsFlow = MutableStateFlow(seed.dvirInspections)

    private val expenseReceipts = mutableMapOf<String, String>()
    private val complianceDocPhotos = mutableMapOf<String, String>()

    private fun nextId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(12)}"

    private fun nowTimestamp(): Timestamp = Timestamp(Date())

    // --- OBSERVATION FLOWS ---

    override fun observeTrucks(userId: String): Flow<List<Truck>> = trucksFlow

    override fun observeExpenses(
        userId: String,
        minDateMillis: Long?,
        limit: Long,
    ): Flow<List<Expense>> = expensesFlow.map { all ->
        all.asSequence()
            .filter { minDateMillis == null || it.expenseDateMillis >= minDateMillis }
            .sortedByDescending { it.expenseDateMillis }
            .take(limit.toInt().coerceAtLeast(1))
            .toList()
    }

    override suspend fun fetchOlderExpensesPage(
        userId: String,
        lastExpenseDateMillis: Long,
        minDateMillis: Long?,
        pageSize: Long,
    ): Result<List<Expense>> = Result.success(
        expensesFlow.value
            .asSequence()
            .filter { it.expenseDateMillis < lastExpenseDateMillis }
            .filter { minDateMillis == null || it.expenseDateMillis >= minDateMillis }
            .sortedByDescending { it.expenseDateMillis }
            .take(pageSize.toInt().coerceAtLeast(1))
            .toList()
    )

    override suspend fun getExpenseReceipt(userId: String, expenseId: String): Result<String?> =
        Result.success(expenseReceipts[expenseId])

    override fun observeRecurringBills(userId: String): Flow<List<RecurringBill>> =
        recurringBillsFlow.map { list -> list.sortedBy { it.dueDayOfMonth } }

    override fun observeEarnings(
        userId: String,
        minDateMillis: Long?,
        limit: Long,
    ): Flow<List<Earning>> = earningsFlow.map { all ->
        all.asSequence()
            .filter { minDateMillis == null || it.earningDateMillis >= minDateMillis }
            .sortedByDescending { it.earningDateMillis }
            .take(limit.toInt().coerceAtLeast(1))
            .toList()
    }

    override suspend fun fetchOlderEarningsPage(
        userId: String,
        lastEarningDateMillis: Long,
        minDateMillis: Long?,
        pageSize: Long,
    ): Result<List<Earning>> = Result.success(
        earningsFlow.value
            .asSequence()
            .filter { it.earningDateMillis < lastEarningDateMillis }
            .filter { minDateMillis == null || it.earningDateMillis >= minDateMillis }
            .sortedByDescending { it.earningDateMillis }
            .take(pageSize.toInt().coerceAtLeast(1))
            .toList()
    )

    override fun observeMaintenanceItems(userId: String): Flow<List<MaintenanceItem>> =
        maintenanceFlow

    override fun observeFinancialGoalState(userId: String): Flow<Pair<FinancialGoal, Boolean>> =
        financialGoalFlow

    override fun observeComplianceDocs(userId: String): Flow<List<ComplianceDoc>> =
        complianceDocsFlow

    override suspend fun getComplianceDocPhoto(userId: String, docId: String): Result<String?> =
        Result.success(complianceDocPhotos[docId])

    override fun observeDriverSettlements(userId: String): Flow<List<DriverSettlement>> =
        driverSettlementsFlow.map { list -> list.sortedByDescending { it.payPeriodEndMillis } }

    override fun observeDriverProfileState(userId: String): Flow<Pair<DriverProfile, Boolean>> =
        driverProfileFlow

    override fun observeDvirInspections(userId: String): Flow<List<DvirInspection>> =
        dvirInspectionsFlow.map { list -> list.sortedByDescending { it.inspectionDateMillis } }

    // --- TRUCKS ---

    override suspend fun addTruck(userId: String, truck: Truck): Result<String> {
        val id = truck.id.ifBlank { nextId("demo_truck") }
        val ts = nowTimestamp()
        val saved = truck.copy(
            id = id,
            userId = DEMO_USER_ID,
            name = truck.name.trim(),
            createdAt = truck.createdAt ?: ts,
            updatedAt = ts,
        )
        trucksFlow.update { it + saved }
        return Result.success(id)
    }

    override suspend fun updateTruck(
        userId: String,
        truck: Truck,
        previousName: String?,
        linkedBillIds: List<String>,
        linkedMaintenanceIds: List<String>,
        linkedComplianceDocIds: List<String>,
        linkedSettlementIds: List<String>,
        linkedDvirIds: List<String>,
    ): Result<Unit> {
        val ts = nowTimestamp()
        val trimmedName = truck.name.trim()
        trucksFlow.update { list ->
            list.map { existing ->
                if (existing.id == truck.id) {
                    truck.copy(
                        userId = DEMO_USER_ID,
                        name = trimmedName,
                        createdAt = existing.createdAt,
                        updatedAt = ts,
                    )
                } else {
                    existing
                }
            }
        }
        if (previousName != null && previousName != trimmedName) {
            expensesFlow.update { list ->
                list.map { if (it.truckId == truck.id) it.copy(truckName = trimmedName) else it }
            }
            earningsFlow.update { list ->
                list.map { if (it.truckId == truck.id) it.copy(truckName = trimmedName) else it }
            }
            recurringBillsFlow.update { list ->
                list.map { if (it.truckId == truck.id) it.copy(truckName = trimmedName) else it }
            }
            maintenanceFlow.update { list ->
                list.map { if (it.truckId == truck.id) it.copy(truckName = trimmedName) else it }
            }
            complianceDocsFlow.update { list ->
                list.map { if (it.truckId == truck.id) it.copy(truckName = trimmedName) else it }
            }
            driverSettlementsFlow.update { list ->
                list.map { if (it.truckId == truck.id) it.copy(truckName = trimmedName) else it }
            }
            dvirInspectionsFlow.update { list ->
                list.map { if (it.truckId == truck.id) it.copy(truckName = trimmedName) else it }
            }
        }
        return Result.success(Unit)
    }

    override suspend fun updateTruckOdometer(
        userId: String,
        truckId: String,
        odometerMiles: Long,
    ): Result<Unit> {
        val ts = nowTimestamp()
        trucksFlow.update { list ->
            list.map { truck ->
                if (truck.id == truckId) {
                    truck.copy(odometerMiles = odometerMiles.coerceAtLeast(0L), updatedAt = ts)
                } else {
                    truck
                }
            }
        }
        return Result.success(Unit)
    }

    override suspend fun deleteTruck(
        userId: String,
        truckId: String,
        linkedBillIds: List<String>,
        linkedMaintenanceIds: List<String>,
        linkedComplianceDocIds: List<String>,
        linkedSettlementIds: List<String>,
        linkedDvirIds: List<String>,
    ): Result<Unit> {
        trucksFlow.update { list -> list.filterNot { it.id == truckId } }
        recurringBillsFlow.update { list ->
            list.map { bill ->
                if (bill.truckId == truckId || bill.id in linkedBillIds) {
                    bill.copy(truckId = FLEET_GENERAL_TRUCK_ID, truckName = FLEET_GENERAL_TRUCK_NAME)
                } else {
                    bill
                }
            }
        }
        maintenanceFlow.update { list ->
            list.map { item ->
                if (item.truckId == truckId || item.id in linkedMaintenanceIds) {
                    item.copy(truckId = FLEET_GENERAL_TRUCK_ID, truckName = FLEET_GENERAL_TRUCK_NAME)
                } else {
                    item
                }
            }
        }
        complianceDocsFlow.update { list ->
            list.map { doc ->
                if (doc.truckId == truckId || doc.id in linkedComplianceDocIds) {
                    doc.copy(truckId = FLEET_GENERAL_TRUCK_ID, truckName = FLEET_GENERAL_TRUCK_NAME)
                } else {
                    doc
                }
            }
        }
        driverSettlementsFlow.update { list ->
            list.map { settlement ->
                if (settlement.truckId == truckId || settlement.id in linkedSettlementIds) {
                    settlement.copy(
                        truckId = FLEET_GENERAL_TRUCK_ID,
                        truckName = FLEET_GENERAL_TRUCK_NAME,
                    )
                } else {
                    settlement
                }
            }
        }
        dvirInspectionsFlow.update { list ->
            list.map { dvir ->
                if (dvir.truckId == truckId || dvir.id in linkedDvirIds) {
                    dvir.copy(truckId = FLEET_GENERAL_TRUCK_ID, truckName = FLEET_GENERAL_TRUCK_NAME)
                } else {
                    dvir
                }
            }
        }
        return Result.success(Unit)
    }

    // --- EXPENSES ---

    private fun advanceTruckOdometerIfHigher(truckId: String, candidateOdometer: Long?) {
        val candidate = candidateOdometer ?: return
        if (candidate <= 0L || truckId == FLEET_GENERAL_TRUCK_ID) return
        val ts = nowTimestamp()
        trucksFlow.update { list ->
            list.map { truck ->
                if (truck.id == truckId && candidate > truck.odometerMiles) {
                    truck.copy(odometerMiles = candidate, updatedAt = ts)
                } else {
                    truck
                }
            }
        }
    }

    override suspend fun addExpense(
        userId: String,
        expense: Expense,
        currentTruckOdometer: Long?,
    ): Result<String> {
        val id = expense.id.ifBlank { nextId("demo_exp") }
        val ts = nowTimestamp()
        val receipt = expense.receiptPhotoBase64?.takeIf { it.isNotBlank() }
        if (receipt != null) {
            expenseReceipts[id] = receipt
        }
        val saved = expense.copy(
            id = id,
            userId = DEMO_USER_ID,
            title = expense.title.trim(),
            hasReceipt = expense.hasReceipt || receipt != null,
            receiptPhotoBase64 = null,
            createdAt = expense.createdAt ?: ts,
            updatedAt = ts,
        )
        expensesFlow.update { listOf(saved) + it }
        advanceTruckOdometerIfHigher(saved.truckId, saved.odometerMiles)
        return Result.success(id)
    }

    override suspend fun updateExpense(
        userId: String,
        expense: Expense,
        currentTruckOdometer: Long?,
        receiptUpdated: Boolean,
    ): Result<Unit> {
        val ts = nowTimestamp()
        val hasReceiptFlag = if (receiptUpdated) {
            val receipt = expense.receiptPhotoBase64?.takeIf { it.isNotBlank() }
            if (receipt != null) {
                expenseReceipts[expense.id] = receipt
                true
            } else {
                expenseReceipts.remove(expense.id)
                false
            }
        } else {
            expense.hasReceipt || expenseReceipts.containsKey(expense.id)
        }
        expensesFlow.update { list ->
            list.map { existing ->
                if (existing.id == expense.id) {
                    expense.copy(
                        userId = DEMO_USER_ID,
                        title = expense.title.trim(),
                        hasReceipt = hasReceiptFlag,
                        receiptPhotoBase64 = null,
                        createdAt = existing.createdAt,
                        updatedAt = ts,
                    )
                } else {
                    existing
                }
            }
        }
        advanceTruckOdometerIfHigher(expense.truckId, expense.odometerMiles)
        return Result.success(Unit)
    }

    override suspend fun deleteExpense(userId: String, expenseId: String): Result<Unit> {
        expenseReceipts.remove(expenseId)
        expensesFlow.update { list -> list.filterNot { it.id == expenseId } }
        return Result.success(Unit)
    }

    override suspend fun attachExpenseReceipt(
        userId: String,
        expenseId: String,
        receiptPhotoBase64: String?,
    ): Result<Unit> {
        val cleaned = receiptPhotoBase64?.takeIf { it.isNotBlank() }
        if (cleaned != null) {
            expenseReceipts[expenseId] = cleaned
        } else {
            expenseReceipts.remove(expenseId)
        }
        val ts = nowTimestamp()
        expensesFlow.update { list ->
            list.map { existing ->
                if (existing.id == expenseId) {
                    existing.copy(hasReceipt = cleaned != null, updatedAt = ts)
                } else {
                    existing
                }
            }
        }
        return Result.success(Unit)
    }

    // --- RECURRING BILLS ---

    override suspend fun addRecurringBill(userId: String, bill: RecurringBill): Result<String> {
        val id = bill.id.ifBlank { nextId("demo_bill") }
        val ts = nowTimestamp()
        val saved = bill.copy(
            id = id,
            userId = DEMO_USER_ID,
            title = bill.title.trim(),
            createdAt = bill.createdAt ?: ts,
            updatedAt = ts,
        )
        recurringBillsFlow.update { it + saved }
        return Result.success(id)
    }

    override suspend fun updateRecurringBill(userId: String, bill: RecurringBill): Result<Unit> {
        val ts = nowTimestamp()
        recurringBillsFlow.update { list ->
            list.map { existing ->
                if (existing.id == bill.id) {
                    bill.copy(
                        userId = DEMO_USER_ID,
                        title = bill.title.trim(),
                        createdAt = existing.createdAt,
                        updatedAt = ts,
                    )
                } else {
                    existing
                }
            }
        }
        return Result.success(Unit)
    }

    override suspend fun deleteRecurringBill(userId: String, billId: String): Result<Unit> {
        recurringBillsFlow.update { list -> list.filterNot { it.id == billId } }
        return Result.success(Unit)
    }

    override suspend fun logBillAsPaid(
        userId: String,
        bill: RecurringBill,
        monthKey: String,
        truckExists: Boolean,
    ): Result<Unit> {
        val ts = nowTimestamp()
        val resolvedTruckId = if (truckExists) bill.truckId else FLEET_GENERAL_TRUCK_ID
        val resolvedTruckName = if (truckExists) bill.truckName else FLEET_GENERAL_TRUCK_NAME
        recurringBillsFlow.update { list ->
            list.map { existing ->
                if (existing.id == bill.id) {
                    existing.copy(
                        truckId = resolvedTruckId,
                        truckName = resolvedTruckName,
                        lastPaidMonthKey = monthKey,
                        updatedAt = ts,
                    )
                } else {
                    existing
                }
            }
        }
        val loggedExpense = Expense(
            id = nextId("demo_bill_exp"),
            userId = DEMO_USER_ID,
            truckId = resolvedTruckId,
            truckName = resolvedTruckName,
            category = bill.category,
            title = bill.title,
            amountCents = bill.amountCents,
            expenseDateMillis = System.currentTimeMillis(),
            vendor = bill.vendor,
            notes = "Recurring bill logged for $monthKey",
            paymentMethod = PaymentMethod.BANK_ACH.name,
            recurring = true,
            taxDeductible = true,
            createdAt = ts,
            updatedAt = ts,
        )
        expensesFlow.update { listOf(loggedExpense) + it }
        return Result.success(Unit)
    }

    // --- EARNINGS ---

    override suspend fun addEarning(userId: String, earning: Earning): Result<String> {
        val id = earning.id.ifBlank { nextId("demo_earn") }
        val ts = nowTimestamp()
        val saved = earning.copy(
            id = id,
            userId = DEMO_USER_ID,
            title = earning.title.trim(),
            createdAt = earning.createdAt ?: ts,
            updatedAt = ts,
        )
        earningsFlow.update { listOf(saved) + it }
        return Result.success(id)
    }

    override suspend fun updateEarning(userId: String, earning: Earning): Result<Unit> {
        val ts = nowTimestamp()
        earningsFlow.update { list ->
            list.map { existing ->
                if (existing.id == earning.id) {
                    earning.copy(
                        userId = DEMO_USER_ID,
                        title = earning.title.trim(),
                        createdAt = existing.createdAt,
                        updatedAt = ts,
                    )
                } else {
                    existing
                }
            }
        }
        return Result.success(Unit)
    }

    override suspend fun updateEarningStatus(
        userId: String,
        earningId: String,
        status: SettlementStatus,
    ): Result<Unit> {
        val ts = nowTimestamp()
        earningsFlow.update { list ->
            list.map { existing ->
                if (existing.id == earningId) {
                    existing.copy(status = status.name, updatedAt = ts)
                } else {
                    existing
                }
            }
        }
        return Result.success(Unit)
    }

    override suspend fun markEarningsPaidBatch(
        userId: String,
        earningIds: List<String>,
    ): Result<Int> {
        val idSet = earningIds.toSet()
        val ts = nowTimestamp()
        var updatedCount = 0
        earningsFlow.update { list ->
            list.map { existing ->
                if (existing.id in idSet) {
                    updatedCount++
                    existing.copy(status = SettlementStatus.PAID.name, updatedAt = ts)
                } else {
                    existing
                }
            }
        }
        return Result.success(updatedCount)
    }

    override suspend fun deleteEarning(userId: String, earningId: String): Result<Unit> {
        earningsFlow.update { list -> list.filterNot { it.id == earningId } }
        return Result.success(Unit)
    }

    // --- MAINTENANCE ---

    override suspend fun addMaintenanceItem(userId: String, item: MaintenanceItem): Result<String> {
        val id = item.id.ifBlank { nextId("demo_pm") }
        val ts = nowTimestamp()
        val saved = item.copy(
            id = id,
            userId = DEMO_USER_ID,
            title = item.title.trim(),
            createdAt = item.createdAt ?: ts,
            updatedAt = ts,
        )
        maintenanceFlow.update { it + saved }
        return Result.success(id)
    }

    override suspend fun addMaintenanceItemsBatch(
        userId: String,
        items: List<MaintenanceItem>,
    ): Result<Int> {
        val ts = nowTimestamp()
        val saved = items.map { item ->
            item.copy(
                id = item.id.ifBlank { nextId("demo_pm") },
                userId = DEMO_USER_ID,
                title = item.title.trim(),
                createdAt = item.createdAt ?: ts,
                updatedAt = ts,
            )
        }
        maintenanceFlow.update { it + saved }
        return Result.success(saved.size)
    }

    override suspend fun updateMaintenanceItem(
        userId: String,
        item: MaintenanceItem,
    ): Result<Unit> {
        val ts = nowTimestamp()
        maintenanceFlow.update { list ->
            list.map { existing ->
                if (existing.id == item.id) {
                    item.copy(
                        userId = DEMO_USER_ID,
                        title = item.title.trim(),
                        createdAt = existing.createdAt,
                        updatedAt = ts,
                    )
                } else {
                    existing
                }
            }
        }
        return Result.success(Unit)
    }

    override suspend fun deleteMaintenanceItem(userId: String, itemId: String): Result<Unit> {
        maintenanceFlow.update { list -> list.filterNot { it.id == itemId } }
        return Result.success(Unit)
    }

    override suspend fun completeMaintenanceItem(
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
    ): Result<Unit> {
        val ts = nowTimestamp()
        val resolvedTruckId = if (truckExists) item.truckId else FLEET_GENERAL_TRUCK_ID
        val resolvedTruckName = if (truckExists) item.truckName else FLEET_GENERAL_TRUCK_NAME
        val nextOdometer = if (item.tracksMileage && serviceOdometer != null && item.intervalMiles != null) {
            serviceOdometer + item.intervalMiles
        } else {
            item.nextDueOdometer
        }
        val nextDateMillis = if (item.tracksDate && item.intervalMonths != null) {
            Calendar.getInstance().apply {
                timeInMillis = serviceDateMillis
                add(Calendar.MONTH, item.intervalMonths.toInt())
            }.timeInMillis
        } else {
            item.nextDueDateMillis
        }

        maintenanceFlow.update { list ->
            list.map { existing ->
                if (existing.id == item.id) {
                    existing.copy(
                        truckId = resolvedTruckId,
                        truckName = resolvedTruckName,
                        lastServiceDateMillis = serviceDateMillis,
                        nextDueDateMillis = nextDateMillis,
                        lastServiceOdometer = serviceOdometer ?: existing.lastServiceOdometer,
                        nextDueOdometer = nextOdometer,
                        vendor = vendor?.takeIf { it.isNotBlank() } ?: existing.vendor,
                        notes = notes?.takeIf { it.isNotBlank() } ?: existing.notes,
                        updatedAt = ts,
                    )
                } else {
                    existing
                }
            }
        }

        if (truckExists && serviceOdometer != null && serviceOdometer > currentTruckOdometer) {
            advanceTruckOdometerIfHigher(resolvedTruckId, serviceOdometer)
        }

        if (logToExpenses && costCents > 0L) {
            val expense = Expense(
                id = nextId("demo_pm_exp"),
                userId = DEMO_USER_ID,
                truckId = resolvedTruckId,
                truckName = resolvedTruckName,
                category = item.expenseCategory,
                title = item.title,
                amountCents = costCents,
                expenseDateMillis = serviceDateMillis,
                vendor = vendor?.takeIf { it.isNotBlank() } ?: item.vendor,
                notes = notes?.takeIf { it.isNotBlank() } ?: "Completed PM/DOT service",
                paymentMethod = PaymentMethod.CREDIT_CARD.name,
                taxDeductible = true,
                odometerMiles = serviceOdometer,
                createdAt = ts,
                updatedAt = ts,
            )
            expensesFlow.update { listOf(expense) + it }
        }
        return Result.success(Unit)
    }

    // --- FINANCIAL GOALS & RESERVES ---

    override suspend fun saveFinancialGoal(
        userId: String,
        goal: FinancialGoal,
        documentExists: Boolean?,
    ): Result<Unit> {
        val ts = nowTimestamp()
        financialGoalFlow.value = goal.copy(
            id = DEFAULT_FINANCIAL_GOAL_DOC_ID,
            userId = DEMO_USER_ID,
            createdAt = financialGoalFlow.value.first.createdAt ?: ts,
            updatedAt = ts,
        ) to true
        return Result.success(Unit)
    }

    override suspend fun updateReserveBalances(
        userId: String,
        currentGoal: FinancialGoal,
        taxSavedCents: Long,
        maintenanceSavedCents: Long,
        emergencySavedCents: Long,
        documentExists: Boolean?,
    ): Result<Unit> {
        val ts = nowTimestamp()
        financialGoalFlow.value = currentGoal.copy(
            id = DEFAULT_FINANCIAL_GOAL_DOC_ID,
            userId = DEMO_USER_ID,
            taxSavedCents = taxSavedCents.coerceAtLeast(0L),
            maintenanceSavedCents = maintenanceSavedCents.coerceAtLeast(0L),
            emergencySavedCents = emergencySavedCents.coerceAtLeast(0L),
            updatedAt = ts,
        ) to true
        return Result.success(Unit)
    }

    // --- COMPLIANCE VAULT ---

    override suspend fun addComplianceDoc(
        userId: String,
        doc: ComplianceDoc,
        photoBase64: String?,
    ): Result<String> {
        val id = doc.id.ifBlank { nextId("demo_doc") }
        val ts = nowTimestamp()
        val photo = photoBase64?.takeIf { it.isNotBlank() }
        if (photo != null) {
            complianceDocPhotos[id] = photo
        }
        val saved = doc.copy(
            id = id,
            userId = DEMO_USER_ID,
            title = doc.title.trim(),
            hasPhoto = doc.hasPhoto || photo != null,
            createdAt = doc.createdAt ?: ts,
            updatedAt = ts,
        )
        complianceDocsFlow.update { it + saved }
        return Result.success(id)
    }

    override suspend fun addComplianceDocsBatch(
        userId: String,
        docs: List<ComplianceDoc>,
    ): Result<Int> {
        val ts = nowTimestamp()
        val saved = docs.map { doc ->
            doc.copy(
                id = doc.id.ifBlank { nextId("demo_doc") },
                userId = DEMO_USER_ID,
                title = doc.title.trim(),
                createdAt = doc.createdAt ?: ts,
                updatedAt = ts,
            )
        }
        complianceDocsFlow.update { it + saved }
        return Result.success(saved.size)
    }

    override suspend fun updateComplianceDoc(
        userId: String,
        doc: ComplianceDoc,
        photoBase64: String?,
        photoModified: Boolean,
    ): Result<Unit> {
        val ts = nowTimestamp()
        val hasPhotoFlag = if (photoModified) {
            val cleaned = photoBase64?.takeIf { it.isNotBlank() }
            if (cleaned != null) {
                complianceDocPhotos[doc.id] = cleaned
                true
            } else {
                complianceDocPhotos.remove(doc.id)
                false
            }
        } else {
            doc.hasPhoto || complianceDocPhotos.containsKey(doc.id)
        }
        complianceDocsFlow.update { list ->
            list.map { existing ->
                if (existing.id == doc.id) {
                    doc.copy(
                        userId = DEMO_USER_ID,
                        title = doc.title.trim(),
                        hasPhoto = hasPhotoFlag,
                        createdAt = existing.createdAt,
                        updatedAt = ts,
                    )
                } else {
                    existing
                }
            }
        }
        return Result.success(Unit)
    }

    override suspend fun attachComplianceDocPhoto(
        userId: String,
        docId: String,
        photoBase64: String?,
    ): Result<Unit> {
        val cleaned = photoBase64?.takeIf { it.isNotBlank() }
        if (cleaned != null) {
            complianceDocPhotos[docId] = cleaned
        } else {
            complianceDocPhotos.remove(docId)
        }
        val ts = nowTimestamp()
        complianceDocsFlow.update { list ->
            list.map { existing ->
                if (existing.id == docId) {
                    existing.copy(hasPhoto = cleaned != null, updatedAt = ts)
                } else {
                    existing
                }
            }
        }
        return Result.success(Unit)
    }

    override suspend fun deleteComplianceDoc(userId: String, docId: String): Result<Unit> {
        complianceDocPhotos.remove(docId)
        complianceDocsFlow.update { list -> list.filterNot { it.id == docId } }
        return Result.success(Unit)
    }

    // --- DRIVER SETTLEMENTS ---

    override suspend fun addDriverSettlement(
        userId: String,
        settlement: DriverSettlement,
    ): Result<String> {
        val id = settlement.id.ifBlank { nextId("demo_stl") }
        val ts = nowTimestamp()
        val saved = settlement.copy(
            id = id,
            userId = DEMO_USER_ID,
            driverName = settlement.driverName.trim(),
            createdAt = settlement.createdAt ?: ts,
            updatedAt = ts,
        )
        driverSettlementsFlow.update { listOf(saved) + it }
        return Result.success(id)
    }

    override suspend fun updateDriverSettlement(
        userId: String,
        settlement: DriverSettlement,
    ): Result<Unit> {
        val ts = nowTimestamp()
        driverSettlementsFlow.update { list ->
            list.map { existing ->
                if (existing.id == settlement.id) {
                    settlement.copy(
                        userId = DEMO_USER_ID,
                        driverName = settlement.driverName.trim(),
                        createdAt = existing.createdAt,
                        updatedAt = ts,
                    )
                } else {
                    existing
                }
            }
        }
        return Result.success(Unit)
    }

    override suspend fun updateDriverSettlementStatus(
        userId: String,
        settlementId: String,
        status: DriverSettlementStatus,
    ): Result<Unit> {
        val ts = nowTimestamp()
        driverSettlementsFlow.update { list ->
            list.map { existing ->
                if (existing.id == settlementId) {
                    existing.copy(status = status.name, updatedAt = ts)
                } else {
                    existing
                }
            }
        }
        return Result.success(Unit)
    }

    override suspend fun deleteDriverSettlement(
        userId: String,
        settlementId: String,
    ): Result<Unit> {
        driverSettlementsFlow.update { list -> list.filterNot { it.id == settlementId } }
        return Result.success(Unit)
    }

    // --- DRIVER PROFILE ---

    override suspend fun saveDriverProfile(
        userId: String,
        profile: DriverProfile,
        documentExists: Boolean?,
    ): Result<Unit> {
        val ts = nowTimestamp()
        driverProfileFlow.value = profile.copy(
            id = DEFAULT_DRIVER_PROFILE_DOC_ID,
            userId = DEMO_USER_ID,
            fullName = profile.fullName.trim(),
            createdAt = driverProfileFlow.value.first.createdAt ?: ts,
            updatedAt = ts,
        ) to true
        return Result.success(Unit)
    }

    // --- DVIR INSPECTIONS ---

    override suspend fun addDvirInspection(
        userId: String,
        inspection: DvirInspection,
        currentTruckOdometer: Long?,
    ): Result<String> {
        val id = inspection.id.ifBlank { nextId("demo_dvir") }
        val ts = nowTimestamp()
        val saved = inspection.copy(
            id = id,
            userId = DEMO_USER_ID,
            driverName = inspection.driverName.trim(),
            createdAt = inspection.createdAt ?: ts,
            updatedAt = ts,
        )
        dvirInspectionsFlow.update { listOf(saved) + it }
        advanceTruckOdometerIfHigher(saved.truckId, saved.odometerMiles)
        return Result.success(id)
    }

    override suspend fun updateDvirInspection(
        userId: String,
        inspection: DvirInspection,
    ): Result<Unit> {
        val ts = nowTimestamp()
        dvirInspectionsFlow.update { list ->
            list.map { existing ->
                if (existing.id == inspection.id) {
                    inspection.copy(
                        userId = DEMO_USER_ID,
                        driverName = inspection.driverName.trim(),
                        createdAt = existing.createdAt,
                        updatedAt = ts,
                    )
                } else {
                    existing
                }
            }
        }
        advanceTruckOdometerIfHigher(inspection.truckId, inspection.odometerMiles)
        return Result.success(Unit)
    }

    override suspend fun markDvirDefectsCorrected(
        userId: String,
        inspectionId: String,
        correctiveActionNotes: String,
        mechanicSignOff: String,
    ): Result<Unit> {
        val ts = nowTimestamp()
        dvirInspectionsFlow.update { list ->
            list.map { existing ->
                if (existing.id == inspectionId) {
                    existing.copy(
                        status = DvirStatus.DEFECTS_CORRECTED.name,
                        correctiveActionNotes = correctiveActionNotes.trim().ifBlank { null },
                        mechanicSignOff = mechanicSignOff.trim().ifBlank { null },
                        updatedAt = ts,
                    )
                } else {
                    existing
                }
            }
        }
        return Result.success(Unit)
    }

    override suspend fun deleteDvirInspection(
        userId: String,
        inspectionId: String,
    ): Result<Unit> {
        dvirInspectionsFlow.update { list -> list.filterNot { it.id == inspectionId } }
        return Result.success(Unit)
    }
}

private data class DemoSeedData(
    val trucks: List<Truck>,
    val expenses: List<Expense>,
    val recurringBills: List<RecurringBill>,
    val earnings: List<Earning>,
    val maintenanceItems: List<MaintenanceItem>,
    val financialGoal: FinancialGoal,
    val complianceDocs: List<ComplianceDoc>,
    val driverSettlements: List<DriverSettlement>,
    val driverProfile: DriverProfile,
    val dvirInspections: List<DvirInspection>,
)

private fun buildDemoSeed(nowMillis: Long): DemoSeedData {
    val dayMs = TimeUnit.DAYS.toMillis(1L)
    val hourMs = TimeUnit.HOURS.toMillis(1L)
    val currentMonth = monthKeyFromMillis(nowMillis)
    val ts = Timestamp(Date(nowMillis))

    // Keep recent sample entries inside the active calendar month so Overview KPIs shine immediately.
    val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
    fun thisMonthDaysAgo(daysBack: Int): Long {
        val clamped = daysBack.coerceAtMost((dayOfMonth - 1).coerceAtLeast(0))
        return nowMillis - (clamped * dayMs) - (2L * hourMs)
    }

    val truck1Id = "demo_truck_101"
    val truck1Name = "Unit 101 · Cascadia"
    val truck2Id = "demo_truck_204"
    val truck2Name = "Unit 204 · Kenworth T680"

    val trucks = listOf(
        Truck(
            id = truck1Id,
            userId = DEMO_USER_ID,
            name = truck1Name,
            make = "Freightliner",
            model = "Cascadia 126",
            year = 2022L,
            unitNumber = "101",
            plateNumber = "TX-94821K",
            vin = "3AKJHHDR8NS demo1",
            odometerMiles = 318_420L,
            monthlyPaymentCents = 245_000L,
            monthlyInsuranceCents = 118_500L,
            fuelTankGallons = 240.0,
            createdAt = ts,
            updatedAt = ts,
        ),
        Truck(
            id = truck2Id,
            userId = DEMO_USER_ID,
            name = truck2Name,
            make = "Kenworth",
            model = "T680 Next Gen",
            year = 2023L,
            unitNumber = "204",
            plateNumber = "TX-71045P",
            vin = "1XKYDP9X4PJ demo2",
            odometerMiles = 194_680L,
            monthlyPaymentCents = 268_000L,
            monthlyInsuranceCents = 122_000L,
            fuelTankGallons = 220.0,
            createdAt = ts,
            updatedAt = ts,
        ),
    )

    val expenses = listOf(
        Expense(
            id = "demo_exp_1",
            userId = DEMO_USER_ID,
            truckId = truck1Id,
            truckName = truck1Name,
            category = ExpenseCategory.FUEL.name,
            title = "Diesel + DEF Fill-Up",
            amountCents = 58_420L,
            expenseDateMillis = thisMonthDaysAgo(1),
            vendor = "Love's Travel Stop #412",
            notes = "152 gal ultra-low sulfur diesel + 8 gal DEF",
            paymentMethod = PaymentMethod.FUEL_CARD.name,
            taxDeductible = true,
            gallons = 152.0,
            odometerMiles = 318_420L,
            stateCode = "TX",
            fuelCardProgram = "Love's",
            createdAt = ts,
            updatedAt = ts,
        ),
        Expense(
            id = "demo_exp_2",
            userId = DEMO_USER_ID,
            truckId = truck1Id,
            truckName = truck1Name,
            category = ExpenseCategory.FUEL.name,
            title = "I-40 Diesel Refuel",
            amountCents = 53_190L,
            expenseDateMillis = thisMonthDaysAgo(4),
            vendor = "Pilot Flying J #298",
            notes = "Fleet discount -$0.38/gal applied",
            paymentMethod = PaymentMethod.FUEL_CARD.name,
            taxDeductible = true,
            gallons = 141.5,
            odometerMiles = 317_380L,
            stateCode = "OK",
            fuelCardProgram = "Pilot Flying J",
            createdAt = ts,
            updatedAt = ts,
        ),
        Expense(
            id = "demo_exp_3",
            userId = DEMO_USER_ID,
            truckId = truck2Id,
            truckName = truck2Name,
            category = ExpenseCategory.FUEL.name,
            title = "Midwest Diesel Fill",
            amountCents = 49_860L,
            expenseDateMillis = thisMonthDaysAgo(2),
            vendor = "TA Travel Center",
            notes = "131 gal diesel · I-70 corridor",
            paymentMethod = PaymentMethod.FUEL_CARD.name,
            taxDeductible = true,
            gallons = 131.0,
            odometerMiles = 194_680L,
            stateCode = "MO",
            fuelCardProgram = "TA / Petro",
            createdAt = ts,
            updatedAt = ts,
        ),
        Expense(
            id = "demo_exp_4",
            userId = DEMO_USER_ID,
            truckId = truck1Id,
            truckName = truck1Name,
            category = ExpenseCategory.MONTHLY_PAYMENT.name,
            title = "Cascadia Tractor Note",
            amountCents = 245_000L,
            expenseDateMillis = thisMonthDaysAgo(6),
            vendor = "Daimler Truck Financial",
            notes = "Monthly tractor payment",
            paymentMethod = PaymentMethod.BANK_ACH.name,
            recurring = true,
            taxDeductible = true,
            createdAt = ts,
            updatedAt = ts,
        ),
        Expense(
            id = "demo_exp_5",
            userId = DEMO_USER_ID,
            truckId = FLEET_GENERAL_TRUCK_ID,
            truckName = FLEET_GENERAL_TRUCK_NAME,
            category = ExpenseCategory.INSURANCE.name,
            title = "Primary Liability & Cargo",
            amountCents = 118_500L,
            expenseDateMillis = thisMonthDaysAgo(5),
            vendor = "Progressive Commercial",
            notes = "$1M liability + $100k cargo policy",
            paymentMethod = PaymentMethod.BANK_ACH.name,
            recurring = true,
            taxDeductible = true,
            createdAt = ts,
            updatedAt = ts,
        ),
        Expense(
            id = "demo_exp_6",
            userId = DEMO_USER_ID,
            truckId = truck1Id,
            truckName = truck1Name,
            category = ExpenseCategory.MAINTENANCE.name,
            title = "PM Service & Grease",
            amountCents = 46_500L,
            expenseDateMillis = thisMonthDaysAgo(7),
            vendor = "Speedco Truck Lube",
            notes = "Full synthetic oil, fuel filters & chassis lube",
            paymentMethod = PaymentMethod.CREDIT_CARD.name,
            taxDeductible = true,
            odometerMiles = 316_900L,
            createdAt = ts,
            updatedAt = ts,
        ),
        Expense(
            id = "demo_exp_7",
            userId = DEMO_USER_ID,
            truckId = truck2Id,
            truckName = truck2Name,
            category = ExpenseCategory.TOLLS_SCALES.name,
            title = "PrePass & CAT Scale Tickets",
            amountCents = 14_250L,
            expenseDateMillis = thisMonthDaysAgo(3),
            vendor = "PrePass / CAT Scale",
            notes = "Toll replenishment + 2 axle re-weighs",
            paymentMethod = PaymentMethod.CREDIT_CARD.name,
            taxDeductible = true,
            stateCode = "IL",
            createdAt = ts,
            updatedAt = ts,
        ),
        Expense(
            id = "demo_exp_8",
            userId = DEMO_USER_ID,
            truckId = truck2Id,
            truckName = truck2Name,
            category = ExpenseCategory.TIRES.name,
            title = "Trailer Drive Tire Patch & Balance",
            amountCents = 21_800L,
            expenseDateMillis = thisMonthDaysAgo(8),
            vendor = "Love's Truck Care",
            notes = "Right rear outer drive tire repair",
            paymentMethod = PaymentMethod.CREDIT_CARD.name,
            taxDeductible = true,
            odometerMiles = 193_950L,
            createdAt = ts,
            updatedAt = ts,
        ),
    )

    val earnings = listOf(
        Earning(
            id = "demo_earn_1",
            userId = DEMO_USER_ID,
            truckId = truck1Id,
            truckName = truck1Name,
            category = EarningCategory.FREIGHT_LOAD.name,
            title = "Dallas → Charlotte Dry Van",
            amountCents = 285_000L,
            earningDateMillis = thisMonthDaysAgo(1),
            brokerOrClient = "TQL Logistics",
            loadNumber = "LD-88412",
            originState = "TX",
            destinationState = "NC",
            loadedMiles = 1_025L,
            driverSharePercent = 100.0,
            status = SettlementStatus.PAID.name,
            notes = "No-touch palletized freight, quick pay settled",
            createdAt = ts,
            updatedAt = ts,
        ),
        Earning(
            id = "demo_earn_2",
            userId = DEMO_USER_ID,
            truckId = truck1Id,
            truckName = truck1Name,
            category = EarningCategory.FREIGHT_LOAD.name,
            title = "Charlotte → Indianapolis Retail",
            amountCents = 242_000L,
            earningDateMillis = thisMonthDaysAgo(3),
            brokerOrClient = "C.H. Robinson",
            loadNumber = "LD-88509",
            originState = "NC",
            destinationState = "IN",
            loadedMiles = 910L,
            driverSharePercent = 100.0,
            status = SettlementStatus.PAID.name,
            notes = "Drop & hook at receiver",
            createdAt = ts,
            updatedAt = ts,
        ),
        Earning(
            id = "demo_earn_3",
            userId = DEMO_USER_ID,
            truckId = truck1Id,
            truckName = truck1Name,
            category = EarningCategory.DETENTION_LAYOVER.name,
            title = "Shipper Detention (3 hrs)",
            amountCents = 22_500L,
            earningDateMillis = thisMonthDaysAgo(3),
            brokerOrClient = "C.H. Robinson",
            loadNumber = "LD-88509",
            originState = "NC",
            destinationState = "IN",
            driverSharePercent = 100.0,
            status = SettlementStatus.PAID.name,
            notes = "Approved detention @ $75/hr",
            createdAt = ts,
            updatedAt = ts,
        ),
        Earning(
            id = "demo_earn_4",
            userId = DEMO_USER_ID,
            truckId = truck2Id,
            truckName = truck2Name,
            category = EarningCategory.DEDICATED_CONTRACT.name,
            title = "Kansas City → Newark Dedicated",
            amountCents = 318_000L,
            earningDateMillis = thisMonthDaysAgo(2),
            brokerOrClient = "J.B. Hunt 360",
            loadNumber = "JB-40922",
            originState = "MO",
            destinationState = "NJ",
            loadedMiles = 1_195L,
            driverSharePercent = 100.0,
            status = SettlementStatus.PENDING.name,
            notes = "POD uploaded · Net 15 settlement pending",
            createdAt = ts,
            updatedAt = ts,
        ),
        Earning(
            id = "demo_earn_5",
            userId = DEMO_USER_ID,
            truckId = truck2Id,
            truckName = truck2Name,
            category = EarningCategory.FREIGHT_LOAD.name,
            title = "Newark → Dallas Backhaul",
            amountCents = 345_000L,
            earningDateMillis = thisMonthDaysAgo(5),
            brokerOrClient = "Coyote Logistics",
            loadNumber = "COY-77310",
            originState = "NJ",
            destinationState = "TX",
            loadedMiles = 1_330L,
            driverSharePercent = 100.0,
            status = SettlementStatus.FACTORED.name,
            notes = "Factored same-day @ 2.5%",
            createdAt = ts,
            updatedAt = ts,
        ),
    )

    val recurringBills = listOf(
        RecurringBill(
            id = "demo_bill_1",
            userId = DEMO_USER_ID,
            truckId = truck1Id,
            truckName = truck1Name,
            title = "Cascadia Tractor Note",
            category = ExpenseCategory.MONTHLY_PAYMENT.name,
            amountCents = 245_000L,
            dueDayOfMonth = 5L,
            frequency = BillFrequency.MONTHLY.name,
            vendor = "Daimler Truck Financial",
            lastPaidMonthKey = currentMonth,
            active = true,
            createdAt = ts,
            updatedAt = ts,
        ),
        RecurringBill(
            id = "demo_bill_2",
            userId = DEMO_USER_ID,
            truckId = truck2Id,
            truckName = truck2Name,
            title = "Kenworth T680 Lease",
            category = ExpenseCategory.MONTHLY_PAYMENT.name,
            amountCents = 268_000L,
            dueDayOfMonth = 15L,
            frequency = BillFrequency.MONTHLY.name,
            vendor = "PACCAR Financial",
            lastPaidMonthKey = null,
            active = true,
            createdAt = ts,
            updatedAt = ts,
        ),
        RecurringBill(
            id = "demo_bill_3",
            userId = DEMO_USER_ID,
            truckId = FLEET_GENERAL_TRUCK_ID,
            truckName = FLEET_GENERAL_TRUCK_NAME,
            title = "Commercial Auto & Cargo Insurance",
            category = ExpenseCategory.INSURANCE.name,
            amountCents = 118_500L,
            dueDayOfMonth = 10L,
            frequency = BillFrequency.MONTHLY.name,
            vendor = "Progressive Commercial",
            lastPaidMonthKey = currentMonth,
            active = true,
            createdAt = ts,
            updatedAt = ts,
        ),
        RecurringBill(
            id = "demo_bill_4",
            userId = DEMO_USER_ID,
            truckId = FLEET_GENERAL_TRUCK_ID,
            truckName = FLEET_GENERAL_TRUCK_NAME,
            title = "ELD & Load Board Suite",
            category = ExpenseCategory.DISPATCH_SOFTWARE.name,
            amountCents = 19_900L,
            dueDayOfMonth = 22L,
            frequency = BillFrequency.MONTHLY.name,
            vendor = "Motive / DAT One",
            lastPaidMonthKey = null,
            active = true,
            createdAt = ts,
            updatedAt = ts,
        ),
    )

    val maintenanceItems = listOf(
        MaintenanceItem(
            id = "demo_pm_1",
            userId = DEMO_USER_ID,
            truckId = truck1Id,
            truckName = truck1Name,
            title = "Engine Oil & Filter PM",
            kind = MaintenanceKind.PM_SERVICE.name,
            trackingMode = MaintenanceTrackingMode.MILEAGE.name,
            expenseCategory = ExpenseCategory.MAINTENANCE.name,
            intervalMiles = 15_000L,
            lastServiceOdometer = 304_200L,
            nextDueOdometer = 319_200L, // 780 mi away -> Due Soon!
            estimatedCostCents = 46_500L,
            vendor = "Speedco Truck Lube",
            notes = "Use 15W-40 full synthetic + OEM Detroit filters",
            active = true,
            createdAt = ts,
            updatedAt = ts,
        ),
        MaintenanceItem(
            id = "demo_pm_2",
            userId = DEMO_USER_ID,
            truckId = truck1Id,
            truckName = truck1Name,
            title = "Annual Federal DOT Inspection",
            kind = MaintenanceKind.DOT_COMPLIANCE.name,
            trackingMode = MaintenanceTrackingMode.DATE.name,
            expenseCategory = ExpenseCategory.MAINTENANCE.name,
            intervalMonths = 12L,
            lastServiceDateMillis = nowMillis - (345L * dayMs),
            nextDueDateMillis = nowMillis + (20L * dayMs),
            estimatedCostCents = 12_500L,
            vendor = "TA Truck Service",
            notes = "Keep signed form & decal inside cab binder",
            active = true,
            createdAt = ts,
            updatedAt = ts,
        ),
        MaintenanceItem(
            id = "demo_pm_3",
            userId = DEMO_USER_ID,
            truckId = truck2Id,
            truckName = truck2Name,
            title = "Steer Tire Rotation & 3-Axle Alignment",
            kind = MaintenanceKind.TIRES_BRAKES.name,
            trackingMode = MaintenanceTrackingMode.MILEAGE.name,
            expenseCategory = ExpenseCategory.TIRES.name,
            intervalMiles = 50_000L,
            lastServiceOdometer = 152_000L,
            nextDueOdometer = 202_000L,
            estimatedCostCents = 32_000L,
            vendor = "Love's Truck Care",
            active = true,
            createdAt = ts,
            updatedAt = ts,
        ),
    )

    val financialGoal = FinancialGoal(
        id = DEFAULT_FINANCIAL_GOAL_DOC_ID,
        userId = DEMO_USER_ID,
        presetKey = "solo_balanced",
        weeklyProfitGoalCents = 250_000L,
        monthlyProfitGoalCents = 1_000_000L,
        taxReservePercent = 25.0,
        maintenanceReserveCentsPerMile = 15L,
        emergencyReservePercent = 10.0,
        taxGoalCents = 500_000L,
        maintenanceGoalCents = 1_000_000L,
        emergencyGoalCents = 1_000_000L,
        taxSavedCents = 315_000L,
        maintenanceSavedCents = 640_000L,
        emergencySavedCents = 480_000L,
        createdAt = ts,
        updatedAt = ts,
    )

    val complianceDocs = listOf(
        ComplianceDoc(
            id = "demo_doc_1",
            userId = DEMO_USER_ID,
            truckId = FLEET_GENERAL_TRUCK_ID,
            truckName = FLEET_GENERAL_TRUCK_NAME,
            category = ComplianceDocCategory.CDL_LICENSE.name,
            title = "Class A CDL (TX)",
            documentNumber = "TX-CDL-908412",
            issuingAuthority = "Texas DPS",
            issueDateMillis = nowMillis - (730L * dayMs),
            expirationDateMillis = nowMillis + (720L * dayMs),
            roadsideRequired = true,
            hasPhoto = false,
            notes = "Tanker (N) endorsement active",
            createdAt = ts,
            updatedAt = ts,
        ),
        ComplianceDoc(
            id = "demo_doc_2",
            userId = DEMO_USER_ID,
            truckId = FLEET_GENERAL_TRUCK_ID,
            truckName = FLEET_GENERAL_TRUCK_NAME,
            category = ComplianceDocCategory.MEDICAL_CARD.name,
            title = "DOT Medical Examiner's Certificate",
            documentNumber = "NRCME-551908",
            issuingAuthority = "FMCSA Certified Examiner",
            issueDateMillis = nowMillis - (700L * dayMs),
            expirationDateMillis = nowMillis + (22L * dayMs), // Expiring soon demo alert
            roadsideRequired = true,
            hasPhoto = false,
            notes = "Schedule renewal physical before month-end",
            createdAt = ts,
            updatedAt = ts,
        ),
        ComplianceDoc(
            id = "demo_doc_3",
            userId = DEMO_USER_ID,
            truckId = truck1Id,
            truckName = truck1Name,
            category = ComplianceDocCategory.CAB_CARD_IRP.name,
            title = "IRP Apportioned Cab Card",
            documentNumber = "IRP-TX-94821",
            issuingAuthority = "TxDMV Motor Carrier",
            issueDateMillis = nowMillis - (120L * dayMs),
            expirationDateMillis = nowMillis + (245L * dayMs),
            roadsideRequired = true,
            hasPhoto = false,
            notes = "48 states + ON/QC · 80,000 lb GVW",
            createdAt = ts,
            updatedAt = ts,
        ),
        ComplianceDoc(
            id = "demo_doc_4",
            userId = DEMO_USER_ID,
            truckId = FLEET_GENERAL_TRUCK_ID,
            truckName = FLEET_GENERAL_TRUCK_NAME,
            category = ComplianceDocCategory.IFTA_LICENSE.name,
            title = "IFTA Fuel Tax License",
            documentNumber = "IFTA-TX-442019",
            issuingAuthority = "Texas Comptroller",
            issueDateMillis = nowMillis - (90L * dayMs),
            expirationDateMillis = nowMillis + (275L * dayMs),
            roadsideRequired = true,
            hasPhoto = false,
            notes = "Decals affixed on both doors",
            createdAt = ts,
            updatedAt = ts,
        ),
        ComplianceDoc(
            id = "demo_doc_5",
            userId = DEMO_USER_ID,
            truckId = FLEET_GENERAL_TRUCK_ID,
            truckName = FLEET_GENERAL_TRUCK_NAME,
            category = ComplianceDocCategory.INSURANCE_COI.name,
            title = "Certificate of Liability & Cargo",
            documentNumber = "PRG-8841209",
            issuingAuthority = "Progressive Commercial",
            issueDateMillis = nowMillis - (180L * dayMs),
            expirationDateMillis = nowMillis + (185L * dayMs),
            roadsideRequired = true,
            hasPhoto = false,
            notes = "$1M Auto Liability / $100K Cargo",
            createdAt = ts,
            updatedAt = ts,
        ),
    )

    val driverSettlements = listOf(
        DriverSettlement(
            id = "demo_stl_1",
            userId = DEMO_USER_ID,
            truckId = truck2Id,
            truckName = truck2Name,
            driverName = "Marcus Cole",
            settlementNumber = "STL-2026-W14",
            payPeriodStartMillis = nowMillis - (10L * dayMs),
            payPeriodEndMillis = nowMillis - (3L * dayMs),
            payStructure = DriverPayStructure.PERCENT_OF_GROSS.name,
            grossRevenueCents = 663_000L,
            driverPercent = 28.0,
            loadedMiles = 1_440L,
            ratePerMileCents = 65L,
            flatPayCents = 0L,
            bonusAccessorialCents = 12_500L,
            reimbursementCents = 4_800L,
            fuelAdvanceCents = 0L,
            escrowDeductionCents = 10_000L,
            insuranceDeductionCents = 0L,
            otherDeductionCents = 0L,
            basePayCents = 185_640L,
            totalDeductionsCents = 10_000L,
            netPayCents = 192_940L,
            status = DriverSettlementStatus.PAID.name,
            paymentMethod = PaymentMethod.BANK_ACH.name,
            notes = "Clean DOT inspection bonus included · Direct deposit sent",
            createdAt = ts,
            updatedAt = ts,
        ),
    )

    val driverProfile = DriverProfile(
        id = DEFAULT_DRIVER_PROFILE_DOC_ID,
        userId = DEMO_USER_ID,
        fullName = "Jordan Vance",
        handleOrNickname = "LoneStar Hauler",
        phone = "(214) 555-0194",
        email = "demo@truckledger.app",
        companyName = "Vance Freight Lines LLC",
        mcNumber = "MC-1482910",
        dotNumber = "3948120",
        cdlNumber = "TX-908412",
        cdlClass = CdlClass.CLASS_A.name,
        cdlState = "TX",
        cdlEndorsements = "N, TWIC",
        cdlExpirationMillis = nowMillis + (720L * dayMs),
        medicalCardExpirationMillis = nowMillis + (22L * dayMs),
        homeBaseCityState = "Dallas, TX",
        yearsExperience = 9,
        emergencyContactName = "Taylor Vance",
        emergencyContactPhone = "(214) 555-0148",
        bioOrNotes = "Demo owner-operator profile — sign in with Google to save your own fleet to the cloud.",
        createdAt = ts,
        updatedAt = ts,
    )

    val fullVanItems = DvirChecklistCatalog.itemsForPreset(DvirVehiclePreset.TRACTOR_TRAILER)
        .map { it.id }

    val dvirInspections = listOf(
        DvirInspection(
            id = "demo_dvir_1",
            userId = DEMO_USER_ID,
            truckId = truck1Id,
            truckName = truck1Name,
            inspectionType = DvirInspectionType.PRE_TRIP.name,
            vehiclePreset = DvirVehiclePreset.TRACTOR_TRAILER.name,
            inspectionDateMillis = nowMillis - (2L * hourMs),
            odometerMiles = 318_420L,
            trailerNumber = "TRL-5318",
            locationLabel = "Love's #412 · Dallas, TX",
            driverName = "Jordan Vance",
            checkedItemIds = fullVanItems,
            defectItemIds = emptyList(),
            outOfServiceDefect = false,
            status = DvirStatus.SATISFACTORY.name,
            driverCertified = true,
            createdAt = ts,
            updatedAt = ts,
        ),
        DvirInspection(
            id = "demo_dvir_2",
            userId = DEMO_USER_ID,
            truckId = truck2Id,
            truckName = truck2Name,
            inspectionType = DvirInspectionType.POST_TRIP.name,
            vehiclePreset = DvirVehiclePreset.TRACTOR_TRAILER.name,
            inspectionDateMillis = nowMillis - dayMs,
            odometerMiles = 194_680L,
            trailerNumber = "TRL-5342",
            locationLabel = "TA Travel Center · Joplin, MO",
            driverName = "Marcus Cole",
            checkedItemIds = fullVanItems,
            defectItemIds = listOf("mirrors_wipers"),
            outOfServiceDefect = false,
            status = DvirStatus.DEFECTS_NOTED.name,
            defectNotes = "Passenger wiper blade streaking in heavy rain — replace before next shift.",
            driverCertified = true,
            createdAt = ts,
            updatedAt = ts,
        ),
    )

    return DemoSeedData(
        trucks = trucks,
        expenses = expenses,
        recurringBills = recurringBills,
        earnings = earnings,
        maintenanceItems = maintenanceItems,
        financialGoal = financialGoal,
        complianceDocs = complianceDocs,
        driverSettlements = driverSettlements,
        driverProfile = driverProfile,
        dvirInspections = dvirInspections,
    )
}
