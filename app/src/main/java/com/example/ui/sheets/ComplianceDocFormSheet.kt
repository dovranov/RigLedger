package com.example.ui.sheets

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ComplianceDoc
import com.example.data.ComplianceDocCategory
import com.example.data.FLEET_GENERAL_TRUCK_ID
import com.example.data.FLEET_GENERAL_TRUCK_NAME
import com.example.data.Truck
import com.example.data.addMonthsToMillis
import com.example.data.formatDateShort
import com.example.ui.components.decodeReceiptUriToBitmap
import com.example.ui.components.encodeReceiptBitmapToBase64
import com.example.ui.components.rememberCameraReceiptCapture
import com.example.ui.components.rememberReceiptImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComplianceDocFormSheet(
    existingDoc: ComplianceDoc?,
    initialTruckId: String?,
    trucks: List<Truck>,
    loadedPhotoBase64: String?,
    isLoadingPhoto: Boolean,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        doc: ComplianceDoc,
        photoBase64: String?,
        isEdit: Boolean,
        photoModified: Boolean,
        syncToMaintenance: Boolean,
    ) -> Unit,
    onDelete: (String) -> Unit,
) {
    val isEdit = existingDoc != null
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedCategory by remember {
        mutableStateOf(existingDoc?.categoryEnum ?: ComplianceDocCategory.CAB_CARD_IRP)
    }
    var title by remember {
        mutableStateOf(existingDoc?.title ?: ComplianceDocCategory.CAB_CARD_IRP.label)
    }
    var documentNumber by remember { mutableStateOf(existingDoc?.documentNumber.orEmpty()) }
    var issuingAuthority by remember { mutableStateOf(existingDoc?.issuingAuthority.orEmpty()) }
    var selectedTruckId by remember {
        mutableStateOf(
            existingDoc?.truckId
                ?: initialTruckId?.takeIf { id -> trucks.any { it.id == id } }
                ?: FLEET_GENERAL_TRUCK_ID
        )
    }
    var issueDateMillis by remember { mutableStateOf(existingDoc?.issueDateMillis) }
    var expirationDateMillis by remember { mutableStateOf(existingDoc?.expirationDateMillis) }
    var roadsideRequired by remember {
        mutableStateOf(existingDoc?.roadsideRequired ?: selectedCategory.defaultRoadsideRequired)
    }
    var syncToMaintenance by remember { mutableStateOf(!isEdit) }
    var notes by remember { mutableStateOf(existingDoc?.notes.orEmpty()) }

    var photoBase64 by remember { mutableStateOf(loadedPhotoBase64) }
    var photoModified by remember { mutableStateOf(false) }
    var photoError by remember { mutableStateOf<String?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    var showIssueDatePicker by remember { mutableStateOf(false) }
    var showExpiryDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(loadedPhotoBase64) {
        if (!photoModified && loadedPhotoBase64 != null) {
            photoBase64 = loadedPhotoBase64
        }
    }

    val launchCamera = rememberCameraReceiptCapture(
        onCaptured = { _, base64 ->
            photoBase64 = base64
            photoModified = true
            photoError = null
        },
        onError = { err -> photoError = err },
    )

    val pickGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    decodeReceiptUriToBitmap(context, uri)?.let { bmp ->
                        val b64 = encodeReceiptBitmapToBase64(bmp)
                        bmp.recycle()
                        b64
                    }
                }
                if (encoded != null) {
                    photoBase64 = encoded
                    photoModified = true
                    photoError = null
                } else {
                    photoError = "Could not process selected image. Try a clearer photo."
                }
            }
        }
    }

    val activeTrucks = remember(trucks) { trucks.filter { !it.archived } }
    val previewBitmap = rememberReceiptImageBitmap(photoBase64)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp)
                .testTag("compliance_doc_form_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isEdit) "Edit Cab-Card Document" else "Add Cab-Card Document",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                if (isEdit) {
                    TextButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.testTag("compliance_doc_delete_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.action_delete),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            // Category chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Document Type",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ComplianceDocCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = {
                                val prevDefaultTitle = selectedCategory.label
                                selectedCategory = cat
                                if (!isEdit && (title.isBlank() || title == prevDefaultTitle)) {
                                    title = cat.label
                                    roadsideRequired = cat.defaultRoadsideRequired
                                }
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = cat.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            label = { Text(cat.shortLabel) },
                            modifier = Modifier.testTag("doc_cat_chip_${cat.name.lowercase()}"),
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it.take(80)
                    validationError = null
                },
                label = { Text("Document Title *") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("doc_title_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = documentNumber,
                    onValueChange = { documentNumber = it.take(60) },
                    label = { Text("Policy / License / ID #") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("doc_number_input"),
                )
                OutlinedTextField(
                    value = issuingAuthority,
                    onValueChange = { issuingAuthority = it.take(80) },
                    label = { Text("Issuer / Agency") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("doc_issuer_input"),
                )
            }

            // Truck assignment selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Assigned Truck / Scope",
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
                        onClick = { selectedTruckId = FLEET_GENERAL_TRUCK_ID },
                        label = { Text("All Fleet / Driver") },
                    )
                    activeTrucks.forEach { truck ->
                        FilterChip(
                            selected = selectedTruckId == truck.id,
                            onClick = { selectedTruckId = truck.id },
                            label = { Text(truck.name) },
                        )
                    }
                }
            }

            // Issue & Expiration Dates + 1-Tap Renewal Shortcuts
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { showIssueDatePicker = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("doc_issue_date_button"),
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = issueDateMillis?.let { "Issued ${formatDateShort(it)}" } ?: "Issue Date",
                            maxLines = 1,
                        )
                    }
                    OutlinedButton(
                        onClick = { showExpiryDatePicker = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("doc_expiry_date_button"),
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = expirationDateMillis?.let { "Exp ${formatDateShort(it)}" } ?: "Expiration Date",
                            maxLines = 1,
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val base = issueDateMillis ?: System.currentTimeMillis()
                    AssistChip(
                        onClick = { expirationDateMillis = addMonthsToMillis(base, 12) },
                        label = { Text("+1 Year") },
                    )
                    AssistChip(
                        onClick = { expirationDateMillis = addMonthsToMillis(base, 24) },
                        label = { Text("+2 Years") },
                    )
                    AssistChip(
                        onClick = { expirationDateMillis = addMonthsToMillis(base, 48) },
                        label = { Text("+4 Years") },
                    )
                    if (expirationDateMillis != null) {
                        AssistChip(
                            onClick = { expirationDateMillis = null },
                            label = { Text("No Expiry") },
                        )
                    }
                }
            }

            // Document Photo Scan Section (Camera + Zero-Permission Android Photo Picker)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Document Photo Scan",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    if (isLoadingPhoto && previewBitmap == null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text("Loading saved photo…", style = MaterialTheme.typography.bodySmall)
                        }
                    } else if (previewBitmap != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                bitmap = previewBitmap,
                                contentDescription = "Scanned compliance document photo preview",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    } else {
                        Text(
                            text = "Snap a clear photo of the card or certificate so it's ready for roadside DOT inspections and PDF packets.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = launchCamera,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("doc_form_camera_button"),
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (photoBase64 != null) "Retake" else "Camera", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                try {
                                    pickGalleryLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                } catch (_: Exception) {
                                    photoError = "No photo picker is available on this device."
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("doc_form_gallery_button"),
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Gallery", maxLines = 1)
                        }
                        if (photoBase64 != null) {
                            TextButton(
                                onClick = {
                                    photoBase64 = null
                                    photoModified = true
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("doc_form_remove_photo_button"),
                            ) {
                                Text("Remove", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }

                    photoError?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            // Roadside Required & Sync to PM/DOT Toggles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Required for DOT Roadside Inspection",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Pin to Roadside Inspection Deck & readiness score",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = roadsideRequired,
                    onCheckedChange = { roadsideRequired = it },
                    modifier = Modifier.testTag("doc_roadside_switch"),
                )
            }

            if (expirationDateMillis != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sync Expiration to PM & DOT Tracker",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Auto-creates or updates matching renewal deadline",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = syncToMaintenance,
                        onCheckedChange = { syncToMaintenance = it },
                        modifier = Modifier.testTag("doc_sync_pm_switch"),
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(400) },
                label = { Text("Notes (Agent phone, endorsements, state)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("doc_notes_input"),
            )

            validationError?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    if (cleanTitle.isEmpty()) {
                        validationError = "Please enter a document title."
                        return@Button
                    }
                    val chosenTruck = trucks.firstOrNull { it.id == selectedTruckId }
                    val resolvedTruckId = chosenTruck?.id ?: FLEET_GENERAL_TRUCK_ID
                    val resolvedTruckName = chosenTruck?.name ?: FLEET_GENERAL_TRUCK_NAME
                    val doc = (existingDoc ?: ComplianceDoc()).copy(
                        truckId = resolvedTruckId,
                        truckName = resolvedTruckName,
                        category = selectedCategory.name,
                        title = cleanTitle,
                        documentNumber = documentNumber.trim().takeIf { it.isNotEmpty() },
                        issuingAuthority = issuingAuthority.trim().takeIf { it.isNotEmpty() },
                        issueDateMillis = issueDateMillis,
                        expirationDateMillis = expirationDateMillis,
                        roadsideRequired = roadsideRequired,
                        hasPhoto = if (photoModified) !photoBase64.isNullOrBlank() else (existingDoc?.hasPhoto == true || !photoBase64.isNullOrBlank()),
                        notes = notes.trim().takeIf { it.isNotEmpty() },
                    )
                    onSave(
                        doc,
                        photoBase64,
                        isEdit,
                        photoModified,
                        syncToMaintenance && expirationDateMillis != null,
                    )
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("doc_save_button"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = if (isEdit) "Save Changes" else "Save to Cab-Card Vault",
                    fontWeight = FontWeight.Bold,
                )
            }

            Spacer(Modifier.height(18.dp))
        }
    }

    if (showIssueDatePicker) {
        ComplianceDatePickerDialog(
            initialMillis = issueDateMillis ?: System.currentTimeMillis(),
            onDismiss = { showIssueDatePicker = false },
            onConfirm = { picked ->
                issueDateMillis = picked
                showIssueDatePicker = false
            },
        )
    }

    if (showExpiryDatePicker) {
        ComplianceDatePickerDialog(
            initialMillis = expirationDateMillis ?: addMonthsToMillis(System.currentTimeMillis(), 12),
            onDismiss = { showExpiryDatePicker = false },
            onConfirm = { picked ->
                expirationDateMillis = picked
                showExpiryDatePicker = false
            },
        )
    }

    if (showDeleteConfirm && existingDoc != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Document?") },
            text = { Text("Remove \"${existingDoc.title}\" and its saved photo scan from your Cab-Card Vault?") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(existingDoc.id)
                    },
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ComplianceDatePickerDialog(
    initialMillis: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
) {
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val selectedUtc = pickerState.selectedDateMillis ?: initialMillis
                    // Normalize UTC midnight picker selection to local midday so date formatting never shifts by timezone
                    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                        timeInMillis = selectedUtc
                    }
                    val localCal = Calendar.getInstance().apply {
                        set(
                            utcCal.get(Calendar.YEAR),
                            utcCal.get(Calendar.MONTH),
                            utcCal.get(Calendar.DAY_OF_MONTH),
                            12,
                            0,
                            0,
                        )
                        set(Calendar.MILLISECOND, 0)
                    }
                    onConfirm(localCal.timeInMillis)
                },
            ) {
                Text("Select")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    ) {
        DatePicker(state = pickerState)
    }
}
