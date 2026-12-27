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
    val scheduleCLine: String,
) {
    FUEL(
        label = "Fuel & DEF",
        shortLabel = "Fuel",
        subtitle = "Diesel, DEF, reefer fuel & additives",
        icon = Icons.Rounded.LocalGasStation,
        accentColor = CatFuelColor,
        fixedByDefault = false,
        scheduleCLine = "Line 9 · Car & Truck (Fuel)",
    ),
    MONTHLY_PAYMENT(
        label = "Monthly Payment",
        shortLabel = "Payment",
        subtitle = "Truck note, lease & trailer payments",
        icon = Icons.Rounded.AccountBalance,
        accentColor = CatPaymentColor,
        fixedByDefault = true,
        scheduleCLine = "Line 16b/20b · Interest & Lease",
    ),
    REPAIRS(
        label = "Repairs",
        shortLabel = "Repairs",
        subtitle = "Breakdown, engine, brakes & roadside",
        icon = Icons.Rounded.Build,
        accentColor = CatRepairsColor,
        fixedByDefault = false,
        scheduleCLine = "Line 21 · Repairs & Maintenance",
    ),
    MAINTENANCE(
        label = "Maintenance",
        shortLabel = "PM Service",
        subtitle = "Oil change, PM service, wash & DOT inspection",
        icon = Icons.Rounded.Handyman,
        accentColor = CatMaintenanceColor,
        fixedByDefault = false,
        scheduleCLine = "Line 21 · Repairs & Maintenance",
    ),
    TIRES(
        label = "Tires & Alignment",
        shortLabel = "Tires",
        subtitle = "Steer, drive, trailer tires & balancing",
        icon = Icons.Rounded.DirectionsCar,
        accentColor = CatTiresColor,
        fixedByDefault = false,
        scheduleCLine = "Line 21 · Repairs & Maintenance",
    ),
    INSURANCE(
        label = "Insurance",
        shortLabel = "Insurance",
        subtitle = "Liability, cargo, bobtail & physical damage",
        icon = Icons.Rounded.Shield,
        accentColor = CatInsuranceColor,
        fixedByDefault = true,
        scheduleCLine = "Line 15 · Insurance",
    ),
    TOLLS_SCALES(
        label = "Tolls & Scales",
        shortLabel = "Tolls",
        subtitle = "Highway tolls, E-ZPass, PrePass & CAT scales",
        icon = Icons.Rounded.Toll,
        accentColor = CatTollsColor,
        fixedByDefault = false,
        scheduleCLine = "Line 9 · Tolls & Scales",
    ),
    PERMITS_TAXES(
        label = "Permits & Taxes",
        shortLabel = "Permits",
        subtitle = "IFTA, IRP plates, HVUT 2290, UCR & permits",
        icon = Icons.Rounded.Gavel,
        accentColor = CatPermitsColor,
        fixedByDefault = true,
        scheduleCLine = "Line 23 · Taxes & Licenses",
    ),
    PARKING_LUMPER(
        label = "Parking & Lumper",
        shortLabel = "Parking",
        subtitle = "Yard rent, paid parking & lumper unloading",
        icon = Icons.Rounded.LocalParking,
        accentColor = CatParkingColor,
        fixedByDefault = false,
        scheduleCLine = "Line 27a · Parking & Lumper",
    ),
    DISPATCH_SOFTWARE(
        label = "Dispatch & ELD",
        shortLabel = "Dispatch",
        subtitle = "ELD, load boards, dispatch & factoring fees",
        icon = Icons.Rounded.Router,
        accentColor = CatDispatchColor,
        fixedByDefault = true,
        scheduleCLine = "Line 10/18 · Dispatch & ELD",
    ),
    DRIVER_LODGING(
        label = "Driver & Lodging",
        shortLabel = "On Road",
        subtitle = "Per diem meals, showers & overnight motels",
        icon = Icons.Rounded.Hotel,
        accentColor = CatLodgingColor,
        fixedByDefault = false,
        scheduleCLine = "Line 24 · Travel & Per Diem",
    ),
    OTHER(
        label = "Other Supplies",
        shortLabel = "Other",
        subtitle = "Straps, chains, safety gear & misc",
        icon = Icons.Rounded.Category,
        accentColor = CatOtherColor,
        fixedByDefault = false,
        scheduleCLine = "Line 27a · Other Truck Expenses",
    );

    companion object {
        fun fromRaw(raw: String?): ExpenseCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class LedgerPeriodMode(val label: String) {
    MONTH("Month"),
    QUARTER("Quarter"),
    YTD("YTD"),
    ALL_TIME("All Time"),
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
    val fuelCardProgram: String? = null,
    val hasReceipt: Boolean = false,
    val receiptPhotoBase64: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val categoryEnum: ExpenseCategory
        get() = ExpenseCategory.fromRaw(category)

    val paymentMethodEnum: PaymentMethod
        get() = PaymentMethod.fromRaw(paymentMethod)

    val hasReceiptPhoto: Boolean
        get() = hasReceipt || !receiptPhotoBase64.isNullOrBlank()

    val pricePerGallon: Double?
        get() = if (gallons != null && gallons > 0.0 && amountCents > 0L) {
            (amountCents / 100.0) / gallons
        } else {
            null
        }
}

val FUEL_CARD_LOYALTY_PRESETS: List<String> = listOf(
    "Pilot Flying J",
    "Love's",
    "TA / Petro",
    "RTS Fuel Card",
    "Mudflap",
    "NASTC",
    "EFS / Comdata",
    "WEX",
)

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

private inline fun <T> threadLocalOf(crossinline factory: () -> T): ThreadLocal<T> =
    object : ThreadLocal<T>() {
        override fun initialValue(): T = factory()
    }

// Thread-safe cached formatters & calendars to avoid repeated ICU allocations on the main thread
private val currencyFormatLocal = threadLocalOf { NumberFormat.getCurrencyInstance(Locale.US) }
private val integerFormatLocal = threadLocalOf { NumberFormat.getIntegerInstance(Locale.US) }
private val dateShortFormatLocal = threadLocalOf { SimpleDateFormat("MMM d, yyyy", Locale.US) }
private val dateChipFormatLocal = threadLocalOf { SimpleDateFormat("MMM d", Locale.US) }
private val monthLabelFormatLocal = threadLocalOf { SimpleDateFormat("MMMM yyyy", Locale.US) }
private val monthShortFormatLocal = threadLocalOf { SimpleDateFormat("MMM", Locale.US) }
private val calendarLocal = threadLocalOf { Calendar.getInstance() }

// Formatting & date helpers
fun formatCurrency(cents: Long): String {
    return currencyFormatLocal.get()!!.format(cents / 100.0)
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
    val sign = if (cents < 0L) "-" else ""
    val absDollars = kotlin.math.abs(cents) / 100.0
    return when {
        absDollars >= 100_000.0 -> String.format(Locale.US, "%s$%.0fk", sign, absDollars / 1000.0)
        absDollars >= 10_000.0 -> String.format(Locale.US, "%s$%.1fk", sign, absDollars / 1000.0)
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

fun formatNumber(value: Long): String = integerFormatLocal.get()!!.format(value)

fun formatDateShort(millis: Long): String {
    return dateShortFormatLocal.get()!!.format(Date(millis))
}

fun formatDateChip(millis: Long): String {
    return dateChipFormatLocal.get()!!.format(Date(millis))
}

fun currentMonthKey(): String = monthKeyFromMillis(System.currentTimeMillis())

fun monthKeyFromMillis(millis: Long): String {
    val cal = calendarLocal.get()!!
    cal.timeInMillis = millis
    return String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
}

fun shiftMonthKey(monthKey: String, deltaMonths: Int): String {
    val parts = monthKey.split("-")
    if (parts.size != 2) return currentMonthKey()
    val year = parts[0].toIntOrNull() ?: return currentMonthKey()
    val month = parts[1].toIntOrNull() ?: return currentMonthKey()
    val cal = calendarLocal.get()!!
    cal.clear()
    cal.set(Calendar.YEAR, year)
    cal.set(Calendar.MONTH, month - 1)
    cal.set(Calendar.DAY_OF_MONTH, 1)
    cal.add(Calendar.MONTH, deltaMonths)
    return String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
}

fun formatMonthLabel(monthKey: String): String {
    val parts = monthKey.split("-")
    if (parts.size != 2) return monthKey
    val year = parts[0].toIntOrNull() ?: return monthKey
    val month = parts[1].toIntOrNull() ?: return monthKey
    val cal = calendarLocal.get()!!
    cal.clear()
    cal.set(Calendar.YEAR, year)
    cal.set(Calendar.MONTH, month - 1)
    cal.set(Calendar.DAY_OF_MONTH, 1)
    return monthLabelFormatLocal.get()!!.format(cal.time)
}

fun formatMonthShort(monthKey: String): String {
    val parts = monthKey.split("-")
    if (parts.size != 2) return monthKey
    val year = parts[0].toIntOrNull() ?: return monthKey
    val month = parts[1].toIntOrNull() ?: return monthKey
    val cal = calendarLocal.get()!!
    cal.clear()
    cal.set(Calendar.YEAR, year)
    cal.set(Calendar.MONTH, month - 1)
    cal.set(Calendar.DAY_OF_MONTH, 1)
    return monthShortFormatLocal.get()!!.format(cal.time)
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

fun parseMonthKeyYearMonth(monthKey: String): Pair<Int, Int>? {
    val parts = monthKey.split("-")
    if (parts.size != 2) return null
    val year = parts[0].toIntOrNull() ?: return null
    val month = parts[1].toIntOrNull()?.takeIf { it in 1..12 } ?: return null
    return year to month
}

fun quarterOfMonthKey(monthKey: String): Pair<Int, Int> {
    val (year, month) = parseMonthKeyYearMonth(monthKey)
        ?: parseMonthKeyYearMonth(currentMonthKey())!!
    val quarter = ((month - 1) / 3) + 1
    return year to quarter
}

fun formatQuarterLabel(monthKey: String): String {
    val (year, quarter) = quarterOfMonthKey(monthKey)
    return "Q$quarter $year"
}

fun formatQuarterRangeSubtitle(monthKey: String): String {
    val (year, quarter) = quarterOfMonthKey(monthKey)
    val months = when (quarter) {
        1 -> "Jan – Mar"
        2 -> "Apr – Jun"
        3 -> "Jul – Sep"
        else -> "Oct – Dec"
    }
    return "$months $year"
}

fun formatYtdLabel(monthKey: String): String {
    val (year, _) = quarterOfMonthKey(monthKey)
    val (currentYear, _) = quarterOfMonthKey(currentMonthKey())
    return if (year == currentYear) "$year YTD" else "FY $year"
}

fun formatPeriodLabel(periodMode: LedgerPeriodMode, anchorMonthKey: String): String = when (periodMode) {
    LedgerPeriodMode.MONTH -> formatMonthLabel(anchorMonthKey)
    LedgerPeriodMode.QUARTER -> formatQuarterLabel(anchorMonthKey)
    LedgerPeriodMode.YTD -> formatYtdLabel(anchorMonthKey)
    LedgerPeriodMode.ALL_TIME -> "All Time"
}

fun formatPeriodSubtitle(periodMode: LedgerPeriodMode, anchorMonthKey: String): String = when (periodMode) {
    LedgerPeriodMode.MONTH -> formatMonthLabel(anchorMonthKey)
    LedgerPeriodMode.QUARTER -> "${formatQuarterLabel(anchorMonthKey)} (${formatQuarterRangeSubtitle(anchorMonthKey)})"
    LedgerPeriodMode.YTD -> {
        val (year, _) = quarterOfMonthKey(anchorMonthKey)
        val (currentYear, _) = quarterOfMonthKey(currentMonthKey())
        if (year == currentYear) "Jan 1 – Today ($year YTD)" else "Jan 1 – Dec 31, $year"
    }
    LedgerPeriodMode.ALL_TIME -> "All logged history"
}

fun matchesLedgerPeriod(
    millis: Long,
    periodMode: LedgerPeriodMode,
    anchorMonthKey: String,
): Boolean {
    if (periodMode == LedgerPeriodMode.ALL_TIME) return true
    val entryKey = monthKeyFromMillis(millis)
    return when (periodMode) {
        LedgerPeriodMode.MONTH -> entryKey == anchorMonthKey
        LedgerPeriodMode.QUARTER -> {
            val (anchorYear, anchorQ) = quarterOfMonthKey(anchorMonthKey)
            val (entryYear, entryQ) = quarterOfMonthKey(entryKey)
            entryYear == anchorYear && entryQ == anchorQ
        }
        LedgerPeriodMode.YTD -> {
            val (anchorYear, _) = quarterOfMonthKey(anchorMonthKey)
            val (entryYear, _) = quarterOfMonthKey(entryKey)
            if (entryYear != anchorYear) {
                false
            } else {
                val nowKey = currentMonthKey()
                val (currentYear, _) = quarterOfMonthKey(nowKey)
                if (anchorYear == currentYear) entryKey <= nowKey else true
            }
        }
        LedgerPeriodMode.ALL_TIME -> true
    }
}

/**
 * Returns the UTC epoch start millis of the first day of a YYYY-MM month key.
 */
fun monthStartMillis(monthKey: String): Long {
    val (year, month) = parseMonthKeyYearMonth(monthKey)
        ?: parseMonthKeyYearMonth(currentMonthKey())!!
    val cal = calendarLocal.get()!!
    cal.clear()
    cal.set(Calendar.YEAR, year)
    cal.set(Calendar.MONTH, month - 1)
    cal.set(Calendar.DAY_OF_MONTH, 1)
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

/**
 * Computes the earliest timestamp Firestore needs to stream for the active period,
 * ensuring the active period (Month/Quarter/YTD), 6-month Overview trend, and current
 * week profit-reserve tracker are all covered without reading older historical years.
 * Returns null for ALL_TIME so cursor pagination loads from newest entries backward.
 */
fun computeQueryWindowStartMillis(
    periodMode: LedgerPeriodMode,
    anchorMonthKey: String,
): Long? {
    if (periodMode == LedgerPeriodMode.ALL_TIME) return null
    val (anchorYear, anchorQuarter) = quarterOfMonthKey(anchorMonthKey)
    val periodStartKey = when (periodMode) {
        LedgerPeriodMode.MONTH -> anchorMonthKey
        LedgerPeriodMode.QUARTER -> {
            val startMonth = ((anchorQuarter - 1) * 3) + 1
            String.format(Locale.US, "%04d-%02d", anchorYear, startMonth)
        }
        LedgerPeriodMode.YTD -> String.format(Locale.US, "%04d-01", anchorYear)
        LedgerPeriodMode.ALL_TIME -> return null
    }
    val sixMonthStartKey = shiftMonthKey(anchorMonthKey, -5)
    val periodStart = monthStartMillis(periodStartKey)
    val trendStart = monthStartMillis(sixMonthStartKey)
    // Include at least the start of the current month so weekly/current-month reserve pace stays accurate
    val currentMonthStart = monthStartMillis(currentMonthKey())
    return minOf(periodStart, trendStart, currentMonthStart)
}

