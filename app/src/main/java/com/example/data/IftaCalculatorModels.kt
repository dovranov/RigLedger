package com.example.data

import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Reference diesel fuel tax rates for the 48 contiguous U.S. IFTA jurisdictions.
 *
 * Rates represent standard combined diesel tax ($/gal) including applicable motor carrier
 * surcharges (e.g., IN, KY, VA). Oregon (OR) collects a weight-mile tax instead of IFTA
 * diesel fuel tax ($0.00/gal). Drivers can override any state's rate directly in the
 * calculator to match the exact quarterly IFTA matrix published by IFTA, Inc.
 */
data class IftaJurisdictionRate(
    val stateCode: String,
    val stateName: String,
    val dieselTaxRatePerGallon: Double,
    val surchargeNote: String? = null,
)

object IftaRateCatalog {
    val jurisdictions: List<IftaJurisdictionRate> = listOf(
        IftaJurisdictionRate("AL", "Alabama", 0.3100),
        IftaJurisdictionRate("AR", "Arkansas", 0.2850),
        IftaJurisdictionRate("AZ", "Arizona", 0.2600),
        IftaJurisdictionRate("CA", "California", 0.9620, "Highest U.S. diesel rate"),
        IftaJurisdictionRate("CO", "Colorado", 0.2850),
        IftaJurisdictionRate("CT", "Connecticut", 0.4920),
        IftaJurisdictionRate("DE", "Delaware", 0.2200),
        IftaJurisdictionRate("FL", "Florida", 0.3867),
        IftaJurisdictionRate("GA", "Georgia", 0.3620),
        IftaJurisdictionRate("IA", "Iowa", 0.3250),
        IftaJurisdictionRate("ID", "Idaho", 0.3200),
        IftaJurisdictionRate("IL", "Illinois", 0.7880, "Base + motor fuel surcharge"),
        IftaJurisdictionRate("IN", "Indiana", 0.6100, "Includes carrier surcharge"),
        IftaJurisdictionRate("KS", "Kansas", 0.2600),
        IftaJurisdictionRate("KY", "Kentucky", 0.3500, "Includes $0.102/gal surcharge"),
        IftaJurisdictionRate("LA", "Louisiana", 0.2000),
        IftaJurisdictionRate("MA", "Massachusetts", 0.2400),
        IftaJurisdictionRate("MD", "Maryland", 0.4685),
        IftaJurisdictionRate("ME", "Maine", 0.3120),
        IftaJurisdictionRate("MI", "Michigan", 0.4970),
        IftaJurisdictionRate("MN", "Minnesota", 0.3180),
        IftaJurisdictionRate("MO", "Missouri", 0.2700),
        IftaJurisdictionRate("MS", "Mississippi", 0.1800),
        IftaJurisdictionRate("MT", "Montana", 0.2975),
        IftaJurisdictionRate("NC", "North Carolina", 0.4050),
        IftaJurisdictionRate("ND", "North Dakota", 0.2300),
        IftaJurisdictionRate("NE", "Nebraska", 0.2990),
        IftaJurisdictionRate("NH", "New Hampshire", 0.2220),
        IftaJurisdictionRate("NJ", "New Jersey", 0.5190),
        IftaJurisdictionRate("NM", "New Mexico", 0.2100),
        IftaJurisdictionRate("NV", "Nevada", 0.2700),
        IftaJurisdictionRate("NY", "New York", 0.3995),
        IftaJurisdictionRate("OH", "Ohio", 0.4700),
        IftaJurisdictionRate("OK", "Oklahoma", 0.1900),
        IftaJurisdictionRate("OR", "Oregon", 0.0000, "Weight-mile tax (IFTA exempt)"),
        IftaJurisdictionRate("PA", "Pennsylvania", 0.7410, "High diesel fuel tax"),
        IftaJurisdictionRate("RI", "Rhode Island", 0.3800),
        IftaJurisdictionRate("SC", "South Carolina", 0.2800),
        IftaJurisdictionRate("SD", "South Dakota", 0.2800),
        IftaJurisdictionRate("TN", "Tennessee", 0.2700),
        IftaJurisdictionRate("TX", "Texas", 0.2000),
        IftaJurisdictionRate("UT", "Utah", 0.3650),
        IftaJurisdictionRate("VA", "Virginia", 0.4360, "Includes carrier surcharge"),
        IftaJurisdictionRate("VT", "Vermont", 0.3100),
        IftaJurisdictionRate("WA", "Washington", 0.4940),
        IftaJurisdictionRate("WI", "Wisconsin", 0.3290),
        IftaJurisdictionRate("WV", "West Virginia", 0.3570),
        IftaJurisdictionRate("WY", "Wyoming", 0.2400),
    )

    private val byCode: Map<String, IftaJurisdictionRate> =
        jurisdictions.associateBy { it.stateCode }

    fun find(stateCode: String): IftaJurisdictionRate? =
        byCode[stateCode.trim().uppercase(Locale.US)]

    fun defaultRate(stateCode: String): Double =
        find(stateCode)?.dieselTaxRatePerGallon ?: 0.3000

    fun stateName(stateCode: String): String =
        find(stateCode)?.stateName ?: stateCode.trim().uppercase(Locale.US)
}

/**
 * Strict validator & autocomplete directory for North American IFTA jurisdictions:
 * all 50 U.S. states, District of Columbia, and all 13 Canadian provinces & territories.
 */
object IftaJurisdictionValidator {
    const val INVALID_STATE_MESSAGE = "Use a 2-letter state like TX"

    val allJurisdictions: List<Pair<String, String>> = listOf(
        // 50 U.S. States + DC
        "AL" to "Alabama",
        "AK" to "Alaska",
        "AZ" to "Arizona",
        "AR" to "Arkansas",
        "CA" to "California",
        "CO" to "Colorado",
        "CT" to "Connecticut",
        "DE" to "Delaware",
        "DC" to "District of Columbia",
        "FL" to "Florida",
        "GA" to "Georgia",
        "HI" to "Hawaii",
        "ID" to "Idaho",
        "IL" to "Illinois",
        "IN" to "Indiana",
        "IA" to "Iowa",
        "KS" to "Kansas",
        "KY" to "Kentucky",
        "LA" to "Louisiana",
        "ME" to "Maine",
        "MD" to "Maryland",
        "MA" to "Massachusetts",
        "MI" to "Michigan",
        "MN" to "Minnesota",
        "MS" to "Mississippi",
        "MO" to "Missouri",
        "MT" to "Montana",
        "NE" to "Nebraska",
        "NV" to "Nevada",
        "NH" to "New Hampshire",
        "NJ" to "New Jersey",
        "NM" to "New Mexico",
        "NY" to "New York",
        "NC" to "North Carolina",
        "ND" to "North Dakota",
        "OH" to "Ohio",
        "OK" to "Oklahoma",
        "OR" to "Oregon",
        "PA" to "Pennsylvania",
        "RI" to "Rhode Island",
        "SC" to "South Carolina",
        "SD" to "South Dakota",
        "TN" to "Tennessee",
        "TX" to "Texas",
        "UT" to "Utah",
        "VT" to "Vermont",
        "VA" to "Virginia",
        "WA" to "Washington",
        "WV" to "West Virginia",
        "WI" to "Wisconsin",
        "WY" to "Wyoming",
        // 10 Canadian Provinces + 3 Territories (IFTA jurisdictions)
        "AB" to "Alberta",
        "BC" to "British Columbia",
        "MB" to "Manitoba",
        "NB" to "New Brunswick",
        "NL" to "Newfoundland & Labrador",
        "NS" to "Nova Scotia",
        "NT" to "Northwest Territories",
        "NU" to "Nunavut",
        "ON" to "Ontario",
        "PE" to "Prince Edward Island",
        "QC" to "Quebec",
        "SK" to "Saskatchewan",
        "YT" to "Yukon",
    )

    val validCodes: Set<String> = allJurisdictions.mapTo(linkedSetOf()) { it.first }

    private val nameByCode: Map<String, String> = allJurisdictions.toMap()

    fun normalize(raw: String): String = raw.trim().uppercase(Locale.US)

    fun isValid(raw: String): Boolean {
        val code = normalize(raw)
        return code.length == 2 && code in validCodes
    }

    fun normalizeValidOrNull(raw: String): String? {
        val code = normalize(raw)
        return code.takeIf { it.length == 2 && it in validCodes }
    }

    fun fullName(code: String): String? = nameByCode[normalize(code)]

    fun search(query: String, limit: Int = 6): List<Pair<String, String>> {
        val q = query.trim().uppercase(Locale.US)
        if (q.isEmpty()) return emptyList()
        val exactOrPrefix = allJurisdictions.filter { (code, name) ->
            code.startsWith(q) || name.uppercase(Locale.US).startsWith(q)
        }
        if (exactOrPrefix.size >= limit) return exactOrPrefix.take(limit)
        val extra = allJurisdictions.filter { (code, name) ->
            (code to name) !in exactOrPrefix && name.uppercase(Locale.US).contains(q)
        }
        return (exactOrPrefix + extra).take(limit)
    }
}

/**
 * Editable state entry in the interactive IFTA mileage & fuel tax worksheet.
 */
data class IftaStateEntry(
    val stateCode: String,
    val taxableMiles: Double = 0.0,
    val taxPaidGallons: Double = 0.0,
    val taxRatePerGallon: Double = IftaRateCatalog.defaultRate(stateCode),
    val ledgerSyncedGallons: Double? = null,
    val avgPumpPricePerGallon: Double? = null,
) {
    val normalizedCode: String
        get() = stateCode.trim().uppercase(Locale.US)

    val stateName: String
        get() = IftaRateCatalog.stateName(normalizedCode)

    val surchargeNote: String?
        get() = IftaRateCatalog.find(normalizedCode)?.surchargeNote

    /**
     * Pump price minus state IFTA fuel tax = true pre-tax diesel cost used to pick
     * the cheapest fuel stops across state borders.
     */
    val netBaseFuelPricePerGallon: Double?
        get() = avgPumpPricePerGallon
            ?.takeIf { it > 0.0 }
            ?.let { (it - taxRatePerGallon).coerceAtLeast(0.0) }
}

/**
 * Computed IFTA tax line item for a single jurisdiction.
 */
data class IftaStateTaxLine(
    val entry: IftaStateEntry,
    val milesShareFraction: Float,
    val taxableGallonsConsumed: Double,
    val netTaxableGallons: Double,
    val netTaxDueCents: Long,
) {
    val isCredit: Boolean
        get() = netTaxDueCents < 0L

    val isOwed: Boolean
        get() = netTaxDueCents > 0L
}

/**
 * Complete quarterly IFTA summary across all active jurisdictions.
 */
data class IftaCalculationSummary(
    val lines: List<IftaStateTaxLine>,
    val totalMiles: Double,
    val totalTaxPaidGallons: Double,
    val computedFleetMpg: Double?,
    val effectiveMpgUsed: Double,
    val isManualMpgOverride: Boolean,
    val totalTaxableGallonsConsumed: Double,
    val totalTaxOwedCents: Long,
    val totalTaxCreditsCents: Long,
    val netTaxBalanceCents: Long,
) {
    val isNetRefundCredit: Boolean
        get() = netTaxBalanceCents < 0L

    val highestTaxState: IftaStateTaxLine?
        get() = lines.filter { it.netTaxDueCents > 0L }.maxByOrNull { it.netTaxDueCents }

    val highestCreditState: IftaStateTaxLine?
        get() = lines.filter { it.netTaxDueCents < 0L }.minByOrNull { it.netTaxDueCents }

    val cheapestBaseFuelState: IftaStateTaxLine?
        get() = lines
            .filter { it.entry.netBaseFuelPricePerGallon != null }
            .minByOrNull { it.entry.netBaseFuelPricePerGallon ?: Double.MAX_VALUE }
}

/**
 * 1-tap multi-state corridor presets so drivers can rapidly test or scaffold common OTR lanes.
 */
data class IftaCorridorPreset(
    val key: String,
    val label: String,
    val subtitle: String,
    val entries: List<IftaStateEntry>,
)

val IFTA_CORRIDOR_PRESETS: List<IftaCorridorPreset> = listOf(
    IftaCorridorPreset(
        key = "mid_south_triangle",
        label = "TX · TN · GA · IL",
        subtitle = "2,180 mi freight triangle",
        entries = listOf(
            IftaStateEntry("TX", taxableMiles = 540.0, taxPaidGallons = 115.0, avgPumpPricePerGallon = 3.69),
            IftaStateEntry("AR", taxableMiles = 285.0, taxPaidGallons = 0.0),
            IftaStateEntry("TN", taxableMiles = 420.0, taxPaidGallons = 80.0, avgPumpPricePerGallon = 3.74),
            IftaStateEntry("GA", taxableMiles = 365.0, taxPaidGallons = 65.0, avgPumpPricePerGallon = 3.85),
            IftaStateEntry("IL", taxableMiles = 570.0, taxPaidGallons = 55.0, avgPumpPricePerGallon = 4.29),
        ),
    ),
    IftaCorridorPreset(
        key = "i10_southern",
        label = "I-10 Southern",
        subtitle = "CA · AZ · NM · TX · LA",
        entries = listOf(
            IftaStateEntry("CA", taxableMiles = 240.0, taxPaidGallons = 25.0, avgPumpPricePerGallon = 5.09),
            IftaStateEntry("AZ", taxableMiles = 390.0, taxPaidGallons = 95.0, avgPumpPricePerGallon = 3.89),
            IftaStateEntry("NM", taxableMiles = 165.0, taxPaidGallons = 45.0, avgPumpPricePerGallon = 3.65),
            IftaStateEntry("TX", taxableMiles = 880.0, taxPaidGallons = 135.0, avgPumpPricePerGallon = 3.55),
            IftaStateEntry("LA", taxableMiles = 275.0, taxPaidGallons = 30.0, avgPumpPricePerGallon = 3.59),
        ),
    ),
    IftaCorridorPreset(
        key = "i80_midwest_east",
        label = "I-80 Midwest → PA",
        subtitle = "IA · IL · IN · OH · PA",
        entries = listOf(
            IftaStateEntry("IA", taxableMiles = 305.0, taxPaidGallons = 80.0, avgPumpPricePerGallon = 3.69),
            IftaStateEntry("IL", taxableMiles = 165.0, taxPaidGallons = 0.0),
            IftaStateEntry("IN", taxableMiles = 155.0, taxPaidGallons = 55.0, avgPumpPricePerGallon = 4.04),
            IftaStateEntry("OH", taxableMiles = 240.0, taxPaidGallons = 65.0, avgPumpPricePerGallon = 3.92),
            IftaStateEntry("PA", taxableMiles = 310.0, taxPaidGallons = 15.0, avgPumpPricePerGallon = 4.35),
        ),
    ),
    IftaCorridorPreset(
        key = "i95_east_coast",
        label = "I-95 East Coast",
        subtitle = "FL · GA · SC · NC · VA · MD",
        entries = listOf(
            IftaStateEntry("FL", taxableMiles = 380.0, taxPaidGallons = 75.0, avgPumpPricePerGallon = 3.82),
            IftaStateEntry("GA", taxableMiles = 112.0, taxPaidGallons = 35.0, avgPumpPricePerGallon = 3.79),
            IftaStateEntry("SC", taxableMiles = 198.0, taxPaidGallons = 60.0, avgPumpPricePerGallon = 3.59),
            IftaStateEntry("NC", taxableMiles = 182.0, taxPaidGallons = 20.0, avgPumpPricePerGallon = 3.89),
            IftaStateEntry("VA", taxableMiles = 179.0, taxPaidGallons = 30.0, avgPumpPricePerGallon = 3.95),
            IftaStateEntry("MD", taxableMiles = 109.0, taxPaidGallons = 0.0),
        ),
    ),
)

data class IftaQuarterDeadline(
    val quarterLabel: String,
    val dueDateLabel: String,
    val daysRemaining: Int,
)

/**
 * Pure IFTA calculation engine following official IFTA quarterly return arithmetic:
 *  - Fleet Avg MPG = Total Miles / Total Tax-Paid Gallons (or manual override)
 *  - State Consumed Gallons = State Miles / Effective MPG
 *  - Net Taxable Gallons = Consumed Gallons - Tax-Paid Gallons Purchased
 *  - Net Tax Due / (Credit) = Net Taxable Gallons * State Diesel Tax Rate
 */
object IftaCalculatorEngine {

    const val DEFAULT_FALLBACK_MPG = 6.5

    fun calculate(
        entries: List<IftaStateEntry>,
        manualMpgOverride: Double? = null,
    ): IftaCalculationSummary {
        val sanitized = entries
            .filter { it.normalizedCode.length == 2 }
            .map {
                it.copy(
                    stateCode = it.normalizedCode,
                    taxableMiles = it.taxableMiles.coerceAtLeast(0.0),
                    taxPaidGallons = it.taxPaidGallons.coerceAtLeast(0.0),
                    taxRatePerGallon = it.taxRatePerGallon.coerceIn(0.0, 3.0),
                )
            }

        val totalMiles = sanitized.sumOf { it.taxableMiles }
        val totalPurchasedGallons = sanitized.sumOf { it.taxPaidGallons }
        val computedMpg = if (totalMiles > 0.0 && totalPurchasedGallons > 0.0) {
            (totalMiles / totalPurchasedGallons).coerceIn(1.5, 25.0)
        } else {
            null
        }

        val overrideValid = manualMpgOverride != null &&
            !manualMpgOverride.isNaN() &&
            !manualMpgOverride.isInfinite() &&
            manualMpgOverride in 1.5..25.0

        val effectiveMpg = when {
            overrideValid -> manualMpgOverride!!
            computedMpg != null -> computedMpg
            else -> DEFAULT_FALLBACK_MPG
        }

        val lines = sanitized.map { entry ->
            val consumed = if (effectiveMpg > 0.0) entry.taxableMiles / effectiveMpg else 0.0
            val netGallons = consumed - entry.taxPaidGallons
            val taxDueCents = (netGallons * entry.taxRatePerGallon * 100.0).roundToLong()
            val milesShare = if (totalMiles > 0.0) {
                (entry.taxableMiles / totalMiles).toFloat().coerceIn(0f, 1f)
            } else {
                0f
            }
            IftaStateTaxLine(
                entry = entry,
                milesShareFraction = milesShare,
                taxableGallonsConsumed = consumed,
                netTaxableGallons = netGallons,
                netTaxDueCents = taxDueCents,
            )
        }.sortedByDescending { abs(it.netTaxDueCents) }

        val totalConsumed = lines.sumOf { it.taxableGallonsConsumed }
        val totalOwedCents = lines.filter { it.netTaxDueCents > 0L }.sumOf { it.netTaxDueCents }
        val totalCreditsCents = lines.filter { it.netTaxDueCents < 0L }.sumOf { -it.netTaxDueCents }
        val netBalanceCents = lines.sumOf { it.netTaxDueCents }

        return IftaCalculationSummary(
            lines = lines,
            totalMiles = totalMiles,
            totalTaxPaidGallons = totalPurchasedGallons,
            computedFleetMpg = computedMpg,
            effectiveMpgUsed = effectiveMpg,
            isManualMpgOverride = overrideValid,
            totalTaxableGallonsConsumed = totalConsumed,
            totalTaxOwedCents = totalOwedCents,
            totalTaxCreditsCents = totalCreditsCents,
            netTaxBalanceCents = netBalanceCents,
        )
    }

    /**
     * Merges state-tagged diesel fuel purchases from Truck Ledger's expense ledger into
     * the existing interactive state rows while preserving user-entered miles & rate overrides.
     */
    fun mergeFuelLedgerStates(
        existingEntries: List<IftaStateEntry>,
        ledgerStates: List<Triple<String, Double, Double?>>, // (stateCode, gallons, avgPpg)
        estimatedMpgForNewStates: Double? = null,
    ): List<IftaStateEntry> {
        val byCode = linkedMapOf<String, IftaStateEntry>()
        existingEntries.forEach { entry ->
            val code = entry.normalizedCode
            if (code.length == 2) {
                byCode[code] = entry.copy(stateCode = code)
            }
        }

        val mpgHint = estimatedMpgForNewStates?.takeIf { it in 2.5..15.0 }
        ledgerStates.forEach { (rawCode, gallons, avgPpg) ->
            val code = rawCode.trim().uppercase(Locale.US)
            if (code.length != 2 || gallons <= 0.0) return@forEach
            val existing = byCode[code]
            if (existing != null) {
                byCode[code] = existing.copy(
                    taxPaidGallons = gallons,
                    ledgerSyncedGallons = gallons,
                    avgPumpPricePerGallon = avgPpg ?: existing.avgPumpPricePerGallon,
                )
            } else {
                // Keep taxableMiles at 0 by default (user enters actual state miles), or leave clean 0.0
                // so we never fabricate mileage numbers unless user enters them or taps a preset.
                byCode[code] = IftaStateEntry(
                    stateCode = code,
                    taxableMiles = if (mpgHint != null && existingEntries.isEmpty()) 0.0 else 0.0,
                    taxPaidGallons = gallons,
                    taxRatePerGallon = IftaRateCatalog.defaultRate(code),
                    ledgerSyncedGallons = gallons,
                    avgPumpPricePerGallon = avgPpg,
                )
            }
        }
        return byCode.values.toList()
    }

    /**
     * Serializes state worksheet rows into a compact DataStore-safe string:
     * "TX|540.0|115.0|0.2000;OK|280.0|90.0|0.1900"
     */
    fun encodeEntries(entries: List<IftaStateEntry>): String =
        entries.joinToString(";") { e ->
            String.format(
                Locale.US,
                "%s|%.1f|%.2f|%.4f",
                e.normalizedCode,
                e.taxableMiles.coerceAtLeast(0.0),
                e.taxPaidGallons.coerceAtLeast(0.0),
                e.taxRatePerGallon.coerceIn(0.0, 3.0),
            )
        }

    fun decodeEntries(encoded: String?): List<IftaStateEntry> {
        if (encoded.isNullOrBlank()) return emptyList()
        return encoded.split(";")
            .mapNotNull { token ->
                val parts = token.split("|")
                if (parts.size < 4) return@mapNotNull null
                val code = parts[0].trim().uppercase(Locale.US)
                if (code.length != 2) return@mapNotNull null
                val miles = parts[1].toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                val gallons = parts[2].toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                val rate = parts[3].toDoubleOrNull()?.coerceIn(0.0, 3.0)
                    ?: IftaRateCatalog.defaultRate(code)
                IftaStateEntry(
                    stateCode = code,
                    taxableMiles = miles,
                    taxPaidGallons = gallons,
                    taxRatePerGallon = rate,
                )
            }
            .distinctBy { it.normalizedCode }
    }

    fun nextIftaQuarterDeadline(nowMillis: Long = System.currentTimeMillis()): IftaQuarterDeadline {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val year = cal.get(Calendar.YEAR)

        // Official IFTA quarterly return due dates:
        // Q4 (prior yr) -> Jan 31, Q1 -> Apr 30, Q2 -> Jul 31, Q3 -> Oct 31, Q4 -> Jan 31 next yr
        data class Candidate(val label: String, val dueYear: Int, val dueMonth: Int, val dueDay: Int, val dueText: String)
        val candidates = listOf(
            Candidate("Q4 ${year - 1}", year, Calendar.JANUARY, 31, "Jan 31, $year"),
            Candidate("Q1 $year", year, Calendar.APRIL, 30, "Apr 30, $year"),
            Candidate("Q2 $year", year, Calendar.JULY, 31, "Jul 31, $year"),
            Candidate("Q3 $year", year, Calendar.OCTOBER, 31, "Oct 31, $year"),
            Candidate("Q4 $year", year + 1, Calendar.JANUARY, 31, "Jan 31, ${year + 1}"),
        )

        val todayStart = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        for (c in candidates) {
            val dueCal = Calendar.getInstance().apply {
                set(c.dueYear, c.dueMonth, c.dueDay, 23, 59, 59)
                set(Calendar.MILLISECOND, 0)
            }
            if (dueCal.timeInMillis >= todayStart) {
                val diffDays = ((dueCal.timeInMillis - todayStart) / 86_400_000L).toInt().coerceAtLeast(0)
                return IftaQuarterDeadline(
                    quarterLabel = c.label,
                    dueDateLabel = c.dueText,
                    daysRemaining = diffDays,
                )
            }
        }
        return IftaQuarterDeadline("Q1 ${year + 1}", "Apr 30, ${year + 1}", 90)
    }
}
