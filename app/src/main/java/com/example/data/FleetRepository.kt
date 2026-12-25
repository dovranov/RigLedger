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

class FleetRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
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

    private fun billsRef(uid: String) =
        db.collection("users").document(uid).collection("recurring_bills")

    private fun earningsRef(uid: String) =
        db.collection("users").document(uid).collection("earnings")

    private fun maintenanceRef(uid: String) =
        db.collection("users").document(uid).collection("maintenance_items")

    // --- REALTIME OBSERVATION FLOWS ---

    fun observeTrucks(userId: String): Flow<List<Truck>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/trucks"
        emitAll(
            trucksRef(uid)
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

    fun observeExpenses(userId: String): Flow<List<Expense>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/expenses"
        emitAll(
            expensesRef(uid)
                .orderBy("expenseDateMillis", Query.Direction.DESCENDING)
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

    fun observeRecurringBills(userId: String): Flow<List<RecurringBill>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/recurring_bills"
        emitAll(
            billsRef(uid)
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

    fun observeEarnings(userId: String): Flow<List<Earning>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/earnings"
        emitAll(
            earningsRef(uid)
                .orderBy("earningDateMillis", Query.Direction.DESCENDING)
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

    fun observeMaintenanceItems(userId: String): Flow<List<MaintenanceItem>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/maintenance_items"
        emitAll(
            maintenanceRef(uid)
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

    suspend fun addTruck(userId: String, truck: Truck): Result<String> {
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

    suspend fun updateTruck(userId: String, truck: Truck): Result<Unit> {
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
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTruckOdometer(userId: String, truckId: String, odometerMiles: Long): Result<Unit> {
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

    suspend fun deleteTruck(userId: String, truckId: String): Result<Unit> {
        var path = "users/$userId/trucks/$truckId"
        return try {
            val uid = requireUserId(userId)
            require(truckId.isNotBlank()) { "Truck ID is required." }
            val docRef = trucksRef(uid).document(truckId)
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

    // --- EXPENSE MUTATIONS ---

    suspend fun addExpense(userId: String, expense: Expense): Result<String> {
        var path = "users/$userId/expenses"
        return try {
            val uid = requireUserId(userId)
            validateExpense(expense)
            val docRef = expensesRef(uid).document()
            path = docRef.path

            val payload = buildExpenseCreateMap(uid, expense)
            docRef.set(payload).await()

            // Also update truck odometer if this expense has a higher reading
            val odo = expense.odometerMiles
            if (expense.truckId != FLEET_GENERAL_TRUCK_ID && odo != null && odo > 0L) {
                val truckSnap = trucksRef(uid).document(expense.truckId).get().await()
                val existingOdo = truckSnap.getLong("odometerMiles") ?: 0L
                if (odo > existingOdo) {
                    trucksRef(uid).document(expense.truckId).update(
                        mapOf(
                            "odometerMiles" to odo,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateExpense(userId: String, expense: Expense): Result<Unit> {
        var path = "users/$userId/expenses/${expense.id}"
        return try {
            val uid = requireUserId(userId)
            require(expense.id.isNotBlank()) { "Expense ID is required." }
            validateExpense(expense)
            val docRef = expensesRef(uid).document(expense.id)
            path = docRef.path
            docRef.update(buildExpenseUpdateMap(expense)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteExpense(userId: String, expenseId: String): Result<Unit> {
        var path = "users/$userId/expenses/$expenseId"
        return try {
            val uid = requireUserId(userId)
            require(expenseId.isNotBlank()) { "Expense ID is required." }
            val docRef = expensesRef(uid).document(expenseId)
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

    suspend fun attachExpenseReceipt(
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
            path = docRef.path
            docRef.update(
                mapOf(
                    "receiptPhotoBase64" to (cleanBase64 ?: FieldValue.delete()),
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
            "receiptPhotoBase64" to expense.receiptPhotoBase64?.trim()
                ?.takeIf { it.isNotEmpty() && it.length <= MAX_RECEIPT_BASE64_LENGTH },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    private fun buildExpenseUpdateMap(expense: Expense): Map<String, Any> {
        val raw = mapOf<String, Any?>(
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
            "receiptPhotoBase64" to expense.receiptPhotoBase64?.trim()
                ?.takeIf { it.isNotEmpty() && it.length <= MAX_RECEIPT_BASE64_LENGTH },
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        val result = mutableMapOf<String, Any>()
        raw.forEach { (k, v) ->
            result[k] = v ?: FieldValue.delete()
        }
        return result
    }

    // --- RECURRING BILLS MUTATIONS ---

    suspend fun addRecurringBill(userId: String, bill: RecurringBill): Result<String> {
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

    suspend fun updateRecurringBill(userId: String, bill: RecurringBill): Result<Unit> {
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

    suspend fun deleteRecurringBill(userId: String, billId: String): Result<Unit> {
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
    suspend fun logBillAsPaid(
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

    suspend fun addEarning(userId: String, earning: Earning): Result<String> {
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

    suspend fun updateEarning(userId: String, earning: Earning): Result<Unit> {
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

    suspend fun updateEarningStatus(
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

    suspend fun deleteEarning(userId: String, earningId: String): Result<Unit> {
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

    suspend fun addMaintenanceItem(userId: String, item: MaintenanceItem): Result<String> {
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

    suspend fun addMaintenanceItemsBatch(userId: String, items: List<MaintenanceItem>): Result<Int> {
        val path = "users/$userId/maintenance_items"
        return try {
            val uid = requireUserId(userId)
            if (items.isEmpty()) return Result.success(0)
            val batch = db.batch()
            items.forEach { item ->
                validateMaintenanceItem(item)
                val docRef = maintenanceRef(uid).document()
                batch.set(docRef, buildMaintenanceCreateMap(uid, item))
            }
            batch.commit().await()
            Result.success(items.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMaintenanceItem(userId: String, item: MaintenanceItem): Result<Unit> {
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

    suspend fun deleteMaintenanceItem(userId: String, itemId: String): Result<Unit> {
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
}
