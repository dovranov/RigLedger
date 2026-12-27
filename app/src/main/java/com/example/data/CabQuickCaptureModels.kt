package com.example.data

import java.util.Locale
import kotlin.math.roundToLong

enum class AccessorialDockTab(val label: String) {
    DETENTION("Detention"),
    LAYOVER("Layover"),
    LUMPER("Lumper"),
}

data class DetentionTimerState(
    val isRunning: Boolean = false,
    val startedAtMillis: Long? = null,
    val accumulatedMillis: Long = 0L,
    val facilityName: String = "",
    val brokerName: String = "",
    val loadNumber: String = "",
    val truckId: String? = null,
    val freeHours: Double = 2.0,
    val hourlyRateDollars: Double = 75.0,
) {
    val hasActiveSession: Boolean
        get() = isRunning || accumulatedMillis > 0L

    fun elapsedMillis(nowMillis: Long): Long {
        val runningDelta = if (isRunning && startedAtMillis != null) {
            (nowMillis - startedAtMillis).coerceAtLeast(0L)
        } else {
            0L
        }
        return (accumulatedMillis + runningDelta).coerceAtLeast(0L)
    }

    val freeTimeMillis: Long
        get() = (freeHours.coerceIn(0.0, 12.0) * 3_600_000.0).roundToLong()

    fun freeTimeRemainingMillis(nowMillis: Long): Long =
        (freeTimeMillis - elapsedMillis(nowMillis)).coerceAtLeast(0L)

    fun billableMillis(nowMillis: Long): Long =
        (elapsedMillis(nowMillis) - freeTimeMillis).coerceAtLeast(0L)

    fun isBillable(nowMillis: Long): Boolean = billableMillis(nowMillis) > 0L

    fun billableHours(nowMillis: Long): Double =
        billableMillis(nowMillis).toDouble() / 3_600_000.0

    fun billableAmountCents(nowMillis: Long): Long {
        val hours = billableHours(nowMillis)
        if (hours <= 0.0 || hourlyRateDollars <= 0.0) return 0L
        return (hours * hourlyRateDollars.coerceAtLeast(0.0) * 100.0).roundToLong()
    }

    fun start(nowMillis: Long): DetentionTimerState {
        if (isRunning) return this
        return copy(
            isRunning = true,
            startedAtMillis = nowMillis,
        )
    }

    fun pause(nowMillis: Long): DetentionTimerState {
        if (!isRunning) return this
        return copy(
            isRunning = false,
            startedAtMillis = null,
            accumulatedMillis = elapsedMillis(nowMillis),
        )
    }

    fun reset(keepSettings: Boolean = true): DetentionTimerState =
        if (keepSettings) {
            DetentionTimerState(
                truckId = truckId,
                freeHours = freeHours,
                hourlyRateDollars = hourlyRateDollars,
            )
        } else {
            DetentionTimerState()
        }
}

data class QuickFuelDefaults(
    val lastFuelCardProgram: String? = null,
    val lastStateCode: String? = null,
    val autoLogCleanOcr: Boolean = true,
)

/**
 * Computed IFTA state diesel tax and pump-price breakdown for a single fuel stop.
 */
data class FuelStopTaxSummary(
    val stateCode: String,
    val stateName: String,
    val taxRatePerGallon: Double,
    val estimatedStateTaxCents: Long,
    val pumpPricePerGallon: Double?,
    val preTaxBasePricePerGallon: Double?,
    val surchargeNote: String?,
    val isFromReceiptOcr: Boolean,
)

object CabQuickCaptureHelpers {

    val FUEL_STOP_PRESETS: List<Pair<String, String>> = listOf(
        "Pilot" to "Pilot Flying J",
        "Love's" to "Love's",
        "TA / Petro" to "TA / Petro",
        "Flying J" to "Pilot Flying J",
    )

    val FREE_HOUR_PRESETS: List<Double> = listOf(1.0, 2.0, 3.0)
    val DETENTION_RATE_PRESETS: List<Double> = listOf(50.0, 75.0, 100.0)
    val LAYOVER_AMOUNT_PRESETS: List<Long> = listOf(25_000L, 35_000L, 45_000L, 50_000L)

    fun formatDurationHms(millis: Long): String {
        val totalSeconds = (millis.coerceAtLeast(0L)) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }

    fun formatDurationShort(millis: Long): String {
        val totalMinutes = (millis.coerceAtLeast(0L)) / 60_000L
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours > 0L && minutes > 0L -> "${hours}h ${minutes}m"
            hours > 0L -> "${hours}h"
            else -> "${minutes}m"
        }
    }

    fun inferFuelCardFromVendor(vendorOrTitle: String?): String? {
        val normalized = vendorOrTitle?.trim()?.lowercase(Locale.US).orEmpty()
        if (normalized.isEmpty()) return null
        return when {
            "pilot" in normalized || "flying j" in normalized || "pfj" in normalized -> "Pilot Flying J"
            "love" in normalized -> "Love's"
            "petro" in normalized || "travelcenters" in normalized || normalized == "ta" || "ta " in normalized || " ta" in normalized -> "TA / Petro"
            "rts" in normalized -> "RTS Fuel Card"
            "mudflap" in normalized -> "Mudflap"
            "nastc" in normalized -> "NASTC"
            "efs" in normalized || "comdata" in normalized -> "EFS / Comdata"
            "wex" in normalized -> "WEX"
            else -> null
        }
    }

    /**
     * Computes state diesel fuel tax paid, effective $/gal, and pre-tax base fuel price
     * using receipt-extracted tax rates when available or the built-in IFTA jurisdiction catalog.
     */
    fun calculateFuelStopTaxSummary(
        stateCodeRaw: String?,
        gallons: Double?,
        amountCents: Long?,
        explicitPricePerGallon: Double? = null,
        receiptTaxRatePerGallon: Double? = null,
        receiptTaxPaidCents: Long? = null,
    ): FuelStopTaxSummary? {
        val normalizedState = stateCodeRaw?.let { IftaJurisdictionValidator.normalizeValidOrNull(it) }
            ?: return null
        val catalogEntry = IftaRateCatalog.find(normalizedState)
        val stateName = catalogEntry?.stateName ?: IftaJurisdictionValidator.fullName(normalizedState) ?: normalizedState
        val validGallons = gallons?.takeIf { it > 0.0 }
        val pumpPpg = explicitPricePerGallon?.takeIf { it > 0.0 }
            ?: if (amountCents != null && amountCents > 0L && validGallons != null) {
                (amountCents / 100.0) / validGallons
            } else {
                null
            }

        val resolvedTaxRate = when {
            receiptTaxRatePerGallon != null && receiptTaxRatePerGallon >= 0.0 -> receiptTaxRatePerGallon
            receiptTaxPaidCents != null && receiptTaxPaidCents > 0L && validGallons != null ->
                (receiptTaxPaidCents / 100.0) / validGallons
            catalogEntry != null -> catalogEntry.dieselTaxRatePerGallon
            else -> IftaRateCatalog.defaultRate(normalizedState)
        }
        val isFromOcr = receiptTaxRatePerGallon != null || (receiptTaxPaidCents != null && receiptTaxPaidCents > 0L)

        val taxCents = when {
            receiptTaxPaidCents != null && receiptTaxPaidCents > 0L -> receiptTaxPaidCents
            validGallons != null -> (validGallons * resolvedTaxRate * 100.0).roundToLong().coerceAtLeast(0L)
            else -> 0L
        }

        val preTaxBasePpg = pumpPpg?.let { (it - resolvedTaxRate).coerceAtLeast(0.0) }

        return FuelStopTaxSummary(
            stateCode = normalizedState,
            stateName = stateName,
            taxRatePerGallon = resolvedTaxRate,
            estimatedStateTaxCents = taxCents,
            pumpPricePerGallon = pumpPpg,
            preTaxBasePricePerGallon = preTaxBasePpg,
            surchargeNote = catalogEntry?.surchargeNote,
            isFromReceiptOcr = isFromOcr,
        )
    }

    /**
     * Builds a concise, audit-ready IFTA fuel note recording gallons, pump $/gal,
     * state fuel tax rate & total tax paid, pre-tax base price, and any DEF gallons.
     */
    fun buildFuelStopIftaNote(
        gallons: Double?,
        pricePerGallon: Double?,
        taxSummary: FuelStopTaxSummary?,
        defGallons: Double? = null,
        extraNote: String? = null,
    ): String? {
        val parts = buildList {
            if (gallons != null && gallons > 0.0 && pricePerGallon != null && pricePerGallon > 0.0) {
                add(String.format(Locale.US, "%.2f gal @ $%.3f/gal", gallons, pricePerGallon))
            } else if (gallons != null && gallons > 0.0) {
                add(String.format(Locale.US, "%.2f gal", gallons))
            } else if (pricePerGallon != null && pricePerGallon > 0.0) {
                add(String.format(Locale.US, "$%.3f/gal", pricePerGallon))
            }
            taxSummary?.let { tax ->
                val taxPaidStr = if (tax.estimatedStateTaxCents > 0L) {
                    " (${formatCurrency(tax.estimatedStateTaxCents)} paid)"
                } else {
                    ""
                }
                add(
                    String.format(
                        Locale.US,
                        "%s IFTA tax $%.3f/gal%s",
                        tax.stateCode,
                        tax.taxRatePerGallon,
                        taxPaidStr,
                    )
                )
                tax.preTaxBasePricePerGallon?.let { base ->
                    add(String.format(Locale.US, "Net base $%.3f/gal", base))
                }
            }
            defGallons?.takeIf { it > 0.0 }?.let { def ->
                add(String.format(Locale.US, "DEF %.1f gal", def))
            }
            extraNote?.trim()?.takeIf { it.isNotEmpty() }?.let { add(it) }
        }
        return parts.joinToString(" · ").takeIf { it.isNotEmpty() }?.take(380)
    }
}
