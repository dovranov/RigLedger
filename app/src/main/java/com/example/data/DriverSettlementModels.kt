package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

enum class DriverPayStructure(val label: String, val shortLabel: String) {
    PERCENT_OF_GROSS("% of Gross", "% Gross"),
    CENTS_PER_MILE("Per Mile ($/mi)", "$/Mile"),
    FLAT_WEEKLY("Flat Weekly", "Flat Wk");

    companion object {
        fun fromRaw(raw: String?): DriverPayStructure =
            entries.firstOrNull { it.name == raw } ?: PERCENT_OF_GROSS
    }
}

enum class DriverSettlementStatus(val label: String) {
    DRAFT("Draft"),
    PAID("Paid");

    companion object {
        fun fromRaw(raw: String?): DriverSettlementStatus =
            entries.firstOrNull { it.name == raw } ?: DRAFT
    }
}

data class DriverSettlementPreset(
    val key: String,
    val label: String,
    val subtitle: String,
    val payStructure: DriverPayStructure,
    val driverPercent: Double,
    val ratePerMileCents: Long,
    val flatPayCents: Long,
    val defaultEscrowCents: Long,
    val defaultInsuranceCents: Long,
)

val DRIVER_SETTLEMENT_PRESETS: List<DriverSettlementPreset> = listOf(
    DriverSettlementPreset(
        key = "company_28",
        label = "Company 28%",
        subtitle = "28% of gross · $0 escrow",
        payStructure = DriverPayStructure.PERCENT_OF_GROSS,
        driverPercent = 28.0,
        ratePerMileCents = 65L,
        flatPayCents = 0L,
        defaultEscrowCents = 0L,
        defaultInsuranceCents = 0L,
    ),
    DriverSettlementPreset(
        key = "cpm_65",
        label = "CPM 65¢/mi",
        subtitle = "$0.65/mi loaded · standard OTR",
        payStructure = DriverPayStructure.CENTS_PER_MILE,
        driverPercent = 28.0,
        ratePerMileCents = 65L,
        flatPayCents = 0L,
        defaultEscrowCents = 0L,
        defaultInsuranceCents = 0L,
    ),
    DriverSettlementPreset(
        key = "leased_oo_80",
        label = "Leased O/O 80%",
        subtitle = "80% gross · $250 escrow · $285 ins",
        payStructure = DriverPayStructure.PERCENT_OF_GROSS,
        driverPercent = 80.0,
        ratePerMileCents = 65L,
        flatPayCents = 0L,
        defaultEscrowCents = 25_000L,
        defaultInsuranceCents = 28_500L,
    ),
    DriverSettlementPreset(
        key = "flat_1800",
        label = "Flat $1,800/wk",
        subtitle = "Guaranteed weekly salary base",
        payStructure = DriverPayStructure.FLAT_WEEKLY,
        driverPercent = 28.0,
        ratePerMileCents = 65L,
        flatPayCents = 180_000L,
        defaultEscrowCents = 0L,
        defaultInsuranceCents = 0L,
    ),
)

@Keep
@IgnoreExtraProperties
data class DriverSettlement(
    @DocumentId val id: String = "",
    val userId: String = "",
    val truckId: String = FLEET_GENERAL_TRUCK_ID,
    val truckName: String = FLEET_GENERAL_TRUCK_NAME,
    val driverName: String = "",
    val settlementNumber: String = "",
    val payPeriodStartMillis: Long = 0L,
    val payPeriodEndMillis: Long = 0L,
    val payStructure: String = DriverPayStructure.PERCENT_OF_GROSS.name,
    val grossRevenueCents: Long = 0L,
    val driverPercent: Double = 28.0,
    val loadedMiles: Long = 0L,
    val ratePerMileCents: Long = 65L,
    val flatPayCents: Long = 0L,
    val bonusAccessorialCents: Long = 0L,
    val reimbursementCents: Long = 0L,
    val fuelAdvanceCents: Long = 0L,
    val escrowDeductionCents: Long = 0L,
    val insuranceDeductionCents: Long = 0L,
    val otherDeductionCents: Long = 0L,
    val otherDeductionNote: String? = null,
    val basePayCents: Long = 0L,
    val totalDeductionsCents: Long = 0L,
    val netPayCents: Long = 0L,
    val status: String = DriverSettlementStatus.DRAFT.name,
    val paymentMethod: String = PaymentMethod.BANK_ACH.name,
    val notes: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    val payStructureEnum: DriverPayStructure
        get() = DriverPayStructure.fromRaw(payStructure)

    val statusEnum: DriverSettlementStatus
        get() = DriverSettlementStatus.fromRaw(status)

    val paymentMethodEnum: PaymentMethod
        get() = PaymentMethod.fromRaw(paymentMethod)

    val grossPayBeforeDeductionsCents: Long
        get() = basePayCents + bonusAccessorialCents + reimbursementCents

    val effectiveNetPerMile: Double?
        get() = if (loadedMiles > 0L) (netPayCents / 100.0) / loadedMiles.toDouble() else null

    val carrierRetainedCents: Long?
        get() = if (grossRevenueCents > 0L) grossRevenueCents - netPayCents else null

    val periodRangeLabel: String
        get() = formatSettlementWeekRange(payPeriodStartMillis, payPeriodEndMillis)
}

data class DriverSettlementMath(
    val basePayCents: Long,
    val grossPayBeforeDeductionsCents: Long,
    val totalDeductionsCents: Long,
    val netPayCents: Long,
    val effectiveNetPerMile: Double?,
    val effectiveGrossPerMile: Double?,
    val driverShareOfGrossPercent: Double?,
    val deductionPercentOfPay: Double?,
    val carrierRetainedCents: Long?,
    val carrierMarginPercent: Double?,
)

fun computeDriverSettlementMath(
    payStructure: DriverPayStructure,
    grossRevenueCents: Long,
    driverPercent: Double,
    loadedMiles: Long,
    ratePerMileCents: Long,
    flatPayCents: Long,
    bonusAccessorialCents: Long,
    reimbursementCents: Long,
    fuelAdvanceCents: Long,
    escrowDeductionCents: Long,
    insuranceDeductionCents: Long,
    otherDeductionCents: Long,
): DriverSettlementMath {
    val safeGross = grossRevenueCents.coerceAtLeast(0L)
    val safePct = driverPercent.coerceIn(0.0, 100.0)
    val safeMiles = loadedMiles.coerceAtLeast(0L)
    val safeCpm = ratePerMileCents.coerceAtLeast(0L)
    val safeFlat = flatPayCents.coerceAtLeast(0L)
    val safeBonus = bonusAccessorialCents.coerceAtLeast(0L)
    val safeReimb = reimbursementCents.coerceAtLeast(0L)
    val safeFuelAdv = fuelAdvanceCents.coerceAtLeast(0L)
    val safeEscrow = escrowDeductionCents.coerceAtLeast(0L)
    val safeIns = insuranceDeductionCents.coerceAtLeast(0L)
    val safeOther = otherDeductionCents.coerceAtLeast(0L)

    val basePay = when (payStructure) {
        DriverPayStructure.PERCENT_OF_GROSS -> (safeGross.toDouble() * (safePct / 100.0)).roundToLong()
        DriverPayStructure.CENTS_PER_MILE -> safeMiles * safeCpm
        DriverPayStructure.FLAT_WEEKLY -> safeFlat
    }

    val grossPay = basePay + safeBonus + safeReimb
    val totalDeductions = safeFuelAdv + safeEscrow + safeIns + safeOther
    val netPay = grossPay - totalDeductions

    val effectiveNetPerMile = if (safeMiles > 0L) (netPay / 100.0) / safeMiles.toDouble() else null
    val effectiveGrossPerMile = if (safeMiles > 0L && safeGross > 0L) {
        (safeGross / 100.0) / safeMiles.toDouble()
    } else {
        null
    }
    val driverShareOfGross = if (safeGross > 0L) (grossPay.toDouble() / safeGross.toDouble()) * 100.0 else null
    val deductionPct = if (grossPay > 0L) (totalDeductions.toDouble() / grossPay.toDouble()) * 100.0 else null
    val carrierRetained = if (safeGross > 0L) safeGross - netPay else null
    val carrierMargin = if (safeGross > 0L && carrierRetained != null) {
        (carrierRetained.toDouble() / safeGross.toDouble()) * 100.0
    } else {
        null
    }

    return DriverSettlementMath(
        basePayCents = basePay,
        grossPayBeforeDeductionsCents = grossPay,
        totalDeductionsCents = totalDeductions,
        netPayCents = netPay,
        effectiveNetPerMile = effectiveNetPerMile,
        effectiveGrossPerMile = effectiveGrossPerMile,
        driverShareOfGrossPercent = driverShareOfGross,
        deductionPercentOfPay = deductionPct,
        carrierRetainedCents = carrierRetained,
        carrierMarginPercent = carrierMargin,
    )
}

fun defaultSettlementWeekRange(anchorMillis: Long = System.currentTimeMillis()): Pair<Long, Long> {
    val cal = Calendar.getInstance().apply {
        timeInMillis = anchorMillis
        val dow = get(Calendar.DAY_OF_WEEK)
        val daysSinceMonday = if (dow == Calendar.SUNDAY) 6 else (dow - Calendar.MONDAY)
        add(Calendar.DAY_OF_YEAR, -daysSinceMonday)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val start = cal.timeInMillis
    cal.add(Calendar.DAY_OF_YEAR, 6)
    cal.set(Calendar.HOUR_OF_DAY, 23)
    cal.set(Calendar.MINUTE, 59)
    cal.set(Calendar.SECOND, 59)
    cal.set(Calendar.MILLISECOND, 999)
    val end = cal.timeInMillis
    return start to end
}

fun shiftSettlementWeek(startMillis: Long, deltaWeeks: Int): Pair<Long, Long> {
    val cal = Calendar.getInstance().apply {
        timeInMillis = startMillis
        add(Calendar.WEEK_OF_YEAR, deltaWeeks)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val newStart = cal.timeInMillis
    cal.add(Calendar.DAY_OF_YEAR, 6)
    cal.set(Calendar.HOUR_OF_DAY, 23)
    cal.set(Calendar.MINUTE, 59)
    cal.set(Calendar.SECOND, 59)
    cal.set(Calendar.MILLISECOND, 999)
    return newStart to cal.timeInMillis
}

fun formatSettlementWeekRange(startMillis: Long, endMillis: Long): String {
    if (startMillis <= 0L || endMillis <= 0L) return "Weekly Period"
    val fmt = SimpleDateFormat("MMM d", Locale.US)
    val yearFmt = SimpleDateFormat("yyyy", Locale.US)
    return "${fmt.format(Date(startMillis))} – ${fmt.format(Date(endMillis))}, ${yearFmt.format(Date(endMillis))}"
}

fun generateDefaultSettlementNumber(endMillis: Long = System.currentTimeMillis(), sequence: Int = 1): String {
    val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(endMillis))
    return "STL-$stamp-${sequence.coerceIn(1, 99).toString().padStart(2, '0')}"
}
