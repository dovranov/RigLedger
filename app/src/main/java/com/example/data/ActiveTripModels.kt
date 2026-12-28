package com.example.data

import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToLong

/**
 * Single state-by-state mileage segment logged during an active haul for IFTA reporting.
 */
data class TripStateLeg(
    val id: String = UUID.randomUUID().toString(),
    val stateCode: String,
    val miles: Double,
    val startOdometerMiles: Long? = null,
    val endOdometerMiles: Long? = null,
    val loggedAtMillis: Long = System.currentTimeMillis(),
) {
    val normalizedCode: String
        get() = stateCode.trim().uppercase(Locale.US)
}

/**
 * Persisted live Active Trip state linking a dispatched load, truck, fuel stops,
 * trip operating costs, and state-by-state IFTA mileage legs.
 */
data class ActiveTripState(
    val id: String = "",
    val isActive: Boolean = false,
    val truckId: String? = null,
    val truckName: String = "",
    val loadTitle: String = "",
    val brokerName: String = "",
    val loadNumber: String = "",
    val originState: String = "",
    val destinationState: String = "",
    val grossRateCents: Long = 0L,
    val driverSharePercent: Double = 100.0,
    val deadheadMiles: Long = 0L,
    val startOdometerMiles: Long? = null,
    val currentOdometerMiles: Long? = null,
    val currentStateCode: String = "",
    val stateLegs: List<TripStateLeg> = emptyList(),
    val startedAtMillis: Long = 0L,
    val notes: String = "",
) {
    val routeBadge: String
        get() {
            val from = originState.trim().uppercase(Locale.US)
            val to = destinationState.trim().uppercase(Locale.US)
            return when {
                from.isNotEmpty() && to.isNotEmpty() -> "$from → $to"
                from.isNotEmpty() -> "From $from"
                to.isNotEmpty() -> "To $to"
                else -> "Active Haul"
            }
        }

    val displayTitle: String
        get() = loadTitle.trim().ifEmpty {
            when {
                brokerName.isNotBlank() && routeBadge != "Active Haul" -> "$routeBadge · ${brokerName.trim()}"
                brokerName.isNotBlank() -> brokerName.trim()
                else -> routeBadge
            }
        }

    val effectiveCurrentState: String
        get() = currentStateCode.trim().uppercase(Locale.US)
            .ifEmpty { stateLegs.lastOrNull()?.normalizedCode.orEmpty() }
            .ifEmpty { originState.trim().uppercase(Locale.US) }
}

/**
 * Real-time financial and IFTA mileage telemetry computed from an [ActiveTripState]
 * and any linked fuel or trip operating expenses recorded after the trip started.
 */
data class ActiveTripLiveSummary(
    val driverTakeHomeCents: Long,
    val linkedExpenses: List<Expense>,
    val linkedFuelCents: Long,
    val linkedFuelGallons: Double,
    val linkedOtherTripExpensesCents: Long,
    val totalTripCostsCents: Long,
    val netTripProfitCents: Long,
    val loggedStateMiles: Double,
    val effectiveTotalMiles: Double,
    val grossRatePerMile: Double?,
    val netProfitPerMile: Double?,
    val estimatedTripMpg: Double?,
    val stateTotals: List<Pair<String, Double>>,
)

sealed interface StateCrossingResult {
    data class Success(
        val updatedTrip: ActiveTripState,
        val addedLeg: TripStateLeg,
    ) : StateCrossingResult

    data class Error(val message: String) : StateCrossingResult
}

object ActiveTripEngine {

    private val TRIP_OPERATING_CATEGORIES: Set<ExpenseCategory> = setOf(
        ExpenseCategory.FUEL,
        ExpenseCategory.TOLLS_SCALES,
        ExpenseCategory.PARKING_LUMPER,
        ExpenseCategory.REPAIRS,
        ExpenseCategory.MAINTENANCE,
        ExpenseCategory.TIRES,
        ExpenseCategory.OTHER,
    )

    fun startTrip(
        truckId: String?,
        truckName: String,
        loadTitle: String,
        brokerName: String,
        loadNumber: String,
        originState: String,
        destinationState: String,
        grossRateCents: Long,
        driverSharePercent: Double,
        deadheadMiles: Long,
        startOdometerMiles: Long?,
        notes: String = "",
        startedAtMillis: Long = System.currentTimeMillis(),
    ): ActiveTripState {
        val normOrigin = IftaJurisdictionValidator.normalizeValidOrNull(originState).orEmpty()
        val normDest = IftaJurisdictionValidator.normalizeValidOrNull(destinationState).orEmpty()
        val cleanStartOdo = startOdometerMiles?.takeIf { it > 0L }
        return ActiveTripState(
            id = UUID.randomUUID().toString(),
            isActive = true,
            truckId = truckId?.takeIf { it.isNotBlank() },
            truckName = truckName.trim().take(60),
            loadTitle = loadTitle.trim().take(80),
            brokerName = brokerName.trim().take(64),
            loadNumber = loadNumber.trim().take(32),
            originState = normOrigin,
            destinationState = normDest,
            grossRateCents = grossRateCents.coerceAtLeast(0L),
            driverSharePercent = driverSharePercent.coerceIn(1.0, 100.0),
            deadheadMiles = deadheadMiles.coerceAtLeast(0L),
            startOdometerMiles = cleanStartOdo,
            currentOdometerMiles = cleanStartOdo,
            currentStateCode = normOrigin,
            stateLegs = emptyList(),
            startedAtMillis = startedAtMillis,
            notes = notes.trim().take(240),
        )
    }

    /**
     * Logs miles driven in [stateCodeRaw] (either via current odometer reading or direct miles)
     * and optionally advances [ActiveTripState.currentStateCode] to [nextStateCodeRaw] upon
     * crossing a state line.
     */
    fun logStateCrossing(
        trip: ActiveTripState,
        stateCodeRaw: String,
        nextStateCodeRaw: String? = null,
        odometerReading: Long? = null,
        manualMiles: Double? = null,
        nowMillis: Long = System.currentTimeMillis(),
    ): StateCrossingResult {
        if (!trip.isActive) {
            return StateCrossingResult.Error("Start an active trip before logging state miles.")
        }
        val stateCode = IftaJurisdictionValidator.normalizeValidOrNull(stateCodeRaw)
            ?: return StateCrossingResult.Error("Enter a valid 2-letter IFTA state/province (e.g., TX).")

        val nextStateCode = if (!nextStateCodeRaw.isNullOrBlank()) {
            IftaJurisdictionValidator.normalizeValidOrNull(nextStateCodeRaw)
                ?: return StateCrossingResult.Error("Next state must be a valid 2-letter code (e.g., LA).")
        } else {
            null
        }

        val baselineOdo = trip.currentOdometerMiles ?: trip.startOdometerMiles
        val resolvedMiles: Double
        val legStartOdo: Long?
        val legEndOdo: Long?

        when {
            manualMiles != null && !manualMiles.isNaN() && !manualMiles.isInfinite() && manualMiles > 0.0 -> {
                if (manualMiles > 5_000.0) {
                    return StateCrossingResult.Error("Single state leg cannot exceed 5,000 miles.")
                }
                resolvedMiles = (manualMiles * 10.0).roundToLong() / 10.0
                legStartOdo = baselineOdo
                legEndOdo = baselineOdo?.let { it + resolvedMiles.roundToLong() }
            }
            odometerReading != null -> {
                if (baselineOdo == null) {
                    return StateCrossingResult.Error("No starting odometer set. Enter miles driven directly.")
                }
                if (odometerReading <= baselineOdo) {
                    return StateCrossingResult.Error(
                        "Odometer must be above last reading (${formatNumber(baselineOdo)} mi).",
                    )
                }
                val delta = odometerReading - baselineOdo
                if (delta > 5_000L) {
                    return StateCrossingResult.Error("Odometer jump exceeds 5,000 mi — check reading.")
                }
                resolvedMiles = delta.toDouble()
                legStartOdo = baselineOdo
                legEndOdo = odometerReading
            }
            else -> {
                return StateCrossingResult.Error("Enter miles driven in $stateCode or your current odometer.")
            }
        }

        val leg = TripStateLeg(
            id = UUID.randomUUID().toString(),
            stateCode = stateCode,
            miles = resolvedMiles,
            startOdometerMiles = legStartOdo,
            endOdometerMiles = legEndOdo,
            loggedAtMillis = nowMillis,
        )

        val updatedTrip = trip.copy(
            currentOdometerMiles = legEndOdo ?: trip.currentOdometerMiles,
            currentStateCode = nextStateCode ?: stateCode,
            stateLegs = trip.stateLegs + leg,
        )
        return StateCrossingResult.Success(updatedTrip = updatedTrip, addedLeg = leg)
    }

    fun removeStateLeg(trip: ActiveTripState, legId: String): ActiveTripState {
        val remaining = trip.stateLegs.filterNot { it.id == legId }
        val latestEndOdo = remaining.mapNotNull { it.endOdometerMiles }.maxOrNull()
            ?: trip.startOdometerMiles
        return trip.copy(
            stateLegs = remaining,
            currentOdometerMiles = latestEndOdo,
        )
    }

    fun computeLiveSummary(
        trip: ActiveTripState,
        allExpenses: List<Expense>,
    ): ActiveTripLiveSummary {
        val driverTakeHomeCents = ((trip.grossRateCents.toDouble() * trip.driverSharePercent.coerceIn(1.0, 100.0)) / 100.0)
            .roundToLong()
            .coerceAtLeast(0L)

        val linkedExpenses = if (!trip.isActive || trip.startedAtMillis <= 0L) {
            emptyList()
        } else {
            allExpenses.filter { exp ->
                exp.expenseDateMillis >= trip.startedAtMillis &&
                    exp.categoryEnum in TRIP_OPERATING_CATEGORIES &&
                    (trip.truckId.isNullOrBlank() || exp.truckId == trip.truckId)
            }.sortedByDescending { it.expenseDateMillis }
        }

        val fuelExpenses = linkedExpenses.filter { it.categoryEnum == ExpenseCategory.FUEL }
        val linkedFuelCents = fuelExpenses.sumOf { it.amountCents }
        val linkedFuelGallons = fuelExpenses.sumOf { (it.gallons ?: 0.0).coerceAtLeast(0.0) }
        val linkedOtherCents = linkedExpenses
            .filter { it.categoryEnum != ExpenseCategory.FUEL }
            .sumOf { it.amountCents }
        val totalTripCostsCents = linkedFuelCents + linkedOtherCents
        val netTripProfitCents = driverTakeHomeCents - totalTripCostsCents

        val stateTotalsMap = linkedMapOf<String, Double>()
        trip.stateLegs.forEach { leg ->
            val code = leg.normalizedCode
            if (code.length == 2 && leg.miles > 0.0) {
                stateTotalsMap[code] = (stateTotalsMap[code] ?: 0.0) + leg.miles
            }
        }
        val stateTotals = stateTotalsMap.entries.map { it.key to it.value }
        val loggedStateMiles = stateTotals.sumOf { it.second }

        val odoDeltaMiles = if (trip.startOdometerMiles != null &&
            trip.currentOdometerMiles != null &&
            trip.currentOdometerMiles > trip.startOdometerMiles
        ) {
            (trip.currentOdometerMiles - trip.startOdometerMiles).toDouble()
        } else {
            0.0
        }

        val effectiveTotalMiles = maxOf(loggedStateMiles, odoDeltaMiles)
        val grossRpm = if (effectiveTotalMiles > 0.0 && trip.grossRateCents > 0L) {
            (trip.grossRateCents / 100.0) / effectiveTotalMiles
        } else {
            null
        }
        val netRpm = if (effectiveTotalMiles > 0.0 && (driverTakeHomeCents > 0L || totalTripCostsCents > 0L)) {
            (netTripProfitCents / 100.0) / effectiveTotalMiles
        } else {
            null
        }
        val estimatedMpg = if (effectiveTotalMiles > 0.0 && linkedFuelGallons > 0.0) {
            (effectiveTotalMiles / linkedFuelGallons).coerceIn(1.5, 25.0)
        } else {
            null
        }

        return ActiveTripLiveSummary(
            driverTakeHomeCents = driverTakeHomeCents,
            linkedExpenses = linkedExpenses,
            linkedFuelCents = linkedFuelCents,
            linkedFuelGallons = linkedFuelGallons,
            linkedOtherTripExpensesCents = linkedOtherCents,
            totalTripCostsCents = totalTripCostsCents,
            netTripProfitCents = netTripProfitCents,
            loggedStateMiles = loggedStateMiles,
            effectiveTotalMiles = effectiveTotalMiles,
            grossRatePerMile = grossRpm,
            netProfitPerMile = netRpm,
            estimatedTripMpg = estimatedMpg,
            stateTotals = stateTotals,
        )
    }

    /**
     * Adds the active trip's state-by-state miles into the saved quarterly IFTA worksheet,
     * preserving existing tax-paid gallons, fuel ledger sync figures, and custom tax rates.
     */
    fun mergeTripMilesIntoIftaEntries(
        existingEntries: List<IftaStateEntry>,
        trip: ActiveTripState,
    ): List<IftaStateEntry> {
        val byCode = linkedMapOf<String, IftaStateEntry>()
        existingEntries.forEach { entry ->
            val code = entry.normalizedCode
            if (code.length == 2) {
                byCode[code] = entry.copy(stateCode = code)
            }
        }

        trip.stateLegs.forEach { leg ->
            val code = leg.normalizedCode
            val miles = leg.miles.coerceAtLeast(0.0)
            if (code.length != 2 || miles <= 0.0) return@forEach
            val existing = byCode[code]
            if (existing != null) {
                byCode[code] = existing.copy(
                    taxableMiles = ((existing.taxableMiles + miles) * 10.0).roundToLong() / 10.0,
                )
            } else {
                byCode[code] = IftaStateEntry(
                    stateCode = code,
                    taxableMiles = (miles * 10.0).roundToLong() / 10.0,
                    taxPaidGallons = 0.0,
                    taxRatePerGallon = IftaRateCatalog.defaultRate(code),
                )
            }
        }
        return byCode.values.toList()
    }

    /**
     * Builds a ready-to-save [Earning] record when the driver finishes and settles the active trip.
     */
    fun buildSettlementEarning(
        trip: ActiveTripState,
        summary: ActiveTripLiveSummary,
        nowMillis: Long = System.currentTimeMillis(),
    ): Earning {
        val stateSummary = summary.stateTotals.joinToString(", ") { (code, miles) ->
            "$code ${miles.roundToLong()} mi"
        }
        val composedNotes = buildList {
            if (stateSummary.isNotBlank()) add("IFTA states: $stateSummary")
            if (summary.linkedFuelCents > 0L) {
                add("Trip fuel: ${formatCurrency(summary.linkedFuelCents)} (${String.format(Locale.US, "%.1f", summary.linkedFuelGallons)} gal)")
            }
            if (trip.deadheadMiles > 0L) add("Deadhead: ${trip.deadheadMiles} mi")
            if (trip.notes.isNotBlank()) add(trip.notes.trim())
        }.joinToString(" · ")

        val totalMiles = summary.effectiveTotalMiles.roundToLong()
        val loadedMiles = (totalMiles - trip.deadheadMiles).coerceAtLeast(0L)
            .takeIf { it > 0L }
            ?: totalMiles.takeIf { it > 0L }

        return Earning(
            id = UUID.randomUUID().toString(),
            title = trip.displayTitle,
            amountCents = trip.grossRateCents,
            driverSharePercent = trip.driverSharePercent,
            category = EarningCategory.FREIGHT_LOAD.name,
            truckId = trip.truckId ?: FLEET_GENERAL_TRUCK_ID,
            truckName = trip.truckName.ifBlank { FLEET_GENERAL_TRUCK_NAME },
            earningDateMillis = nowMillis,
            brokerOrClient = trip.brokerName.takeIf { it.isNotBlank() },
            loadNumber = trip.loadNumber.takeIf { it.isNotBlank() },
            originState = trip.originState.takeIf { it.isNotBlank() },
            destinationState = trip.destinationState.takeIf { it.isNotBlank() },
            loadedMiles = loadedMiles,
            status = SettlementStatus.PENDING.name,
            notes = composedNotes.takeIf { it.isNotBlank() },
        )
    }

    private fun esc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun unesc(value: String): String = runCatching {
        URLDecoder.decode(value, "UTF-8")
    }.getOrDefault(value)

    fun encode(state: ActiveTripState): String {
        if (!state.isActive) return ""
        val header = listOf(
            "id=${esc(state.id)}",
            "active=1",
            "truckId=${esc(state.truckId.orEmpty())}",
            "truckName=${esc(state.truckName)}",
            "loadTitle=${esc(state.loadTitle)}",
            "brokerName=${esc(state.brokerName)}",
            "loadNumber=${esc(state.loadNumber)}",
            "originState=${esc(state.originState)}",
            "destinationState=${esc(state.destinationState)}",
            "grossRateCents=${state.grossRateCents}",
            "driverSharePercent=${state.driverSharePercent}",
            "deadheadMiles=${state.deadheadMiles}",
            "startOdo=${state.startOdometerMiles ?: -1L}",
            "currentOdo=${state.currentOdometerMiles ?: -1L}",
            "currentState=${esc(state.currentStateCode)}",
            "startedAt=${state.startedAtMillis}",
            "notes=${esc(state.notes)}",
        ).joinToString("&")

        val legsEncoded = state.stateLegs.joinToString(";") { leg ->
            listOf(
                esc(leg.id),
                esc(leg.normalizedCode),
                leg.miles.toString(),
                (leg.startOdometerMiles ?: -1L).toString(),
                (leg.endOdometerMiles ?: -1L).toString(),
                leg.loggedAtMillis.toString(),
            ).joinToString(",")
        }
        return "$header\n$legsEncoded"
    }

    fun decode(raw: String?): ActiveTripState {
        if (raw.isNullOrBlank()) return ActiveTripState()
        return runCatching {
            val lines = raw.split("\n", limit = 2)
            val fields = lines[0].split("&")
                .mapNotNull { pair ->
                    val idx = pair.indexOf('=')
                    if (idx <= 0) null else pair.substring(0, idx) to pair.substring(idx + 1)
                }
                .toMap()
            if (fields["active"] != "1") return ActiveTripState()

            val legsRaw = lines.getOrNull(1).orEmpty()
            val legs = if (legsRaw.isBlank()) {
                emptyList()
            } else {
                legsRaw.split(";").mapNotNull { token ->
                    val parts = token.split(",")
                    if (parts.size < 6) return@mapNotNull null
                    val code = IftaJurisdictionValidator.normalizeValidOrNull(unesc(parts[1])) ?: return@mapNotNull null
                    val miles = parts[2].toDoubleOrNull()?.takeIf { it > 0.0 && !it.isNaN() && !it.isInfinite() }
                        ?: return@mapNotNull null
                    TripStateLeg(
                        id = unesc(parts[0]).ifBlank { UUID.randomUUID().toString() },
                        stateCode = code,
                        miles = miles,
                        startOdometerMiles = parts[3].toLongOrNull()?.takeIf { it > 0L },
                        endOdometerMiles = parts[4].toLongOrNull()?.takeIf { it > 0L },
                        loggedAtMillis = parts[5].toLongOrNull() ?: System.currentTimeMillis(),
                    )
                }
            }

            ActiveTripState(
                id = unesc(fields["id"].orEmpty()).ifBlank { UUID.randomUUID().toString() },
                isActive = true,
                truckId = unesc(fields["truckId"].orEmpty()).takeIf { it.isNotBlank() },
                truckName = unesc(fields["truckName"].orEmpty()),
                loadTitle = unesc(fields["loadTitle"].orEmpty()),
                brokerName = unesc(fields["brokerName"].orEmpty()),
                loadNumber = unesc(fields["loadNumber"].orEmpty()),
                originState = unesc(fields["originState"].orEmpty()),
                destinationState = unesc(fields["destinationState"].orEmpty()),
                grossRateCents = (fields["grossRateCents"]?.toLongOrNull() ?: 0L).coerceAtLeast(0L),
                driverSharePercent = (fields["driverSharePercent"]?.toDoubleOrNull() ?: 100.0).coerceIn(1.0, 100.0),
                deadheadMiles = (fields["deadheadMiles"]?.toLongOrNull() ?: 0L).coerceAtLeast(0L),
                startOdometerMiles = fields["startOdo"]?.toLongOrNull()?.takeIf { it > 0L },
                currentOdometerMiles = fields["currentOdo"]?.toLongOrNull()?.takeIf { it > 0L },
                currentStateCode = unesc(fields["currentState"].orEmpty()),
                stateLegs = legs,
                startedAtMillis = (fields["startedAt"]?.toLongOrNull() ?: 0L).coerceAtLeast(0L),
                notes = unesc(fields["notes"].orEmpty()),
            )
        }.getOrElse { ActiveTripState() }
    }
}
