package com.example.ui.sheets

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.AttachedDocument
import com.example.ai.ParsedEarningDraft
import com.example.data.Earning
import com.example.data.EarningCategory
import com.example.data.FLEET_GENERAL_TRUCK_ID
import com.example.data.FLEET_GENERAL_TRUCK_NAME
import com.example.data.SettlementStatus
import com.example.data.Truck
import com.example.data.formatCurrency
import com.example.data.formatDateShort
import com.example.data.formatDollarsInput
import com.example.data.formatPercent
import com.example.data.parseDollarsToCents
import com.example.ui.components.TactilePrimaryButton
import com.example.ui.earnings.EarningsScanAutoEntryCard
import com.example.ui.theme.DieselEmerald
import com.example.ui.theme.HighwayAmber
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.EarningParseState
import java.util.Locale
import kotlin.math.roundToLong

private val DRIVER_SHARE_PRESETS = listOf(25.0, 30.0, 35.0, 75.0, 80.0, 85.0, 88.0, 100.0)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EarningFormSheet(
    existingEarning: Earning?,
    initialCategory: EarningCategory,
    initialTruckId: String?,
    trucks: List<Truck>,
    isSaving: Boolean,
    defaultDriverSplitPercent: Double = 80.0,
    prefillDraft: ParsedEarningDraft? = null,
    onConsumePrefill: () -> Unit = {},
    earningParseState: EarningParseState = EarningParseState.Idle,
    onScanEarningBitmap: (Bitmap) -> Unit = {},
    onScanEarningDocument: (AttachedDocument) -> Unit = {},
    onQuickParseEarningNote: (String) -> Unit = {},
    onConsumeParseState: () -> Unit = {},
    onDismiss: () -> Unit,
    onSave: (Earning, Boolean) -> Unit,
    onDelete: (String) -> Unit,
) {
    val isEdit = existingEarning != null
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val activeTrucks = remember(trucks) { trucks.filter { !it.archived } }
    val defaultTruck = remember(existingEarning, initialTruckId, activeTrucks) {
        when {
            existingEarning != null -> activeTrucks.firstOrNull { it.id == existingEarning.truckId }
            initialTruckId != null -> activeTrucks.firstOrNull { it.id == initialTruckId }
            activeTrucks.size == 1 -> activeTrucks.first()
            else -> null
        }
    }

    var selectedCategory by remember {
        mutableStateOf(existingEarning?.categoryEnum ?: initialCategory)
    }
    var selectedTruckId by remember {
        mutableStateOf(
            existingEarning?.truckId
                ?: defaultTruck?.id
                ?: FLEET_GENERAL_TRUCK_ID
        )
    }
    var selectedTruckName by remember {
        mutableStateOf(
            existingEarning?.truckName
                ?: defaultTruck?.name
                ?: FLEET_GENERAL_TRUCK_NAME
        )
    }
    var title by remember { mutableStateOf(existingEarning?.title.orEmpty()) }
    var amountText by remember {
        mutableStateOf(existingEarning?.let { formatDollarsInput(it.amountCents) }.orEmpty())
    }
    var driverShareText by remember {
        val initialPct = existingEarning?.clampedDriverPercent ?: defaultDriverSplitPercent.coerceIn(10.0, 100.0)
        val formatted = if (kotlin.math.abs(initialPct - initialPct.roundToLong().toDouble()) < 0.05) {
            initialPct.roundToLong().toString()
        } else {
            String.format(Locale.US, "%.1f", initialPct)
        }
        mutableStateOf(formatted)
    }
    var earningDateMillis by remember {
        mutableLongStateOf(existingEarning?.earningDateMillis ?: System.currentTimeMillis())
    }
    var brokerOrClient by remember { mutableStateOf(existingEarning?.brokerOrClient.orEmpty()) }
    var loadNumber by remember { mutableStateOf(existingEarning?.loadNumber.orEmpty()) }
    var originState by remember { mutableStateOf(existingEarning?.originState.orEmpty()) }
    var destinationState by remember { mutableStateOf(existingEarning?.destinationState.orEmpty()) }
    var loadedMilesText by remember {
        mutableStateOf(existingEarning?.loadedMiles?.takeIf { it > 0L }?.toString().orEmpty())
    }
    var status by remember {
        mutableStateOf(existingEarning?.statusEnum ?: SettlementStatus.PAID)
    }
    var notes by remember { mutableStateOf(existingEarning?.notes.orEmpty()) }

    var validationError by remember { mutableStateOf<String?>(null) }
    var aiAutoFillNotice by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val autoFilledNoticeText = stringResource(R.string.earning_scan_autofilled_notice)

    fun applyDraftToForm(draft: ParsedEarningDraft) {
        selectedCategory = draft.category
        if (draft.title.isNotBlank()) title = draft.title
        draft.amountCents?.let { amountText = formatDollarsInput(it) }
        draft.brokerOrClient?.let { brokerOrClient = it }
        draft.loadNumber?.let { loadNumber = it }
        draft.originState?.let { originState = it }
        draft.destinationState?.let { destinationState = it }
        draft.loadedMiles?.let { loadedMilesText = it.toString() }
        draft.driverSharePercent?.let { pct ->
            driverShareText = if (kotlin.math.abs(pct - pct.roundToLong().toDouble()) < 0.05) {
                pct.roundToLong().toString()
            } else {
                String.format(Locale.US, "%.1f", pct)
            }
        }
        draft.status?.let { status = it }
        draft.notes?.let { notes = it }
        validationError = null
        aiAutoFillNotice = autoFilledNoticeText
    }

    LaunchedEffect(prefillDraft) {
        if (prefillDraft != null && !isEdit) {
            applyDraftToForm(prefillDraft)
            onConsumePrefill()
        }
    }

    LaunchedEffect(earningParseState) {
        val parsed = earningParseState as? EarningParseState.Success ?: return@LaunchedEffect
        applyDraftToForm(parsed.draft)
        onConsumeParseState()
    }

    val parsedCents = parseDollarsToCents(amountText)
    val parsedDriverPct = driverShareText.trim().toDoubleOrNull()?.takeIf { it in 0.0..100.0 }
    val parsedMiles = loadedMilesText.trim().toLongOrNull()?.takeIf { it > 0L }

    val liveDriverCents = if (parsedCents != null && parsedCents > 0L && parsedDriverPct != null) {
        ((parsedCents.toDouble() * parsedDriverPct) / 100.0).roundToLong()
    } else {
        null
    }
    val liveCarrierCents = if (parsedCents != null && liveDriverCents != null) {
        (parsedCents - liveDriverCents).coerceAtLeast(0L)
    } else {
        null
    }
    val liveGrossRpm = if (parsedCents != null && parsedCents > 0L && parsedMiles != null) {
        (parsedCents / 100.0) / parsedMiles.toDouble()
    } else {
        null
    }
    val liveDriverRpm = if (liveDriverCents != null && liveDriverCents > 0L && parsedMiles != null) {
        (liveDriverCents / 100.0) / parsedMiles.toDouble()
    } else {
        null
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (isEdit) "Edit Load Earning" else "Log Load Earning",
                    style = MaterialTheme.typography.headlineSmall,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isEdit && existingEarning != null) {
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("earning_form_delete_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = stringResource(R.string.action_delete),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close),
                        )
                    }
                }
            }

            // Gemini AI Scan & Auto-Fill strip
            EarningsScanAutoEntryCard(
                earningParseState = earningParseState,
                onScanBitmap = onScanEarningBitmap,
                onScanDocument = onScanEarningDocument,
                onQuickParseNote = onQuickParseEarningNote,
                onClearError = onConsumeParseState,
                compact = true,
                autoFillNotice = aiAutoFillNotice,
                onDismissNotice = { aiAutoFillNotice = null },
                testTagPrefix = "earning_form_scan",
            )

            // Earning Category picker
            Text(
                text = "Income Type",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                EarningCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        leadingIcon = {
                            Icon(
                                imageVector = cat.icon,
                                contentDescription = null,
                                tint = if (selectedCategory == cat) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    cat.accentColor
                                },
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = { Text(cat.shortLabel) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ),
                        modifier = Modifier.testTag("earning_form_cat_${cat.name.lowercase()}"),
                    )
                }
            }

            // Gross Amount + Date row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        val filtered = input.filter { it.isDigit() || it == '.' }
                        if (filtered.count { it == '.' } <= 1) {
                            amountText = filtered
                            validationError = null
                        }
                    },
                    label = { Text("Gross Load ($)") },
                    prefix = { Text("$") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("earning_amount_input"),
                )

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(0.9f)
                        .height(56.dp)
                        .align(Alignment.CenterVertically)
                        .testTag("earning_date_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarToday,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = formatDateShort(earningDateMillis),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                    )
                }
            }

            // Per-Load Driver Split Subsection
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(16.dp),
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Per-Load Driver Split",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Percentage of gross load earnings the driver takes home",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    OutlinedTextField(
                        value = driverShareText,
                        onValueChange = { input ->
                            val filtered = input.filter { it.isDigit() || it == '.' }
                            if (filtered.count { it == '.' } <= 1 && filtered.length <= 5) {
                                driverShareText = filtered
                                validationError = null
                            }
                        },
                        suffix = { Text("%") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .width(96.dp)
                            .testTag("earning_driver_percent_input"),
                    )
                }

                // Quick-pick Driver % chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DRIVER_SHARE_PRESETS.forEach { preset ->
                        val isPresetSelected = parsedDriverPct != null &&
                            kotlin.math.abs(parsedDriverPct - preset) < 0.05
                        FilterChip(
                            selected = isPresetSelected,
                            onClick = {
                                driverShareText = preset.roundToLong().toString()
                                validationError = null
                            },
                            label = { Text("${preset.roundToLong()}%") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                            modifier = Modifier.testTag("driver_pct_preset_${preset.roundToLong()}"),
                        )
                    }
                }

                // Live Per-Load Split Preview
                if (parsedCents != null && parsedCents > 0L && parsedDriverPct != null && liveDriverCents != null && liveCarrierCents != null) {
                    val driverFrac = (parsedDriverPct / 100.0).toFloat().coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(HighwayAmber.copy(alpha = 0.28f)),
                    ) {
                        if (driverFrac > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(driverFrac)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(DieselEmerald),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Gross Load",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = formatCurrency(parsedCents),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = "Driver (${formatPercent(parsedDriverPct)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = DieselEmerald,
                            )
                            Text(
                                text = formatCurrency(liveDriverCents),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = DieselEmerald,
                                modifier = Modifier.testTag("earning_live_driver_takehome"),
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.End,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = "Carrier (${formatPercent(100.0 - parsedDriverPct)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = formatCurrency(liveCarrierCents),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = MonoFontFamily,
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Title / Route Description
            OutlinedTextField(
                value = title,
                onValueChange = {
                    if (it.length <= 100) {
                        title = it
                        validationError = null
                    }
                },
                label = { Text("Load Lane / Description") },
                placeholder = {
                    Text(
                        when (selectedCategory) {
                            EarningCategory.FREIGHT_LOAD -> "e.g., Dallas TX → Atlanta GA"
                            EarningCategory.FUEL_SURCHARGE -> "e.g., Weekly FSC Settlement"
                            EarningCategory.DETENTION_LAYOVER -> "e.g., 4hr Detention at Receiver"
                            EarningCategory.DEDICATED_CONTRACT -> "e.g., Week 48 Dedicated Settlement"
                            else -> "e.g., ${selectedCategory.label}"
                        }
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("earning_title_input"),
            )

            // Truck Selector
            Text(
                text = "Truck / Unit",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = selectedTruckId == FLEET_GENERAL_TRUCK_ID,
                    onClick = {
                        selectedTruckId = FLEET_GENERAL_TRUCK_ID
                        selectedTruckName = FLEET_GENERAL_TRUCK_NAME
                    },
                    label = { Text(FLEET_GENERAL_TRUCK_NAME) },
                )
                activeTrucks.forEach { truck ->
                    FilterChip(
                        selected = selectedTruckId == truck.id,
                        onClick = {
                            selectedTruckId = truck.id
                            selectedTruckName = truck.name
                        },
                        label = { Text(truck.name) },
                    )
                }
            }

            // Broker + Load Number
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = brokerOrClient,
                    onValueChange = { if (it.length <= 80) brokerOrClient = it },
                    label = { Text("Broker / Shipper") },
                    placeholder = { Text("C.H. Robinson, TQL…") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("earning_broker_input"),
                )
                OutlinedTextField(
                    value = loadNumber,
                    onValueChange = { if (it.length <= 40) loadNumber = it },
                    label = { Text("Load / PRO #") },
                    placeholder = { Text("LD-4491") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(0.9f)
                        .testTag("earning_load_number_input"),
                )
            }

            // Loaded Miles + Origin/Dest States
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = loadedMilesText,
                    onValueChange = { loadedMilesText = it.filter { ch -> ch.isDigit() }.take(5) },
                    label = { Text("Loaded Miles") },
                    placeholder = { Text("780") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("earning_miles_input"),
                )
                OutlinedTextField(
                    value = originState,
                    onValueChange = { if (it.length <= 4) originState = it.uppercase() },
                    label = { Text("Origin") },
                    placeholder = { Text("TX") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(0.75f)
                        .testTag("earning_origin_input"),
                )
                OutlinedTextField(
                    value = destinationState,
                    onValueChange = { if (it.length <= 4) destinationState = it.uppercase() },
                    label = { Text("Dest") },
                    placeholder = { Text("GA") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(0.75f)
                        .testTag("earning_dest_input"),
                )
            }

            if (liveGrossRpm != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = if (liveDriverRpm != null) {
                            String.format(
                                Locale.US,
                                "Rate: $%.2f/mi gross · $%.2f/mi driver take-home",
                                liveGrossRpm,
                                liveDriverRpm,
                            )
                        } else {
                            String.format(Locale.US, "Calculated gross rate: $%.2f / mile", liveGrossRpm)
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }

            // Settlement Status chips
            Text(
                text = "Settlement Status",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SettlementStatus.entries.forEach { st ->
                    FilterChip(
                        selected = status == st,
                        onClick = { status = st },
                        label = { Text(st.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ),
                        modifier = Modifier.testTag("earning_status_${st.name.lowercase()}"),
                    )
                }
            }

            // Notes
            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 400) notes = it },
                label = { Text("Notes / POD / Factoring Details (Optional)") },
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("earning_notes_input"),
            )

            validationError?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            // Save Button
            TactilePrimaryButton(
                text = if (isEdit) "Save Changes" else "Save Load Earning",
                isLoading = isSaving,
                onClick = {
                    val cents = parseDollarsToCents(amountText)
                    val pct = driverShareText.trim().toDoubleOrNull()
                    val cleanTitle = title.trim().ifEmpty {
                        val orig = originState.trim().uppercase()
                        val dest = destinationState.trim().uppercase()
                        when {
                            orig.isNotEmpty() && dest.isNotEmpty() -> "$orig → $dest ${selectedCategory.shortLabel}"
                            brokerOrClient.isNotBlank() -> "${brokerOrClient.trim()} ${selectedCategory.shortLabel}"
                            else -> selectedCategory.label
                        }
                    }
                    val miles = loadedMilesText.trim().toLongOrNull()

                    when {
                        cents == null || cents < 1L -> {
                            validationError = "Enter a gross load amount greater than $0.00."
                        }
                        cents > 1_000_000_000L -> {
                            validationError = "Amount exceeds maximum allowed value."
                        }
                        pct == null || pct < 0.0 || pct > 100.0 -> {
                            validationError = "Enter a driver take-home percentage between 0% and 100%."
                        }
                        miles != null && (miles < 0L || miles > 50_000L) -> {
                            validationError = "Loaded miles must be between 0 and 50,000."
                        }
                        else -> {
                            val resolvedTruckExists = selectedTruckId == FLEET_GENERAL_TRUCK_ID ||
                                trucks.any { it.id == selectedTruckId }
                            val finalTruckId = if (resolvedTruckExists) selectedTruckId else FLEET_GENERAL_TRUCK_ID
                            val finalTruckName = if (resolvedTruckExists) selectedTruckName else FLEET_GENERAL_TRUCK_NAME
                            val model = (existingEarning ?: Earning()).copy(
                                truckId = finalTruckId,
                                truckName = finalTruckName,
                                category = selectedCategory.name,
                                title = cleanTitle.take(100),
                                amountCents = cents,
                                earningDateMillis = earningDateMillis,
                                brokerOrClient = brokerOrClient.trim().takeIf { it.isNotEmpty() },
                                loadNumber = loadNumber.trim().takeIf { it.isNotEmpty() },
                                originState = originState.trim().uppercase().takeIf { it.isNotEmpty() },
                                destinationState = destinationState.trim().uppercase().takeIf { it.isNotEmpty() },
                                loadedMiles = miles?.takeIf { it > 0L },
                                driverSharePercent = pct,
                                status = status.name,
                                notes = notes.trim().takeIf { it.isNotEmpty() },
                            )
                            onSave(model, isEdit)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("earning_form_save_button"),
            )
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = earningDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { earningDateMillis = it }
                        showDatePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showDeleteConfirm && existingEarning != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Load Earning?") },
            text = { Text("Remove \"${existingEarning.title}\" from your earnings ledger? This cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(existingEarning.id)
                    }
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}
