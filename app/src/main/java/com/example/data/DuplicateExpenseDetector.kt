package com.example.data

import java.util.Locale
import kotlin.math.abs

/**
 * Potential duplicate receipt or expense entry detected before saving.
 */
data class DuplicateExpenseMatch(
    val existing: Expense,
    val summary: String,
)

/**
 * Pure duplicate-expense detector used by both 1-Tap Fuel OCR and the full Expense form
 * to prevent accidental double-scans or double-logged receipts within a 48-hour window.
 */
object DuplicateExpenseDetector {

    private const val DEFAULT_WINDOW_MILLIS: Long = 48L * 3_600_000L
    private const val AMOUNT_TOLERANCE_CENTS: Long = 5L
    private const val GALLONS_TOLERANCE: Double = 0.5

    fun findPotentialDuplicate(
        existingExpenses: List<Expense>,
        amountCents: Long?,
        category: ExpenseCategory,
        vendorOrTitle: String?,
        dateMillis: Long,
        gallons: Double? = null,
        stateCode: String? = null,
        excludeExpenseId: String? = null,
        windowMillis: Long = DEFAULT_WINDOW_MILLIS,
    ): DuplicateExpenseMatch? {
        if (amountCents == null || amountCents <= 0L || existingExpenses.isEmpty()) return null
        val normInputVendor = normalizeLabel(vendorOrTitle)
        val normInputState = stateCode?.let { IftaJurisdictionValidator.normalizeValidOrNull(it) }

        val match = existingExpenses.firstOrNull { existing ->
            if (!excludeExpenseId.isNullOrBlank() && existing.id == excludeExpenseId) return@firstOrNull false
            if (existing.categoryEnum != category) return@firstOrNull false
            if (abs(existing.expenseDateMillis - dateMillis) > windowMillis) return@firstOrNull false
            if (abs(existing.amountCents - amountCents) > AMOUNT_TOLERANCE_CENTS) return@firstOrNull false

            val existingVendor = normalizeLabel(existing.vendor ?: existing.title)
            val vendorOverlap = normInputVendor.isNotEmpty() && existingVendor.isNotEmpty() && (
                normInputVendor == existingVendor ||
                    normInputVendor.contains(existingVendor) ||
                    existingVendor.contains(normInputVendor)
                )
            val fuelGallonsMatch = category == ExpenseCategory.FUEL &&
                gallons != null && gallons > 0.0 &&
                existing.gallons != null && existing.gallons > 0.0 &&
                abs(existing.gallons - gallons) <= GALLONS_TOLERANCE

            val stateMatchesOrBlank = normInputState == null ||
                existing.stateCode.isNullOrBlank() ||
                existing.stateCode.equals(normInputState, ignoreCase = true)

            stateMatchesOrBlank || vendorOverlap || fuelGallonsMatch
        } ?: return null

        val dateLabel = formatDateShort(match.expenseDateMillis)
        val label = match.vendor?.takeIf { it.isNotBlank() }
            ?: match.title.takeIf { it.isNotBlank() }
            ?: match.categoryEnum.label
        val fuelDetail = if (match.categoryEnum == ExpenseCategory.FUEL && (match.gallons ?: 0.0) > 0.0) {
            String.format(Locale.US, " · %.1f gal", match.gallons)
        } else {
            ""
        }
        val summary = "$label · ${formatCurrency(match.amountCents)}$fuelDetail ($dateLabel)"
        return DuplicateExpenseMatch(existing = match, summary = summary)
    }

    private fun normalizeLabel(raw: String?): String = raw
        .orEmpty()
        .lowercase(Locale.US)
        .replace(Regex("[^a-z0-9]+"), " ")
        .trim()
}
