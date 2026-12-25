package com.example.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.ExpenseCategory
import com.example.data.FLEET_GENERAL_TRUCK_ID
import com.example.data.FLEET_GENERAL_TRUCK_NAME
import com.example.data.MaintenanceItem
import com.example.data.MaintenanceKind
import com.example.data.MaintenanceTrackingMode
import com.example.data.TRUCKING_MAINTENANCE_PRESETS
import com.example.data.Truck
import com.example.data.addMonthsToMillis
import com.example.data.formatDateShort
import com.example.data.formatDollarsInput
import com.example.data.formatNumber
import com.example.data.parseDollarsToCents
import com.example.ui.theme.MonoFontFamily
import java.util.Calendar
import java.util.TimeZone

private val MAINTENANCE_EXPENSE_CATEGORIES = listOf(
    ExpenseCategory.MAINTENANCE,
    ExpenseCategory.REPAIRS,
    ExpenseCategory.TIRES,
    ExpenseCategory.PERMITS_TAXES,
    ExpenseCategory.INSURANCE,
    ExpenseCategory.OTHER,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaintenanceFormSheet(
    existingItem: MaintenanceItem?,
    initialTruckId: String?,
    trucks: List<Truck>,
    truckLiveOdometers: Map<String, Long>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (MaintenanceItem, Boolean) -> Unit,
    onDelete: (String) -> Unit,
) {
    val isEdit = existingItem != null
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val activeTrucks = remember(trucks) { trucks.filter { !it.archived } }

    val defaultTruck = remember(existingItem, initialTruckId, activeTrucks) {
        when {
            existingItem != null -> trucks.firstOrNull { it.id == existingItem.truckId }
            initialTruckId != null -> activeTrucks.firstOrNull { it.id == initialTruckId }
            activeTrucks.size == 1 -> activeTrucks.first()
            else -> null
        }
    }

    var selectedTruckId by remember {
        mutableStateOf(existingItem?.truckId ?: defaultTruck?.id ?: FLEET_GENERAL_TRUCK_ID)
    }
    var selectedTruckName by remember {
        mutableStateOf(existingItem?.truckName ?: defaultTruck?.name ?: FLEET_GENERAL_TRUCK_NAME)
    }
    val liveOdoForSelected = truckLiveOdometers[selectedTruckId]
        ?: trucks.firstOrNull { it.id == selectedTruckId }?.odometerMiles
        ?: 0L

    var title by remember { mutableStateOf(existingItem?.title.orEmpty()) }
    var kind by remember { mutableStateOf(existingItem?.kindEnum ?: MaintenanceKind.PM_SERVICE) }
    var trackingMode by remember {
        mutableStateOf(existingItem?.trackingModeEnum ?: MaintenanceTrackingMode.MILEAGE)
    }
    var expenseCategory by remember {
        mutableStateOf(existingItem?.expenseCategoryEnum ?: ExpenseCategory.MAINTENANCE)
    }
    var intervalMilesText by remember {
        mutableStateOf((existingItem?.intervalMiles ?: 15_000L).toString())
    }
    var lastOdoText by remember {
        mutableStateOf(
            existingItem?.lastServiceOdometer?.toString()
                ?: liveOdoForSelected.takeIf { it > 0L }?.toString().orEmpty()
        )
    }
    var nextDueOdoText by remember {
        mutableStateOf(
            existingItem?.nextDueOdometer?.toString()
                ?: if (liveOdoForSelected > 0L) (liveOdoForSelected + 15_000L).toString() else ""
        )
    }
    var intervalMonthsText by remember {
        mutableStateOf((existingItem?.intervalMonths ?: 12L).toString())
    }
    var nextDueDateMillis by remember {
        mutableStateOf(
            existingItem?.nextDueDateMillis ?: addMonthsToMillis(System.currentTimeMillis(), 12L)
        )
    }
    var estimatedCostText by remember {
        mutableStateOf(existingItem?.estimatedCostCents?.let { formatDollarsInput(it) }.orEmpty())
    }
    var vendor by remember { mutableStateOf(existingItem?.vendor.orEmpty()) }
    var notes by remember { mutableStateOf(existingItem?.notes.orEmpty()) }
    var active by remember { mutableStateOf(existingItem?.active ?: true) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val tracksMileage = trackingMode == MaintenanceTrackingMode.MILEAGE ||
        trackingMode == MaintenanceTrackingMode.BOTH
    val tracksDate = trackingMode == MaintenanceTrackingMode.DATE ||
        trackingMode == MaintenanceTrackingMode.BOTH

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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (isEdit) "Edit PM / DOT Schedule" else "Add PM / DOT Schedule",
                    style = MaterialTheme.typography.headlineSmall,
                )
                Row {
                    if (isEdit && existingItem != null) {
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("maintenance_form_delete_button"),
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

            // 1-Tap Trucking Presets Strip (when adding new)
            if (!isEdit) {
                Text(
                    text = "1-Tap Trucking Presets",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TRUCKING_MAINTENANCE_PRESETS.forEach { preset ->
                        AssistChip(
                            onClick = {
                                title = preset.title
                                kind = preset.kind
                                trackingMode = preset.trackingMode
                                expenseCategory = preset.expenseCategory
                                preset.intervalMiles?.let { interval ->
                                    intervalMilesText = interval.toString()
                                    if (liveOdoForSelected > 0L) {
                                        lastOdoText = liveOdoForSelected.toString()
                                        nextDueOdoText = (liveOdoForSelected + interval).toString()
                                    }
                                }
                                preset.intervalMonths?.let { months ->
                                    intervalMonthsText = months.toString()
                                    nextDueDateMillis = addMonthsToMillis(System.currentTimeMillis(), months)
                                }
                                preset.estimatedCostCents?.let { cents ->
                                    estimatedCostText = formatDollarsInput(cents)
                                }
                                validationError = null
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = preset.kind.icon,
                                    contentDescription = null,
                                    tint = preset.kind.accentColor,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            label = { Text(preset.shortTitle) },
                            modifier = Modifier.testTag("maintenance_sheet_preset_${preset.key}"),
                        )
                    }
                }
            }

            // Title Input
            OutlinedTextField(
                value = title,
                onValueChange = {
                    if (it.length <= 80) {
                        title = it
                        validationError = null
                    }
                },
                label = { Text("Service or Compliance Name *") },
                placeholder = { Text("e.g., Engine Oil PM, Annual DOT, IRP Plates") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("maintenance_title_input"),
            )

            // Truck Selector
            Text(
                text = "Assigned Truck",
                style = MaterialTheme.typography.labelLarge,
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
                            selectedTruckName = truck.name
                            val newOdo = truckLiveOdometers[truck.id] ?: truck.odometerMiles
                            val interval = intervalMilesText.toLongOrNull()
                            if (!isEdit && newOdo > 0L && interval != null && interval >= 100L) {
                                lastOdoText = newOdo.toString()
                                nextDueOdoText = (newOdo + interval).toString()
                            }
                        },
                        label = { Text(truck.name) },
                        modifier = Modifier.testTag("maintenance_truck_chip_${truck.id}"),
                    )
                }
                FilterChip(
                    selected = selectedTruckId == FLEET_GENERAL_TRUCK_ID,
                    onClick = {
                        selectedTruckId = FLEET_GENERAL_TRUCK_ID
                        selectedTruckName = FLEET_GENERAL_TRUCK_NAME
                    },
                    label = { Text(FLEET_GENERAL_TRUCK_NAME) },
                    modifier = Modifier.testTag("maintenance_truck_chip_general"),
                )
            }

            if (liveOdoForSelected > 0L) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Live Odometer: ${formatNumber(liveOdoForSelected)} mi",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Kind Selector
            Text(
                text = "Schedule Type",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MaintenanceKind.entries.forEach { k ->
                    FilterChip(
                        selected = kind == k,
                        onClick = {
                            kind = k
                            if (!isEdit) {
                                expenseCategory = k.defaultExpenseCategory
                            }
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = k.icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = { Text(k.label) },
                        modifier = Modifier.testTag("maintenance_kind_${k.name.lowercase()}"),
                    )
                }
            }

            // Tracking Mode Selector
            Text(
                text = "Track By",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MaintenanceTrackingMode.entries.forEach { mode ->
                    FilterChip(
                        selected = trackingMode == mode,
                        onClick = { trackingMode = mode },
                        label = { Text(mode.label) },
                        modifier = Modifier.testTag("maintenance_mode_${mode.name.lowercase()}"),
                    )
                }
            }

            // Mileage Tracking Inputs
            if (tracksMileage) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = intervalMilesText,
                        onValueChange = { input ->
                            val clean = input.filter { it.isDigit() }.take(6)
                            intervalMilesText = clean
                            val interval = clean.toLongOrNull()
                            val baseOdo = lastOdoText.toLongOrNull() ?: liveOdoForSelected
                            if (!isEdit && interval != null && baseOdo > 0L) {
                                nextDueOdoText = (baseOdo + interval).toString()
                            }
                            validationError = null
                        },
                        label = { Text("Interval (mi)") },
                        placeholder = { Text("15000") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("maintenance_interval_miles_input"),
                    )
                    OutlinedTextField(
                        value = nextDueOdoText,
                        onValueChange = { input ->
                            nextDueOdoText = input.filter { it.isDigit() }.take(7)
                            validationError = null
                        },
                        label = { Text("Next Due Odo *") },
                        placeholder = { Text("425000") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("maintenance_next_odo_input"),
                    )
                }

                // Quick mileage interval pills + auto-calc
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(10_000L, 15_000L, 25_000L, 30_000L, 50_000L).forEach { mi ->
                        AssistChip(
                            onClick = {
                                intervalMilesText = mi.toString()
                                val base = lastOdoText.toLongOrNull() ?: liveOdoForSelected
                                if (base > 0L) {
                                    nextDueOdoText = (base + mi).toString()
                                }
                            },
                            label = { Text("${mi / 1000}k mi") },
                        )
                    }
                    if (liveOdoForSelected > 0L) {
                        AssistChip(
                            onClick = {
                                val interval = intervalMilesText.toLongOrNull() ?: 15_000L
                                lastOdoText = liveOdoForSelected.toString()
                                nextDueOdoText = (liveOdoForSelected + interval).toString()
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("Use Live Odo") },
                        )
                    }
                }
            }

            // Date Tracking Inputs
            if (tracksDate) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = intervalMonthsText,
                        onValueChange = { input ->
                            intervalMonthsText = input.filter { it.isDigit() }.take(3)
                            validationError = null
                        },
                        label = { Text("Every (mo)") },
                        placeholder = { Text("12") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(0.85f)
                            .testTag("maintenance_interval_months_input"),
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .weight(1.15f)
                            .heightIn(min = 56.dp)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showDatePicker = true }
                            .testTag("maintenance_next_date_picker"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = "Pick next due date",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Column {
                                Text(
                                    text = "Next Due Date",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = formatDateShort(nextDueDateMillis),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            // Expense Category & Cost
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = estimatedCostText,
                    onValueChange = { input ->
                        val f = input.filter { it.isDigit() || it == '.' }
                        if (f.count { it == '.' } <= 1) {
                            estimatedCostText = f
                        }
                    },
                    label = { Text("Est. Cost ($)") },
                    prefix = { Text("$") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("maintenance_est_cost_input"),
                )
                OutlinedTextField(
                    value = vendor,
                    onValueChange = { if (it.length <= 80) vendor = it },
                    label = { Text("Shop / Agency") },
                    placeholder = { Text("TA, Love's, DMV") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("maintenance_vendor_input"),
                )
            }

            Text(
                text = "Expense Ledger Category (when marked done)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MAINTENANCE_EXPENSE_CATEGORIES.forEach { cat ->
                    FilterChip(
                        selected = expenseCategory == cat,
                        onClick = { expenseCategory = cat },
                        label = { Text(cat.shortLabel) },
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 400) notes = it },
                label = { Text("Notes / Part Numbers (optional)") },
                placeholder = { Text("e.g., Rotella T6 15W-40, Baldwin filters, permit #") },
                minLines = 2,
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("maintenance_notes_input"),
            )

            // Active Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Active Reminder",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Show alerts on Overview when due soon or overdue",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = active,
                    onCheckedChange = { active = it },
                    modifier = Modifier.testTag("maintenance_active_switch"),
                )
            }

            if (validationError != null) {
                Text(
                    text = validationError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    if (cleanTitle.isEmpty()) {
                        validationError = "Please enter a service or compliance name."
                        return@Button
                    }
                    val intervalMi = if (tracksMileage) intervalMilesText.toLongOrNull() else null
                    val nextOdo = if (tracksMileage) nextDueOdoText.toLongOrNull() else null
                    val lastOdo = if (tracksMileage) lastOdoText.toLongOrNull() else null
                    if (tracksMileage) {
                        if (intervalMi != null && intervalMi !in 100L..500_000L) {
                            validationError = "Mileage interval must be between 100 and 500,000 mi."
                            return@Button
                        }
                        if (nextOdo == null || nextOdo !in 0L..5_500_000L) {
                            validationError = "Enter a valid Next Due Odometer reading."
                            return@Button
                        }
                    }
                    val intervalMo = if (tracksDate) intervalMonthsText.toLongOrNull() else null
                    if (tracksDate && intervalMo != null && intervalMo !in 1L..120L) {
                        validationError = "Interval months must be between 1 and 120."
                        return@Button
                    }
                    val estCents = if (estimatedCostText.isBlank()) {
                        null
                    } else {
                        parseDollarsToCents(estimatedCostText)
                    }

                    val item = MaintenanceItem(
                        id = existingItem?.id.orEmpty(),
                        userId = existingItem?.userId.orEmpty(),
                        truckId = selectedTruckId,
                        truckName = selectedTruckName,
                        title = cleanTitle,
                        kind = kind.name,
                        trackingMode = trackingMode.name,
                        expenseCategory = expenseCategory.name,
                        intervalMiles = intervalMi,
                        lastServiceOdometer = lastOdo,
                        nextDueOdometer = nextOdo,
                        intervalMonths = intervalMo,
                        lastServiceDateMillis = existingItem?.lastServiceDateMillis,
                        nextDueDateMillis = if (tracksDate) nextDueDateMillis else null,
                        estimatedCostCents = estCents,
                        vendor = vendor.trim().takeIf { it.isNotEmpty() },
                        notes = notes.trim().takeIf { it.isNotEmpty() },
                        active = active,
                    )
                    onSave(item, isEdit)
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("maintenance_save_button"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.width(10.dp))
                }
                Text(
                    text = if (isEdit) "Save Changes" else "Save PM / DOT Schedule",
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = nextDueDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            nextDueDateMillis = utcPickerMillisToLocalNoon(utcMillis)
                        }
                        showDatePicker = false
                    },
                ) {
                    Text("Set Date")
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

    if (showDeleteConfirm && existingItem != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Schedule?") },
            text = {
                Text("Remove \"${existingItem.title}\" from your PM & DOT tracker? Past logged expenses will remain in your ledger.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(existingItem.id)
                    },
                    modifier = Modifier.testTag("maintenance_confirm_delete_button"),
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

private fun utcPickerMillisToLocalNoon(utcMillis: Long): Long {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcMillis
    }
    return Calendar.getInstance().apply {
        set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
        set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
        set(Calendar.HOUR_OF_DAY, 12)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}
