package com.example.data

import androidx.annotation.Keep
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Toll
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.CatDispatchColor
import com.example.ui.theme.CatFuelColor
import com.example.ui.theme.CatInsuranceColor
import com.example.ui.theme.CatLodgingColor
import com.example.ui.theme.CatMaintenanceColor
import com.example.ui.theme.CatOtherColor
import com.example.ui.theme.CatParkingColor
import com.example.ui.theme.CatPaymentColor
import com.example.ui.theme.CatPermitsColor
import com.example.ui.theme.CatRepairsColor
import com.example.ui.theme.CatTiresColor
import com.example.ui.theme.CatTollsColor
import com.example.ui.theme.EarnBonusColor
import com.example.ui.theme.EarnDedicatedColor
import com.example.ui.theme.EarnDetentionColor
import com.example.ui.theme.EarnFscColor
import com.example.ui.theme.EarnLoadColor
import com.example.ui.theme.EarnOtherColor
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

const val FLEET_GENERAL_TRUCK_ID = "FLEET_GENERAL"
const val FLEET_GENERAL_TRUCK_NAME = "All Fleet"

enum class ExpenseCategory(
    val label: String,
    val shortLabel: String,
    val subtitle: String,
    val icon: ImageVector,
    val accentColor: Color,
    val fixedByDefault: Boolean,
) {
    FUEL(
        label = "Fuel & DEF",
        shortLabel = "Fuel",
        subtitle = "Diesel, DEF, reefer fuel & additives",
        icon = Icons.Rounded.LocalGasStation,
        accentColor = CatFuelColor,
        fixedByDefault = false,
    ),
    MONTHLY_PAYMENT(
        label = "Monthly Payment",
        shortLabel = "Payment",
        subtitle = "Truck note, lease & trailer payments",
        icon = Icons.Rounded.AccountBalance,
        accentColor = CatPaymentColor,
        fixedByDefault = true,
    ),
    REPAIRS(
        label = "Repairs",
        shortLabel = "Repairs",
        subtitle = "Breakdown, engine, brakes & roadside",
        icon = Icons.Rounded.Build,
        accentColor = CatRepairsColor,
        fixedByDefault = false,
    ),
    MAINTENANCE(
        label = "Maintenance",
        shortLabel = "PM Service",
        subtitle = "Oil change, PM service, wash & DOT inspection",
        icon = Icons.Rounded.Handyman,
        accentColor = CatMaintenanceColor,
        fixedByDefault = false,
    ),
    TIRES(
        label = "Tires & Alignment",
        shortLabel = "Tires",
        subtitle = "Steer, drive, trailer tires & balancing",
        icon = Icons.Rounded.DirectionsCar,
        accentColor = CatTiresColor,
        fixedByDefault = false,
    ),
    INSURANCE(
        label = "Insurance",
        shortLabel = "Insurance",
        subtitle = "Liability, cargo, bobtail & physical damage",
        icon = Icons.Rounded.Shield,
        accentColor = CatInsuranceColor,
        fixedByDefault = true,
    ),
    TOLLS_SCALES(
        label = "Tolls & Scales",
        shortLabel = "Tolls",
        subtitle = "Highway tolls, E-ZPass, PrePass & CAT scales",
        icon = Icons.Rounded.Toll,
        accentColor = CatTollsColor,
        fixedByDefault = false,
    ),
    PERMITS_TAXES(
        label = "Permits & Taxes",
        shortLabel = "Permits",
        subtitle = "IFTA, IRP plates, HVUT 2290, UCR & permits",
        icon = Icons.Rounded.Gavel,
        accentColor = CatPermitsColor,
        fixedByDefault = true,
    ),
    PARKING_LUMPER(
        label = "Parking & Lumper",
        shortLabel = "Parking",
        subtitle = "Yard rent, paid parking & lumper unloading",
        icon = Icons.Rounded.LocalParking,
        accentColor = CatParkingColor,
        fixedByDefault = false,
    ),
    DISPATCH_SOFTWARE(
        label = "Dispatch & ELD",
        shortLabel = "Dispatch",
        subtitle = "ELD, load boards, dispatch & factoring fees",
        icon = Icons.Rounded.Router,
        accentColor = CatDispatchColor,
        fixedByDefault = true,
    ),
    DRIVER_LODGING(
        label = "Driver & Lodging",
        shortLabel = "On Road",
        subtitle = "Per diem meals, showers & overnight motels",
        icon = Icons.Rounded.Hotel,
        accentColor = CatLodgingColor,
        fixedByDefault = false,
    ),
    OTHER(
        label = "Other Supplies",
        shortLabel = "Other",
        subtitle = "Straps, chains, safety gear & misc",
        icon = Icons.Rounded.Category,
        accentColor = CatOtherColor,
        fixedByDefault = false,
    );

    companion object {
        fun fromRaw(raw: String?): ExpenseCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class PaymentMethod(val label: String) {
    FUEL_CARD("Fuel Card"),
    CREDIT_CARD("Credit Card"),
    DEBIT_CARD("Debit Card"),
    BANK_ACH("Bank ACH"),
    CASH("Cash"),
    CHECK("Check"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: CREDIT_CARD
    }
}

enum class BillFrequency(val label: String, val monthlyMultiplier: Double) {
    MONTHLY("Monthly", 1.0),
    QUARTERLY("Quarterly", 1.0 / 3.0),
    ANNUAL("Annual", 1.0 / 12.0),
    WEEKLY("Weekly", 4.333);

    companion object {
        fun fromRaw(raw: String?): BillFrequency =
            entries.firstOrNull { it.name == raw } ?: MONTHLY
    }
}

enum class ExpenseSortOrder(val label: String) {
    NEWEST("Newest"),
    OLDEST("Oldest"),
    HIGHEST("Highest $"),
    LOWEST("Lowest $"),
}

enum class EarningCategory(
    val label: String,
    val shortLabel: String,
    val subtitle: String,
    val icon: ImageVector,
    val accentColor: Color,
) {
    FREIGHT_LOAD(
        label = "Freight Load",
        shortLabel = "Load",
        subtitle = "Linehaul, broker rate cons & spot loads",
        icon = Icons.Rounded.LocalShipping,
        accentColor = EarnLoadColor,
    ),
    FUEL_SURCHARGE(
        label = "Fuel Surcharge",
        shortLabel = "FSC",
        subtitle = "Fuel surcharge & mileage pass-through",
        icon = Icons.Rounded.LocalGasStation,
        accentColor = EarnFscColor,
    ),
    DETENTION_LAYOVER(
        label = "Detention & Layover",
        shortLabel = "Detention",
        subtitle = "Wait time, TONU & overnight layover pay",
        icon = Icons.Rounded.Schedule,
        accentColor = EarnDetentionColor,
    ),
    DEDICATED_CONTRACT(
        label = "Dedicated Run",
        shortLabel = "Dedicated",
        subtitle = "Weekly dedicated lane & contract settlement",
        icon = Icons.Rounded.Verified,
        accentColor = EarnDedicatedColor,
    ),
    ACCESSORIAL_BONUS(
        label = "Accessorial & Bonus",
        shortLabel = "Bonus",
        subtitle = "Tarp pay, extra stops & safety bonus",
        icon = Icons.Rounded.Star,
        accentColor = EarnBonusColor,
    ),
    OTHER_INCOME(
        label = "Other Income",
        shortLabel = "Other",
        subtitle = "Trailer lease, rebate or misc settlement",
        icon = Icons.Rounded.Payments,
        accentColor = EarnOtherColor,
    );

    companion object {
        fun fromRaw(raw: String?): EarningCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER_INCOME
    }
}

enum class SettlementStatus(val label: String) {
    PAID("Paid"),
    PENDING("Pending"),
    FACTORED("Factored");

    companion object {
        fun fromRaw(raw: String?): SettlementStatus =
            entries.firstOrNull { it.name == raw } ?: PAID
    }
}

@Keep
@IgnoreExtraProperties
data class Truck(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val make: String? = null,
    val model: String? = null,
    val year: Long? = null,
    val unitNumber: String? = null,
    val plateNumber: String? = null,
    val vin: String? = null,
    val odometerMiles: Long = 0L,
    val monthlyPaymentCents: Long = 0L,
    val monthlyInsuranceCents: Long = 0L,
    val fuelTankGallons: Double? = null,
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val specLine: String
        get() = listOfNotNull(
            year?.toString(),
            make?.takeIf { it.isNotBlank() },
            model?.takeIf { it.isNotBlank() },
        ).joinToString(" ")
}

@Keep
@IgnoreExtraProperties
data class Expense(
    @DocumentId val id: String = "",
    val userId: String = "",
    val truckId: String = FLEET_GENERAL_TRUCK_ID,
    val truckName: String = FLEET_GENERAL_TRUCK_NAME,
    val category: String = ExpenseCategory.OTHER.name,
    val title: String = "",
    val amountCents: Long = 0L,
    val expenseDateMillis: Long = System.currentTimeMillis(),
    val vendor: String? = null,
    val notes: String? = null,
    val paymentMethod: String = PaymentMethod.CREDIT_CARD.name,
    val recurring: Boolean = false,
    val taxDeductible: Boolean = true,
    val gallons: Double? = null,
    val odometerMiles: Long? = null,
    val stateCode: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val categoryEnum: ExpenseCategory
        get() = ExpenseCategory.fromRaw(category)

    val paymentMethodEnum: PaymentMethod
        get() = PaymentMethod.fromRaw(paymentMethod)

    val pricePerGallon: Double?
        get() = if (gallons != null && gallons > 0.0 && amountCents > 0L) {
            (amountCents / 100.0) / gallons
        } else {
            null
        }
}

@Keep
@IgnoreExtraProperties
data class RecurringBill(
    @DocumentId val id: String = "",
    val userId: String = "",
    val truckId: String = FLEET_GENERAL_TRUCK_ID,
    val truckName: String = FLEET_GENERAL_TRUCK_NAME,
    val title: String = "",
    val category: String = ExpenseCategory.MONTHLY_PAYMENT.name,
    val amountCents: Long = 0L,
    val dueDayOfMonth: Long = 1L,
    val frequency: String = BillFrequency.MONTHLY.name,
    val vendor: String? = null,
    val lastPaidMonthKey: String? = null,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val categoryEnum: ExpenseCategory
        get() = ExpenseCategory.fromRaw(category)

    val frequencyEnum: BillFrequency
        get() = BillFrequency.fromRaw(frequency)

    fun paidForMonth(monthKey: String): Boolean = lastPaidMonthKey == monthKey
}

@Keep
@IgnoreExtraProperties
data class Earning(
    @DocumentId val id: String = "",
    val userId: String = "",
    val truckId: String = FLEET_GENERAL_TRUCK_ID,
    val truckName: String = FLEET_GENERAL_TRUCK_NAME,
    val category: String = EarningCategory.FREIGHT_LOAD.name,
    val title: String = "",
    val amountCents: Long = 0L,
    val earningDateMillis: Long = System.currentTimeMillis(),
    val brokerOrClient: String? = null,
    val loadNumber: String? = null,
    val originState: String? = null,
    val destinationState: String? = null,
    val loadedMiles: Long? = null,
    val driverSharePercent: Double = 100.0,
    val status: String = SettlementStatus.PAID.name,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val categoryEnum: EarningCategory
        get() = EarningCategory.fromRaw(category)

    val statusEnum: SettlementStatus
        get() = SettlementStatus.fromRaw(status)

    val clampedDriverPercent: Double
        get() = driverSharePercent.takeIf { !it.isNaN() && !it.isInfinite() }?.coerceIn(0.0, 100.0) ?: 100.0

    val driverTakeHomeCents: Long
        get() = ((amountCents.toDouble() * clampedDriverPercent) / 100.0).roundToLong()

    val companyCarrierShareCents: Long
        get() = (amountCents - driverTakeHomeCents).coerceAtLeast(0L)

    val companyCarrierPercent: Double
        get() = (100.0 - clampedDriverPercent).coerceIn(0.0, 100.0)

    val ratePerMile: Double?
        get() = if (loadedMiles != null && loadedMiles > 0L && amountCents > 0L) {
            (amountCents / 100.0) / loadedMiles.toDouble()
        } else {
            null
        }

    val driverRatePerMile: Double?
        get() = if (loadedMiles != null && loadedMiles > 0L && driverTakeHomeCents > 0L) {
            (driverTakeHomeCents / 100.0) / loadedMiles.toDouble()
        } else {
            null
        }

    val laneLabel: String?
        get() {
            val orig = originState?.takeIf { it.isNotBlank() }
            val dest = destinationState?.takeIf { it.isNotBlank() }
            return when {
                orig != null && dest != null -> "$orig → $dest"
                orig != null -> orig
                dest != null -> dest
                else -> null
            }
        }
}

fun formatPercent(value: Double): String {
    val clamped = value.coerceIn(0.0, 100.0)
    val roundedInt = clamped.roundToLong().toDouble()
    return if (kotlin.math.abs(clamped - roundedInt) < 0.05) {
        "${roundedInt.toInt()}%"
    } else {
        String.format(Locale.US, "%.1f%%", clamped)
    }
}

// Formatting & date helpers
fun formatCurrency(cents: Long): String {
    val formatter = NumberFormat.getCurrencyInstance(Locale.US)
    return formatter.format(cents / 100.0)
}

fun formatSignedCurrency(cents: Long): String {
    val absFormatted = formatCurrency(kotlin.math.abs(cents))
    return when {
        cents > 0L -> "+$absFormatted"
        cents < 0L -> "-$absFormatted"
        else -> absFormatted
    }
}

fun formatCompactCurrency(cents: Long): String {
    val dollars = cents / 100.0
    return when {
        dollars >= 100_000.0 -> String.format(Locale.US, "$%.0fk", dollars / 1000.0)
        dollars >= 10_000.0 -> String.format(Locale.US, "$%.1fk", dollars / 1000.0)
        else -> formatCurrency(cents)
    }
}

fun parseDollarsToCents(input: String): Long? {
    val cleaned = input.trim().replace(",", "").replace("$", "")
    if (cleaned.isEmpty()) return null
    val value = cleaned.toDoubleOrNull() ?: return null
    if (value.isNaN() || value.isInfinite() || value < 0.0) return null
    return (value * 100.0).roundToLong()
}

fun formatDollarsInput(cents: Long): String {
    if (cents <= 0L) return ""
    return String.format(Locale.US, "%.2f", cents / 100.0)
}

fun formatNumber(value: Long): String = NumberFormat.getIntegerInstance(Locale.US).format(value)

fun formatDateShort(millis: Long): String {
    val sdf = SimpleDateFormat("MMM d, yyyy", Locale.US)
    return sdf.format(Date(millis))
}

fun formatDateChip(millis: Long): String {
    val sdf = SimpleDateFormat("MMM d", Locale.US)
    return sdf.format(Date(millis))
}

fun currentMonthKey(): String = monthKeyFromMillis(System.currentTimeMillis())

fun monthKeyFromMillis(millis: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    return String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
}

fun shiftMonthKey(monthKey: String, deltaMonths: Int): String {
    val parts = monthKey.split("-")
    if (parts.size != 2) return currentMonthKey()
    val year = parts[0].toIntOrNull() ?: return currentMonthKey()
    val month = parts[1].toIntOrNull() ?: return currentMonthKey()
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month - 1)
        set(Calendar.DAY_OF_MONTH, 1)
        add(Calendar.MONTH, deltaMonths)
    }
    return String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
}

fun formatMonthLabel(monthKey: String): String {
    val parts = monthKey.split("-")
    if (parts.size != 2) return monthKey
    val year = parts[0].toIntOrNull() ?: return monthKey
    val month = parts[1].toIntOrNull() ?: return monthKey
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month - 1)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    return SimpleDateFormat("MMMM yyyy", Locale.US).format(cal.time)
}

fun formatMonthShort(monthKey: String): String {
    val parts = monthKey.split("-")
    if (parts.size != 2) return monthKey
    val year = parts[0].toIntOrNull() ?: return monthKey
    val month = parts[1].toIntOrNull() ?: return monthKey
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month - 1)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    return SimpleDateFormat("MMM", Locale.US).format(cal.time)
}

fun formatOrdinalDay(day: Long): String {
    val d = day.coerceIn(1L, 31L)
    val suffix = if (d in 11L..13L) {
        "th"
    } else {
        when (d % 10L) {
            1L -> "st"
            2L -> "nd"
            3L -> "rd"
            else -> "th"
        }
    }
    return "$d$suffix"
}
