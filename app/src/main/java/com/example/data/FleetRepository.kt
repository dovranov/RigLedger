package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.WriteBatch
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private val VALID_DOC_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,128}$")
const val MAX_RECEIPT_BASE64_LENGTH = 450_000
const val LEDGER_PAGE_SIZE = 100L
const val MAX_QUERY_LIMIT = 500L
const val MAX_TRUCKS_LIMIT = 100L
const val MAX_BILLS_LIMIT = 100L
const val MAX_MAINTENANCE_LIMIT = 200L
const val MAX_COMPLIANCE_DOCS_LIMIT = 200L
const val MAX_DRIVER_SETTLEMENTS_LIMIT = 200L
const val MAX_DVIR_INSPECTIONS_LIMIT = 200L
private const val MAX_BATCH_OPS = 450

class FleetRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) : FleetDataSource {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Please sign in with Google to access your fleet ledger.")
        }
        if (expectedUserId != null && uid != expectedUserId) {
            throw IllegalStateException("Signed-in user changed; refusing cross-user write.")
        }
        return uid
    }

    private fun trucksRef(uid: String) =
        db.collection("users").document(uid).collection("trucks")

    private fun expensesRef(uid: String) =
        db.collection("users").document(uid).collection("expenses")

    private fun expenseReceiptsRef(uid: String) =
        db.collection("users").document(uid).collection("expense_receipts")

    private fun billsRef(uid: String) =
        db.collection("users").document(uid).collection("recurring_bills")

    private fun earningsRef(uid: String) =
        db.collection("users").document(uid).collection("earnings")

    private fun maintenanceRef(uid: String) =
        db.collection("users").document(uid).collection("maintenance_items")

    private fun financialGoalsRef(uid: String) =
        db.collection("users").document(uid).collection("financial_goals")

    private fun complianceDocsRef(uid: String) =
        db.collection("users").document(uid).collection("compliance_docs")

    private fun complianceDocPhotosRef(uid: String) =
        db.collection("users").document(uid).collection("compliance_doc_photos")

    private fun driverSettlementsRef(uid: String) =
        db.collection("users").document(uid).collection("driver_settlements")

    private fun driverProfilesRef(uid: String) =
        db.collection("users").document(uid).collection("driver_profiles")

    private fun dvirInspectionsRef(uid: String) =
        db.collection("users").document(uid).collection("dvir_inspections")

    private suspend fun commitInBatches(operations: List<(WriteBatch) -> Unit>) {
        if (operations.isEmpty()) return
        operations.chunked(MAX_BATCH_OPS).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { op -> op(batch) }
            batch.commit().await()
        }
    }

    // --- REALTIME OBSERVATION FLOWS (BOUNDED & WINDOWED) ---

    override fun observeTrucks(userId: String): Flow<List<Truck>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/trucks"
        emitAll(
            trucksRef(uid)
                .limit(MAX_TRUCKS_LIMIT)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Truck::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy<Truck> { it.archived }.thenBy { it.name.lowercase() })
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, path)
                    throw error
                }
        )
    }.flowOn(Dispatchers.Default)

    override fun observeExpenses(
        userId: String,
        minDateMillis: Long?,
        limit: Long,
    ): Flow<List<Expense>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/expenses"
        val safeLimit = limit.coerceIn(1L, MAX_QUERY_LIMIT)
        var query: Query = expensesRef(uid)
        if (minDateMillis != null && minDateMillis > 0L) {
            query = query.whereGreaterThanOrEqualTo("expenseDateMillis", minDateMillis)
        }
        query = query
            .orderBy("expenseDateMillis", Query.Direction.DESCENDING)
            .limit(safeLimit)

        emitAll(
            query
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Expense::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, path)
                    throw error
                }
        )
    }.flowOn(Dispatchers.Default)

    /**
     * Cursor-based pagination for loading older expense pages on demand without re-reading
     * documents already streamed by [observeExpenses].
     */
    override suspend fun fetchOlderExpensesPage(
        userId: String,
        lastExpenseDateMillis: Long,
        minDateMillis: Long?,
        pageSize: Long,
    ): Result<List<Expense>> {
        val path = "users/$userId/expenses"
        return try {
            val uid = requireUserId(userId)
            val safeLimit = pageSize.coerceIn(1L, MAX_QUERY_LIMIT)
            var query: Query = expensesRef(uid)
            if (minDateMillis != null && minDateMillis > 0L) {
                query = query.whereGreaterThanOrEqualTo("expenseDateMillis", minDateMillis)
            }
            val snapshot = query
                .orderBy("expenseDateMillis", Query.Direction.DESCENDING)
                .startAfter(lastExpenseDateMillis)
                .limit(safeLimit)
                .get()
                .await()
            val items = snapshot.toObjects(
                Expense::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            Result.success(items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    /**
     * Lazy single-document fetch for a receipt photo stored in expense_receipts/{expenseId}.
     * Avoids downloading heavy Base64 strings during normal ledger listing.
     */
    override suspend fun getExpenseReceipt(userId: String, expenseId: String): Result<String?> {
        var path = "users/$userId/expense_receipts/$expenseId"
        return try {
            val uid = requireUserId(userId)
            require(expenseId.isNotBlank()) { "Expense ID is required." }
            val docRef = expenseReceiptsRef(uid).document(expenseId)
            path = docRef.path
            val snapshot = docRef.get().await()
            val photoBase64 = if (snapshot.exists()) {
                snapshot.getString("photoBase64")?.trim()?.takeIf { it.isNotEmpty() }
            } else {
                null
            }
            Result.success(photoBase64)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    override fun observeRecurringBills(userId: String): Flow<List<RecurringBill>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/recurring_bills"
        emitAll(
            billsRef(uid)
                .limit(MAX_BILLS_LIMIT)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RecurringBill::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy<RecurringBill> { !it.active }.thenBy { it.dueDayOfMonth })
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, path)
                    throw error
                }
        )
    }.flowOn(Dispatchers.Default)

    override fun observeEarnings(
        userId: String,
        minDateMillis: Long?,
        limit: Long,
    ): Flow<List<Earning>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/earnings"
        val safeLimit = limit.coerceIn(1L, MAX_QUERY_LIMIT)
        var query: Query = earningsRef(uid)
        if (minDateMillis != null && minDateMillis > 0L) {
            query = query.whereGreaterThanOrEqualTo("earningDateMillis", minDateMillis)
        }
        query = query
            .orderBy("earningDateMillis", Query.Direction.DESCENDING)
            .limit(safeLimit)

        emitAll(
            query
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Earning::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, path)
                    throw error
                }
        )
    }.flowOn(Dispatchers.Default)

    /**
     * Cursor-based pagination for loading older earnings/loads on demand.
     */
    override suspend fun fetchOlderEarningsPage(
        userId: String,
        lastEarningDateMillis: Long,
        minDateMillis: Long?,
        pageSize: Long,
    ): Result<List<Earning>> {
        val path = "users/$userId/earnings"
        return try {
            val uid = requireUserId(userId)
            val safeLimit = pageSize.coerceIn(1L, MAX_QUERY_LIMIT)
            var query: Query = earningsRef(uid)
            if (minDateMillis != null && minDateMillis > 0L) {
                query = query.whereGreaterThanOrEqualTo("earningDateMillis", minDateMillis)
            }
            val snapshot = query
                .orderBy("earningDateMillis", Query.Direction.DESCENDING)
                .startAfter(lastEarningDateMillis)
                .limit(safeLimit)
                .get()
                .await()
            val items = snapshot.toObjects(
                Earning::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            Result.success(items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    override fun observeMaintenanceItems(userId: String): Flow<List<MaintenanceItem>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/maintenance_items"
        emitAll(
            maintenanceRef(uid)
                .limit(MAX_MAINTENANCE_LIMIT)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MaintenanceItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy<MaintenanceItem> { !it.active }.thenBy { it.title.lowercase() })
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, path)
                    throw error
                }
        )
    }.flowOn(Dispatchers.Default)

    override fun observeFinancialGoalState(userId: String): Flow<Pair<FinancialGoal, Boolean>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/financial_goals/$DEFAULT_FINANCIAL_GOAL_DOC_ID"
        emitAll(
            financialGoalsRef(uid)
                .document(DEFAULT_FINANCIAL_GOAL_DOC_ID)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        val goal = snapshot.toObject(
                            FinancialGoal::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: FinancialGoal(userId = uid)
                        goal to true
                    } else {
                        FinancialGoal(userId = uid) to false
                    }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, path)
                    throw error
                }
        )
    }.flowOn(Dispatchers.Default)

    fun observeFinancialGoal(userId: String): Flow<FinancialGoal> =
        observeFinancialGoalState(userId).map { it.first }

    override fun observeComplianceDocs(userId: String): Flow<List<ComplianceDoc>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/compliance_docs"
        emitAll(
            complianceDocsRef(uid)
                .limit(MAX_COMPLIANCE_DOCS_LIMIT)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ComplianceDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, path)
                    throw error
                }
        )
    }.flowOn(Dispatchers.Default)

    /**
     * Lazy single-document fetch for a cab-card / DOT document photo stored in
     * compliance_doc_photos/{docId} so list queries remain lightweight.
     */
    override suspend fun getComplianceDocPhoto(userId: String, docId: String): Result<String?> {
        var path = "users/$userId/compliance_doc_photos/$docId"
        return try {
            val uid = requireUserId(userId)
            require(docId.isNotBlank()) { "Document ID is required." }
            val docRef = complianceDocPhotosRef(uid).document(docId)
            path = docRef.path
            val snapshot = docRef.get().await()
            val photoBase64 = if (snapshot.exists()) {
                snapshot.getString("photoBase64")?.trim()?.takeIf { it.isNotEmpty() }
            } else {
                null
            }
            Result.success(photoBase64)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    override fun observeDriverSettlements(userId: String): Flow<List<DriverSettlement>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/driver_settlements"
        emitAll(
            driverSettlementsRef(uid)
                .orderBy("payPeriodEndMillis", Query.Direction.DESCENDING)
                .limit(MAX_DRIVER_SETTLEMENTS_LIMIT)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DriverSettlement::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, path)
                    throw error
                }
        )
    }.flowOn(Dispatchers.Default)

    override fun observeDriverProfileState(userId: String): Flow<Pair<DriverProfile, Boolean>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/driver_profiles/$DEFAULT_DRIVER_PROFILE_DOC_ID"
        emitAll(
            driverProfilesRef(uid)
                .document(DEFAULT_DRIVER_PROFILE_DOC_ID)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        val profile = snapshot.toObject(
                            DriverProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        ) ?: DriverProfile(userId = uid)
                        profile to true
                    } else {
                        DriverProfile(userId = uid) to false
                    }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, path)
                    throw error
                }
        )
    }.flowOn(Dispatchers.Default)

    override fun observeDvirInspections(userId: String): Flow<List<DvirInspection>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/dvir_inspections"
        emitAll(
            dvirInspectionsRef(uid)
                .orderBy("inspectionDateMillis", Query.Direction.DESCENDING)
                .limit(MAX_DVIR_INSPECTIONS_LIMIT)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DvirInspection::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, path)
                    throw error
                }
        )
    }.flowOn(Dispatchers.Default)

    private fun logStreamErrorIfActive(error: Throwable, uid: String, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
    }

    // --- TRUCK MUTATIONS ---

    override suspend fun addTruck(userId: String, truck: Truck): Result<String> {
        var path = "users/$userId/trucks"
        return try {
            val uid = requireUserId(userId)
            val cleanName = truck.name.trim()
            require(cleanName.length in 1..60) { "Truck name must be 1 to 60 characters." }
            require(truck.odometerMiles in 0L..5_000_000L) { "Odometer must be between 0 and 5,000,000 miles." }
            require(truck.monthlyPaymentCents in 0L..100_000_000L) { "Monthly payment out of valid range." }
            require(truck.monthlyInsuranceCents in 0L..100_000_000L) { "Monthly insurance out of valid range." }

            val explicitId = truck.id.trim()
            val docRef = if (explicitId.isNotEmpty()) {
                require(VALID_DOC_ID_REGEX.matches(explicitId)) {
                    "Truck ID must be 1–128 alphanumeric, hyphen, or underscore characters."
                }
                trucksRef(uid).document(explicitId)
            } else {
                trucksRef(uid).document()
            }
            path = docRef.path

            val payload = buildTruckMap(uid = uid, truck = truck.copy(name = cleanName), includeCreateFields = true)
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Convenience helper for writing a truck directly to `/users/{userId}/trucks/{truckId}`
     * using the signed-in user's UID, server timestamps, and schema validation matching firestore.rules.
     */
    suspend fun addTruckToFleet(
        truckId: String,
        name: String,
        odometer: Int,
    ): Result<String> {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Please sign in with Google to add a truck."))
        }
        return addTruck(
            userId = uid,
            truck = Truck(
                id = truckId.trim(),
                userId = uid,
                name = name.trim(),
                odometerMiles = odometer.toLong(),
                monthlyPaymentCents = 0L,
                monthlyInsuranceCents = 0L,
                archived = false,
            ),
        )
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
        var path = "users/$userId/trucks/${truck.id}"
        return try {
            val uid = requireUserId(userId)
            require(truck.id.isNotBlank()) { "Truck ID is required for update." }
            val cleanName = truck.name.trim()
            require(cleanName.length in 1..60) { "Truck name must be 1 to 60 characters." }
            require(truck.odometerMiles in 0L..5_000_000L) { "Odometer must be between 0 and 5,000,000 miles." }

            val docRef = trucksRef(uid).document(truck.id)
            path = docRef.path
            val updates = buildTruckMap(uid = uid, truck = truck.copy(name = cleanName), includeCreateFields = false)

            val nameChanged = previousName != null && previousName.trim() != cleanName
            if (nameChanged && (
                    linkedBillIds.isNotEmpty() ||
                        linkedMaintenanceIds.isNotEmpty() ||
                        linkedComplianceDocIds.isNotEmpty() ||
                        linkedSettlementIds.isNotEmpty() ||
                        linkedDvirIds.isNotEmpty()
                    )
            ) {
                val ops = mutableListOf<(WriteBatch) -> Unit>()
                ops += { batch -> batch.update(docRef, updates) }
                val renamePayload = mapOf(
                    "truckName" to cleanName,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                linkedBillIds.forEach { billId ->
                    ops += { batch -> batch.update(billsRef(uid).document(billId), renamePayload) }
                }
                linkedMaintenanceIds.forEach { itemId ->
                    ops += { batch -> batch.update(maintenanceRef(uid).document(itemId), renamePayload) }
                }
                linkedComplianceDocIds.forEach { docId ->
                    ops += { batch -> batch.update(complianceDocsRef(uid).document(docId), renamePayload) }
                }
                linkedSettlementIds.forEach { settlementId ->
                    ops += { batch -> batch.update(driverSettlementsRef(uid).document(settlementId), renamePayload) }
                }
                linkedDvirIds.forEach { dvirId ->
                    ops += { batch -> batch.update(dvirInspectionsRef(uid).document(dvirId), renamePayload) }
                }
                commitInBatches(ops)
            } else {
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateTruckOdometer(userId: String, truckId: String, odometerMiles: Long): Result<Unit> {
        var path = "users/$userId/trucks/$truckId"
        return try {
            val uid = requireUserId(userId)
            require(truckId.isNotBlank()) { "Truck ID is required." }
            require(odometerMiles in 0L..5_000_000L) { "Odometer must be between 0 and 5,000,000 miles." }
            val docRef = trucksRef(uid).document(truckId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "odometerMiles" to odometerMiles,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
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
        var path = "users/$userId/trucks/$truckId"
        return try {
            val uid = requireUserId(userId)
            require(truckId.isNotBlank()) { "Truck ID is required." }
            val docRef = trucksRef(uid).document(truckId)
            path = docRef.path

            val ops = mutableListOf<(WriteBatch) -> Unit>()
            val reassignPayload = mapOf(
                "truckId" to FLEET_GENERAL_TRUCK_ID,
                "truckName" to FLEET_GENERAL_TRUCK_NAME,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            linkedBillIds.forEach { billId ->
                ops += { batch -> batch.update(billsRef(uid).document(billId), reassignPayload) }
            }
            linkedMaintenanceIds.forEach { itemId ->
                ops += { batch -> batch.update(maintenanceRef(uid).document(itemId), reassignPayload) }
            }
            linkedComplianceDocIds.forEach { docId ->
                ops += { batch -> batch.update(complianceDocsRef(uid).document(docId), reassignPayload) }
            }
            linkedSettlementIds.forEach { settlementId ->
                ops += { batch -> batch.update(driverSettlementsRef(uid).document(settlementId), reassignPayload) }
            }
            linkedDvirIds.forEach { dvirId ->
                ops += { batch -> batch.update(dvirInspectionsRef(uid).document(dvirId), reassignPayload) }
            }
            ops += { batch -> batch.delete(docRef) }
            commitInBatches(ops)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun buildTruckMap(
        uid: String,
        truck: Truck,
        includeCreateFields: Boolean,
    ): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "name" to truck.name.trim().take(60),
            "make" to truck.make?.trim()?.takeIf { it.isNotEmpty() }?.take(40),
            "model" to truck.model?.trim()?.takeIf { it.isNotEmpty() }?.take(40),
            "year" to truck.year?.takeIf { it in 1950L..2100L },
            "unitNumber" to truck.unitNumber?.trim()?.takeIf { it.isNotEmpty() }?.take(24),
            "plateNumber" to truck.plateNumber?.trim()?.takeIf { it.isNotEmpty() }?.take(24),
            "vin" to truck.vin?.trim()?.takeIf { it.isNotEmpty() }?.take(32),
            "odometerMiles" to truck.odometerMiles.coerceIn(0L, 5_000_000L),
            "monthlyPaymentCents" to truck.monthlyPaymentCents.coerceIn(0L, 100_000_000L),
            "monthlyInsuranceCents" to truck.monthlyInsuranceCents.coerceIn(0L, 100_000_000L),
            "fuelTankGallons" to truck.fuelTankGallons?.takeIf { it in 0.0..1000.0 },
            "archived" to truck.archived,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (includeCreateFields) {
            raw["userId"] = uid
            raw["createdAt"] = FieldValue.serverTimestamp()
            @Suppress("UNCHECKED_CAST")
            return raw.filterValues { it != null } as Map<String, Any>
        }
        // On update, explicitly clear optional fields using FieldValue.delete() or null?
        // Rules allow null on optional fields, and .update() with null clears cleanly.
        val updateMap = mutableMapOf<String, Any>()
        raw.forEach { (k, v) ->
            if (v != null) {
                updateMap[k] = v
            } else {
                updateMap[k] = FieldValue.delete()
            }
        }
        return updateMap
    }

    // --- EXPENSE MUTATIONS (ATOMIC BATCHES + LAZY RECEIPT SUBCOLLECTION) ---

    override suspend fun addExpense(
        userId: String,
        expense: Expense,
        currentTruckOdometer: Long?,
    ): Result<String> {
        var path = "users/$userId/expenses"
        return try {
            val uid = requireUserId(userId)
            validateExpense(expense)
            val docRef = expensesRef(uid).document()
            path = docRef.path

            val cleanReceipt = expense.receiptPhotoBase64?.trim()?.takeIf { it.isNotEmpty() }
            val lightweightExpense = expense.copy(
                hasReceipt = cleanReceipt != null || expense.hasReceipt,
                receiptPhotoBase64 = null,
            )

            val odo = expense.odometerMiles
            val shouldUpdateTruckOdo = if (expense.truckId != FLEET_GENERAL_TRUCK_ID && odo != null && odo > 0L) {
                val existingOdo = currentTruckOdometer ?: run {
                    val truckSnap = trucksRef(uid).document(expense.truckId).get().await()
                    if (truckSnap.exists()) truckSnap.getLong("odometerMiles") ?: 0L else Long.MAX_VALUE
                }
                odo > existingOdo
            } else {
                false
            }

            val batch = db.batch()
            batch.set(docRef, buildExpenseCreateMap(uid, lightweightExpense))
            if (cleanReceipt != null) {
                batch.set(
                    expenseReceiptsRef(uid).document(docRef.id),
                    buildExpenseReceiptMap(uid, docRef.id, cleanReceipt),
                )
            }
            if (shouldUpdateTruckOdo && odo != null) {
                batch.update(
                    trucksRef(uid).document(expense.truckId),
                    mapOf(
                        "odometerMiles" to odo,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            batch.commit().await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateExpense(
        userId: String,
        expense: Expense,
        currentTruckOdometer: Long?,
        receiptUpdated: Boolean,
    ): Result<Unit> {
        var path = "users/$userId/expenses/${expense.id}"
        return try {
            val uid = requireUserId(userId)
            require(expense.id.isNotBlank()) { "Expense ID is required." }
            validateExpense(expense)
            val docRef = expensesRef(uid).document(expense.id)
            path = docRef.path

            val cleanReceipt = expense.receiptPhotoBase64?.trim()?.takeIf { it.isNotEmpty() }
            val hasReceiptFlag = if (receiptUpdated) {
                cleanReceipt != null
            } else {
                expense.hasReceipt || cleanReceipt != null
            }
            val lightweightExpense = expense.copy(
                hasReceipt = hasReceiptFlag,
                receiptPhotoBase64 = null,
            )

            val batch = db.batch()
            batch.update(
                docRef,
                buildExpenseUpdateMap(
                    expense = lightweightExpense,
                    clearLegacyInlineReceipt = receiptUpdated || cleanReceipt != null,
                ),
            )

            if (receiptUpdated) {
                val receiptDocRef = expenseReceiptsRef(uid).document(expense.id)
                if (cleanReceipt != null) {
                    batch.set(receiptDocRef, buildExpenseReceiptMap(uid, expense.id, cleanReceipt))
                } else {
                    batch.delete(receiptDocRef)
                }
            }

            val odo = expense.odometerMiles
            if (expense.truckId != FLEET_GENERAL_TRUCK_ID &&
                odo != null &&
                currentTruckOdometer != null &&
                odo > currentTruckOdometer
            ) {
                batch.update(
                    trucksRef(uid).document(expense.truckId),
                    mapOf(
                        "odometerMiles" to odo,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteExpense(userId: String, expenseId: String): Result<Unit> {
        var path = "users/$userId/expenses/$expenseId"
        return try {
            val uid = requireUserId(userId)
            require(expenseId.isNotBlank()) { "Expense ID is required." }
            val docRef = expensesRef(uid).document(expenseId)
            path = docRef.path
            val batch = db.batch()
            batch.delete(docRef)
            batch.delete(expenseReceiptsRef(uid).document(expenseId))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun attachExpenseReceipt(
        userId: String,
        expenseId: String,
        receiptPhotoBase64: String?,
    ): Result<Unit> {
        var path = "users/$userId/expenses/$expenseId"
        return try {
            val uid = requireUserId(userId)
            require(expenseId.isNotBlank()) { "Expense ID is required." }
            val cleanBase64 = receiptPhotoBase64?.trim()?.takeIf { it.isNotEmpty() }
            if (cleanBase64 != null) {
                require(cleanBase64.length <= MAX_RECEIPT_BASE64_LENGTH) {
                    "Receipt photo is too large to save."
                }
            }
            val docRef = expensesRef(uid).document(expenseId)
            val receiptRef = expenseReceiptsRef(uid).document(expenseId)
            path = docRef.path

            val batch = db.batch()
            batch.update(
                docRef,
                mapOf(
                    "hasReceipt" to (cleanBase64 != null),
                    "receiptPhotoBase64" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            if (cleanBase64 != null) {
                batch.set(receiptRef, buildExpenseReceiptMap(uid, expenseId, cleanBase64))
            } else {
                batch.delete(receiptRef)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun buildExpenseReceiptMap(
        uid: String,
        expenseId: String,
        photoBase64: String,
    ): Map<String, Any> = mapOf(
        "userId" to uid,
        "expenseId" to expenseId,
        "photoBase64" to photoBase64,
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    private fun validateExpense(expense: Expense) {
        val cleanTitle = expense.title.trim()
        require(cleanTitle.length in 1..100) { "Expense title must be 1 to 100 characters." }
        require(expense.amountCents in 1L..1_000_000_000L) { "Amount must be greater than $0.00." }
        require(expense.truckId.isNotBlank()) { "Truck selection is required." }
        require(expense.expenseDateMillis in 1L..4_102_444_800_000L) { "Invalid expense date." }
        if (expense.gallons != null) {
            require(expense.gallons in 0.0..10_000.0) { "Gallons must be between 0 and 10,000." }
        }
        if (expense.odometerMiles != null) {
            require(expense.odometerMiles in 0L..5_000_000L) { "Odometer must be between 0 and 5,000,000." }
        }
        if (expense.receiptPhotoBase64 != null) {
            require(expense.receiptPhotoBase64.length <= MAX_RECEIPT_BASE64_LENGTH) {
                "Receipt photo is too large to save."
            }
        }
    }

    private fun buildExpenseCreateMap(uid: String, expense: Expense): Map<String, Any> {
        val raw = mapOf<String, Any?>(
            "userId" to uid,
            "truckId" to expense.truckId.trim().ifBlank { FLEET_GENERAL_TRUCK_ID },
            "truckName" to expense.truckName.trim().ifBlank { FLEET_GENERAL_TRUCK_NAME }.take(80),
            "category" to ExpenseCategory.fromRaw(expense.category).name,
            "title" to expense.title.trim().take(100),
            "amountCents" to expense.amountCents,
            "expenseDateMillis" to expense.expenseDateMillis,
            "vendor" to expense.vendor?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
            "notes" to expense.notes?.trim()?.takeIf { it.isNotEmpty() }?.take(400),
            "paymentMethod" to PaymentMethod.fromRaw(expense.paymentMethod).name,
            "recurring" to expense.recurring,
            "taxDeductible" to expense.taxDeductible,
            "gallons" to expense.gallons?.takeIf { it > 0.0 && it <= 10_000.0 },
            "odometerMiles" to expense.odometerMiles?.takeIf { it in 0L..5_000_000L },
            "stateCode" to expense.stateCode?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }?.take(10),
            "fuelCardProgram" to expense.fuelCardProgram?.trim()?.takeIf { it.isNotEmpty() }?.take(40),
            "hasReceipt" to expense.hasReceipt,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    private fun buildExpenseUpdateMap(
        expense: Expense,
        clearLegacyInlineReceipt: Boolean = true,
    ): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "truckId" to expense.truckId.trim().ifBlank { FLEET_GENERAL_TRUCK_ID },
            "truckName" to expense.truckName.trim().ifBlank { FLEET_GENERAL_TRUCK_NAME }.take(80),
            "category" to ExpenseCategory.fromRaw(expense.category).name,
            "title" to expense.title.trim().take(100),
            "amountCents" to expense.amountCents,
            "expenseDateMillis" to expense.expenseDateMillis,
            "vendor" to expense.vendor?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
            "notes" to expense.notes?.trim()?.takeIf { it.isNotEmpty() }?.take(400),
            "paymentMethod" to PaymentMethod.fromRaw(expense.paymentMethod).name,
            "recurring" to expense.recurring,
            "taxDeductible" to expense.taxDeductible,
            "gallons" to expense.gallons?.takeIf { it > 0.0 && it <= 10_000.0 },
            "odometerMiles" to expense.odometerMiles?.takeIf { it in 0L..5_000_000L },
            "stateCode" to expense.stateCode?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }?.take(10),
            "fuelCardProgram" to expense.fuelCardProgram?.trim()?.takeIf { it.isNotEmpty() }?.take(40),
            "hasReceipt" to expense.hasReceipt,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        val result = mutableMapOf<String, Any>()
        raw.forEach { (k, v) ->
            result[k] = v ?: FieldValue.delete()
        }
        if (clearLegacyInlineReceipt) {
            result["receiptPhotoBase64"] = FieldValue.delete()
        }
        return result
    }

    // --- RECURRING BILLS MUTATIONS ---

    override suspend fun addRecurringBill(userId: String, bill: RecurringBill): Result<String> {
        var path = "users/$userId/recurring_bills"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = bill.title.trim()
            require(cleanTitle.length in 1..80) { "Bill title must be 1 to 80 characters." }
            require(bill.amountCents in 1L..1_000_000_000L) { "Bill amount must be greater than $0.00." }
            require(bill.dueDayOfMonth in 1L..31L) { "Due day must be between 1 and 31." }

            val docRef = billsRef(uid).document()
            path = docRef.path

            val raw = mapOf<String, Any?>(
                "userId" to uid,
                "truckId" to bill.truckId.trim().ifBlank { FLEET_GENERAL_TRUCK_ID },
                "truckName" to bill.truckName.trim().ifBlank { FLEET_GENERAL_TRUCK_NAME }.take(80),
                "title" to cleanTitle,
                "category" to ExpenseCategory.fromRaw(bill.category).name,
                "amountCents" to bill.amountCents,
                "dueDayOfMonth" to bill.dueDayOfMonth,
                "frequency" to BillFrequency.fromRaw(bill.frequency).name,
                "vendor" to bill.vendor?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
                "lastPaidMonthKey" to bill.lastPaidMonthKey?.trim()?.takeIf { it.isNotEmpty() }?.take(10),
                "active" to bill.active,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            @Suppress("UNCHECKED_CAST")
            val payload = raw.filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateRecurringBill(userId: String, bill: RecurringBill): Result<Unit> {
        var path = "users/$userId/recurring_bills/${bill.id}"
        return try {
            val uid = requireUserId(userId)
            require(bill.id.isNotBlank()) { "Bill ID is required." }
            val cleanTitle = bill.title.trim()
            require(cleanTitle.length in 1..80) { "Bill title must be 1 to 80 characters." }
            require(bill.amountCents in 1L..1_000_000_000L) { "Bill amount must be greater than $0.00." }
            require(bill.dueDayOfMonth in 1L..31L) { "Due day must be between 1 and 31." }

            val docRef = billsRef(uid).document(bill.id)
            path = docRef.path
            val raw = mapOf<String, Any?>(
                "truckId" to bill.truckId.trim().ifBlank { FLEET_GENERAL_TRUCK_ID },
                "truckName" to bill.truckName.trim().ifBlank { FLEET_GENERAL_TRUCK_NAME }.take(80),
                "title" to cleanTitle,
                "category" to ExpenseCategory.fromRaw(bill.category).name,
                "amountCents" to bill.amountCents,
                "dueDayOfMonth" to bill.dueDayOfMonth,
                "frequency" to BillFrequency.fromRaw(bill.frequency).name,
                "vendor" to bill.vendor?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
                "lastPaidMonthKey" to bill.lastPaidMonthKey?.trim()?.takeIf { it.isNotEmpty() }?.take(10),
                "active" to bill.active,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val updates = mutableMapOf<String, Any>()
            raw.forEach { (k, v) -> updates[k] = v ?: FieldValue.delete() }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteRecurringBill(userId: String, billId: String): Result<Unit> {
        var path = "users/$userId/recurring_bills/$billId"
        return try {
            val uid = requireUserId(userId)
            require(billId.isNotBlank()) { "Bill ID is required." }
            val docRef = billsRef(uid).document(billId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    /**
     * Logs a recurring bill as a real expense entry for the current date and marks the bill paid
     * for [monthKey] in an atomic WriteBatch.
     */
    override suspend fun logBillAsPaid(
        userId: String,
        bill: RecurringBill,
        monthKey: String,
        truckExists: Boolean,
    ): Result<Unit> {
        var path = "users/$userId/recurring_bills/${bill.id}"
        return try {
            val uid = requireUserId(userId)
            require(bill.id.isNotBlank()) { "Bill ID is required." }
            val safeTruckId = if (truckExists) bill.truckId else FLEET_GENERAL_TRUCK_ID
            val safeTruckName = if (truckExists) bill.truckName else FLEET_GENERAL_TRUCK_NAME

            val expenseDocRef = expensesRef(uid).document()
            val billDocRef = billsRef(uid).document(bill.id)
            path = billDocRef.path

            val expense = Expense(
                userId = uid,
                truckId = safeTruckId,
                truckName = safeTruckName,
                category = bill.category,
                title = bill.title,
                amountCents = bill.amountCents,
                expenseDateMillis = System.currentTimeMillis(),
                vendor = bill.vendor,
                notes = "Logged from scheduled ${bill.frequencyEnum.label.lowercase()} payment ($monthKey)",
                paymentMethod = PaymentMethod.BANK_ACH.name,
                recurring = true,
                taxDeductible = true,
            )

            val batch = db.batch()
            batch.set(expenseDocRef, buildExpenseCreateMap(uid, expense))
            batch.update(
                billDocRef,
                mapOf(
                    "lastPaidMonthKey" to monthKey,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- EARNINGS MUTATIONS ---

    override suspend fun addEarning(userId: String, earning: Earning): Result<String> {
        var path = "users/$userId/earnings"
        return try {
            val uid = requireUserId(userId)
            validateEarning(earning)
            val docRef = earningsRef(uid).document()
            path = docRef.path

            val payload = buildEarningCreateMap(uid, earning)
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateEarning(userId: String, earning: Earning): Result<Unit> {
        var path = "users/$userId/earnings/${earning.id}"
        return try {
            val uid = requireUserId(userId)
            require(earning.id.isNotBlank()) { "Earning ID is required." }
            validateEarning(earning)
            val docRef = earningsRef(uid).document(earning.id)
            path = docRef.path
            docRef.update(buildEarningUpdateMap(earning)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateEarningStatus(
        userId: String,
        earningId: String,
        status: SettlementStatus,
    ): Result<Unit> {
        var path = "users/$userId/earnings/$earningId"
        return try {
            val uid = requireUserId(userId)
            require(earningId.isNotBlank()) { "Earning ID is required." }
            val docRef = earningsRef(uid).document(earningId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun markEarningsPaidBatch(
        userId: String,
        earningIds: List<String>,
    ): Result<Int> {
        val path = "users/$userId/earnings"
        return try {
            val uid = requireUserId(userId)
            val cleanIds = earningIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            if (cleanIds.isEmpty()) return Result.success(0)
            val payload = mapOf(
                "status" to SettlementStatus.PAID.name,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val ops: List<(WriteBatch) -> Unit> = cleanIds.map { id ->
                val docRef = earningsRef(uid).document(id)
                val op: (WriteBatch) -> Unit = { batch ->
                    batch.update(docRef, payload)
                }
                op
            }
            commitInBatches(ops)
            Result.success(cleanIds.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteEarning(userId: String, earningId: String): Result<Unit> {
        var path = "users/$userId/earnings/$earningId"
        return try {
            val uid = requireUserId(userId)
            require(earningId.isNotBlank()) { "Earning ID is required." }
            val docRef = earningsRef(uid).document(earningId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun validateEarning(earning: Earning) {
        val cleanTitle = earning.title.trim()
        require(cleanTitle.length in 1..100) { "Earning title must be 1 to 100 characters." }
        require(earning.amountCents in 1L..1_000_000_000L) { "Amount must be greater than $0.00." }
        require(earning.truckId.isNotBlank()) { "Truck selection is required." }
        require(earning.earningDateMillis in 1L..4_102_444_800_000L) { "Invalid earning date." }
        require(
            !earning.driverSharePercent.isNaN() &&
                !earning.driverSharePercent.isInfinite() &&
                earning.driverSharePercent in 0.0..100.0
        ) { "Driver share percentage must be between 0% and 100%." }
        if (earning.loadedMiles != null) {
            require(earning.loadedMiles in 0L..50_000L) { "Loaded miles must be between 0 and 50,000." }
        }
    }

    private fun buildEarningCreateMap(uid: String, earning: Earning): Map<String, Any> {
        val raw = mapOf<String, Any?>(
            "userId" to uid,
            "truckId" to earning.truckId.trim().ifBlank { FLEET_GENERAL_TRUCK_ID },
            "truckName" to earning.truckName.trim().ifBlank { FLEET_GENERAL_TRUCK_NAME }.take(80),
            "category" to EarningCategory.fromRaw(earning.category).name,
            "title" to earning.title.trim().take(100),
            "amountCents" to earning.amountCents,
            "earningDateMillis" to earning.earningDateMillis,
            "brokerOrClient" to earning.brokerOrClient?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
            "loadNumber" to earning.loadNumber?.trim()?.takeIf { it.isNotEmpty() }?.take(40),
            "originState" to earning.originState?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }?.take(10),
            "destinationState" to earning.destinationState?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }?.take(10),
            "loadedMiles" to earning.loadedMiles?.takeIf { it in 0L..50_000L },
            "driverSharePercent" to earning.clampedDriverPercent,
            "status" to SettlementStatus.fromRaw(earning.status).name,
            "notes" to earning.notes?.trim()?.takeIf { it.isNotEmpty() }?.take(400),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    private fun buildEarningUpdateMap(earning: Earning): Map<String, Any> {
        val raw = mapOf<String, Any?>(
            "truckId" to earning.truckId.trim().ifBlank { FLEET_GENERAL_TRUCK_ID },
            "truckName" to earning.truckName.trim().ifBlank { FLEET_GENERAL_TRUCK_NAME }.take(80),
            "category" to EarningCategory.fromRaw(earning.category).name,
            "title" to earning.title.trim().take(100),
            "amountCents" to earning.amountCents,
            "earningDateMillis" to earning.earningDateMillis,
            "brokerOrClient" to earning.brokerOrClient?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
            "loadNumber" to earning.loadNumber?.trim()?.takeIf { it.isNotEmpty() }?.take(40),
            "originState" to earning.originState?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }?.take(10),
            "destinationState" to earning.destinationState?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }?.take(10),
            "loadedMiles" to earning.loadedMiles?.takeIf { it in 0L..50_000L },
            "driverSharePercent" to earning.clampedDriverPercent,
            "status" to SettlementStatus.fromRaw(earning.status).name,
            "notes" to earning.notes?.trim()?.takeIf { it.isNotEmpty() }?.take(400),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        val result = mutableMapOf<String, Any>()
        raw.forEach { (k, v) ->
            result[k] = v ?: FieldValue.delete()
        }
        return result
    }

    // --- PREVENTIVE MAINTENANCE & DOT COMPLIANCE MUTATIONS ---

    override suspend fun addMaintenanceItem(userId: String, item: MaintenanceItem): Result<String> {
        var path = "users/$userId/maintenance_items"
        return try {
            val uid = requireUserId(userId)
            validateMaintenanceItem(item)
            val docRef = maintenanceRef(uid).document()
            path = docRef.path
            docRef.set(buildMaintenanceCreateMap(uid, item)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun addMaintenanceItemsBatch(userId: String, items: List<MaintenanceItem>): Result<Int> {
        val path = "users/$userId/maintenance_items"
        return try {
            val uid = requireUserId(userId)
            if (items.isEmpty()) return Result.success(0)
            val ops: List<(WriteBatch) -> Unit> = items.map { item ->
                validateMaintenanceItem(item)
                val docRef = maintenanceRef(uid).document()
                val payload = buildMaintenanceCreateMap(uid, item)
                val op: (WriteBatch) -> Unit = { batch -> batch.set(docRef, payload) }
                op
            }
            commitInBatches(ops)
            Result.success(items.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateMaintenanceItem(userId: String, item: MaintenanceItem): Result<Unit> {
        var path = "users/$userId/maintenance_items/${item.id}"
        return try {
            val uid = requireUserId(userId)
            require(item.id.isNotBlank()) { "Maintenance item ID is required." }
            validateMaintenanceItem(item)
            val docRef = maintenanceRef(uid).document(item.id)
            path = docRef.path
            docRef.update(buildMaintenanceUpdateMap(item)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteMaintenanceItem(userId: String, itemId: String): Result<Unit> {
        var path = "users/$userId/maintenance_items/$itemId"
        return try {
            val uid = requireUserId(userId)
            require(itemId.isNotBlank()) { "Maintenance item ID is required." }
            val docRef = maintenanceRef(uid).document(itemId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    /**
     * Marks a PM or DOT compliance item completed, advances its next due odometer/date,
     * optionally records a linked Expense in the ledger, and advances the truck's odometer if higher.
     */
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
        var path = "users/$userId/maintenance_items/${item.id}"
        return try {
            val uid = requireUserId(userId)
            require(item.id.isNotBlank()) { "Maintenance item ID is required." }
            require(serviceDateMillis in 1L..4_102_444_800_000L) { "Invalid service date." }
            if (serviceOdometer != null) {
                require(serviceOdometer in 0L..5_000_000L) { "Odometer must be between 0 and 5,000,000." }
            }

            val nextOdo = if (item.tracksMileage && serviceOdometer != null && item.intervalMiles != null) {
                (serviceOdometer + item.intervalMiles).coerceAtMost(5_500_000L)
            } else {
                item.nextDueOdometer
            }
            val nextDate = if (item.tracksDate && item.intervalMonths != null) {
                addMonthsToMillis(serviceDateMillis, item.intervalMonths)
            } else {
                item.nextDueDateMillis
            }

            val cleanVendor = vendor?.trim()?.takeIf { it.isNotEmpty() }?.take(80)
                ?: item.vendor?.trim()?.takeIf { it.isNotEmpty() }?.take(80)
            val cleanNotes = notes?.trim()?.takeIf { it.isNotEmpty() }?.take(400)
                ?: item.notes?.trim()?.takeIf { it.isNotEmpty() }?.take(400)

            val itemDocRef = maintenanceRef(uid).document(item.id)
            path = itemDocRef.path

            val itemUpdates = mutableMapOf<String, Any>(
                "lastServiceDateMillis" to serviceDateMillis,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (serviceOdometer != null) {
                itemUpdates["lastServiceOdometer"] = serviceOdometer
            }
            if (nextOdo != null) {
                itemUpdates["nextDueOdometer"] = nextOdo
            }
            if (nextDate != null) {
                itemUpdates["nextDueDateMillis"] = nextDate
            }
            if (cleanVendor != null) {
                itemUpdates["vendor"] = cleanVendor
            }
            if (cleanNotes != null) {
                itemUpdates["notes"] = cleanNotes
            }

            val batch = db.batch()
            batch.update(itemDocRef, itemUpdates)

            val safeTruckId = if (truckExists) item.truckId else FLEET_GENERAL_TRUCK_ID
            val safeTruckName = if (truckExists) item.truckName else FLEET_GENERAL_TRUCK_NAME

            if (logToExpenses && costCents > 0L) {
                val expenseDocRef = expensesRef(uid).document()
                val expense = Expense(
                    userId = uid,
                    truckId = safeTruckId,
                    truckName = safeTruckName,
                    category = item.expenseCategoryEnum.name,
                    title = item.title,
                    amountCents = costCents.coerceAtMost(1_000_000_000L),
                    expenseDateMillis = serviceDateMillis,
                    vendor = cleanVendor,
                    notes = cleanNotes ?: "Logged from PM & DOT tracker",
                    paymentMethod = PaymentMethod.CREDIT_CARD.name,
                    recurring = false,
                    taxDeductible = true,
                    odometerMiles = serviceOdometer,
                )
                batch.set(expenseDocRef, buildExpenseCreateMap(uid, expense))
            }

            if (truckExists && safeTruckId != FLEET_GENERAL_TRUCK_ID &&
                serviceOdometer != null && serviceOdometer > currentTruckOdometer
            ) {
                batch.update(
                    trucksRef(uid).document(safeTruckId),
                    mapOf(
                        "odometerMiles" to serviceOdometer,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun validateMaintenanceItem(item: MaintenanceItem) {
        val cleanTitle = item.title.trim()
        require(cleanTitle.length in 1..80) { "Title must be 1 to 80 characters." }
        require(item.truckId.isNotBlank()) { "Truck selection is required." }
        if (item.intervalMiles != null) {
            require(item.intervalMiles in 100L..500_000L) { "Mileage interval must be 100 to 500,000 miles." }
        }
        if (item.lastServiceOdometer != null) {
            require(item.lastServiceOdometer in 0L..5_000_000L) { "Last odometer out of range." }
        }
        if (item.nextDueOdometer != null) {
            require(item.nextDueOdometer in 0L..5_500_000L) { "Next due odometer out of range." }
        }
        if (item.intervalMonths != null) {
            require(item.intervalMonths in 1L..120L) { "Interval months must be 1 to 120." }
        }
        if (item.lastServiceDateMillis != null) {
            require(item.lastServiceDateMillis in 1L..4_102_444_800_000L) { "Invalid last service date." }
        }
        if (item.nextDueDateMillis != null) {
            require(item.nextDueDateMillis in 1L..4_102_444_800_000L) { "Invalid next due date." }
        }
        if (item.estimatedCostCents != null) {
            require(item.estimatedCostCents in 0L..100_000_000L) { "Estimated cost out of range." }
        }
    }

    private fun buildMaintenanceCreateMap(uid: String, item: MaintenanceItem): Map<String, Any> {
        val raw = mapOf<String, Any?>(
            "userId" to uid,
            "truckId" to item.truckId.trim().ifBlank { FLEET_GENERAL_TRUCK_ID },
            "truckName" to item.truckName.trim().ifBlank { FLEET_GENERAL_TRUCK_NAME }.take(80),
            "title" to item.title.trim().take(80),
            "kind" to MaintenanceKind.fromRaw(item.kind).name,
            "trackingMode" to MaintenanceTrackingMode.fromRaw(item.trackingMode).name,
            "expenseCategory" to ExpenseCategory.fromRaw(item.expenseCategory).name,
            "intervalMiles" to item.intervalMiles?.takeIf { it in 100L..500_000L },
            "lastServiceOdometer" to item.lastServiceOdometer?.takeIf { it in 0L..5_000_000L },
            "nextDueOdometer" to item.nextDueOdometer?.takeIf { it in 0L..5_500_000L },
            "intervalMonths" to item.intervalMonths?.takeIf { it in 1L..120L },
            "lastServiceDateMillis" to item.lastServiceDateMillis?.takeIf { it in 1L..4_102_444_800_000L },
            "nextDueDateMillis" to item.nextDueDateMillis?.takeIf { it in 1L..4_102_444_800_000L },
            "estimatedCostCents" to item.estimatedCostCents?.takeIf { it in 0L..100_000_000L },
            "vendor" to item.vendor?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
            "notes" to item.notes?.trim()?.takeIf { it.isNotEmpty() }?.take(400),
            "active" to item.active,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    private fun buildMaintenanceUpdateMap(item: MaintenanceItem): Map<String, Any> {
        val raw = mapOf<String, Any?>(
            "truckId" to item.truckId.trim().ifBlank { FLEET_GENERAL_TRUCK_ID },
            "truckName" to item.truckName.trim().ifBlank { FLEET_GENERAL_TRUCK_NAME }.take(80),
            "title" to item.title.trim().take(80),
            "kind" to MaintenanceKind.fromRaw(item.kind).name,
            "trackingMode" to MaintenanceTrackingMode.fromRaw(item.trackingMode).name,
            "expenseCategory" to ExpenseCategory.fromRaw(item.expenseCategory).name,
            "intervalMiles" to item.intervalMiles?.takeIf { it in 100L..500_000L },
            "lastServiceOdometer" to item.lastServiceOdometer?.takeIf { it in 0L..5_000_000L },
            "nextDueOdometer" to item.nextDueOdometer?.takeIf { it in 0L..5_500_000L },
            "intervalMonths" to item.intervalMonths?.takeIf { it in 1L..120L },
            "lastServiceDateMillis" to item.lastServiceDateMillis?.takeIf { it in 1L..4_102_444_800_000L },
            "nextDueDateMillis" to item.nextDueDateMillis?.takeIf { it in 1L..4_102_444_800_000L },
            "estimatedCostCents" to item.estimatedCostCents?.takeIf { it in 0L..100_000_000L },
            "vendor" to item.vendor?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
            "notes" to item.notes?.trim()?.takeIf { it.isNotEmpty() }?.take(400),
            "active" to item.active,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        val result = mutableMapOf<String, Any>()
        raw.forEach { (k, v) ->
            result[k] = v ?: FieldValue.delete()
        }
        return result
    }

    // --- PROFIT RESERVES, TAX BUCKETS & WEEKLY GOALS MUTATIONS ---

    override suspend fun saveFinancialGoal(
        userId: String,
        goal: FinancialGoal,
        documentExists: Boolean?,
    ): Result<Unit> {
        var path = "users/$userId/financial_goals/$DEFAULT_FINANCIAL_GOAL_DOC_ID"
        return try {
            val uid = requireUserId(userId)
            val validated = sanitizeFinancialGoal(uid, goal)
            val docRef = financialGoalsRef(uid).document(DEFAULT_FINANCIAL_GOAL_DOC_ID)
            path = docRef.path
            val exists = if (documentExists == true || goal.createdAt != null) {
                true
            } else {
                docRef.get().await().exists()
            }
            if (exists) {
                try {
                    docRef.update(buildFinancialGoalUpdateMap(validated)).await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                        docRef.set(buildFinancialGoalCreateMap(uid, validated)).await()
                    } else {
                        throw e
                    }
                }
            } else {
                docRef.set(buildFinancialGoalCreateMap(uid, validated)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateReserveBalances(
        userId: String,
        currentGoal: FinancialGoal,
        taxSavedCents: Long,
        maintenanceSavedCents: Long,
        emergencySavedCents: Long,
        documentExists: Boolean?,
    ): Result<Unit> {
        var path = "users/$userId/financial_goals/$DEFAULT_FINANCIAL_GOAL_DOC_ID"
        return try {
            val uid = requireUserId(userId)
            val safeTax = taxSavedCents.coerceIn(0L, 500_000_000L)
            val safeMaint = maintenanceSavedCents.coerceIn(0L, 500_000_000L)
            val safeEmerg = emergencySavedCents.coerceIn(0L, 500_000_000L)
            val docRef = financialGoalsRef(uid).document(DEFAULT_FINANCIAL_GOAL_DOC_ID)
            path = docRef.path
            val exists = if (documentExists == true || currentGoal.createdAt != null) {
                true
            } else {
                docRef.get().await().exists()
            }
            val createPayload = {
                val created = sanitizeFinancialGoal(
                    uid,
                    currentGoal.copy(
                        taxSavedCents = safeTax,
                        maintenanceSavedCents = safeMaint,
                        emergencySavedCents = safeEmerg,
                    ),
                )
                buildFinancialGoalCreateMap(uid, created)
            }
            if (exists) {
                try {
                    docRef.update(
                        mapOf(
                            "taxSavedCents" to safeTax,
                            "maintenanceSavedCents" to safeMaint,
                            "emergencySavedCents" to safeEmerg,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                        docRef.set(createPayload()).await()
                    } else {
                        throw e
                    }
                }
            } else {
                docRef.set(createPayload()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun sanitizeFinancialGoal(uid: String, goal: FinancialGoal): FinancialGoal {
        val validPresets = setOf(
            "solo_balanced",
            "new_truck_shield",
            "high_mile_growth",
            "paid_off_max",
            "custom",
        )
        return goal.copy(
            userId = uid,
            presetKey = if (goal.presetKey in validPresets) goal.presetKey else "custom",
            weeklyProfitGoalCents = goal.weeklyProfitGoalCents.coerceIn(10_000L, 50_000_000L),
            monthlyProfitGoalCents = goal.monthlyProfitGoalCents.coerceIn(10_000L, 200_000_000L),
            taxReservePercent = goal.taxReservePercent.coerceIn(0.0, 60.0),
            maintenanceReserveCentsPerMile = goal.maintenanceReserveCentsPerMile.coerceIn(0L, 200L),
            emergencyReservePercent = goal.emergencyReservePercent.coerceIn(0.0, 50.0),
            taxGoalCents = goal.taxGoalCents.coerceIn(0L, 500_000_000L),
            maintenanceGoalCents = goal.maintenanceGoalCents.coerceIn(0L, 500_000_000L),
            emergencyGoalCents = goal.emergencyGoalCents.coerceIn(0L, 500_000_000L),
            taxSavedCents = goal.taxSavedCents.coerceIn(0L, 500_000_000L),
            maintenanceSavedCents = goal.maintenanceSavedCents.coerceIn(0L, 500_000_000L),
            emergencySavedCents = goal.emergencySavedCents.coerceIn(0L, 500_000_000L),
        )
    }

    private fun buildFinancialGoalCreateMap(uid: String, goal: FinancialGoal): Map<String, Any> = mapOf(
        "userId" to uid,
        "presetKey" to goal.presetKey,
        "weeklyProfitGoalCents" to goal.weeklyProfitGoalCents,
        "monthlyProfitGoalCents" to goal.monthlyProfitGoalCents,
        "taxReservePercent" to goal.taxReservePercent,
        "maintenanceReserveCentsPerMile" to goal.maintenanceReserveCentsPerMile,
        "emergencyReservePercent" to goal.emergencyReservePercent,
        "taxGoalCents" to goal.taxGoalCents,
        "maintenanceGoalCents" to goal.maintenanceGoalCents,
        "emergencyGoalCents" to goal.emergencyGoalCents,
        "taxSavedCents" to goal.taxSavedCents,
        "maintenanceSavedCents" to goal.maintenanceSavedCents,
        "emergencySavedCents" to goal.emergencySavedCents,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    private fun buildFinancialGoalUpdateMap(goal: FinancialGoal): Map<String, Any> = mapOf(
        "presetKey" to goal.presetKey,
        "weeklyProfitGoalCents" to goal.weeklyProfitGoalCents,
        "monthlyProfitGoalCents" to goal.monthlyProfitGoalCents,
        "taxReservePercent" to goal.taxReservePercent,
        "maintenanceReserveCentsPerMile" to goal.maintenanceReserveCentsPerMile,
        "emergencyReservePercent" to goal.emergencyReservePercent,
        "taxGoalCents" to goal.taxGoalCents,
        "maintenanceGoalCents" to goal.maintenanceGoalCents,
        "emergencyGoalCents" to goal.emergencyGoalCents,
        "taxSavedCents" to goal.taxSavedCents,
        "maintenanceSavedCents" to goal.maintenanceSavedCents,
        "emergencySavedCents" to goal.emergencySavedCents,
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    // --- DOT COMPLIANCE & CAB-CARD VAULT MUTATIONS ---

    override suspend fun addComplianceDoc(
        userId: String,
        doc: ComplianceDoc,
        photoBase64: String?,
    ): Result<String> {
        var path = "users/$userId/compliance_docs"
        return try {
            val uid = requireUserId(userId)
            val cleanPhoto = photoBase64?.trim()?.takeIf { it.isNotEmpty() }
            validateComplianceDoc(doc, cleanPhoto)

            val docRef = complianceDocsRef(uid).document()
            path = docRef.path
            val prepared = doc.copy(hasPhoto = cleanPhoto != null)

            val batch = db.batch()
            batch.set(docRef, buildComplianceDocCreateMap(uid, prepared))
            if (cleanPhoto != null) {
                batch.set(
                    complianceDocPhotosRef(uid).document(docRef.id),
                    buildComplianceDocPhotoMap(uid, docRef.id, cleanPhoto),
                )
            }
            batch.commit().await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun addComplianceDocsBatch(
        userId: String,
        docs: List<ComplianceDoc>,
    ): Result<Int> {
        val path = "users/$userId/compliance_docs"
        return try {
            val uid = requireUserId(userId)
            if (docs.isEmpty()) return Result.success(0)
            val ops: List<(WriteBatch) -> Unit> = docs.map { doc ->
                val safeDoc = doc.copy(hasPhoto = false)
                validateComplianceDoc(safeDoc, null)
                val docRef = complianceDocsRef(uid).document()
                val payload = buildComplianceDocCreateMap(uid, safeDoc)
                val op: (WriteBatch) -> Unit = { batch -> batch.set(docRef, payload) }
                op
            }
            commitInBatches(ops)
            Result.success(docs.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateComplianceDoc(
        userId: String,
        doc: ComplianceDoc,
        photoBase64: String?,
        photoModified: Boolean,
    ): Result<Unit> {
        var path = "users/$userId/compliance_docs/${doc.id}"
        return try {
            val uid = requireUserId(userId)
            require(doc.id.isNotBlank()) { "Compliance document ID is required." }
            val cleanPhoto = photoBase64?.trim()?.takeIf { it.isNotEmpty() }
            validateComplianceDoc(doc, if (photoModified) cleanPhoto else null)

            val hasPhotoFlag = if (photoModified) cleanPhoto != null else doc.hasPhoto
            val prepared = doc.copy(hasPhoto = hasPhotoFlag)
            val docRef = complianceDocsRef(uid).document(doc.id)
            path = docRef.path

            val batch = db.batch()
            batch.update(docRef, buildComplianceDocUpdateMap(prepared))
            if (photoModified) {
                val photoRef = complianceDocPhotosRef(uid).document(doc.id)
                if (cleanPhoto != null) {
                    batch.set(photoRef, buildComplianceDocPhotoMap(uid, doc.id, cleanPhoto))
                } else {
                    batch.delete(photoRef)
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun attachComplianceDocPhoto(
        userId: String,
        docId: String,
        photoBase64: String?,
    ): Result<Unit> {
        var path = "users/$userId/compliance_docs/$docId"
        return try {
            val uid = requireUserId(userId)
            require(docId.isNotBlank()) { "Compliance document ID is required." }
            val cleanPhoto = photoBase64?.trim()?.takeIf { it.isNotEmpty() }
            if (cleanPhoto != null) {
                require(cleanPhoto.length <= MAX_RECEIPT_BASE64_LENGTH) {
                    "Document photo is too large to save."
                }
            }
            val docRef = complianceDocsRef(uid).document(docId)
            val photoRef = complianceDocPhotosRef(uid).document(docId)
            path = docRef.path

            val batch = db.batch()
            batch.update(
                docRef,
                mapOf(
                    "hasPhoto" to (cleanPhoto != null),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            if (cleanPhoto != null) {
                batch.set(photoRef, buildComplianceDocPhotoMap(uid, docId, cleanPhoto))
            } else {
                batch.delete(photoRef)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteComplianceDoc(userId: String, docId: String): Result<Unit> {
        var path = "users/$userId/compliance_docs/$docId"
        return try {
            val uid = requireUserId(userId)
            require(docId.isNotBlank()) { "Compliance document ID is required." }
            val docRef = complianceDocsRef(uid).document(docId)
            path = docRef.path
            val batch = db.batch()
            batch.delete(docRef)
            batch.delete(complianceDocPhotosRef(uid).document(docId))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun validateComplianceDoc(doc: ComplianceDoc, photoBase64: String?) {
        val cleanTitle = doc.title.trim()
        require(cleanTitle.length in 1..80) { "Document title must be 1 to 80 characters." }
        require(doc.truckId.isNotBlank()) { "Truck selection is required." }
        if (doc.issueDateMillis != null) {
            require(doc.issueDateMillis in 1L..4_102_444_800_000L) { "Invalid issue date." }
        }
        if (doc.expirationDateMillis != null) {
            require(doc.expirationDateMillis in 1L..4_102_444_800_000L) { "Invalid expiration date." }
        }
        if (photoBase64 != null) {
            require(photoBase64.length <= MAX_RECEIPT_BASE64_LENGTH) {
                "Document photo is too large to save."
            }
        }
    }

    private fun buildComplianceDocCreateMap(uid: String, doc: ComplianceDoc): Map<String, Any> {
        val raw = mapOf<String, Any?>(
            "userId" to uid,
            "truckId" to doc.truckId.trim().ifBlank { FLEET_GENERAL_TRUCK_ID },
            "truckName" to doc.truckName.trim().ifBlank { FLEET_GENERAL_TRUCK_NAME }.take(80),
            "category" to ComplianceDocCategory.fromRaw(doc.category).name,
            "title" to doc.title.trim().take(80),
            "documentNumber" to doc.documentNumber?.trim()?.takeIf { it.isNotEmpty() }?.take(60),
            "issuingAuthority" to doc.issuingAuthority?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
            "issueDateMillis" to doc.issueDateMillis?.takeIf { it in 1L..4_102_444_800_000L },
            "expirationDateMillis" to doc.expirationDateMillis?.takeIf { it in 1L..4_102_444_800_000L },
            "roadsideRequired" to doc.roadsideRequired,
            "hasPhoto" to doc.hasPhoto,
            "notes" to doc.notes?.trim()?.takeIf { it.isNotEmpty() }?.take(400),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    private fun buildComplianceDocUpdateMap(doc: ComplianceDoc): Map<String, Any> {
        val raw = mapOf<String, Any?>(
            "truckId" to doc.truckId.trim().ifBlank { FLEET_GENERAL_TRUCK_ID },
            "truckName" to doc.truckName.trim().ifBlank { FLEET_GENERAL_TRUCK_NAME }.take(80),
            "category" to ComplianceDocCategory.fromRaw(doc.category).name,
            "title" to doc.title.trim().take(80),
            "documentNumber" to doc.documentNumber?.trim()?.takeIf { it.isNotEmpty() }?.take(60),
            "issuingAuthority" to doc.issuingAuthority?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
            "issueDateMillis" to doc.issueDateMillis?.takeIf { it in 1L..4_102_444_800_000L },
            "expirationDateMillis" to doc.expirationDateMillis?.takeIf { it in 1L..4_102_444_800_000L },
            "roadsideRequired" to doc.roadsideRequired,
            "hasPhoto" to doc.hasPhoto,
            "notes" to doc.notes?.trim()?.takeIf { it.isNotEmpty() }?.take(400),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        val result = mutableMapOf<String, Any>()
        raw.forEach { (k, v) ->
            result[k] = v ?: FieldValue.delete()
        }
        return result
    }

    private fun buildComplianceDocPhotoMap(
        uid: String,
        docId: String,
        photoBase64: String,
    ): Map<String, Any> = mapOf(
        "userId" to uid,
        "docId" to docId,
        "photoBase64" to photoBase64,
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    // --- WEEKLY DRIVER SETTLEMENT & PAY STUB MUTATIONS ---

    override suspend fun addDriverSettlement(userId: String, settlement: DriverSettlement): Result<String> {
        var path = "users/$userId/driver_settlements"
        return try {
            val uid = requireUserId(userId)
            val normalized = normalizeAndValidateDriverSettlement(settlement)
            val docRef = driverSettlementsRef(uid).document()
            path = docRef.path
            docRef.set(buildDriverSettlementCreateMap(uid, normalized)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateDriverSettlement(userId: String, settlement: DriverSettlement): Result<Unit> {
        var path = "users/$userId/driver_settlements/${settlement.id}"
        return try {
            val uid = requireUserId(userId)
            require(settlement.id.isNotBlank()) { "Settlement ID is required." }
            val normalized = normalizeAndValidateDriverSettlement(settlement)
            val docRef = driverSettlementsRef(uid).document(settlement.id)
            path = docRef.path
            docRef.update(buildDriverSettlementUpdateMap(normalized)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateDriverSettlementStatus(
        userId: String,
        settlementId: String,
        status: DriverSettlementStatus,
    ): Result<Unit> {
        var path = "users/$userId/driver_settlements/$settlementId"
        return try {
            val uid = requireUserId(userId)
            require(settlementId.isNotBlank()) { "Settlement ID is required." }
            val docRef = driverSettlementsRef(uid).document(settlementId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteDriverSettlement(userId: String, settlementId: String): Result<Unit> {
        var path = "users/$userId/driver_settlements/$settlementId"
        return try {
            val uid = requireUserId(userId)
            require(settlementId.isNotBlank()) { "Settlement ID is required." }
            val docRef = driverSettlementsRef(uid).document(settlementId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun normalizeAndValidateDriverSettlement(settlement: DriverSettlement): DriverSettlement {
        val cleanDriver = settlement.driverName.trim()
        require(cleanDriver.length in 1..80) { "Driver name must be 1 to 80 characters." }
        val cleanNumber = settlement.settlementNumber.trim()
        require(cleanNumber.length in 1..40) { "Settlement number must be 1 to 40 characters." }
        require(settlement.truckId.isNotBlank()) { "Truck selection is required." }
        require(settlement.payPeriodStartMillis in 1L..4_102_444_800_000L) { "Invalid pay period start date." }
        require(
            settlement.payPeriodEndMillis in settlement.payPeriodStartMillis..4_102_444_800_000L
        ) { "Pay period end date must be on or after start date." }
        require(settlement.grossRevenueCents in 0L..1_000_000_000L) { "Gross revenue is out of valid range." }
        require(
            !settlement.driverPercent.isNaN() &&
                !settlement.driverPercent.isInfinite() &&
                settlement.driverPercent in 0.0..100.0
        ) { "Driver percentage must be between 0% and 100%." }
        require(settlement.loadedMiles in 0L..100_000L) { "Loaded miles must be between 0 and 100,000." }
        require(settlement.ratePerMileCents in 0L..10_000L) { "Rate per mile must be between $0.00 and $100.00." }
        require(settlement.flatPayCents in 0L..100_000_000L) { "Flat weekly pay is out of valid range." }
        require(settlement.bonusAccessorialCents in 0L..100_000_000L) { "Bonus/detention pay is out of valid range." }
        require(settlement.reimbursementCents in 0L..100_000_000L) { "Reimbursements are out of valid range." }
        require(settlement.fuelAdvanceCents in 0L..100_000_000L) { "Fuel advance is out of valid range." }
        require(settlement.escrowDeductionCents in 0L..100_000_000L) { "Escrow deduction is out of valid range." }
        require(settlement.insuranceDeductionCents in 0L..100_000_000L) { "Insurance deduction is out of valid range." }
        require(settlement.otherDeductionCents in 0L..100_000_000L) { "Other deduction is out of valid range." }

        val structure = DriverPayStructure.fromRaw(settlement.payStructure)
        val math = computeDriverSettlementMath(
            payStructure = structure,
            grossRevenueCents = settlement.grossRevenueCents,
            driverPercent = settlement.driverPercent,
            loadedMiles = settlement.loadedMiles,
            ratePerMileCents = settlement.ratePerMileCents,
            flatPayCents = settlement.flatPayCents,
            bonusAccessorialCents = settlement.bonusAccessorialCents,
            reimbursementCents = settlement.reimbursementCents,
            fuelAdvanceCents = settlement.fuelAdvanceCents,
            escrowDeductionCents = settlement.escrowDeductionCents,
            insuranceDeductionCents = settlement.insuranceDeductionCents,
            otherDeductionCents = settlement.otherDeductionCents,
        )
        require(math.basePayCents in 0L..1_000_000_000L) { "Calculated base pay is out of valid range." }
        require(math.totalDeductionsCents in 0L..400_000_000L) { "Total deductions are out of valid range." }
        require(math.netPayCents in -400_000_000L..1_200_000_000L) { "Calculated net pay is out of valid range." }

        return settlement.copy(
            truckId = settlement.truckId.trim().ifBlank { FLEET_GENERAL_TRUCK_ID },
            truckName = settlement.truckName.trim().ifBlank { FLEET_GENERAL_TRUCK_NAME }.take(80),
            driverName = cleanDriver,
            settlementNumber = cleanNumber,
            payStructure = structure.name,
            basePayCents = math.basePayCents,
            totalDeductionsCents = math.totalDeductionsCents,
            netPayCents = math.netPayCents,
            status = DriverSettlementStatus.fromRaw(settlement.status).name,
            paymentMethod = PaymentMethod.fromRaw(settlement.paymentMethod).name,
            otherDeductionNote = settlement.otherDeductionNote?.trim()?.takeIf { it.isNotEmpty() }?.take(120),
            notes = settlement.notes?.trim()?.takeIf { it.isNotEmpty() }?.take(400),
        )
    }

    private fun buildDriverSettlementCreateMap(uid: String, settlement: DriverSettlement): Map<String, Any> {
        val raw = mapOf<String, Any?>(
            "userId" to uid,
            "truckId" to settlement.truckId,
            "truckName" to settlement.truckName,
            "driverName" to settlement.driverName,
            "settlementNumber" to settlement.settlementNumber,
            "payPeriodStartMillis" to settlement.payPeriodStartMillis,
            "payPeriodEndMillis" to settlement.payPeriodEndMillis,
            "payStructure" to settlement.payStructure,
            "grossRevenueCents" to settlement.grossRevenueCents,
            "driverPercent" to settlement.driverPercent,
            "loadedMiles" to settlement.loadedMiles,
            "ratePerMileCents" to settlement.ratePerMileCents,
            "flatPayCents" to settlement.flatPayCents,
            "bonusAccessorialCents" to settlement.bonusAccessorialCents,
            "reimbursementCents" to settlement.reimbursementCents,
            "fuelAdvanceCents" to settlement.fuelAdvanceCents,
            "escrowDeductionCents" to settlement.escrowDeductionCents,
            "insuranceDeductionCents" to settlement.insuranceDeductionCents,
            "otherDeductionCents" to settlement.otherDeductionCents,
            "otherDeductionNote" to settlement.otherDeductionNote,
            "basePayCents" to settlement.basePayCents,
            "totalDeductionsCents" to settlement.totalDeductionsCents,
            "netPayCents" to settlement.netPayCents,
            "status" to settlement.status,
            "paymentMethod" to settlement.paymentMethod,
            "notes" to settlement.notes,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    private fun buildDriverSettlementUpdateMap(settlement: DriverSettlement): Map<String, Any> {
        val raw = mapOf<String, Any?>(
            "truckId" to settlement.truckId,
            "truckName" to settlement.truckName,
            "driverName" to settlement.driverName,
            "settlementNumber" to settlement.settlementNumber,
            "payPeriodStartMillis" to settlement.payPeriodStartMillis,
            "payPeriodEndMillis" to settlement.payPeriodEndMillis,
            "payStructure" to settlement.payStructure,
            "grossRevenueCents" to settlement.grossRevenueCents,
            "driverPercent" to settlement.driverPercent,
            "loadedMiles" to settlement.loadedMiles,
            "ratePerMileCents" to settlement.ratePerMileCents,
            "flatPayCents" to settlement.flatPayCents,
            "bonusAccessorialCents" to settlement.bonusAccessorialCents,
            "reimbursementCents" to settlement.reimbursementCents,
            "fuelAdvanceCents" to settlement.fuelAdvanceCents,
            "escrowDeductionCents" to settlement.escrowDeductionCents,
            "insuranceDeductionCents" to settlement.insuranceDeductionCents,
            "otherDeductionCents" to settlement.otherDeductionCents,
            "otherDeductionNote" to settlement.otherDeductionNote,
            "basePayCents" to settlement.basePayCents,
            "totalDeductionsCents" to settlement.totalDeductionsCents,
            "netPayCents" to settlement.netPayCents,
            "status" to settlement.status,
            "paymentMethod" to settlement.paymentMethod,
            "notes" to settlement.notes,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        val result = mutableMapOf<String, Any>()
        raw.forEach { (k, v) ->
            result[k] = v ?: FieldValue.delete()
        }
        return result
    }

    // --- DRIVER PROFILE (SINGLETON) ---

    override suspend fun saveDriverProfile(
        userId: String,
        profile: DriverProfile,
        documentExists: Boolean?,
    ): Result<Unit> {
        var path = "users/$userId/driver_profiles/$DEFAULT_DRIVER_PROFILE_DOC_ID"
        return try {
            val uid = requireUserId(userId)
            val validated = sanitizeDriverProfile(uid, profile)
            val docRef = driverProfilesRef(uid).document(DEFAULT_DRIVER_PROFILE_DOC_ID)
            path = docRef.path
            val exists = if (documentExists == true || profile.createdAt != null) {
                true
            } else {
                docRef.get().await().exists()
            }
            if (exists) {
                try {
                    docRef.update(buildDriverProfileUpdateMap(validated)).await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                        docRef.set(buildDriverProfileCreateMap(uid, validated)).await()
                    } else {
                        throw e
                    }
                }
            } else {
                docRef.set(buildDriverProfileCreateMap(uid, validated)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun sanitizeDriverProfile(uid: String, profile: DriverProfile): DriverProfile {
        val cleanName = profile.fullName.trim().take(80)
        require(cleanName.isNotEmpty()) { "Driver full name is required." }
        val cleanPhoto = profile.photoBase64?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanPhoto != null) {
            require(cleanPhoto.length <= MAX_PROFILE_AVATAR_BASE64_LENGTH) {
                "Profile photo is too large. Please pick a smaller image."
            }
        }
        return profile.copy(
            id = DEFAULT_DRIVER_PROFILE_DOC_ID,
            userId = uid,
            fullName = cleanName,
            handleOrNickname = profile.handleOrNickname?.trim()?.takeIf { it.isNotEmpty() }?.take(40),
            phone = profile.phone?.trim()?.takeIf { it.isNotEmpty() }?.take(32),
            email = profile.email?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
            companyName = profile.companyName?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
            mcNumber = profile.mcNumber?.trim()?.takeIf { it.isNotEmpty() }?.take(24),
            dotNumber = profile.dotNumber?.trim()?.takeIf { it.isNotEmpty() }?.take(24),
            cdlNumber = profile.cdlNumber?.trim()?.takeIf { it.isNotEmpty() }?.take(32),
            cdlClass = CdlClass.fromRaw(profile.cdlClass).name,
            cdlState = profile.cdlState?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }?.take(10),
            cdlEndorsements = profile.cdlEndorsements?.trim()?.takeIf { it.isNotEmpty() }?.take(40),
            cdlExpirationMillis = profile.cdlExpirationMillis?.takeIf { it in 1L..4_102_444_800_000L },
            medicalCardExpirationMillis = profile.medicalCardExpirationMillis?.takeIf { it in 1L..4_102_444_800_000L },
            homeBaseCityState = profile.homeBaseCityState?.trim()?.takeIf { it.isNotEmpty() }?.take(60),
            yearsExperience = profile.yearsExperience?.coerceIn(0, 70),
            emergencyContactName = profile.emergencyContactName?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
            emergencyContactPhone = profile.emergencyContactPhone?.trim()?.takeIf { it.isNotEmpty() }?.take(32),
            bioOrNotes = profile.bioOrNotes?.trim()?.takeIf { it.isNotEmpty() }?.take(400),
            photoBase64 = cleanPhoto,
        )
    }

    private fun buildDriverProfileCreateMap(uid: String, profile: DriverProfile): Map<String, Any> {
        val raw = mapOf<String, Any?>(
            "userId" to uid,
            "fullName" to profile.fullName,
            "handleOrNickname" to profile.handleOrNickname,
            "phone" to profile.phone,
            "email" to profile.email,
            "companyName" to profile.companyName,
            "mcNumber" to profile.mcNumber,
            "dotNumber" to profile.dotNumber,
            "cdlNumber" to profile.cdlNumber,
            "cdlClass" to profile.cdlClass,
            "cdlState" to profile.cdlState,
            "cdlEndorsements" to profile.cdlEndorsements,
            "cdlExpirationMillis" to profile.cdlExpirationMillis,
            "medicalCardExpirationMillis" to profile.medicalCardExpirationMillis,
            "homeBaseCityState" to profile.homeBaseCityState,
            "yearsExperience" to profile.yearsExperience,
            "emergencyContactName" to profile.emergencyContactName,
            "emergencyContactPhone" to profile.emergencyContactPhone,
            "bioOrNotes" to profile.bioOrNotes,
            "photoBase64" to profile.photoBase64,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    private fun buildDriverProfileUpdateMap(profile: DriverProfile): Map<String, Any> {
        val raw = mapOf<String, Any?>(
            "fullName" to profile.fullName,
            "handleOrNickname" to profile.handleOrNickname,
            "phone" to profile.phone,
            "email" to profile.email,
            "companyName" to profile.companyName,
            "mcNumber" to profile.mcNumber,
            "dotNumber" to profile.dotNumber,
            "cdlNumber" to profile.cdlNumber,
            "cdlClass" to profile.cdlClass,
            "cdlState" to profile.cdlState,
            "cdlEndorsements" to profile.cdlEndorsements,
            "cdlExpirationMillis" to profile.cdlExpirationMillis,
            "medicalCardExpirationMillis" to profile.medicalCardExpirationMillis,
            "homeBaseCityState" to profile.homeBaseCityState,
            "yearsExperience" to profile.yearsExperience,
            "emergencyContactName" to profile.emergencyContactName,
            "emergencyContactPhone" to profile.emergencyContactPhone,
            "bioOrNotes" to profile.bioOrNotes,
            "photoBase64" to profile.photoBase64,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        val result = mutableMapOf<String, Any>()
        raw.forEach { (k, v) ->
            result[k] = v ?: FieldValue.delete()
        }
        return result
    }

    // --- DVIR INSPECTIONS (FMCSA 49 CFR 396.11) ---

    override suspend fun addDvirInspection(
        userId: String,
        inspection: DvirInspection,
        currentTruckOdometer: Long?,
    ): Result<String> {
        var path = "users/$userId/dvir_inspections"
        return try {
            val uid = requireUserId(userId)
            val clean = sanitizeDvirInspection(uid, inspection)
            val docRef = dvirInspectionsRef(uid).document()
            path = docRef.path

            val shouldUpdateTruckOdo = if (clean.truckId != FLEET_GENERAL_TRUCK_ID && clean.odometerMiles > 0L) {
                val existingOdo = currentTruckOdometer ?: run {
                    val truckSnap = trucksRef(uid).document(clean.truckId).get().await()
                    if (truckSnap.exists()) truckSnap.getLong("odometerMiles") ?: 0L else Long.MAX_VALUE
                }
                clean.odometerMiles > existingOdo
            } else {
                false
            }

            val batch = db.batch()
            batch.set(docRef, buildDvirCreateMap(uid, clean))
            if (shouldUpdateTruckOdo) {
                batch.update(
                    trucksRef(uid).document(clean.truckId),
                    mapOf(
                        "odometerMiles" to clean.odometerMiles,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            batch.commit().await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateDvirInspection(
        userId: String,
        inspection: DvirInspection,
    ): Result<Unit> {
        var path = "users/$userId/dvir_inspections/${inspection.id}"
        return try {
            val uid = requireUserId(userId)
            require(inspection.id.isNotBlank()) { "DVIR ID is required for update." }
            val clean = sanitizeDvirInspection(uid, inspection)
            val docRef = dvirInspectionsRef(uid).document(inspection.id)
            path = docRef.path
            docRef.update(buildDvirUpdateMap(clean)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun markDvirDefectsCorrected(
        userId: String,
        inspectionId: String,
        correctiveActionNotes: String,
        mechanicSignOff: String,
    ): Result<Unit> {
        var path = "users/$userId/dvir_inspections/$inspectionId"
        return try {
            val uid = requireUserId(userId)
            require(inspectionId.isNotBlank()) { "DVIR ID is required." }
            val cleanNotes = correctiveActionNotes.trim().take(500)
            val cleanMechanic = mechanicSignOff.trim().take(80)
            require(cleanNotes.isNotEmpty()) { "Please enter corrective repair notes." }
            require(cleanMechanic.isNotEmpty()) { "Mechanic or driver sign-off name is required." }

            val docRef = dvirInspectionsRef(uid).document(inspectionId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "status" to DvirStatus.DEFECTS_CORRECTED.name,
                    "outOfServiceDefect" to false,
                    "correctiveActionNotes" to cleanNotes,
                    "mechanicSignOff" to cleanMechanic,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteDvirInspection(
        userId: String,
        inspectionId: String,
    ): Result<Unit> {
        var path = "users/$userId/dvir_inspections/$inspectionId"
        return try {
            val uid = requireUserId(userId)
            require(inspectionId.isNotBlank()) { "DVIR ID is required." }
            val docRef = dvirInspectionsRef(uid).document(inspectionId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun sanitizeDvirInspection(uid: String, inspection: DvirInspection): DvirInspection {
        val cleanTruckId = inspection.truckId.trim().ifEmpty { FLEET_GENERAL_TRUCK_ID }
        val cleanTruckName = inspection.truckName.trim().ifEmpty { FLEET_GENERAL_TRUCK_NAME }.take(60)
        val cleanDriver = inspection.driverName.trim().ifEmpty { "Driver" }.take(80)
        require(inspection.odometerMiles in 0L..5_000_000L) {
            "Odometer must be between 0 and 5,000,000 miles."
        }
        require(inspection.inspectionDateMillis in 1L..4_102_444_800_000L) {
            "Inspection date is invalid."
        }
        val cleanChecked = inspection.checkedItemIds
            .map { it.trim().take(48) }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(25)
        val cleanDefects = inspection.defectItemIds
            .map { it.trim().take(48) }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(25)
        val resolvedStatus = when {
            cleanDefects.isEmpty() -> DvirStatus.SATISFACTORY
            inspection.statusEnum == DvirStatus.DEFECTS_CORRECTED -> DvirStatus.DEFECTS_CORRECTED
            else -> DvirStatus.DEFECTS_NOTED
        }
        val hasOos = resolvedStatus == DvirStatus.DEFECTS_NOTED && (
            inspection.outOfServiceDefect || cleanDefects.any { id ->
                DvirChecklistCatalog.itemById(id)?.outOfServiceRisk == true
            }
            )
        return inspection.copy(
            userId = uid,
            truckId = cleanTruckId,
            truckName = cleanTruckName,
            inspectionType = DvirInspectionType.fromRaw(inspection.inspectionType).name,
            vehiclePreset = DvirVehiclePreset.fromRaw(inspection.vehiclePreset).name,
            odometerMiles = inspection.odometerMiles,
            trailerNumber = inspection.trailerNumber?.trim()?.takeIf { it.isNotEmpty() }?.take(32),
            locationLabel = inspection.locationLabel?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
            driverName = cleanDriver,
            checkedItemIds = cleanChecked,
            defectItemIds = cleanDefects,
            outOfServiceDefect = hasOos,
            status = resolvedStatus.name,
            defectNotes = inspection.defectNotes?.trim()?.takeIf { it.isNotEmpty() }?.take(500),
            correctiveActionNotes = inspection.correctiveActionNotes?.trim()?.takeIf { it.isNotEmpty() }?.take(500),
            mechanicSignOff = inspection.mechanicSignOff?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
        )
    }

    private fun buildDvirCreateMap(uid: String, dvir: DvirInspection): Map<String, Any> {
        val raw = mapOf<String, Any?>(
            "userId" to uid,
            "truckId" to dvir.truckId,
            "truckName" to dvir.truckName,
            "inspectionType" to dvir.inspectionType,
            "vehiclePreset" to dvir.vehiclePreset,
            "inspectionDateMillis" to dvir.inspectionDateMillis,
            "odometerMiles" to dvir.odometerMiles,
            "trailerNumber" to dvir.trailerNumber,
            "locationLabel" to dvir.locationLabel,
            "driverName" to dvir.driverName,
            "checkedItemIds" to dvir.checkedItemIds,
            "defectItemIds" to dvir.defectItemIds,
            "outOfServiceDefect" to dvir.outOfServiceDefect,
            "status" to dvir.status,
            "defectNotes" to dvir.defectNotes,
            "correctiveActionNotes" to dvir.correctiveActionNotes,
            "mechanicSignOff" to dvir.mechanicSignOff,
            "driverCertified" to dvir.driverCertified,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    private fun buildDvirUpdateMap(dvir: DvirInspection): Map<String, Any> {
        val raw = mapOf<String, Any?>(
            "truckId" to dvir.truckId,
            "truckName" to dvir.truckName,
            "inspectionType" to dvir.inspectionType,
            "vehiclePreset" to dvir.vehiclePreset,
            "inspectionDateMillis" to dvir.inspectionDateMillis,
            "odometerMiles" to dvir.odometerMiles,
            "trailerNumber" to dvir.trailerNumber,
            "locationLabel" to dvir.locationLabel,
            "driverName" to dvir.driverName,
            "checkedItemIds" to dvir.checkedItemIds,
            "defectItemIds" to dvir.defectItemIds,
            "outOfServiceDefect" to dvir.outOfServiceDefect,
            "status" to dvir.status,
            "defectNotes" to dvir.defectNotes,
            "correctiveActionNotes" to dvir.correctiveActionNotes,
            "mechanicSignOff" to dvir.mechanicSignOff,
            "driverCertified" to dvir.driverCertified,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        val result = mutableMapOf<String, Any>()
        raw.forEach { (k, v) ->
            result[k] = v ?: FieldValue.delete()
        }
        return result
    }
}
