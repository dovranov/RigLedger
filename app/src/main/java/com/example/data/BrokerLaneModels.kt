package com.example.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToLong

enum class InvoiceAgingBucket(
    val label: String,
    val shortLabel: String,
    val rangeHint: String,
    val isOverdueBucket: Boolean,
) {
    CURRENT_0_15(
        label = "Current (0–15d)",
        shortLabel = "0–15d",
        rangeHint = "Fresh",
        isOverdueBucket = false,
    ),
    WATCH_16_30(
        label = "Due Soon (16–30d)",
        shortLabel = "16–30d",
        rangeHint = "Net-30",
        isOverdueBucket = false,
    ),
    OVERDUE_31_45(
        label = "Overdue (31–45d)",
        shortLabel = "31–45d",
        rangeHint = "Past Due",
        isOverdueBucket = true,
    ),
    CRITICAL_45_PLUS(
        label = "Critical (45+d)",
        shortLabel = "45+d",
        rangeHint = "Urgent",
        isOverdueBucket = true,
    ),
}

data class CarrierInvoiceProfile(
    val companyName: String = "",
    val mcNumber: String = "",
    val dotNumber: String = "",
    val remitEmail: String = "",
    val remitPhone: String = "",
    val paymentTermsDays: Int = 30,
    val remitNotes: String = "",
) {
    val displayCompanyName: String
        get() = companyName.trim().ifBlank { "Independent Motor Carrier" }

    val clampedPaymentTermsDays: Int
        get() = paymentTermsDays.coerceIn(7, 90)

    val hasAuthorityNumbers: Boolean
        get() = mcNumber.isNotBlank() || dotNumber.isNotBlank()

    val isConfigured: Boolean
        get() = companyName.isNotBlank() || mcNumber.isNotBlank() || dotNumber.isNotBlank() || remitEmail.isNotBlank()
}

data class PendingInvoiceItem(
    val earning: Earning,
    val brokerName: String,
    val invoiceNumber: String,
    val ageDays: Int,
    val daysUntilDue: Int,
    val dueDateMillis: Long,
    val agingBucket: InvoiceAgingBucket,
    val isOverdue: Boolean,
) {
    val laneLabel: String?
        get() {
            val orig = earning.originState?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
            val dest = earning.destinationState?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
            return if (orig != null && dest != null) "$orig → $dest" else null
        }

    val daysOverdue: Int
        get() = if (daysUntilDue < 0) -daysUntilDue else 0
}

data class BrokerScorecardItem(
    val brokerName: String,
    val loadCount: Int,
    val totalGrossCents: Long,
    val totalDriverTakeHomeCents: Long,
    val totalLoadedMiles: Long,
    val avgGrossRpm: Double?,
    val avgDriverRpm: Double?,
    val estimatedTripCostCents: Long,
    val estimatedNetProfitCents: Long,
    val estimatedNetRpm: Double?,
    val paidCount: Int,
    val factoredCount: Int,
    val pendingCount: Int,
    val pendingCents: Long,
    val pendingEarningIds: List<String>,
    val overdueCount: Int,
    val overdueCents: Long,
    val oldestPendingDays: Int,
    val topLaneLabel: String?,
    val loads: List<Earning>,
) {
    val settlementHealthLabel: String
        get() = when {
            overdueCount > 0 -> "$overdueCount overdue"
            pendingCount > 0 -> "$pendingCount pending"
            else -> "All settled"
        }
}

data class LaneProfitabilityItem(
    val laneKey: String,
    val originState: String,
    val destinationState: String,
    val loadCount: Int,
    val totalGrossCents: Long,
    val totalDriverTakeHomeCents: Long,
    val totalLoadedMiles: Long,
    val avgGrossRpm: Double?,
    val avgDriverRpm: Double?,
    val estimatedTripCostCents: Long,
    val estimatedNetProfitCents: Long,
    val estimatedNetRpm: Double?,
    val bestBrokerName: String?,
)

data class BrokerLaneSummary(
    val totalPendingReceivablesCents: Long = 0L,
    val pendingInvoiceCount: Int = 0,
    val overdueReceivablesCents: Long = 0L,
    val overdueInvoiceCount: Int = 0,
    val agingBuckets: Map<InvoiceAgingBucket, Pair<Int, Long>> = InvoiceAgingBucket.entries.associateWith { 0 to 0L },
    val pendingInvoices: List<PendingInvoiceItem> = emptyList(),
    val recentSettledLoads: List<Earning> = emptyList(),
    val brokerScorecards: List<BrokerScorecardItem> = emptyList(),
    val laneRankings: List<LaneProfitabilityItem> = emptyList(),
    val topBroker: BrokerScorecardItem? = null,
    val topLane: LaneProfitabilityItem? = null,
    val fleetCpmUsedForEstimate: Double = 1.15,
    val paymentTermsDays: Int = 30,
    val loadsMissingLaneCount: Int = 0,
)

fun deriveInvoiceNumber(earning: Earning): String {
    val cleanedLoad = earning.loadNumber
        ?.trim()
        ?.replace(Regex("[^A-Za-z0-9-]"), "")
        ?.take(14)
        ?.uppercase(Locale.US)
    if (!cleanedLoad.isNullOrBlank()) {
        return if (cleanedLoad.startsWith("INV")) cleanedLoad else "INV-$cleanedLoad"
    }
    val ym = SimpleDateFormat("yyMM", Locale.US).format(Date(earning.earningDateMillis))
    val shortId = earning.id
        .replace(Regex("[^A-Za-z0-9]"), "")
        .takeLast(4)
        .uppercase(Locale.US)
        .ifBlank { "0001" }
    return "INV-$ym-$shortId"
}

fun normalizeBrokerLabel(earning: Earning): String {
    val raw = earning.brokerOrClient?.trim()
    return if (!raw.isNullOrBlank()) raw else "Direct / Unassigned Broker"
}

fun computeBrokerLaneSummary(
    allEarnings: List<Earning>,
    periodEarnings: List<Earning>,
    selectedTruckId: String?,
    fleetBreakEvenCpm: Double,
    paymentTermsDays: Int = 30,
    nowMillis: Long = System.currentTimeMillis(),
): BrokerLaneSummary {
    val terms = paymentTermsDays.coerceIn(7, 90)
    val effectiveCpm = fleetBreakEvenCpm.takeIf { !it.isNaN() && !it.isInfinite() && it > 0.0 } ?: 1.15

    // Open receivables span ALL loaded earnings (respecting truck filter) so overdue invoices
    // from prior months never disappear when viewing the current month.
    val truckFilteredAll = if (selectedTruckId != null) {
        allEarnings.filter { it.truckId == selectedTruckId }
    } else {
        allEarnings
    }

    val pendingItems = truckFilteredAll
        .filter { it.statusEnum == SettlementStatus.PENDING }
        .map { earning ->
            val ageMillis = (nowMillis - earning.earningDateMillis).coerceAtLeast(0L)
            val ageDays = TimeUnit.MILLISECONDS.toDays(ageMillis).toInt()
            val dueDateMillis = earning.earningDateMillis + TimeUnit.DAYS.toMillis(terms.toLong())
            val daysUntilDue = terms - ageDays
            val isOverdue = ageDays > terms
            val bucket = when {
                isOverdue && ageDays > maxOf(45, terms + 15) -> InvoiceAgingBucket.CRITICAL_45_PLUS
                isOverdue -> InvoiceAgingBucket.OVERDUE_31_45
                ageDays > 15 -> InvoiceAgingBucket.WATCH_16_30
                else -> InvoiceAgingBucket.CURRENT_0_15
            }
            PendingInvoiceItem(
                earning = earning,
                brokerName = normalizeBrokerLabel(earning),
                invoiceNumber = deriveInvoiceNumber(earning),
                ageDays = ageDays,
                daysUntilDue = daysUntilDue,
                dueDateMillis = dueDateMillis,
                agingBucket = bucket,
                isOverdue = isOverdue,
            )
        }
        .sortedWith(
            compareByDescending<PendingInvoiceItem> { it.ageDays }
                .thenByDescending { it.earning.amountCents }
        )

    val agingCounts = InvoiceAgingBucket.entries.associateWith { bucket ->
        val matches = pendingItems.filter { it.agingBucket == bucket }
        matches.size to matches.sumOf { it.earning.amountCents }
    }

    val totalPendingCents = pendingItems.sumOf { it.earning.amountCents }
    val overdueItems = pendingItems.filter { it.isOverdue }
    val overdueCents = overdueItems.sumOf { it.earning.amountCents }

    val pendingByBrokerKey = pendingItems.groupBy { it.brokerName.lowercase(Locale.US) }

    // Broker scorecards combine period activity with any open receivables so brokers with
    // older unpaid balances remain actionable.
    val brokerGroups = periodEarnings.groupBy { normalizeBrokerLabel(it).lowercase(Locale.US) }.toMutableMap()
    pendingByBrokerKey.forEach { (key, pendingList) ->
        if (key !in brokerGroups) {
            brokerGroups[key] = pendingList.map { it.earning }
        }
    }

    val brokerScorecards = brokerGroups.map { (key, groupLoads) ->
        val displayBrokerName = groupLoads
            .mapNotNull { it.brokerOrClient?.trim()?.takeIf { s -> s.isNotEmpty() } }
            .firstOrNull() ?: "Direct / Unassigned Broker"
        val totalGross = groupLoads.sumOf { it.amountCents }
        val totalTakeHome = groupLoads.sumOf { it.driverTakeHomeCents }
        val totalMiles = groupLoads.sumOf { it.loadedMiles ?: 0L }
        val avgGrossRpm = if (totalMiles > 0L) (totalGross / 100.0) / totalMiles.toDouble() else null
        val avgDriverRpm = if (totalMiles > 0L) (totalTakeHome / 100.0) / totalMiles.toDouble() else null
        val estTripCostCents = if (totalMiles > 0L) {
            (totalMiles.toDouble() * effectiveCpm * 100.0).roundToLong()
        } else {
            0L
        }
        val estNetProfit = totalTakeHome - estTripCostCents
        val estNetRpm = if (totalMiles > 0L) (estNetProfit / 100.0) / totalMiles.toDouble() else null

        val paidCount = groupLoads.count { it.statusEnum == SettlementStatus.PAID }
        val factoredCount = groupLoads.count { it.statusEnum == SettlementStatus.FACTORED }

        val brokerPendingAll = pendingByBrokerKey[key].orEmpty()
        val brokerOverdueAll = brokerPendingAll.filter { it.isOverdue }
        val topLane = groupLoads
            .mapNotNull { e ->
                val o = e.originState?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
                val d = e.destinationState?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
                if (o != null && d != null) "$o → $d" else null
            }
            .groupingBy { it }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key

        BrokerScorecardItem(
            brokerName = displayBrokerName,
            loadCount = groupLoads.size,
            totalGrossCents = totalGross,
            totalDriverTakeHomeCents = totalTakeHome,
            totalLoadedMiles = totalMiles,
            avgGrossRpm = avgGrossRpm,
            avgDriverRpm = avgDriverRpm,
            estimatedTripCostCents = estTripCostCents,
            estimatedNetProfitCents = estNetProfit,
            estimatedNetRpm = estNetRpm,
            paidCount = paidCount,
            factoredCount = factoredCount,
            pendingCount = brokerPendingAll.size,
            pendingCents = brokerPendingAll.sumOf { it.earning.amountCents },
            pendingEarningIds = brokerPendingAll.map { it.earning.id },
            overdueCount = brokerOverdueAll.size,
            overdueCents = brokerOverdueAll.sumOf { it.earning.amountCents },
            oldestPendingDays = brokerPendingAll.maxOfOrNull { it.ageDays } ?: 0,
            topLaneLabel = topLane,
            loads = groupLoads.sortedByDescending { it.earningDateMillis },
        )
    }.sortedWith(
        compareByDescending<BrokerScorecardItem> { it.totalDriverTakeHomeCents }
            .thenByDescending { it.loadCount }
    )

    // Lane profitability rankings from selected period loads with valid Origin & Destination states
    var missingLaneCount = 0
    val laneGrouped = mutableMapOf<String, MutableList<Earning>>()
    periodEarnings.forEach { earning ->
        val orig = earning.originState?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
        val dest = earning.destinationState?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
        if (orig != null && dest != null) {
            val key = "$orig → $dest"
            laneGrouped.getOrPut(key) { mutableListOf() }.add(earning)
        } else {
            missingLaneCount++
        }
    }

    val laneRankings = laneGrouped.map { (laneKey, loads) ->
        val first = loads.first()
        val orig = first.originState!!.trim().uppercase()
        val dest = first.destinationState!!.trim().uppercase()
        val totalGross = loads.sumOf { it.amountCents }
        val totalTakeHome = loads.sumOf { it.driverTakeHomeCents }
        val totalMiles = loads.sumOf { it.loadedMiles ?: 0L }
        val avgGrossRpm = if (totalMiles > 0L) (totalGross / 100.0) / totalMiles.toDouble() else null
        val avgDriverRpm = if (totalMiles > 0L) (totalTakeHome / 100.0) / totalMiles.toDouble() else null
        val estTripCost = if (totalMiles > 0L) {
            (totalMiles.toDouble() * effectiveCpm * 100.0).roundToLong()
        } else {
            0L
        }
        val estNetProfit = totalTakeHome - estTripCost
        val estNetRpm = if (totalMiles > 0L) (estNetProfit / 100.0) / totalMiles.toDouble() else null

        val bestBroker = loads
            .groupBy { normalizeBrokerLabel(it) }
            .maxByOrNull { (_, brokerLoads) -> brokerLoads.sumOf { it.driverTakeHomeCents } }
            ?.key

        LaneProfitabilityItem(
            laneKey = laneKey,
            originState = orig,
            destinationState = dest,
            loadCount = loads.size,
            totalGrossCents = totalGross,
            totalDriverTakeHomeCents = totalTakeHome,
            totalLoadedMiles = totalMiles,
            avgGrossRpm = avgGrossRpm,
            avgDriverRpm = avgDriverRpm,
            estimatedTripCostCents = estTripCost,
            estimatedNetProfitCents = estNetProfit,
            estimatedNetRpm = estNetRpm,
            bestBrokerName = bestBroker,
        )
    }.sortedWith(
        compareByDescending<LaneProfitabilityItem> { it.estimatedNetRpm ?: Double.NEGATIVE_INFINITY }
            .thenByDescending { it.estimatedNetProfitCents }
    )

    val topBroker = brokerScorecards
        .filter { it.brokerName != "Direct / Unassigned Broker" || brokerScorecards.size == 1 }
        .maxByOrNull { it.estimatedNetRpm ?: (it.totalDriverTakeHomeCents / 100_000.0) }
        ?: brokerScorecards.firstOrNull()

    val topLane = laneRankings.firstOrNull()

    val recentSettled = periodEarnings
        .filter { it.statusEnum != SettlementStatus.PENDING }
        .sortedByDescending { it.earningDateMillis }
        .take(5)

    return BrokerLaneSummary(
        totalPendingReceivablesCents = totalPendingCents,
        pendingInvoiceCount = pendingItems.size,
        overdueReceivablesCents = overdueCents,
        overdueInvoiceCount = overdueItems.size,
        agingBuckets = agingCounts,
        pendingInvoices = pendingItems,
        recentSettledLoads = recentSettled,
        brokerScorecards = brokerScorecards,
        laneRankings = laneRankings,
        topBroker = topBroker,
        topLane = topLane,
        fleetCpmUsedForEstimate = effectiveCpm,
        paymentTermsDays = terms,
        loadsMissingLaneCount = missingLaneCount,
    )
}
