package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import android.graphics.Bitmap
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AttachedDocument
import com.example.ai.ParsedEarningDraft
import com.example.data.ActiveTripEngine
import com.example.data.ActiveTripLiveSummary
import com.example.data.ActiveTripState
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.IftaJurisdictionValidator
import com.example.data.IftaRateCatalog
import com.example.data.StateCrossingResult
import com.example.data.Truck
import com.example.data.formatCurrency
import com.example.data.formatNumber
import com.example.data.formatSignedCurrency
import com.example.data.parseDollarsToCents
import com.example.ui.components.TactilePrimaryButton
import com.example.ui.earnings.EarningsScanAutoEntryCard
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.AsphaltElevated
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DieselEmeraldDark
import com.example.ui.theme.HighwayAmberBright
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.EarningParseState
import java.util.Locale
import kotlin.math.roundToLong

enum class ActiveTripSheetTab(val label: String) {
    IFTA_STATES("IFTA States"),
    COSTS("Fuel & Costs"),
    FINISH("Finish & Settle"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveTripSheet(
    trip: ActiveTripState,
    summary: ActiveTripLiveSummary,
    trucks: List<Truck>,
    initialTruckId: String?,
    defaultDriverSplitPercent: Double,
    initialTab: ActiveTripSheetTab = ActiveTripSheetTab.IFTA_STATES,
    isSaving: Boolean,
    earningParseState: EarningParseState = EarningParseState.Idle,
    prefillDraft: ParsedEarningDraft? = null,
    onConsumePrefillDraft: () -> Unit = {},
    onScanRateConBitmap: (Bitmap) -> Unit = {},
    onScanRateConDocument: (AttachedDocument) -> Unit = {},
    onQuickParseRateConNote: (String) -> Unit = {},
    onConsumeRateConParseState: () -> Unit = {},
    onOpenIftaCalculator: (() -> Unit)? = null,
    onStartTrip: (ActiveTripState) -> Unit,
    onUpdateTrip: (ActiveTripState) -> Unit,
    onLogFuelForTrip: (truckId: String?, currentStateCode: String?) -> Unit,
    onLogTripExpense: (truckId: String?) -> Unit,
    onFinishAndSettleTrip: (
        trip: ActiveTripState,
        summary: ActiveTripLiveSummary,
        logEarning: Boolean,
        syncIftaMiles: Boolean,
        updateTruckOdometer: Boolean,
    ) -> Unit,
    onDiscardTrip: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        if (!trip.isActive) {
            StartActiveTripContent(
                trucks = trucks,
                initialTruckId = initialTruckId,
                defaultDriverSplitPercent = defaultDriverSplitPercent,
                earningParseState = earningParseState,
                prefillDraft = prefillDraft,
                onConsumePrefillDraft = onConsumePrefillDraft,
                onScanRateConBitmap = onScanRateConBitmap,
                onScanRateConDocument = onScanRateConDocument,
                onQuickParseRateConNote = onQuickParseRateConNote,
                onConsumeRateConParseState = onConsumeRateConParseState,
                onStartTrip = onStartTrip,
                onDismiss = onDismiss,
            )
        } else {
            ManageActiveTripContent(
                trip = trip,
                summary = summary,
                trucks = trucks,
                initialTab = initialTab,
                isSaving = isSaving,
                onUpdateTrip = onUpdateTrip,
                onLogFuelForTrip = onLogFuelForTrip,
                onLogTripExpense = onLogTripExpense,
                onOpenIftaCalculator = onOpenIftaCalculator,
                onFinishAndSettleTrip = onFinishAndSettleTrip,
                onDiscardTrip = onDiscardTrip,
                onDismiss = onDismiss,
            )
        }
    }
}

@Composable
private fun StartActiveTripContent(
    trucks: List<Truck>,
    initialTruckId: String?,
    defaultDriverSplitPercent: Double,
    earningParseState: EarningParseState,
    prefillDraft: ParsedEarningDraft?,
    onConsumePrefillDraft: () -> Unit,
    onScanRateConBitmap: (Bitmap) -> Unit,
    onScanRateConDocument: (AttachedDocument) -> Unit,
    onQuickParseRateConNote: (String) -> Unit,
    onConsumeRateConParseState: () -> Unit,
    onStartTrip: (ActiveTripState) -> Unit,
    onDismiss: () -> Unit,
) {
    val activeTrucks = remember(trucks) { trucks.filter { !it.archived } }
    val initialTruck = remember(activeTrucks, initialTruckId) {
        activeTrucks.firstOrNull { it.id == initialTruckId } ?: activeTrucks.firstOrNull()
    }

    var selectedTruckId by remember { mutableStateOf(initialTruck?.id) }
    var originState by remember { mutableStateOf("") }
    var destinationState by remember { mutableStateOf("") }
    var grossRateText by remember { mutableStateOf("") }
    var driverSplitText by remember {
        mutableStateOf(
            if (defaultDriverSplitPercent % 1.0 == 0.0) {
                defaultDriverSplitPercent.toInt().toString()
            } else {
                String.format(Locale.US, "%.1f", defaultDriverSplitPercent)
            },
        )
    }
    var startOdoText by remember {
        mutableStateOf(initialTruck?.odometerMiles?.takeIf { it > 0L }?.toString().orEmpty())
    }
    var deadheadText by remember { mutableStateOf("") }
    var brokerName by remember { mutableStateOf("") }
    var loadNumber by remember { mutableStateOf("") }
    var loadTitle by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }
    var rateConParsedSummary by remember { mutableStateOf<String?>(null) }

    fun applyRateConDraft(draft: ParsedEarningDraft) {
        draft.originState?.let { raw ->
            IftaJurisdictionValidator.normalizeValidOrNull(raw)?.let { originState = it }
        }
        draft.destinationState?.let { raw ->
            IftaJurisdictionValidator.normalizeValidOrNull(raw)?.let { destinationState = it }
        }
        val parsedAmountCents = draft.amountCents?.takeIf { it > 0L }
        if (parsedAmountCents != null) {
            grossRateText = String.format(Locale.US, "%.2f", parsedAmountCents / 100.0)
        }
        draft.driverSharePercent?.takeIf { it in 1.0..100.0 }?.let { pct ->
            driverSplitText = if (pct % 1.0 == 0.0) {
                pct.toInt().toString()
            } else {
                String.format(Locale.US, "%.1f", pct)
            }
        }
        draft.brokerOrClient?.takeIf { it.isNotBlank() }?.let { broker ->
            brokerName = broker.take(64)
        }
        draft.loadNumber?.takeIf { it.isNotBlank() }?.let { loadNum ->
            loadNumber = loadNum.take(28)
        }
        if (draft.title.isNotBlank()) {
            loadTitle = draft.title.take(80)
        }
        validationError = null
        val summaryParts = buildList {
            if (originState.isNotBlank() && destinationState.isNotBlank()) {
                add("$originState → $destinationState")
            }
            if (parsedAmountCents != null) {
                add(formatCurrency(parsedAmountCents))
            }
            if (brokerName.isNotBlank()) {
                add(brokerName)
            }
        }
        rateConParsedSummary = if (summaryParts.isNotEmpty()) {
            "Rate Con loaded: ${summaryParts.joinToString(" · ")}"
        } else {
            "Rate Con details auto-filled below"
        }
    }

    LaunchedEffect(prefillDraft) {
        if (prefillDraft != null) {
            applyRateConDraft(prefillDraft)
            onConsumePrefillDraft()
        }
    }

    LaunchedEffect(earningParseState) {
        val success = earningParseState as? EarningParseState.Success ?: return@LaunchedEffect
        applyRateConDraft(success.draft)
        onConsumeRateConParseState()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Route,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Column {
                    Text(
                        text = "Start Active Trip",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Scan a Rate Con or enter load details to begin",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("active_trip_close_button"),
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close Active Trip sheet")
            }
        }

        // 1-Tap Rate Con OCR -> Auto-Fill Active Trip Strip
        EarningsScanAutoEntryCard(
            earningParseState = earningParseState,
            onScanBitmap = onScanRateConBitmap,
            onScanDocument = onScanRateConDocument,
            onQuickParseNote = onQuickParseRateConNote,
            onClearError = onConsumeRateConParseState,
            compact = true,
            testTagPrefix = "active_trip_rate_con",
        )

        rateConParsedSummary?.let { notice ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = DieselEmeraldDark.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, DieselEmeraldDark.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("active_trip_rate_con_parsed_banner"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = DieselEmeraldDark,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = notice,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { rateConParsedSummary = null }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss Rate Con notice",
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        if (activeTrucks.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Assigned Rig",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    activeTrucks.forEach { truck ->
                        val selected = selectedTruckId == truck.id
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedTruckId = truck.id
                                if (truck.odometerMiles > 0L) {
                                    startOdoText = truck.odometerMiles.toString()
                                }
                            },
                            label = { Text(truck.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag("active_trip_truck_${truck.id}"),
                        )
                    }
                }
            }
        }

        // Route States: Origin -> Destination
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = originState,
                onValueChange = { raw ->
                    originState = raw.filter { it.isLetter() }.uppercase(Locale.US).take(2)
                    validationError = null
                },
                label = { Text("Origin State") },
                placeholder = { Text("TX") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier
                    .weight(1f)
                    .testTag("active_trip_origin_state_input"),
            )
            OutlinedTextField(
                value = destinationState,
                onValueChange = { raw ->
                    destinationState = raw.filter { it.isLetter() }.uppercase(Locale.US).take(2)
                    validationError = null
                },
                label = { Text("Dest State") },
                placeholder = { Text("GA") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier
                    .weight(1f)
                    .testTag("active_trip_dest_state_input"),
            )
        }

        // Load Rate ($) + Driver %
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = grossRateText,
                onValueChange = { raw ->
                    grossRateText = filterTripDecimalInput(raw, maxDecimals = 2)
                    validationError = null
                },
                label = { Text("Load Rate ($)") },
                placeholder = { Text("2850.00") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .weight(1.3f)
                    .testTag("active_trip_gross_rate_input"),
            )
            OutlinedTextField(
                value = driverSplitText,
                onValueChange = { raw ->
                    driverSplitText = filterTripDecimalInput(raw, maxDecimals = 1)
                    validationError = null
                },
                label = { Text("Driver %") },
                placeholder = { Text("80") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .weight(0.8f)
                    .testTag("active_trip_driver_split_input"),
            )
        }

        // Starting Odometer + Deadhead Miles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = startOdoText,
                onValueChange = { raw ->
                    startOdoText = raw.filter { it.isDigit() }.take(7)
                },
                label = { Text("Start Odometer") },
                placeholder = { Text("412500") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .weight(1.2f)
                    .testTag("active_trip_start_odo_input"),
            )
            OutlinedTextField(
                value = deadheadText,
                onValueChange = { raw ->
                    deadheadText = raw.filter { it.isDigit() }.take(4)
                },
                label = { Text("Deadhead mi") },
                placeholder = { Text("0") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .weight(0.9f)
                    .testTag("active_trip_deadhead_input"),
            )
        }

        // Broker + Load #
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = brokerName,
                onValueChange = { brokerName = it.take(64) },
                label = { Text("Broker / Shipper") },
                placeholder = { Text("TQL, CH Robinson") },
                singleLine = true,
                modifier = Modifier
                    .weight(1.2f)
                    .testTag("active_trip_broker_input"),
            )
            OutlinedTextField(
                value = loadNumber,
                onValueChange = { loadNumber = it.take(28) },
                label = { Text("Load #") },
                placeholder = { Text("LD-4821") },
                singleLine = true,
                modifier = Modifier
                    .weight(0.9f)
                    .testTag("active_trip_load_number_input"),
            )
        }

        OutlinedTextField(
            value = loadTitle,
            onValueChange = { loadTitle = it.take(80) },
            label = { Text("Route / Load Label (optional)") },
            placeholder = { Text("Dallas TX to Atlanta GA") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("active_trip_title_input"),
        )

        validationError?.let { err ->
            Text(
                text = err,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("active_trip_validation_error"),
            )
        }

        TactilePrimaryButton(
            text = "Start Active Trip",
            onClick = {
                if (originState.isNotBlank() && !IftaJurisdictionValidator.isValid(originState)) {
                    validationError = "Origin state must be a valid 2-letter IFTA code (e.g., TX)."
                    return@TactilePrimaryButton
                }
                if (destinationState.isNotBlank() && !IftaJurisdictionValidator.isValid(destinationState)) {
                    validationError = "Destination state must be a valid 2-letter IFTA code (e.g., GA)."
                    return@TactilePrimaryButton
                }
                val rateCents = parseDollarsToCents(grossRateText) ?: 0L
                val splitPct = (driverSplitText.toDoubleOrNull() ?: defaultDriverSplitPercent).coerceIn(1.0, 100.0)
                val startOdo = startOdoText.toLongOrNull()?.takeIf { it > 0L }
                val deadhead = deadheadText.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
                val truck = activeTrucks.firstOrNull { it.id == selectedTruckId }

                val created = ActiveTripEngine.startTrip(
                    truckId = truck?.id,
                    truckName = truck?.name.orEmpty(),
                    loadTitle = loadTitle,
                    brokerName = brokerName,
                    loadNumber = loadNumber,
                    originState = originState,
                    destinationState = destinationState,
                    grossRateCents = rateCents,
                    driverSharePercent = splitPct,
                    deadheadMiles = deadhead,
                    startOdometerMiles = startOdo,
                )
                onStartTrip(created)
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("active_trip_confirm_start_button"),
        )

        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun ManageActiveTripContent(
    trip: ActiveTripState,
    summary: ActiveTripLiveSummary,
    trucks: List<Truck>,
    initialTab: ActiveTripSheetTab,
    isSaving: Boolean,
    onUpdateTrip: (ActiveTripState) -> Unit,
    onLogFuelForTrip: (truckId: String?, currentStateCode: String?) -> Unit,
    onLogTripExpense: (truckId: String?) -> Unit,
    onOpenIftaCalculator: (() -> Unit)? = null,
    onFinishAndSettleTrip: (
        trip: ActiveTripState,
        summary: ActiveTripLiveSummary,
        logEarning: Boolean,
        syncIftaMiles: Boolean,
        updateTruckOdometer: Boolean,
    ) -> Unit,
    onDiscardTrip: () -> Unit,
    onDismiss: () -> Unit,
) {
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }

    // State Crossing inputs
    val hasOdometerBaseline = (trip.currentOdometerMiles ?: trip.startOdometerMiles) != null
    var useOdometerMode by remember(hasOdometerBaseline) { mutableStateOf(hasOdometerBaseline) }
    var stateCodeInput by remember(trip.effectiveCurrentState) {
        mutableStateOf(trip.effectiveCurrentState)
    }
    var nextStateInput by remember { mutableStateOf("") }
    var milesOrOdoInput by remember { mutableStateOf("") }
    var stateCrossingError by remember { mutableStateOf<String?>(null) }

    // Finish & Settle options
    val assignedTruck = remember(trucks, trip.truckId) {
        trucks.firstOrNull { it.id == trip.truckId }
    }
    val canUpdateTruckOdo = assignedTruck != null &&
        trip.currentOdometerMiles != null &&
        trip.currentOdometerMiles > assignedTruck.odometerMiles
    var logEarningChecked by remember(trip.grossRateCents) { mutableStateOf(trip.grossRateCents > 0L) }
    var syncIftaChecked by remember(trip.stateLegs.size) { mutableStateOf(trip.stateLegs.isNotEmpty()) }
    var updateOdoChecked by remember(canUpdateTruckOdo) { mutableStateOf(canUpdateTruckOdo) }
    var confirmDiscard by remember { mutableStateOf(false) }

    val profitColor = if (summary.netTripProfitCents >= 0L) DieselEmeraldDark else CrimsonAlert

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Sheet Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Active Trip · ${trip.routeBadge}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = listOfNotNull(
                        trip.displayTitle.takeIf { it != trip.routeBadge },
                        trip.truckName.takeIf { it.isNotBlank() },
                    ).joinToString(" · ").ifBlank { "Live load, fuel & IFTA mileage tracker" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("active_trip_manage_close_button"),
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close Active Trip sheet")
            }
        }

        // Compact Live Trip P&L Summary Banner
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = AsphaltDeep,
            border = BorderStroke(1.dp, profitColor.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "LIVE NET PROFIT",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        letterSpacing = 0.6.sp,
                        color = Color(0xFF94A3B8),
                    )
                    Text(
                        text = formatSignedCurrency(summary.netTripProfitCents),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = MonoFontFamily,
                            fontFeatureSettings = "tnum",
                        ),
                        fontWeight = FontWeight.Bold,
                        color = profitColor,
                        modifier = Modifier.testTag("active_trip_sheet_net_profit"),
                    )
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Pay ${formatCurrency(summary.driverTakeHomeCents)} · Costs ${formatCurrency(summary.totalTripCostsCents)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = MonoFontFamily,
                            fontFeatureSettings = "tnum",
                        ),
                        color = Color(0xFFE2E8F0),
                    )
                    val milesLabel = "${formatNumber(summary.loggedStateMiles.roundToLong())} IFTA mi"
                    val mpgLabel = summary.estimatedTripMpg?.let { String.format(Locale.US, " · %.1f mpg", it) }.orEmpty()
                    Text(
                        text = "$milesLabel$mpgLabel",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = MonoFontFamily,
                            fontFeatureSettings = "tnum",
                        ),
                        color = HighwayAmberBright,
                    )
                }
            }
        }

        // Segmented Sheet Tabs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ActiveTripSheetTab.entries.forEach { tab ->
                val selected = activeTab == tab
                FilterChip(
                    selected = selected,
                    onClick = { activeTab = tab },
                    label = {
                        Text(
                            text = tab.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("active_trip_tab_${tab.name.lowercase(Locale.US)}"),
                )
            }
        }

        when (activeTab) {
            ActiveTripSheetTab.IFTA_STATES -> {
                // State-Line Crossing & IFTA Mile Logger
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Log State-Line Crossing",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            val baselineOdo = trip.currentOdometerMiles ?: trip.startOdometerMiles
                            if (baselineOdo != null) {
                                Text(
                                    text = "Last Odo: ${formatNumber(baselineOdo)}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = MonoFontFamily,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }

                        // Mode toggle: Miles Driven vs Current Odometer
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = !useOdometerMode,
                                onClick = {
                                    useOdometerMode = false
                                    milesOrOdoInput = ""
                                    stateCrossingError = null
                                },
                                label = { Text("Miles Driven") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("active_trip_mode_miles"),
                            )
                            FilterChip(
                                selected = useOdometerMode,
                                onClick = {
                                    useOdometerMode = true
                                    milesOrOdoInput = ""
                                    stateCrossingError = null
                                },
                                label = { Text("Current Odometer") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("active_trip_mode_odometer"),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = stateCodeInput,
                                onValueChange = { raw ->
                                    stateCodeInput = raw.filter { it.isLetter() }.uppercase(Locale.US).take(2)
                                    stateCrossingError = null
                                },
                                label = { Text("State Driven") },
                                placeholder = { Text("TX") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("active_trip_state_code_input"),
                            )
                            OutlinedTextField(
                                value = nextStateInput,
                                onValueChange = { raw ->
                                    nextStateInput = raw.filter { it.isLetter() }.uppercase(Locale.US).take(2)
                                    stateCrossingError = null
                                },
                                label = { Text("Entering (opt)") },
                                placeholder = { Text("LA") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("active_trip_next_state_input"),
                            )
                        }

                        val validStateInfo = IftaJurisdictionValidator.normalizeValidOrNull(stateCodeInput)?.let { code ->
                            val rate = IftaRateCatalog.defaultRate(code)
                            val name = IftaRateCatalog.stateName(code)
                            "$code ($name) · IFTA diesel tax ${String.format(Locale.US, "$%.3f/gal", rate)}"
                        }
                        if (validStateInfo != null) {
                            Text(
                                text = validStateInfo,
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        OutlinedTextField(
                            value = milesOrOdoInput,
                            onValueChange = { raw ->
                                milesOrOdoInput = if (useOdometerMode) {
                                    raw.filter { it.isDigit() }.take(7)
                                } else {
                                    filterTripDecimalInput(raw, maxDecimals = 1)
                                }
                                stateCrossingError = null
                            },
                            label = {
                                Text(if (useOdometerMode) "Current Odometer Reading" else "Miles Driven in State")
                            },
                            placeholder = {
                                Text(if (useOdometerMode) "412714" else "214")
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (useOdometerMode) KeyboardType.Number else KeyboardType.Decimal,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("active_trip_miles_or_odo_input"),
                        )

                        stateCrossingError?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.testTag("active_trip_state_error"),
                            )
                        }

                        Button(
                            onClick = {
                                val result = ActiveTripEngine.logStateCrossing(
                                    trip = trip,
                                    stateCodeRaw = stateCodeInput,
                                    nextStateCodeRaw = nextStateInput.takeIf { it.isNotBlank() },
                                    odometerReading = if (useOdometerMode) milesOrOdoInput.toLongOrNull() else null,
                                    manualMiles = if (!useOdometerMode) milesOrOdoInput.toDoubleOrNull() else null,
                                )
                                when (result) {
                                    is StateCrossingResult.Error -> stateCrossingError = result.message
                                    is StateCrossingResult.Success -> {
                                        stateCrossingError = null
                                        onUpdateTrip(result.updatedTrip)
                                        stateCodeInput = result.updatedTrip.effectiveCurrentState
                                        nextStateInput = ""
                                        milesOrOdoInput = ""
                                    }
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("active_trip_log_state_button"),
                        ) {
                            Icon(Icons.Rounded.AddLocationAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Log State Miles", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Logged State Legs List
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Logged IFTA State Segments (${trip.stateLegs.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    if (trip.stateLegs.isEmpty()) {
                        Text(
                            text = "No state crossings logged yet. Log each state line as you roll — miles sync straight into your quarterly IFTA Calculator when you finish.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        trip.stateLegs.forEach { leg ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${leg.normalizedCode} · ${IftaRateCatalog.stateName(leg.normalizedCode)}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        val odoRange = if (leg.startOdometerMiles != null && leg.endOdometerMiles != null) {
                                            "Odo ${formatNumber(leg.startOdometerMiles)} → ${formatNumber(leg.endOdometerMiles)}"
                                        } else {
                                            "Manual mileage entry"
                                        }
                                        Text(
                                            text = odoRange,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Text(
                                        text = "${formatNumber(leg.miles.roundToLong())} mi",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = MonoFontFamily,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    IconButton(
                                        onClick = { onUpdateTrip(ActiveTripEngine.removeStateLeg(trip, leg.id)) },
                                        modifier = Modifier.testTag("active_trip_remove_leg_${leg.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Remove ${leg.normalizedCode} segment",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (onOpenIftaCalculator != null) {
                        OutlinedButton(
                            onClick = onOpenIftaCalculator,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("active_trip_open_ifta_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Map,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Open Quarterly IFTA Calculator", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            ActiveTripSheetTab.COSTS -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { onLogFuelForTrip(trip.truckId, trip.effectiveCurrentState.takeIf { it.isNotBlank() }) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("active_trip_sheet_fuel_button"),
                    ) {
                        Icon(Icons.Rounded.LocalGasStation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Fuel OCR", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onLogTripExpense(trip.truckId) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("active_trip_sheet_expense_button"),
                    ) {
                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Toll / Cost", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }

                if (summary.linkedExpenses.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "No fuel stops or trip expenses logged since this trip started. Any fuel, toll, lumper, or repair logged for this rig automatically links here and updates live trip profit.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        summary.linkedExpenses.forEach { expense ->
                            LinkedTripExpenseRow(expense = expense)
                        }
                    }
                }
            }

            ActiveTripSheetTab.FINISH -> {
                // Closeout checklist + Settlement button
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "1-Tap Trip Closeout",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        CloseoutToggleRow(
                            title = "Log load to Earnings",
                            subtitle = if (trip.grossRateCents > 0L) {
                                "${formatCurrency(trip.grossRateCents)} gross (${trip.driverSharePercent.roundToLong()}% split → ${formatCurrency(summary.driverTakeHomeCents)})"
                            } else {
                                "No load rate entered for this trip"
                            },
                            checked = logEarningChecked && trip.grossRateCents > 0L,
                            enabled = trip.grossRateCents > 0L,
                            onCheckedChange = { logEarningChecked = it },
                        )
                        CloseoutToggleRow(
                            title = "Sync state miles to IFTA Calculator",
                            subtitle = if (summary.stateTotals.isNotEmpty()) {
                                "Adds " + summary.stateTotals.joinToString(", ") { (st, mi) ->
                                    "$st ${mi.roundToLong()} mi"
                                }
                            } else {
                                "No state crossings logged on this trip"
                            },
                            checked = syncIftaChecked && summary.stateTotals.isNotEmpty(),
                            enabled = summary.stateTotals.isNotEmpty(),
                            onCheckedChange = { syncIftaChecked = it },
                        )
                        if (canUpdateTruckOdo && assignedTruck != null && trip.currentOdometerMiles != null) {
                            CloseoutToggleRow(
                                title = "Update ${assignedTruck.name} odometer",
                                subtitle = "${formatNumber(assignedTruck.odometerMiles)} → ${formatNumber(trip.currentOdometerMiles)} mi",
                                checked = updateOdoChecked,
                                enabled = true,
                                onCheckedChange = { updateOdoChecked = it },
                            )
                        }
                    }
                }

                TactilePrimaryButton(
                    text = if (isSaving) "Settling Trip…" else "Finish & Settle Trip",
                    enabled = !isSaving,
                    onClick = {
                        onFinishAndSettleTrip(
                            trip,
                            summary,
                            logEarningChecked && trip.grossRateCents > 0L,
                            syncIftaChecked && summary.stateTotals.isNotEmpty(),
                            updateOdoChecked && canUpdateTruckOdo,
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("active_trip_finish_settle_button"),
                )

                if (onOpenIftaCalculator != null) {
                    OutlinedButton(
                        onClick = onOpenIftaCalculator,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("active_trip_finish_open_ifta_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Map,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Review IFTA Tax Balance", fontWeight = FontWeight.SemiBold)
                    }
                }

                if (!confirmDiscard) {
                    OutlinedButton(
                        onClick = { confirmDiscard = true },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("active_trip_discard_button"),
                    ) {
                        Text(
                            text = "Discard Active Trip",
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Clear trip without settling?",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = { confirmDiscard = false }) {
                                    Text("Keep")
                                }
                                Button(
                                    onClick = onDiscardTrip,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.error,
                                        contentColor = MaterialTheme.colorScheme.onError,
                                    ),
                                    modifier = Modifier.testTag("active_trip_confirm_discard_button"),
                                ) {
                                    Text("Discard")
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun LinkedTripExpenseRow(expense: Expense) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = expense.title.ifBlank { expense.categoryEnum.label },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val detail = buildList {
                    add(expense.categoryEnum.label)
                    if (expense.categoryEnum == ExpenseCategory.FUEL && (expense.gallons ?: 0.0) > 0.0) {
                        add(String.format(Locale.US, "%.1f gal", expense.gallons))
                    }
                    expense.stateCode?.takeIf { it.isNotBlank() }?.let { add(it) }
                }.joinToString(" · ")
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = formatCurrency(expense.amountCents),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontFeatureSettings = "tnum",
                ),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun CloseoutToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(enabled = enabled) { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
        )
    }
}

private fun filterTripDecimalInput(raw: String, maxDecimals: Int): String {
    val sb = StringBuilder()
    var seenDot = false
    var decimals = 0
    for (ch in raw) {
        when {
            ch.isDigit() -> {
                if (seenDot) {
                    if (decimals < maxDecimals) {
                        sb.append(ch)
                        decimals++
                    }
                } else {
                    sb.append(ch)
                }
            }
            ch == '.' && !seenDot && maxDecimals > 0 -> {
                seenDot = true
                sb.append(ch)
            }
        }
    }
    return sb.toString().take(10)
}
