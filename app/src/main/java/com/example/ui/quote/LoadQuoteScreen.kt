package com.example.ui.quote

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.ParsedEarningDraft
import com.example.data.CostCalculatorQuoteHandoff
import com.example.data.EarningCategory
import com.example.data.LedgerPeriodMode
import com.example.data.formatCurrency
import com.example.data.formatNumber
import com.example.data.formatPercent
import com.example.data.formatSignedCurrency
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.TruckFilterRow
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.AsphaltElevated
import com.example.ui.theme.AsphaltSlate
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonAlertDark
import com.example.ui.theme.DieselEmerald
import com.example.ui.theme.DieselEmeraldDark
import com.example.ui.theme.HighwayAmber
import com.example.ui.theme.HighwayAmberBright
import com.example.ui.theme.CatPaymentColor
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.CostPerMileProfile
import com.example.viewmodel.FleetUiData
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private val TARGET_PROFIT_PRESETS = listOf(0.50, 0.75, 1.00, 1.25)
private val DRIVER_SPLIT_PRESETS = listOf(100.0, 88.0, 85.0, 80.0)
private val FACTORING_PRESETS = listOf(0.0, 2.0, 3.0)

private enum class LoadVerdict(
    val badge: String,
    val subtitle: String,
    val accentColor: Color,
) {
    ACCEPT(
        badge = "ACCEPT LOAD",
        subtitle = "Beats your break-even CPM and meets your profit target.",
        accentColor = DieselEmerald,
    ),
    COUNTER(
        badge = "COUNTER OFFER",
        subtitle = "Profitable above break-even, but below your target profit/mi.",
        accentColor = HighwayAmberBright,
    ),
    PASS(
        badge = "PASS · BELOW COST",
        subtitle = "Does not cover fuel, fixed overhead & maintenance costs.",
        accentColor = CrimsonAlert,
    ),
}

private data class LoadEvaluationResult(
    val grossDollars: Double,
    val loadedMiles: Double,
    val deadheadMiles: Double,
    val totalMiles: Double,
    val deadheadPercent: Double,
    val loadedGrossRpm: Double,
    val allInGrossRpm: Double,
    val carrierDeductionDollars: Double,
    val factoringFeeDollars: Double,
    val takeHomeDollars: Double,
    val takeHomeAllInRpm: Double,
    val estimatedGallons: Double,
    val fuelCostDollars: Double,
    val fixedCostDollars: Double,
    val maintCostDollars: Double,
    val extraCostDollars: Double,
    val totalOperatingCostDollars: Double,
    val effectiveBreakEvenCpm: Double,
    val breakEvenGrossTotalDollars: Double,
    val breakEvenGrossAllInRpm: Double,
    val targetCounterGrossDollars: Double,
    val targetCounterAllInRpm: Double,
    val targetCounterLoadedRpm: Double,
    val netProfitDollars: Double,
    val netProfitPerTotalMile: Double,
    val netMarginPercent: Double,
    val deadheadCostDollars: Double,
    val transitDays: Int,
    val profitPerDayDollars: Double,
    val estimatedTaxReserveDollars: Double,
    val verdict: LoadVerdict,
)

@Composable
fun LoadQuoteScreen(
    data: FleetUiData,
    onSelectPeriodMode: (LedgerPeriodMode) -> Unit,
    onPreviousPeriod: () -> Unit,
    onNextPeriod: () -> Unit,
    onToggleAllTime: () -> Unit,
    onSelectTruckFilter: (String?) -> Unit,
    onAcceptAndLogLoad: (ParsedEarningDraft) -> Unit,
    onShowMessage: (String) -> Unit,
    externalCostHandoff: CostCalculatorQuoteHandoff? = null,
) {
    val context = LocalContext.current
    val profile = data.costPerMileProfile

    // Load offer inputs
    var grossRateInput by rememberSaveable { mutableStateOf("") }
    var loadedMilesInput by rememberSaveable { mutableStateOf("") }
    var deadheadMilesInput by rememberSaveable { mutableStateOf("") }
    var extraCostsInput by rememberSaveable { mutableStateOf("") }
    var originStateInput by rememberSaveable { mutableStateOf("") }
    var destStateInput by rememberSaveable { mutableStateOf("") }
    var brokerNameInput by rememberSaveable { mutableStateOf("") }
    var manualTransitDays by rememberSaveable { mutableIntStateOf(0) } // 0 = auto-estimate

    // Cost assumptions (auto-synced from live RigLedger data until manually overridden)
    var hasManualOverride by rememberSaveable { mutableStateOf(false) }
    var mpgInput by rememberSaveable {
        mutableStateOf(String.format(Locale.US, "%.2f", profile.fuelMpg))
    }
    var fuelPpgInput by rememberSaveable {
        mutableStateOf(String.format(Locale.US, "%.2f", profile.fuelPricePerGallon))
    }
    var fixedCpmInput by rememberSaveable {
        mutableStateOf(String.format(Locale.US, "%.2f", profile.fixedCostPerMile))
    }
    var maintCpmInput by rememberSaveable {
        mutableStateOf(String.format(Locale.US, "%.2f", profile.maintenanceVariableCpm))
    }
    var driverSharePercent by rememberSaveable {
        mutableDoubleStateOf(profile.defaultDriverSharePercent)
    }
    var factoringFeePercent by rememberSaveable { mutableDoubleStateOf(0.0) }
    var targetProfitPerMile by rememberSaveable { mutableDoubleStateOf(0.75) }

    // Keep assumptions auto-synced when live profile refreshes unless user manually overrode
    LaunchedEffect(
        profile.fuelMpg,
        profile.fuelPricePerGallon,
        profile.fixedCostPerMile,
        profile.maintenanceVariableCpm,
        profile.defaultDriverSharePercent,
        hasManualOverride,
    ) {
        if (!hasManualOverride) {
            mpgInput = String.format(Locale.US, "%.2f", profile.fuelMpg)
            fuelPpgInput = String.format(Locale.US, "%.2f", profile.fuelPricePerGallon)
            fixedCpmInput = String.format(Locale.US, "%.2f", profile.fixedCostPerMile)
            maintCpmInput = String.format(Locale.US, "%.2f", profile.maintenanceVariableCpm)
            driverSharePercent = profile.defaultDriverSharePercent
        }
    }

    // Apply custom Cost-Per-Mile handoff when sent from the Trucking Cost Calculator
    LaunchedEffect(externalCostHandoff?.timestampMillis) {
        val handoff = externalCostHandoff ?: return@LaunchedEffect
        hasManualOverride = true
        mpgInput = String.format(Locale.US, "%.2f", handoff.mpg)
        fuelPpgInput = String.format(Locale.US, "%.2f", handoff.fuelPricePerGallon)
        fixedCpmInput = String.format(Locale.US, "%.2f", handoff.fixedCpm)
        maintCpmInput = String.format(Locale.US, "%.2f", handoff.variableMaintCpm)
        driverSharePercent = handoff.driverSharePercent
        factoringFeePercent = handoff.factoringFeePercent
        targetProfitPerMile = handoff.targetProfitPerMile
    }

    fun resetToLiveProfile() {
        hasManualOverride = false
        mpgInput = String.format(Locale.US, "%.2f", profile.fuelMpg)
        fuelPpgInput = String.format(Locale.US, "%.2f", profile.fuelPricePerGallon)
        fixedCpmInput = String.format(Locale.US, "%.2f", profile.fixedCostPerMile)
        maintCpmInput = String.format(Locale.US, "%.2f", profile.maintenanceVariableCpm)
        driverSharePercent = profile.defaultDriverSharePercent
        factoringFeePercent = 0.0
    }

    val effectiveMpg = mpgInput.toDoubleOrNull()?.coerceIn(1.5, 25.0) ?: profile.fuelMpg
    val effectivePpg = fuelPpgInput.toDoubleOrNull()?.coerceIn(0.5, 15.0) ?: profile.fuelPricePerGallon
    val effectiveFuelCpm = effectivePpg / effectiveMpg
    val effectiveFixedCpm = fixedCpmInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: profile.fixedCostPerMile
    val effectiveMaintCpm = maintCpmInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: profile.maintenanceVariableCpm
    val baseBreakEvenCpm = effectiveFuelCpm + effectiveFixedCpm + effectiveMaintCpm
    val netRevenueFactor = ((driverSharePercent / 100.0) * (1.0 - factoringFeePercent / 100.0))
        .coerceIn(0.05, 1.0)
    val requiredGrossBreakEvenRpm = baseBreakEvenCpm / netRevenueFactor
    val requiredGrossTargetRpm = (baseBreakEvenCpm + targetProfitPerMile) / netRevenueFactor

    val grossDollars = grossRateInput.replace(",", "").toDoubleOrNull()?.takeIf { it > 0.0 }
    val loadedMiles = loadedMilesInput.replace(",", "").toDoubleOrNull()?.takeIf { it > 0.0 }
    val deadheadMiles = deadheadMilesInput.replace(",", "").toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val extraCosts = extraCostsInput.replace(",", "").toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0

    val evaluation: LoadEvaluationResult? = remember(
        grossDollars,
        loadedMiles,
        deadheadMiles,
        extraCosts,
        effectiveMpg,
        effectivePpg,
        effectiveFixedCpm,
        effectiveMaintCpm,
        driverSharePercent,
        factoringFeePercent,
        targetProfitPerMile,
        manualTransitDays,
    ) {
        if (grossDollars == null || loadedMiles == null) {
            null
        } else {
            val totalMiles = loadedMiles + deadheadMiles
            val deadheadPct = if (totalMiles > 0.0) (deadheadMiles / totalMiles) * 100.0 else 0.0
            val loadedRpm = grossDollars / loadedMiles
            val allInRpm = grossDollars / totalMiles

            val driverClamped = driverSharePercent.coerceIn(10.0, 100.0)
            val afterCarrier = grossDollars * (driverClamped / 100.0)
            val carrierDed = (grossDollars - afterCarrier).coerceAtLeast(0.0)
            val factoringFee = afterCarrier * (factoringFeePercent.coerceIn(0.0, 15.0) / 100.0)
            val takeHome = (afterCarrier - factoringFee).coerceAtLeast(0.0)
            val takeHomeRpm = takeHome / totalMiles

            val estGallons = totalMiles / effectiveMpg
            val fuelCost = estGallons * effectivePpg
            val fixedCost = totalMiles * effectiveFixedCpm
            val maintCost = totalMiles * effectiveMaintCpm
            val totalOpCost = fuelCost + fixedCost + maintCost + extraCosts
            val effectiveBreakEven = totalOpCost / totalMiles

            val netProfit = takeHome - totalOpCost
            val netProfitPerMi = netProfit / totalMiles
            val netMargin = if (takeHome > 0.0) (netProfit / takeHome) * 100.0 else 0.0

            val breakEvenGross = totalOpCost / netRevenueFactor
            val targetGross = (totalOpCost + (targetProfitPerMile * totalMiles)) / netRevenueFactor
            val roundedCounterGross = (ceil(targetGross / 25.0) * 25.0).coerceAtLeast(breakEvenGross)

            val autoDays = max(1, ceil(totalMiles / 550.0).toInt())
            val resolvedDays = if (manualTransitDays > 0) manualTransitDays else autoDays

            val verdict = when {
                netProfit <= 0.0 -> LoadVerdict.PASS
                netProfitPerMi >= targetProfitPerMile -> LoadVerdict.ACCEPT
                else -> LoadVerdict.COUNTER
            }

            LoadEvaluationResult(
                grossDollars = grossDollars,
                loadedMiles = loadedMiles,
                deadheadMiles = deadheadMiles,
                totalMiles = totalMiles,
                deadheadPercent = deadheadPct,
                loadedGrossRpm = loadedRpm,
                allInGrossRpm = allInRpm,
                carrierDeductionDollars = carrierDed,
                factoringFeeDollars = factoringFee,
                takeHomeDollars = takeHome,
                takeHomeAllInRpm = takeHomeRpm,
                estimatedGallons = estGallons,
                fuelCostDollars = fuelCost,
                fixedCostDollars = fixedCost,
                maintCostDollars = maintCost,
                extraCostDollars = extraCosts,
                totalOperatingCostDollars = totalOpCost,
                effectiveBreakEvenCpm = effectiveBreakEven,
                breakEvenGrossTotalDollars = breakEvenGross,
                breakEvenGrossAllInRpm = breakEvenGross / totalMiles,
                targetCounterGrossDollars = roundedCounterGross,
                targetCounterAllInRpm = roundedCounterGross / totalMiles,
                targetCounterLoadedRpm = roundedCounterGross / loadedMiles,
                netProfitDollars = netProfit,
                netProfitPerTotalMile = netProfitPerMi,
                netMarginPercent = netMargin,
                deadheadCostDollars = deadheadMiles * (effectiveFuelCpm + effectiveFixedCpm + effectiveMaintCpm),
                transitDays = resolvedDays,
                profitPerDayDollars = netProfit / resolvedDays.toDouble(),
                estimatedTaxReserveDollars = if (netProfit > 0.0) netProfit * 0.25 else 0.0,
                verdict = verdict,
            )
        }
    }

    fun copyCounterMessage(eval: LoadEvaluationResult) {
        val orig = originStateInput.trim().uppercase(Locale.US)
        val dest = destStateInput.trim().uppercase(Locale.US)
        val lane = when {
            orig.isNotBlank() && dest.isNotBlank() -> "$orig -> $dest"
            orig.isNotBlank() -> "from $orig"
            dest.isNotBlank() -> "to $dest"
            else -> "${eval.loadedMiles.roundToInt()} mi load"
        }
        val counterCents = (eval.targetCounterGrossDollars * 100.0).roundToLong()
        val msg = if (eval.verdict == LoadVerdict.ACCEPT) {
            "Load quote ($lane · ${eval.totalMiles.roundToInt()} total mi): " +
                "${formatCurrency((eval.grossDollars * 100).roundToLong())} gross " +
                "(${formatRpm(eval.allInGrossRpm)}/mi all-in) · " +
                "Est. net profit ${formatSignedCurrency((eval.netProfitDollars * 100).roundToLong())}."
        } else {
            "Hi, based on ${eval.totalMiles.roundToInt()} total miles (incl. ${eval.deadheadMiles.roundToInt()} mi deadhead) " +
                "for $lane, we can cover this at ${formatCurrency(counterCents)} " +
                "(${formatRpm(eval.targetCounterLoadedRpm)}/loaded mi). Let me know if that works!"
        }
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Truck Ledger Load Quote", msg))
        onShowMessage(
            if (eval.verdict == LoadVerdict.ACCEPT) "Quote summary copied" else "Counter-offer message copied"
        )
    }

    fun acceptAndLog(eval: LoadEvaluationResult) {
        val orig = originStateInput.trim().uppercase(Locale.US).take(2).takeIf { it.isNotBlank() }
        val dest = destStateInput.trim().uppercase(Locale.US).take(2).takeIf { it.isNotBlank() }
        val laneTitle = when {
            orig != null && dest != null -> "$orig → $dest Freight Load"
            brokerNameInput.isNotBlank() -> "${brokerNameInput.trim()} Load"
            else -> "Quoted Freight Load (${eval.loadedMiles.roundToInt()} mi)"
        }
        val notesParts = buildList {
            if (eval.deadheadMiles > 0.0) {
                add("Deadhead: ${eval.deadheadMiles.roundToInt()} mi (${formatPercent(eval.deadheadPercent)})")
            }
            add("Break-even CPM: ${formatRpm(eval.effectiveBreakEvenCpm)}/mi")
            add("Est. Net Profit: ${formatSignedCurrency((eval.netProfitDollars * 100.0).roundToLong())}")
            if (eval.extraCostDollars > 0.0) {
                add("Est. Tolls/Lumper: ${formatCurrency((eval.extraCostDollars * 100.0).roundToLong())}")
            }
        }
        onAcceptAndLogLoad(
            ParsedEarningDraft(
                title = laneTitle,
                amountCents = (eval.grossDollars * 100.0).roundToLong(),
                category = EarningCategory.FREIGHT_LOAD,
                brokerOrClient = brokerNameInput.trim().takeIf { it.isNotBlank() },
                loadNumber = null,
                originState = orig,
                destinationState = dest,
                loadedMiles = eval.loadedMiles.roundToLong(),
                driverSharePercent = driverSharePercent,
                notes = notesParts.joinToString(" · "),
            )
        )
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("load_quote_scrollable_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Period selector (drives live baseline CPM averages)
            item(key = "quote_period_selector") {
                MonthSelectorBar(
                    selectedMonthKey = data.selectedMonthKey,
                    activeMonthKey = data.activeMonthKey,
                    onPreviousMonth = onPreviousPeriod,
                    onNextMonth = onNextPeriod,
                    onToggleAllTime = onToggleAllTime,
                    periodMode = data.periodMode,
                    onSelectPeriodMode = onSelectPeriodMode,
                )
            }

            // Optional truck filter if > 1 truck
            if (data.trucks.size > 1) {
                item(key = "quote_truck_filter") {
                    TruckFilterRow(
                        trucks = data.trucks,
                        selectedTruckId = data.selectedTruckId,
                        onSelectTruck = onSelectTruckFilter,
                    )
                }
            }

            // Asphalt Verdict & Live Break-Even CPM Hero Card
            item(key = "quote_hero_card") {
                LoadQuoteHeroCard(
                    profile = profile,
                    periodLabel = data.periodDisplayLabel.ifBlank { "Selected Period" },
                    baseBreakEvenCpm = baseBreakEvenCpm,
                    requiredGrossBreakEvenRpm = requiredGrossBreakEvenRpm,
                    requiredGrossTargetRpm = requiredGrossTargetRpm,
                    targetProfitPerMile = targetProfitPerMile,
                    hasManualOverride = hasManualOverride,
                    evaluation = evaluation,
                    onAcceptLoad = { evaluation?.let(::acceptAndLog) },
                    onCopyCounter = { evaluation?.let(::copyCounterMessage) },
                )
            }

            // Broker Load Offer Input Card
            item(key = "quote_offer_inputs") {
                LoadOfferInputCard(
                    grossRateInput = grossRateInput,
                    onGrossRateChange = { grossRateInput = sanitizeDecimalInput(it) },
                    loadedMilesInput = loadedMilesInput,
                    onLoadedMilesChange = { loadedMilesInput = sanitizeDecimalInput(it, allowDecimal = false) },
                    deadheadMilesInput = deadheadMilesInput,
                    onDeadheadMilesChange = { deadheadMilesInput = sanitizeDecimalInput(it, allowDecimal = false) },
                    extraCostsInput = extraCostsInput,
                    onExtraCostsChange = { extraCostsInput = sanitizeDecimalInput(it) },
                    originStateInput = originStateInput,
                    onOriginStateChange = { originStateInput = it.uppercase(Locale.US).take(2) },
                    destStateInput = destStateInput,
                    onDestStateChange = { destStateInput = it.uppercase(Locale.US).take(2) },
                    brokerNameInput = brokerNameInput,
                    onBrokerNameChange = { brokerNameInput = it },
                    manualTransitDays = manualTransitDays,
                    autoEstimatedDays = evaluation?.transitDays ?: 1,
                    onAdjustTransitDays = { delta ->
                        val base = if (manualTransitDays > 0) manualTransitDays else (evaluation?.transitDays ?: 1)
                        manualTransitDays = (base + delta).coerceIn(1, 14)
                    },
                    onClearOffer = {
                        grossRateInput = ""
                        loadedMilesInput = ""
                        deadheadMilesInput = ""
                        extraCostsInput = ""
                        originStateInput = ""
                        destStateInput = ""
                        brokerNameInput = ""
                        manualTransitDays = 0
                    },
                )
            }

            // Live Cost-Per-Mile Breakdown & Profit Waterfall (when a load is entered)
            if (evaluation != null) {
                item(key = "quote_waterfall") {
                    LoadCostWaterfallCard(
                        eval = evaluation,
                        driverSharePercent = driverSharePercent,
                        factoringFeePercent = factoringFeePercent,
                        fuelPpg = effectivePpg,
                        fixedCpm = effectiveFixedCpm,
                        maintCpm = effectiveMaintCpm,
                    )
                }
            }

            // Live Fleet Assumptions & Manual Override Card
            item(key = "quote_cost_assumptions") {
                FleetCostAssumptionsCard(
                    profile = profile,
                    hasManualOverride = hasManualOverride,
                    mpgInput = mpgInput,
                    onMpgChange = {
                        hasManualOverride = true
                        mpgInput = sanitizeDecimalInput(it)
                    },
                    fuelPpgInput = fuelPpgInput,
                    onFuelPpgChange = {
                        hasManualOverride = true
                        fuelPpgInput = sanitizeDecimalInput(it)
                    },
                    fixedCpmInput = fixedCpmInput,
                    onFixedCpmChange = {
                        hasManualOverride = true
                        fixedCpmInput = sanitizeDecimalInput(it)
                    },
                    maintCpmInput = maintCpmInput,
                    onMaintCpmChange = {
                        hasManualOverride = true
                        maintCpmInput = sanitizeDecimalInput(it)
                    },
                    effectiveFuelCpm = effectiveFuelCpm,
                    baseBreakEvenCpm = baseBreakEvenCpm,
                    driverSharePercent = driverSharePercent,
                    onSelectDriverShare = {
                        hasManualOverride = true
                        driverSharePercent = it
                    },
                    factoringFeePercent = factoringFeePercent,
                    onSelectFactoringFee = {
                        hasManualOverride = true
                        factoringFeePercent = it
                    },
                    targetProfitPerMile = targetProfitPerMile,
                    onSelectTargetProfit = { targetProfitPerMile = it },
                    onResetToLive = {
                        resetToLiveProfile()
                        onShowMessage("Synced to live Truck Ledger fleet averages")
                    },
                )
            }
        }
    }
}

@Composable
private fun LoadQuoteHeroCard(
    profile: CostPerMileProfile,
    periodLabel: String,
    baseBreakEvenCpm: Double,
    requiredGrossBreakEvenRpm: Double,
    requiredGrossTargetRpm: Double,
    targetProfitPerMile: Double,
    hasManualOverride: Boolean,
    evaluation: LoadEvaluationResult?,
    onAcceptLoad: () -> Unit,
    onCopyCounter: () -> Unit,
) {
    val accentColor by animateColorAsState(
        targetValue = evaluation?.verdict?.accentColor ?: HighwayAmberBright,
        label = "quote_verdict_accent",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(AsphaltDeep, AsphaltSlate, AsphaltElevated)
                )
            )
            .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
            .padding(20.dp)
            .testTag("load_quote_hero_card"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top status row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (evaluation != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accentColor.copy(alpha = 0.18f),
                        modifier = Modifier.border(
                            1.dp,
                            accentColor.copy(alpha = 0.5f),
                            RoundedCornerShape(999.dp),
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = if (evaluation.verdict == LoadVerdict.ACCEPT) {
                                    Icons.Rounded.CheckCircle
                                } else {
                                    Icons.Rounded.Warning
                                },
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = evaluation.verdict.badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = accentColor,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                } else {
                    Text(
                        text = "${periodLabel.uppercase(Locale.US)} · BREAK-EVEN CPM",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFB4BCCA),
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.08f),
                ) {
                    Text(
                        text = when {
                            hasManualOverride -> "Custom Override"
                            profile.isLiveSynced -> "Live Fleet Avg"
                            else -> "Est. Baseline"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFE2E8F0),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            if (evaluation == null) {
                // Baseline mode before a load offer is entered
                Text(
                    text = "${formatRpm(baseBreakEvenCpm)}/mi",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = Color.White,
                    modifier = Modifier.testTag("load_quote_baseline_cpm"),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "True break-even operating cost per mile · Target gross rate ${formatRpm(requiredGrossTargetRpm)}/mi for +${formatRpm(targetProfitPerMile)}/mi profit.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFCBD5E1),
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HeroMetricPill(
                        label = "Min Gross Floor",
                        value = "${formatRpm(requiredGrossBreakEvenRpm)}/mi",
                        accent = HighwayAmberBright,
                        modifier = Modifier.weight(1f),
                    )
                    HeroMetricPill(
                        label = "Live Avg RPM",
                        value = profile.liveAvgGrossRpm?.let { "${formatRpm(it)}/mi" } ?: "—",
                        accent = DieselEmerald,
                        modifier = Modifier.weight(1f),
                    )
                    HeroMetricPill(
                        label = "Profit Target",
                        value = "+${formatRpm(targetProfitPerMile)}/mi",
                        accent = Color(0xFF93C5FD),
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                // Active Load Verdict Mode
                Text(
                    text = formatSignedCurrency((evaluation.netProfitDollars * 100.0).roundToLong()),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = accentColor,
                    modifier = Modifier.testTag("load_quote_net_profit"),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Est. Net Profit · ${formatSignedRpm(evaluation.netProfitPerTotalMile)}/total mi · ${formatSignedMarginPercent(evaluation.netMarginPercent)} margin",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFE2E8F0),
                )

                Spacer(Modifier.height(12.dp))

                // Key 3-column RPM & Profit/Day summary
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HeroMetricPill(
                        label = "All-In Gross",
                        value = "${formatRpm(evaluation.allInGrossRpm)}/mi",
                        accent = Color.White,
                        modifier = Modifier.weight(1f),
                    )
                    HeroMetricPill(
                        label = "Break-Even",
                        value = "${formatRpm(evaluation.breakEvenGrossAllInRpm)}/mi",
                        accent = HighwayAmberBright,
                        modifier = Modifier.weight(1f),
                    )
                    HeroMetricPill(
                        label = "Profit / Day",
                        value = formatSignedCurrency((evaluation.profitPerDayDollars * 100.0).roundToLong()),
                        accent = if (evaluation.profitPerDayDollars >= 0.0) DieselEmerald else CrimsonAlert,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Counter-offer recommendation banner when below target or losing money
                AnimatedVisibility(visible = evaluation.verdict != LoadVerdict.ACCEPT) {
                    Column {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = accentColor.copy(alpha = 0.14f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, accentColor.copy(alpha = 0.4f), RoundedCornerShape(14.dp)),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "RECOMMENDED COUNTER-OFFER",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accentColor,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "Ask for ${formatCurrency((evaluation.targetCounterGrossDollars * 100.0).roundToLong())} " +
                                        "(${formatRpm(evaluation.targetCounterLoadedRpm)}/loaded mi) to hit your +${formatRpm(targetProfitPerMile)}/mi target.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }

                // Visual Cost Allocation Bar (Fuel | Fixed+Maint+Extra | Deductions | Profit)
                Spacer(Modifier.height(14.dp))
                val denom = max(evaluation.grossDollars, evaluation.totalOperatingCostDollars)
                val fuelFrac = (evaluation.fuelCostDollars / denom).toFloat().coerceIn(0f, 1f)
                val fixedMaintFrac = ((evaluation.fixedCostDollars + evaluation.maintCostDollars + evaluation.extraCostDollars) / denom)
                    .toFloat().coerceIn(0f, 1f)
                val dedFrac = ((evaluation.carrierDeductionDollars + evaluation.factoringFeeDollars) / denom)
                    .toFloat().coerceIn(0f, 1f)
                val profitFrac = (evaluation.netProfitDollars.coerceAtLeast(0.0) / denom)
                    .toFloat().coerceIn(0f, 1f)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(9.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.1f)),
                ) {
                    if (fuelFrac > 0.01f) {
                        Box(
                            modifier = Modifier
                                .weight(fuelFrac)
                                .height(9.dp)
                                .background(HighwayAmberBright),
                        )
                    }
                    if (fixedMaintFrac > 0.01f) {
                        Box(
                            modifier = Modifier
                                .weight(fixedMaintFrac)
                                .height(9.dp)
                                .background(CatPaymentColor),
                        )
                    }
                    if (dedFrac > 0.01f) {
                        Box(
                            modifier = Modifier
                                .weight(dedFrac)
                                .height(9.dp)
                                .background(CrimsonAlert),
                        )
                    }
                    if (profitFrac > 0.01f) {
                        Box(
                            modifier = Modifier
                                .weight(profitFrac)
                                .height(9.dp)
                                .background(DieselEmerald),
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    LegendDotText("Fuel", HighwayAmberBright)
                    LegendDotText("Fixed & PM", CatPaymentColor)
                    if (dedFrac > 0.005f) LegendDotText("Split/Fee", CrimsonAlert)
                    LegendDotText("Profit", DieselEmerald)
                }

                // 1-Tap Action Row: Accept & Log Load + Copy Counter
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onAcceptLoad,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DieselEmerald,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("load_quote_accept_log_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalShipping,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.load_quote_accept_log),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    OutlinedButton(
                        onClick = onCopyCounter,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            Color.White.copy(alpha = 0.28f),
                        ),
                        modifier = Modifier.testTag("load_quote_copy_counter_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (evaluation.verdict == LoadVerdict.ACCEPT) {
                                "Copy"
                            } else {
                                stringResource(R.string.load_quote_copy_counter)
                            },
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroMetricPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.07f),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFB4BCCA),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LegendDotText(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFCBD5E1),
        )
    }
}

@Composable
private fun LoadOfferInputCard(
    grossRateInput: String,
    onGrossRateChange: (String) -> Unit,
    loadedMilesInput: String,
    onLoadedMilesChange: (String) -> Unit,
    deadheadMilesInput: String,
    onDeadheadMilesChange: (String) -> Unit,
    extraCostsInput: String,
    onExtraCostsChange: (String) -> Unit,
    originStateInput: String,
    onOriginStateChange: (String) -> Unit,
    destStateInput: String,
    onDestStateChange: (String) -> Unit,
    brokerNameInput: String,
    onBrokerNameChange: (String) -> Unit,
    manualTransitDays: Int,
    autoEstimatedDays: Int,
    onAdjustTransitDays: (Int) -> Unit,
    onClearOffer: () -> Unit,
) {
    val hasAnyOfferInput = grossRateInput.isNotBlank() ||
        loadedMilesInput.isNotBlank() ||
        deadheadMilesInput.isNotBlank() ||
        extraCostsInput.isNotBlank() ||
        originStateInput.isNotBlank() ||
        destStateInput.isNotBlank() ||
        brokerNameInput.isNotBlank()

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Route,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Broker Load Offer",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (hasAnyOfferInput) {
                    TextButton(
                        onClick = onClearOffer,
                        modifier = Modifier.testTag("load_quote_clear_offer_button"),
                    ) {
                        Text("Clear")
                    }
                }
            }

            // Primary Row: Gross Rate + Loaded Miles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = grossRateInput,
                    onValueChange = onGrossRateChange,
                    label = { Text("Gross Offer ($)") },
                    prefix = { Text("$") },
                    placeholder = { Text("2450") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("load_quote_gross_input"),
                )
                OutlinedTextField(
                    value = loadedMilesInput,
                    onValueChange = onLoadedMilesChange,
                    label = { Text("Loaded Miles") },
                    placeholder = { Text("780") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("load_quote_loaded_miles_input"),
                )
            }

            // Secondary Row: Deadhead Miles + Tolls/Lumper Extra
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = deadheadMilesInput,
                    onValueChange = onDeadheadMilesChange,
                    label = { Text("Deadhead Mi") },
                    placeholder = { Text("65") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("load_quote_deadhead_input"),
                )
                OutlinedTextField(
                    value = extraCostsInput,
                    onValueChange = onExtraCostsChange,
                    label = { Text("Tolls / Lumper") },
                    prefix = { Text("$") },
                    placeholder = { Text("45") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("load_quote_extra_costs_input"),
                )
            }

            // Lane + Broker Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = originStateInput,
                    onValueChange = onOriginStateChange,
                    label = { Text("From") },
                    placeholder = { Text("TX") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier
                        .weight(0.7f)
                        .testTag("load_quote_origin_input"),
                )
                OutlinedTextField(
                    value = destStateInput,
                    onValueChange = onDestStateChange,
                    label = { Text("To") },
                    placeholder = { Text("OH") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier
                        .weight(0.7f)
                        .testTag("load_quote_dest_input"),
                )
                OutlinedTextField(
                    value = brokerNameInput,
                    onValueChange = onBrokerNameChange,
                    label = { Text("Broker (Opt)") },
                    placeholder = { Text("TQL / CH") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("load_quote_broker_input"),
                )
            }

            // Transit Days Stepper Row (for Profit/Day accuracy)
            val displayDays = if (manualTransitDays > 0) manualTransitDays else autoEstimatedDays
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Est. Transit Days",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (manualTransitDays > 0) "Manual duration" else "Auto (~550 mi/day)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onAdjustTransitDays(-1) },
                        modifier = Modifier.testTag("load_quote_days_minus"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Decrease transit days",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = "$displayDays ${if (displayDays == 1) "day" else "days"}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    IconButton(
                        onClick = { onAdjustTransitDays(1) },
                        modifier = Modifier.testTag("load_quote_days_plus"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Increase transit days",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadCostWaterfallCard(
    eval: LoadEvaluationResult,
    driverSharePercent: Double,
    factoringFeePercent: Double,
    fuelPpg: Double,
    fixedCpm: Double,
    maintCpm: Double,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            .testTag("load_quote_waterfall_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SectionHeader(title = "Load P&L Breakdown")
                Text(
                    text = "${eval.loadedMiles.roundToInt()} loaded + ${eval.deadheadMiles.roundToInt()} DH = ${eval.totalMiles.roundToInt()} total mi",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            WaterfallRow(
                label = "Gross Broker Offer",
                sublabel = "${formatRpm(eval.loadedGrossRpm)}/loaded mi · ${formatRpm(eval.allInGrossRpm)}/all-in mi",
                amountDollars = eval.grossDollars,
                isBold = true,
            )

            if (eval.carrierDeductionDollars > 0.01) {
                WaterfallRow(
                    label = "Carrier / Dispatch Split (${formatPercent(100.0 - driverSharePercent)})",
                    amountDollars = -eval.carrierDeductionDollars,
                    valueColor = CrimsonAlertDark,
                )
            }
            if (eval.factoringFeeDollars > 0.01) {
                WaterfallRow(
                    label = "Factoring Fee (${formatPercent(factoringFeePercent)})",
                    amountDollars = -eval.factoringFeeDollars,
                    valueColor = CrimsonAlertDark,
                )
            }

            if (eval.carrierDeductionDollars > 0.01 || eval.factoringFeeDollars > 0.01) {
                WaterfallRow(
                    label = "Owner-Op Take-Home",
                    sublabel = "${formatRpm(eval.takeHomeAllInRpm)}/total mi",
                    amountDollars = eval.takeHomeDollars,
                    isBold = true,
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            WaterfallRow(
                label = "Est. Diesel Fuel",
                sublabel = "${String.format(Locale.US, "%.1f", eval.estimatedGallons)} gal @ ${formatRpm(fuelPpg)}/gal",
                amountDollars = -eval.fuelCostDollars,
                valueColor = MaterialTheme.colorScheme.onSurface,
            )
            WaterfallRow(
                label = "Fixed Truck Overhead",
                sublabel = "${eval.totalMiles.roundToInt()} mi × ${formatRpm(fixedCpm)}/mi",
                amountDollars = -eval.fixedCostDollars,
                valueColor = MaterialTheme.colorScheme.onSurface,
            )
            WaterfallRow(
                label = "Maintenance & Tire Reserve",
                sublabel = "${eval.totalMiles.roundToInt()} mi × ${formatRpm(maintCpm)}/mi",
                amountDollars = -eval.maintCostDollars,
                valueColor = MaterialTheme.colorScheme.onSurface,
            )
            if (eval.extraCostDollars > 0.01) {
                WaterfallRow(
                    label = "Tolls, Scales & Lumper",
                    amountDollars = -eval.extraCostDollars,
                    valueColor = MaterialTheme.colorScheme.onSurface,
                )
            }

            if (eval.deadheadMiles > 0.0) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = HighwayAmber.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Deadhead impact (${formatPercent(eval.deadheadPercent)} empty)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = formatCurrency((eval.deadheadCostDollars * 100.0).roundToLong()),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = HighwayAmber,
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            WaterfallRow(
                label = "Estimated Net Profit",
                sublabel = "${formatSignedRpm(eval.netProfitPerTotalMile)}/mi · ${formatSignedCurrency((eval.profitPerDayDollars * 100.0).roundToLong())}/day (${eval.transitDays}d)",
                amountDollars = eval.netProfitDollars,
                isBold = true,
                signed = true,
                valueColor = if (eval.netProfitDollars >= 0.0) DieselEmeraldDark else CrimsonAlertDark,
            )

            if (eval.estimatedTaxReserveDollars > 0.0) {
                WaterfallRow(
                    label = "Suggested Tax Set-Aside (25%)",
                    sublabel = "Keep in quarterly IRS reserve",
                    amountDollars = eval.estimatedTaxReserveDollars,
                    valueColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun WaterfallRow(
    label: String,
    amountDollars: Double,
    sublabel: String? = null,
    isBold: Boolean = false,
    signed: Boolean = false,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    val cents = (amountDollars * 100.0).roundToLong()
    val formatted = when {
        signed -> formatSignedCurrency(cents)
        cents < 0L -> "-${formatCurrency(-cents)}"
        else -> formatCurrency(cents)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = if (isBold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
                fontWeight = if (isBold) FontWeight.Bold else FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!sublabel.isNullOrBlank()) {
                Text(
                    text = sublabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = formatted,
            style = (if (isBold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium).copy(
                fontFamily = MonoFontFamily,
                fontWeight = if (isBold) FontWeight.Bold else FontWeight.SemiBold,
            ),
            color = valueColor,
        )
    }
}

@Composable
private fun FleetCostAssumptionsCard(
    profile: CostPerMileProfile,
    hasManualOverride: Boolean,
    mpgInput: String,
    onMpgChange: (String) -> Unit,
    fuelPpgInput: String,
    onFuelPpgChange: (String) -> Unit,
    fixedCpmInput: String,
    onFixedCpmChange: (String) -> Unit,
    maintCpmInput: String,
    onMaintCpmChange: (String) -> Unit,
    effectiveFuelCpm: Double,
    baseBreakEvenCpm: Double,
    driverSharePercent: Double,
    onSelectDriverShare: (Double) -> Unit,
    factoringFeePercent: Double,
    onSelectFactoringFee: (Double) -> Unit,
    targetProfitPerMile: Double,
    onSelectTargetProfit: (Double) -> Unit,
    onResetToLive: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            .testTag("load_quote_assumptions_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = "Fleet Cost Assumptions",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (profile.isLiveSynced) {
                                "Auto-pulled from Truck Ledger (${formatCurrency(profile.monthlyFixedCents)}/mo · ${formatNumber(profile.estimatedMonthlyMiles)} mi/mo)"
                            } else {
                                "Solo owner-op baseline · Edit any value to override"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (hasManualOverride) {
                    TextButton(
                        onClick = onResetToLive,
                        modifier = Modifier.testTag("load_quote_reset_live_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.load_quote_reset_live))
                    }
                }
            }

            // Fuel MPG + Diesel $/Gal
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = mpgInput,
                    onValueChange = onMpgChange,
                    label = { Text("Truck MPG") },
                    supportingText = {
                        Text(if (profile.hasLiveFuelData) "Live avg" else "Default 6.5")
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("load_quote_mpg_input"),
                )
                OutlinedTextField(
                    value = fuelPpgInput,
                    onValueChange = onFuelPpgChange,
                    label = { Text("Diesel $/Gal") },
                    prefix = { Text("$") },
                    supportingText = {
                        Text("Fuel ${formatRpm(effectiveFuelCpm)}/mi")
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("load_quote_ppg_input"),
                )
            }

            // Fixed CPM + Maint/Tire Reserve CPM
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = fixedCpmInput,
                    onValueChange = onFixedCpmChange,
                    label = { Text("Fixed $/Mi") },
                    prefix = { Text("$") },
                    supportingText = {
                        Text(if (profile.hasLiveFixedData) "From bills/notes" else "Default $0.34")
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("load_quote_fixed_cpm_input"),
                )
                OutlinedTextField(
                    value = maintCpmInput,
                    onValueChange = onMaintCpmChange,
                    label = { Text("PM & Tires $/Mi") },
                    prefix = { Text("$") },
                    supportingText = {
                        Text(if (profile.hasLiveMaintData) "From repairs" else "Default $0.22")
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("load_quote_maint_cpm_input"),
                )
            }

            // Target Profit / Mile Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Target Net Profit / Mile (Accept Threshold)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TARGET_PROFIT_PRESETS.forEach { preset ->
                        val selected = kotlin.math.abs(targetProfitPerMile - preset) < 0.01
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectTargetProfit(preset) },
                            label = { Text("+${formatRpm(preset)}/mi") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DieselEmerald.copy(alpha = 0.16f),
                                selectedLabelColor = DieselEmeraldDark,
                            ),
                            modifier = Modifier.testTag("load_quote_target_${(preset * 100).roundToInt()}"),
                        )
                    }
                }
            }

            // Owner-Op Split % & Factoring Fee %
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Your Revenue Split %",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DRIVER_SPLIT_PRESETS.forEach { split ->
                        val selected = kotlin.math.abs(driverSharePercent - split) < 0.1
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectDriverShare(split) },
                            label = { Text("${split.roundToInt()}%") },
                            modifier = Modifier.testTag("load_quote_split_${split.roundToInt()}"),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Factoring Fee",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FACTORING_PRESETS.forEach { fee ->
                        val selected = kotlin.math.abs(factoringFeePercent - fee) < 0.1
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectFactoringFee(fee) },
                            label = { Text(if (fee == 0.0) "None (0%)" else "${fee.roundToInt()}%") },
                            modifier = Modifier.testTag("load_quote_factoring_${fee.roundToInt()}"),
                        )
                    }
                }
            }

            // Combined CPM footer summary
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalGasStation,
                            contentDescription = null,
                            tint = HighwayAmber,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Active Break-Even CPM",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    Text(
                        text = "${formatRpm(baseBreakEvenCpm)}/mi",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

private fun sanitizeDecimalInput(input: String, allowDecimal: Boolean = true): String {
    val sb = StringBuilder()
    var seenDot = false
    for (ch in input) {
        if (ch.isDigit()) {
            sb.append(ch)
        } else if (allowDecimal && ch == '.' && !seenDot) {
            seenDot = true
            sb.append(ch)
        }
    }
    return sb.toString()
}

private fun formatRpm(value: Double): String =
    String.format(Locale.US, "$%.2f", value)

private fun formatSignedRpm(value: Double): String =
    if (value >= 0.0) {
        String.format(Locale.US, "+$%.2f", value)
    } else {
        String.format(Locale.US, "-$%.2f", kotlin.math.abs(value))
    }

private fun formatSignedMarginPercent(value: Double): String {
    if (value.isNaN() || value.isInfinite()) return "0%"
    val clamped = value.coerceIn(-999.9, 100.0)
    val absVal = kotlin.math.abs(clamped)
    val sign = if (clamped < -0.049) "-" else ""
    val roundedInt = kotlin.math.round(absVal)
    return if (kotlin.math.abs(absVal - roundedInt) < 0.05) {
        "$sign${roundedInt.toInt()}%"
    } else {
        String.format(Locale.US, "%s%.1f%%", sign, absVal)
    }
}
