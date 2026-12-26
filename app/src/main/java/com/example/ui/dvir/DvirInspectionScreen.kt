package com.example.ui.dvir

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DvirChecklistCatalog
import com.example.data.DvirChecklistItem
import com.example.data.DvirInspection
import com.example.data.DvirInspectionType
import com.example.data.DvirStatus
import com.example.data.DvirVehiclePreset
import com.example.data.FLEET_GENERAL_TRUCK_ID
import com.example.data.FLEET_GENERAL_TRUCK_NAME
import com.example.data.MaintenanceItem
import com.example.data.Truck
import com.example.ui.components.TactilePrimaryButton
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.AsphaltElevated
import com.example.ui.theme.AsphaltSlate
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonAlertDark
import com.example.ui.theme.DieselEmerald
import com.example.ui.theme.DieselEmeraldDark
import com.example.ui.theme.HighwayAmber
import com.example.ui.theme.HighwayAmberBright
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberDark
import com.example.viewmodel.DvirTipsUiState
import com.example.viewmodel.FleetUiData

private enum class DvirScreenTab {
    INSPECT,
    HISTORY,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DvirInspectionScreen(
    data: FleetUiData,
    dvirTipsState: DvirTipsUiState,
    isSaving: Boolean,
    isExportingPdf: Boolean,
    onSaveDvir: (DvirInspection, onSaved: () -> Unit) -> Unit,
    onMarkCorrected: (inspectionId: String, notes: String, mechanic: String, onDone: () -> Unit) -> Unit,
    onDeleteDvir: (String) -> Unit,
    onCreatePmTask: (DvirInspection) -> Unit,
    onSharePdf: (DvirInspection, Truck?) -> Unit,
    onRunAiTips: (DvirInspection, Truck?, List<MaintenanceItem>) -> Unit,
    onClearAiTips: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val activeTrucks = remember(data.trucks) { data.trucks.filter { !it.archived } }
    val defaultTruck = remember(activeTrucks, data.selectedTruckId) {
        activeTrucks.firstOrNull { it.id == data.selectedTruckId } ?: activeTrucks.firstOrNull()
    }
    val defaultDriverName = remember(data.driverProfile.fullName) {
        data.driverProfile.fullName.trim().ifBlank { "Driver" }
    }

    var activeTab by rememberSaveable { mutableStateOf(DvirScreenTab.INSPECT) }
    var inspectionType by rememberSaveable { mutableStateOf(DvirInspectionType.PRE_TRIP) }
    var selectedPreset by rememberSaveable { mutableStateOf(DvirVehiclePreset.TRACTOR_TRAILER) }
    var selectedTruckId by rememberSaveable {
        mutableStateOf(defaultTruck?.id ?: FLEET_GENERAL_TRUCK_ID)
    }
    var odometerInput by rememberSaveable {
        mutableStateOf(defaultTruck?.odometerMiles?.takeIf { it > 0L }?.toString().orEmpty())
    }
    var trailerInput by rememberSaveable { mutableStateOf("") }
    var locationInput by rememberSaveable { mutableStateOf("") }
    var driverNameInput by rememberSaveable { mutableStateOf(defaultDriverName) }
    var defectNotesInput by rememberSaveable { mutableStateOf("") }
    var driverCertified by rememberSaveable { mutableStateOf(true) }

    var passedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var defectIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    var signOffTarget by remember { mutableStateOf<DvirInspection?>(null) }
    var deleteTarget by remember { mutableStateOf<DvirInspection?>(null) }

    LaunchedEffect(defaultTruck?.id) {
        if (selectedTruckId == FLEET_GENERAL_TRUCK_ID && defaultTruck != null) {
            selectedTruckId = defaultTruck.id
            if (odometerInput.isBlank() && defaultTruck.odometerMiles > 0L) {
                odometerInput = defaultTruck.odometerMiles.toString()
            }
        }
    }

    val selectedTruck = remember(activeTrucks, selectedTruckId) {
        activeTrucks.firstOrNull { it.id == selectedTruckId }
    }
    val presetItems = remember(selectedPreset) { DvirChecklistCatalog.itemsForPreset(selectedPreset) }
    val presetItemIds = remember(presetItems) { presetItems.map { it.id }.toSet() }
    val activePassedIds = remember(passedIds, presetItemIds) { passedIds.intersect(presetItemIds) }
    val activeDefectIds = remember(defectIds, presetItemIds) { defectIds.intersect(presetItemIds) }
    val hasOosDefect = remember(activeDefectIds, presetItems) {
        presetItems.any { it.id in activeDefectIds && it.outOfServiceRisk }
    }

    fun buildCurrentDraft(): DvirInspection {
        val odo = odometerInput.filter { it.isDigit() }.toLongOrNull()
            ?: selectedTruck?.odometerMiles
            ?: 0L
        return DvirInspection(
            truckId = selectedTruck?.id ?: FLEET_GENERAL_TRUCK_ID,
            truckName = selectedTruck?.name ?: FLEET_GENERAL_TRUCK_NAME,
            inspectionType = inspectionType.name,
            vehiclePreset = selectedPreset.name,
            inspectionDateMillis = System.currentTimeMillis(),
            odometerMiles = odo.coerceIn(0L, 5_000_000L),
            trailerNumber = trailerInput.trim().takeIf { it.isNotEmpty() && selectedPreset.includesTrailer },
            locationLabel = locationInput.trim().takeIf { it.isNotEmpty() },
            driverName = driverNameInput.trim().ifBlank { defaultDriverName },
            checkedItemIds = activePassedIds.toList(),
            defectItemIds = activeDefectIds.toList(),
            outOfServiceDefect = hasOosDefect,
            status = if (activeDefectIds.isEmpty()) {
                DvirStatus.SATISFACTORY.name
            } else {
                DvirStatus.DEFECTS_NOTED.name
            },
            defectNotes = defectNotesInput.trim().takeIf { it.isNotEmpty() },
            driverCertified = driverCertified,
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dvir_screen_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Compact Hero Compliance Strip
        item(key = "dvir_status_strip") {
            DvirStatusHeroStrip(
                todayPreTripDone = data.dvirSummary.todayPreTripDone,
                todayPostTripDone = data.dvirSummary.todayPostTripDone,
                openDefects = data.dvirSummary.openDefectCount,
                oosCount = data.dvirSummary.outOfServiceCount,
            )
        }

        // Segmented Switch: New Inspection vs Log History
        item(key = "dvir_tabs") {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dvir_tab_row"),
            ) {
                SegmentedButton(
                    selected = activeTab == DvirScreenTab.INSPECT,
                    onClick = { activeTab = DvirScreenTab.INSPECT },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("dvir_tab_new"),
                ) {
                    Text(stringResource(R.string.dvir_tab_new), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                SegmentedButton(
                    selected = activeTab == DvirScreenTab.HISTORY,
                    onClick = { activeTab = DvirScreenTab.HISTORY },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("dvir_tab_history"),
                ) {
                    Text(
                        text = "${stringResource(R.string.dvir_tab_history)} (${data.dvirInspections.size})",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Inline AI DOT Tips Card (visible whenever active)
        if (dvirTipsState.isLoading || dvirTipsState.result != null || dvirTipsState.errorMessage != null) {
            item(key = "dvir_ai_tips") {
                DvirAiTipsCard(
                    state = dvirTipsState,
                    onDismiss = onClearAiTips,
                )
            }
        }

        if (activeTab == DvirScreenTab.INSPECT) {
            // 1. Inspection Type & Vehicle Preset
            item(key = "dvir_type_preset") {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.dvir_inspection_setup_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            DvirInspectionType.entries.forEach { type ->
                                FilterChip(
                                    selected = inspectionType == type,
                                    onClick = { inspectionType = type },
                                    label = { Text(type.label) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("dvir_type_${type.name.lowercase()}"),
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.dvir_equipment_preset_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            DvirVehiclePreset.entries.forEach { preset ->
                                FilterChip(
                                    selected = selectedPreset == preset,
                                    onClick = { selectedPreset = preset },
                                    label = { Text(preset.shortLabel) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("dvir_preset_${preset.name.lowercase()}"),
                                )
                            }
                        }

                        // Linked Truck Selector
                        if (activeTrucks.isNotEmpty()) {
                            Text(
                                text = stringResource(R.string.dvir_linked_truck_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                activeTrucks.forEach { truck ->
                                    FilterChip(
                                        selected = selectedTruckId == truck.id,
                                        onClick = {
                                            selectedTruckId = truck.id
                                            if (truck.odometerMiles > 0L) {
                                                odometerInput = truck.odometerMiles.toString()
                                            }
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.LocalShipping,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        },
                                        label = { Text(truck.name) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("dvir_truck_${truck.id}"),
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = odometerInput,
                                onValueChange = { raw -> odometerInput = raw.filter { it.isDigit() }.take(7) },
                                label = { Text(stringResource(R.string.dvir_odometer_label)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dvir_odometer_input"),
                            )
                            if (selectedPreset.includesTrailer) {
                                OutlinedTextField(
                                    value = trailerInput,
                                    onValueChange = { trailerInput = it.take(32) },
                                    label = { Text(stringResource(R.string.dvir_trailer_label)) },
                                    placeholder = { Text("53104") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("dvir_trailer_input"),
                                )
                            }
                        }

                        OutlinedTextField(
                            value = locationInput,
                            onValueChange = { locationInput = it.take(80) },
                            label = { Text(stringResource(R.string.dvir_location_label)) },
                            placeholder = { Text("Dallas, TX") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dvir_location_input"),
                        )
                        OutlinedTextField(
                            value = driverNameInput,
                            onValueChange = { driverNameInput = it.take(80) },
                            label = {
                                Text(
                                    text = stringResource(R.string.dvir_driver_name_label),
                                    letterSpacing = 0.25.sp,
                                )
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dvir_driver_input"),
                        )
                    }
                }
            }

            // 2. Walk-Around Checklist Card with 1-Tap "Pass All Remaining"
            item(key = "dvir_checklist_header") {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.dvir_checklist_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "${activePassedIds.size} passed · ${activeDefectIds.size} defect(s) · ${presetItems.size} items",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = MonoFontFamily,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    passedIds = passedIds + (presetItemIds - activeDefectIds)
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("dvir_pass_all_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DoneAll,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.dvir_pass_all_remaining))
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        presetItems.forEachIndexed { index, item ->
                            DvirChecklistRow(
                                item = item,
                                isPassed = item.id in activePassedIds,
                                isDefect = item.id in activeDefectIds,
                                onTogglePass = {
                                    defectIds = defectIds - item.id
                                    passedIds = if (item.id in passedIds) {
                                        passedIds - item.id
                                    } else {
                                        passedIds + item.id
                                    }
                                },
                                onToggleDefect = {
                                    passedIds = passedIds - item.id
                                    defectIds = if (item.id in defectIds) {
                                        defectIds - item.id
                                    } else {
                                        defectIds + item.id
                                    }
                                },
                            )
                            if (index < presetItems.lastIndex) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                                )
                            }
                        }
                    }
                }
            }

            // 3. Defect Notes + Driver Certification + Save & AI Tips Actions
            item(key = "dvir_certify_card") {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (hasOosDefect) CrimsonAlert else MaterialTheme.colorScheme.outlineVariant,
                    ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (hasOosDefect) {
                            Surface(
                                color = CrimsonAlert.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = CrimsonAlert,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.dvir_oos_warning_banner),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = CrimsonAlert,
                                    )
                                }
                            }
                        }

                        if (activeDefectIds.isNotEmpty() || defectNotesInput.isNotBlank()) {
                            OutlinedTextField(
                                value = defectNotesInput,
                                onValueChange = { defectNotesInput = it.take(500) },
                                label = { Text(stringResource(R.string.dvir_defect_notes_label)) },
                                placeholder = { Text("Describe location, severity, tire position, or leak") },
                                minLines = 2,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dvir_defect_notes_input"),
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .toggleable(
                                    value = driverCertified,
                                    role = Role.Checkbox,
                                    onValueChange = { driverCertified = it },
                                )
                                .padding(end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = driverCertified,
                                onCheckedChange = null,
                                modifier = Modifier
                                    .padding(4.dp)
                                    .testTag("dvir_driver_cert_checkbox"),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.dvir_certification_statement),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val draft = buildCurrentDraft()
                                    val openPm = data.maintenanceItems.filter {
                                        it.active && it.truckId == draft.truckId
                                    }
                                    onRunAiTips(draft, selectedTruck, openPm)
                                },
                                enabled = !dvirTipsState.isLoading,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .testTag("dvir_draft_ai_tips_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.dvir_ai_tips_action))
                            }

                            TactilePrimaryButton(
                                text = stringResource(R.string.dvir_save_certify_cta),
                                isLoading = isSaving,
                                loadingText = "Saving…",
                                leadingIcon = Icons.Rounded.FactCheck,
                                containerColor = if (hasOosDefect) CrimsonAlert else MaterialTheme.colorScheme.primary,
                                minHeight = 52.dp,
                                onClick = {
                                    if (activePassedIds.isEmpty() && activeDefectIds.isEmpty()) {
                                        onShowMessage("Tap Pass All Remaining or inspect at least one item first.")
                                        return@TactilePrimaryButton
                                    }
                                    if (!driverCertified) {
                                        onShowMessage("Please check Driver Certification before saving.")
                                        return@TactilePrimaryButton
                                    }
                                    val draft = buildCurrentDraft()
                                    onSaveDvir(draft) {
                                        passedIds = emptySet()
                                        defectIds = emptySet()
                                        defectNotesInput = ""
                                        activeTab = DvirScreenTab.HISTORY
                                    }
                                },
                                modifier = Modifier
                                    .weight(1.3f)
                                    .testTag("dvir_save_certify_button"),
                            )
                        }
                    }
                }
            }
        } else {
            // HISTORY TAB
            if (data.dvirInspections.isEmpty()) {
                item(key = "dvir_empty_history") {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FactCheck,
                                contentDescription = null,
                                tint = HighwayAmber,
                                modifier = Modifier.size(36.dp),
                            )
                            Text(
                                text = stringResource(R.string.dvir_empty_history_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = stringResource(R.string.dvir_empty_history_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = { activeTab = DvirScreenTab.INSPECT },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("dvir_start_first_button"),
                            ) {
                                Text(stringResource(R.string.dvir_start_inspection_cta))
                            }
                        }
                    }
                }
            } else {
                items(
                    items = data.dvirInspections,
                    key = { it.id.ifBlank { "${it.inspectionDateMillis}_${it.truckId}" } },
                ) { inspection ->
                    val matchedTruck = data.trucks.firstOrNull { it.id == inspection.truckId }
                    DvirHistoryCard(
                        inspection = inspection,
                        isExportingPdf = isExportingPdf,
                        onSharePdf = { onSharePdf(inspection, matchedTruck) },
                        onRunAiTips = {
                            val openPm = data.maintenanceItems.filter {
                                it.active && it.truckId == inspection.truckId
                            }
                            onRunAiTips(inspection, matchedTruck, openPm)
                        },
                        onSignOffCorrection = { signOffTarget = inspection },
                        onCreatePmTask = { onCreatePmTask(inspection) },
                        onDelete = { deleteTarget = inspection },
                    )
                }
            }
        }
    }

    signOffTarget?.let { target ->
        DvirCorrectiveSignOffDialog(
            inspection = target,
            defaultSigner = defaultDriverName,
            isSaving = isSaving,
            onDismiss = { signOffTarget = null },
            onConfirm = { notes, mechanic ->
                onMarkCorrected(target.id, notes, mechanic) {
                    signOffTarget = null
                }
            },
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(stringResource(R.string.dvir_delete_dialog_title)) },
            text = { Text("Delete this ${target.typeEnum.label} DVIR for ${target.truckName}?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteDvir(target.id)
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { deleteTarget = null },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DvirStatusHeroStrip(
    todayPreTripDone: Boolean,
    todayPostTripDone: Boolean,
    openDefects: Int,
    oosCount: Int,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                brush = Brush.linearGradient(listOf(AsphaltDeep, AsphaltSlate, AsphaltElevated)),
                shape = RoundedCornerShape(12.dp),
            )
            .padding(16.dp)
            .testTag("dvir_status_hero"),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.dvir_hero_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Text(
                        text = stringResource(R.string.dvir_hero_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1),
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.FactCheck,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DvirFullStatusBadge(
                    text = if (todayPreTripDone) "Pre-Trip Done" else "Pre-Trip Pending",
                    accent = if (todayPreTripDone) DieselEmeraldDark else WarningAmberDark,
                    icon = if (todayPreTripDone) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                    testTag = "dvir_status_pretrip_chip",
                )
                DvirFullStatusBadge(
                    text = if (todayPostTripDone) "Post-Trip Done" else "Post-Trip Pending",
                    accent = if (todayPostTripDone) DieselEmeraldDark else WarningAmberDark,
                    icon = if (todayPostTripDone) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                    testTag = "dvir_status_posttrip_chip",
                )
                val defectText = when {
                    oosCount > 0 -> "$oosCount OOS Alert${if (oosCount == 1) "" else "s"}"
                    openDefects > 0 -> "$openDefects Open Defect${if (openDefects == 1) "" else "s"}"
                    else -> "0 Open Defects"
                }
                val defectAccent = when {
                    oosCount > 0 -> CrimsonAlertDark
                    openDefects > 0 -> WarningAmberDark
                    else -> DieselEmeraldDark
                }
                DvirFullStatusBadge(
                    text = defectText,
                    accent = defectAccent,
                    icon = if (oosCount > 0 || openDefects > 0) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircle,
                    testTag = "dvir_status_defects_chip",
                )
            }
        }
    }
}

@Composable
private fun DvirFullStatusBadge(
    text: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
) {
    Surface(
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.15.sp,
                ),
                color = accent,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun DvirChecklistRow(
    item: DvirChecklistItem,
    isPassed: Boolean,
    isDefect: Boolean,
    onTogglePass: () -> Unit,
    onToggleDefect: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Row 1: Full-width item name + spacious non-wrapping OOS Risk pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = item.label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isDefect) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isDefect) CrimsonAlert else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            if (item.outOfServiceRisk) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = CrimsonAlert.copy(alpha = 0.13f),
                    border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = "OOS Risk",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.25.sp,
                        ),
                        color = CrimsonAlert,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }

        // Row 2: Category metadata on left + crisp Pass / Defect 48dp chips on right
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = item.category.label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = isPassed,
                    onClick = onTogglePass,
                    shape = RoundedCornerShape(8.dp),
                    label = {
                        Text(
                            text = "Pass",
                            maxLines = 1,
                            softWrap = false,
                        )
                    },
                    leadingIcon = if (isPassed) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    } else {
                        null
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = DieselEmerald.copy(alpha = 0.18f),
                        selectedLabelColor = DieselEmerald,
                        selectedLeadingIconColor = DieselEmerald,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dvir_item_pass_${item.id}"),
                )

                FilterChip(
                    selected = isDefect,
                    onClick = onToggleDefect,
                    shape = RoundedCornerShape(8.dp),
                    label = {
                        Text(
                            text = "Defect",
                            maxLines = 1,
                            softWrap = false,
                        )
                    },
                    leadingIcon = if (isDefect) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = CrimsonAlert,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    } else {
                        null
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CrimsonAlert.copy(alpha = 0.16f),
                        selectedLabelColor = CrimsonAlert,
                        selectedLeadingIconColor = CrimsonAlert,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dvir_item_defect_${item.id}"),
                )
            }
        }
    }
}
