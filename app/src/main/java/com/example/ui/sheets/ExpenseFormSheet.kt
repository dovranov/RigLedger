package com.example.ui.sheets

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CabQuickCaptureHelpers
import com.example.data.DuplicateExpenseDetector
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.FLEET_GENERAL_TRUCK_ID
import com.example.data.FLEET_GENERAL_TRUCK_NAME
import com.example.data.FUEL_CARD_LOYALTY_PRESETS
import com.example.data.IftaJurisdictionValidator
import com.example.data.PaymentMethod
import com.example.data.Truck
import com.example.data.formatCurrency
import com.example.data.formatDateShort
import com.example.data.formatDollarsInput
import com.example.data.parseDollarsToCents
import com.example.ui.components.ReceiptPhotoViewerDialog
import com.example.ui.components.TactilePrimaryButton
import com.example.ui.components.decodeBase64ToBitmap
import com.example.ui.components.decodeReceiptUriToBitmap
import com.example.ui.components.encodeReceiptBitmapToBase64
import com.example.ui.components.rememberCameraReceiptCapture
import com.example.ui.components.rememberReceiptImageBitmap
import com.example.ui.theme.DieselEmerald
import com.example.ui.theme.DieselEmeraldDark
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.ReceiptParseState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseFormSheet(
    existingExpense: Expense?,
    initialCategory: ExpenseCategory,
    initialTruckId: String?,
    trucks: List<Truck>,
    isSaving: Boolean,
    receiptParseState: ReceiptParseState,
    loadedReceiptBase64: String? = null,
    isLoadingReceipt: Boolean = false,
    onScanReceiptBitmap: (Bitmap) -> Unit,
    onQuickParseNote: (String) -> Unit,
    onConsumeParseState: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (Expense, Boolean, Boolean) -> Unit,
    onDelete: (String) -> Unit,
    existingExpenses: List<Expense> = emptyList(),
) {
    val isEdit = existingExpense != null
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val activeTrucks = remember(trucks) { trucks.filter { !it.archived } }
    val defaultTruck = remember(existingExpense, initialTruckId, activeTrucks) {
        when {
            existingExpense != null -> activeTrucks.firstOrNull { it.id == existingExpense.truckId }
            initialTruckId != null -> activeTrucks.firstOrNull { it.id == initialTruckId }
            activeTrucks.size == 1 -> activeTrucks.first()
            else -> null
        }
    }

    var selectedCategory by remember {
        mutableStateOf(existingExpense?.categoryEnum ?: initialCategory)
    }
    var selectedTruckId by remember {
        mutableStateOf(
            existingExpense?.truckId
                ?: defaultTruck?.id
                ?: FLEET_GENERAL_TRUCK_ID
        )
    }
    var selectedTruckName by remember {
        mutableStateOf(
            existingExpense?.truckName
                ?: defaultTruck?.name
                ?: FLEET_GENERAL_TRUCK_NAME
        )
    }
    var title by remember { mutableStateOf(existingExpense?.title.orEmpty()) }
    var amountText by remember {
        mutableStateOf(existingExpense?.let { formatDollarsInput(it.amountCents) }.orEmpty())
    }
    var expenseDateMillis by remember {
        mutableLongStateOf(existingExpense?.expenseDateMillis ?: System.currentTimeMillis())
    }
    var vendor by remember { mutableStateOf(existingExpense?.vendor.orEmpty()) }
    var notes by remember { mutableStateOf(existingExpense?.notes.orEmpty()) }
    var paymentMethod by remember {
        mutableStateOf(
            existingExpense?.paymentMethodEnum
                ?: if (selectedCategory == ExpenseCategory.FUEL) PaymentMethod.FUEL_CARD else PaymentMethod.CREDIT_CARD
        )
    }
    var recurring by remember {
        mutableStateOf(existingExpense?.recurring ?: selectedCategory.fixedByDefault)
    }
    var taxDeductible by remember {
        mutableStateOf(existingExpense?.taxDeductible ?: true)
    }
    var gallonsText by remember {
        mutableStateOf(
            existingExpense?.gallons?.takeIf { it > 0.0 }?.let { String.format(Locale.US, "%.2f", it) }.orEmpty()
        )
    }
    var odometerText by remember {
        mutableStateOf(existingExpense?.odometerMiles?.takeIf { it > 0L }?.toString().orEmpty())
    }
    var stateCode by remember { mutableStateOf(existingExpense?.stateCode.orEmpty()) }
    var fuelCardProgram by remember { mutableStateOf(existingExpense?.fuelCardProgram.orEmpty()) }
    var receiptPhotoBase64 by remember {
        mutableStateOf(loadedReceiptBase64 ?: existingExpense?.receiptPhotoBase64)
    }
    var receiptModified by remember { mutableStateOf(false) }
    var lastCapturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showReceiptViewer by remember { mutableStateOf(false) }

    LaunchedEffect(loadedReceiptBase64) {
        if (!receiptModified && receiptPhotoBase64.isNullOrBlank() && !loadedReceiptBase64.isNullOrBlank()) {
            receiptPhotoBase64 = loadedReceiptBase64
        }
    }

    var validationError by remember { mutableStateOf<String?>(null) }
    var stateCodeError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showQuickParseInput by remember { mutableStateOf(false) }
    var quickParseNote by remember { mutableStateOf("") }
    var aiAutoFillNotice by remember { mutableStateOf<String?>(null) }
    var pendingGalleryAutoScan by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val formScrollState = rememberScrollState()
    var localSubmitPending by remember { mutableStateOf(false) }

    LaunchedEffect(isSaving) {
        if (!isSaving) {
            localSubmitPending = false
        }
    }

    val receiptImageBitmap = rememberReceiptImageBitmap(receiptPhotoBase64)

    val launchCameraCapture = rememberCameraReceiptCapture(
        onCaptured = { bitmap, base64 ->
            receiptPhotoBase64 = base64
            receiptModified = true
            lastCapturedBitmap = bitmap
            validationError = null
        },
        onError = { errMsg ->
            validationError = errMsg
        },
    )

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        val shouldScan = pendingGalleryAutoScan
        pendingGalleryAutoScan = false
        if (uri != null) {
            scope.launch {
                val loaded = withContext(Dispatchers.IO) {
                    val bitmap = decodeReceiptUriToBitmap(context, uri)
                    val base64 = bitmap?.let { encodeReceiptBitmapToBase64(it) }
                    if (bitmap != null && base64 != null) bitmap to base64 else null
                }
                if (loaded != null) {
                    lastCapturedBitmap = loaded.first
                    receiptPhotoBase64 = loaded.second
                    receiptModified = true
                    validationError = null
                    if (shouldScan) {
                        aiAutoFillNotice = null
                        onScanReceiptBitmap(loaded.first)
                    }
                } else {
                    validationError = "Could not load selected image. Please try another receipt photo."
                }
            }
        }
    }

    LaunchedEffect(receiptParseState) {
        if (receiptParseState is ReceiptParseState.Success) {
            val draft = receiptParseState.draft
            selectedCategory = draft.category
            title = draft.title
            draft.amountCents?.let { amountText = formatDollarsInput(it) }
            draft.vendor?.let { vendor = it }
            draft.gallons?.let { gallonsText = String.format(Locale.US, "%.2f", it) }
            draft.odometerMiles?.let { odometerText = it.toString() }
            val validState = draft.stateCode?.let { IftaJurisdictionValidator.normalizeValidOrNull(it) }
            if (validState != null) {
                stateCode = validState
                stateCodeError = null
            } else {
                draft.stateCode?.let { stateCode = it }
            }
            val inferredCard = draft.fuelCardProgram?.takeIf { it.isNotBlank() }
                ?: CabQuickCaptureHelpers.inferFuelCardFromVendor(draft.vendor ?: draft.title)
            if (draft.category == ExpenseCategory.FUEL && !inferredCard.isNullOrBlank()) {
                fuelCardProgram = inferredCard
            }
            if (draft.category == ExpenseCategory.FUEL) {
                val taxSummary = CabQuickCaptureHelpers.calculateFuelStopTaxSummary(
                    stateCodeRaw = validState ?: draft.stateCode,
                    gallons = draft.gallons,
                    amountCents = draft.amountCents,
                    explicitPricePerGallon = draft.pricePerGallon,
                    receiptTaxRatePerGallon = draft.stateTaxRatePerGallon,
                    receiptTaxPaidCents = draft.stateFuelTaxCents,
                )
                val fuelNote = CabQuickCaptureHelpers.buildFuelStopIftaNote(
                    gallons = draft.gallons,
                    pricePerGallon = draft.pricePerGallon,
                    taxSummary = taxSummary,
                    defGallons = draft.defGallons,
                    extraNote = draft.notes,
                )
                if (!fuelNote.isNullOrBlank()) notes = fuelNote
            } else {
                draft.notes?.let { notes = it }
            }
            paymentMethod = draft.paymentMethod
            taxDeductible = draft.taxDeductible
            recurring = draft.recurring
            validationError = null
            showQuickParseInput = false
            quickParseNote = ""
            aiAutoFillNotice = if (draft.category == ExpenseCategory.FUEL) {
                "Fuel OCR filled gallons, $/gal & state tax — review and tap Save."
            } else {
                "Fields auto-filled by Gemini — review and tap Save."
            }
            onConsumeParseState()
        }
    }

    val parsedCents = parseDollarsToCents(amountText)
    val parsedGallons = gallonsText.trim().toDoubleOrNull()?.takeIf { it > 0.0 }
    val livePpg = if (parsedCents != null && parsedCents > 0L && parsedGallons != null) {
        (parsedCents / 100.0) / parsedGallons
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
                .imePadding(),
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(formScrollState)
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (isEdit) "Edit Expense" else "Log Truck Expense",
                    style = MaterialTheme.typography.headlineSmall,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isEdit && existingExpense != null) {
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("expense_form_delete_button"),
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

            // Receipt Photo Attachment Card (Camera Capture + Gallery + Preview)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .border(
                        1.dp,
                        if (!receiptPhotoBase64.isNullOrBlank()) {
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        RoundedCornerShape(16.dp),
                    )
                    .padding(12.dp)
                    .testTag("expense_receipt_section"),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (!receiptPhotoBase64.isNullOrBlank()) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.PhotoCamera
                            },
                            contentDescription = null,
                            tint = if (!receiptPhotoBase64.isNullOrBlank()) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.receipt_photo_section_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    if (!receiptPhotoBase64.isNullOrBlank()) {
                        Text(
                            text = "Attached",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    } else if (isLoadingReceipt) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                            )
                            Text(
                                text = "Loading…",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                if (!receiptPhotoBase64.isNullOrBlank()) {
                    // Attached Receipt Thumbnail & Quick Actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(12.dp),
                                )
                                .clickable { showReceiptViewer = true }
                                .testTag("expense_receipt_preview_thumbnail"),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (receiptImageBitmap != null) {
                                Image(
                                    bitmap = receiptImageBitmap,
                                    contentDescription = stringResource(R.string.cd_view_receipt_photo),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(76.dp),
                                )
                            } else {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(4.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.65f))
                                    .padding(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ZoomIn,
                                    contentDescription = null,
                                    tint = androidx.compose.ui.graphics.Color.White,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilledTonalButton(
                                    onClick = launchCameraCapture,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("expense_capture_receipt_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PhotoCamera,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = stringResource(R.string.receipt_photo_retake_button),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        receiptPhotoBase64 = null
                                        receiptModified = true
                                        lastCapturedBitmap = null
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("expense_remove_receipt_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.receipt_photo_remove_button),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    val cached = lastCapturedBitmap
                                    if (cached != null) {
                                        aiAutoFillNotice = null
                                        onScanReceiptBitmap(cached)
                                    } else {
                                        val b64 = receiptPhotoBase64
                                        if (!b64.isNullOrBlank()) {
                                            scope.launch {
                                                val bmp = withContext(Dispatchers.IO) {
                                                    decodeBase64ToBitmap(b64)
                                                }
                                                if (bmp != null) {
                                                    lastCapturedBitmap = bmp
                                                    aiAutoFillNotice = null
                                                    onScanReceiptBitmap(bmp)
                                                }
                                            }
                                        }
                                    }
                                },
                                enabled = receiptParseState !is ReceiptParseState.Parsing,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("expense_scan_attached_receipt_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.receipt_photo_scan_ai_button),
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                    }
                } else {
                    // Empty Receipt State: Prominent Camera Capture + Gallery buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalButton(
                            onClick = launchCameraCapture,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.35f)
                                .height(48.dp)
                                .testTag("expense_capture_receipt_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoCamera,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.receipt_photo_take_button),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                pendingGalleryAutoScan = false
                                try {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                } catch (_: Exception) {
                                    validationError = "No photo picker is available on this device."
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(0.75f)
                                .height(48.dp)
                                .testTag("expense_pick_receipt_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = stringResource(R.string.receipt_photo_gallery_button),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Gemini AI Auto-Fill Strip (Receipt Photo Scanner + Quick Text Parse)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f))
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
                        RoundedCornerShape(16.dp),
                    )
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Gemini AI Auto-Fill",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    if (receiptParseState is ReceiptParseState.Parsing) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Reading…",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            pendingGalleryAutoScan = true
                            try {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            } catch (_: Exception) {
                                pendingGalleryAutoScan = false
                                validationError = "No photo picker is available on this device."
                            }
                        },
                        enabled = receiptParseState !is ReceiptParseState.Parsing,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("ai_scan_receipt_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DocumentScanner,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Scan Receipt", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { showQuickParseInput = !showQuickParseInput },
                        enabled = receiptParseState !is ReceiptParseState.Parsing,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("ai_quick_parse_toggle"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Quick Note", style = MaterialTheme.typography.labelMedium)
                    }
                }

                AnimatedVisibility(visible = showQuickParseInput) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = quickParseNote,
                            onValueChange = { quickParseNote = it },
                            placeholder = { Text("e.g., Love's TX 118 gal diesel $438.90") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ai_quick_parse_input"),
                        )
                        Button(
                            onClick = {
                                aiAutoFillNotice = null
                                onQuickParseNote(quickParseNote)
                            },
                            enabled = quickParseNote.isNotBlank() && receiptParseState !is ReceiptParseState.Parsing,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("ai_quick_parse_submit"),
                        ) {
                            Text("Fill")
                        }
                    }
                }

                aiAutoFillNotice?.let { notice ->
                    Text(
                        text = notice,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }

                if (receiptParseState is ReceiptParseState.Error) {
                    Text(
                        text = receiptParseState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }

            // Category picker chips
            Text(
                text = "Category",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ExpenseCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = {
                            selectedCategory = cat
                            if (cat != ExpenseCategory.FUEL) {
                                stateCodeError = null
                                if (validationError == IftaJurisdictionValidator.INVALID_STATE_MESSAGE) {
                                    validationError = null
                                }
                            }
                            if (!isEdit) {
                                recurring = cat.fixedByDefault
                                if (cat == ExpenseCategory.FUEL) {
                                    paymentMethod = PaymentMethod.FUEL_CARD
                                }
                            }
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = cat.icon,
                                contentDescription = null,
                                tint = if (selectedCategory == cat) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    cat.accentColor
                                },
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = { Text(cat.shortLabel) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier.testTag("form_cat_${cat.name.lowercase()}"),
                    )
                }
            }

            // Amount + Date row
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
                    label = { Text("Amount ($)") },
                    prefix = { Text("$") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("expense_amount_input"),
                )

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(0.9f)
                        .height(56.dp)
                        .align(Alignment.CenterVertically)
                        .testTag("expense_date_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarToday,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = formatDateShort(expenseDateMillis),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                    )
                }
            }

            // Description / Title
            OutlinedTextField(
                value = title,
                onValueChange = {
                    if (it.length <= 100) {
                        title = it
                        validationError = null
                    }
                },
                label = { Text("Description") },
                placeholder = {
                    Text(
                        when (selectedCategory) {
                            ExpenseCategory.FUEL -> "e.g., Pilot Diesel + DEF Fill-up"
                            ExpenseCategory.MONTHLY_PAYMENT -> "e.g., Freightliner Monthly Loan"
                            ExpenseCategory.REPAIRS -> "e.g., Alternator & Belt Replacement"
                            ExpenseCategory.TIRES -> "e.g., 2 Drive Tires Mounted"
                            else -> "e.g., ${selectedCategory.label}"
                        }
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardCapitalization.Sentences.let { KeyboardOptions(capitalization = it) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_title_input"),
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

            // Conditional Fuel fields (Gallons, $/gal live preview, IFTA State)
            if (selectedCategory == ExpenseCategory.FUEL) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = gallonsText,
                        onValueChange = { input ->
                            val filtered = input.filter { it.isDigit() || it == '.' }
                            if (filtered.count { it == '.' } <= 1) gallonsText = filtered
                        },
                        label = { Text("Gallons") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("expense_gallons_input"),
                    )
                    val stateFullName = IftaJurisdictionValidator.fullName(stateCode)
                    OutlinedTextField(
                        value = stateCode,
                        onValueChange = { input ->
                            val lettersOnly = input.filter { it.isLetter() }.uppercase(Locale.US).take(2)
                            stateCode = lettersOnly
                            stateCodeError = null
                            if (validationError == IftaJurisdictionValidator.INVALID_STATE_MESSAGE) {
                                validationError = null
                            }
                        },
                        label = { Text("State (IFTA)") },
                        placeholder = { Text("TX") },
                        isError = stateCodeError != null,
                        colors = OutlinedTextFieldDefaults.colors(
                            errorBorderColor = WarningAmber,
                            errorLabelColor = WarningAmber,
                            errorSupportingTextColor = WarningAmber,
                            errorCursorColor = WarningAmber,
                        ),
                        supportingText = when {
                            stateCodeError != null -> {
                                {
                                    Text(
                                        text = stateCodeError!!,
                                        color = WarningAmber,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.testTag("expense_state_error"),
                                    )
                                }
                            }
                            stateFullName != null -> {
                                { Text(stateFullName) }
                            }
                            else -> null
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(0.85f)
                            .testTag("expense_state_input"),
                    )
                }
                val stateSuggestions = remember(stateCode) {
                    if (stateCode.isNotBlank() && !IftaJurisdictionValidator.isValid(stateCode)) {
                        IftaJurisdictionValidator.search(stateCode, limit = 6)
                    } else {
                        emptyList()
                    }
                }
                if (stateSuggestions.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        stateSuggestions.forEach { (code, name) ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    stateCode = code
                                    stateCodeError = null
                                    if (validationError == IftaJurisdictionValidator.INVALID_STATE_MESSAGE) {
                                        validationError = null
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                label = { Text("$code · $name") },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("expense_state_suggestion_${code.lowercase(Locale.US)}"),
                            )
                        }
                    }
                }
                val liveFuelTax = remember(stateCode, parsedGallons, parsedCents, livePpg) {
                    CabQuickCaptureHelpers.calculateFuelStopTaxSummary(
                        stateCodeRaw = stateCode,
                        gallons = parsedGallons,
                        amountCents = parsedCents,
                        explicitPricePerGallon = livePpg,
                    )
                }
                if (livePpg != null || liveFuelTax != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(DieselEmerald.copy(alpha = 0.12f))
                            .border(1.dp, DieselEmerald.copy(alpha = 0.32f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("expense_form_fuel_tax_summary"),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (livePpg != null) {
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "Pump price: $%.3f / gal",
                                    livePpg,
                                ),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = DieselEmeraldDark,
                            )
                        }
                        liveFuelTax?.let { tax ->
                            val taxDetail = buildString {
                                append("${tax.stateCode} IFTA tax: ${String.format(Locale.US, "$%.3f/gal", tax.taxRatePerGallon)}")
                                if (tax.estimatedStateTaxCents > 0L) {
                                    append(" (${formatCurrency(tax.estimatedStateTaxCents)} paid)")
                                }
                                tax.preTaxBasePricePerGallon?.let { base ->
                                    append(" · Net base ${String.format(Locale.US, "$%.3f/gal", base)}")
                                }
                            }
                            Text(
                                text = taxDetail,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Fuel Card / Loyalty Program (shown strictly for Fuel category)
            if (selectedCategory == ExpenseCategory.FUEL) {
                Text(
                    text = "Fuel Card / Loyalty Program",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FUEL_CARD_LOYALTY_PRESETS.forEach { program ->
                        val isSelected = fuelCardProgram.equals(program, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                if (isSelected) {
                                    fuelCardProgram = ""
                                } else {
                                    fuelCardProgram = program
                                    if (!isEdit) {
                                        paymentMethod = PaymentMethod.FUEL_CARD
                                    }
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            label = { Text(program) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag(
                                    "fuel_card_preset_${program.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_")}"
                                ),
                        )
                    }
                }
                OutlinedTextField(
                    value = fuelCardProgram,
                    onValueChange = { if (it.length <= 40) fuelCardProgram = it },
                    label = { Text("Fuel Card / Rewards (Optional)") },
                    placeholder = { Text("Pilot Flying J, Love's, RTS, Mudflap…") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_fuel_card_input"),
                )
            }

            // Vendor + Odometer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = vendor,
                    onValueChange = { if (it.length <= 80) vendor = it },
                    label = { Text("Vendor / Shop / Lender") },
                    placeholder = { Text("Love's, TA, Freightliner…") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("expense_vendor_input"),
                )
                OutlinedTextField(
                    value = odometerText,
                    onValueChange = { odometerText = it.filter { ch -> ch.isDigit() }.take(7) },
                    label = { Text("Odometer") },
                    placeholder = { Text("Miles") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(0.9f)
                        .testTag("expense_odometer_input"),
                )
            }

            // Payment Method
            Text(
                text = "Payment Method",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PaymentMethod.entries.forEach { method ->
                    FilterChip(
                        selected = paymentMethod == method,
                        onClick = { paymentMethod = method },
                        label = { Text(method.label) },
                    )
                }
            }

            // Notes
            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 400) notes = it },
                label = { Text("Notes / Invoice # (Optional)") },
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_notes_input"),
            )

            // Switches: Recurring & Tax Deductible
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tax Deductible", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Include in business write-off total",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = taxDeductible,
                        onCheckedChange = { taxDeductible = it },
                        modifier = Modifier.testTag("expense_tax_switch"),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Fixed / Recurring Cost", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Monthly truck note, insurance, ELD, etc.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = recurring,
                        onCheckedChange = { recurring = it },
                        modifier = Modifier.testTag("expense_recurring_switch"),
                    )
                }
            }

            // End of scrollable form fields
        }

        // Sticky Bottom Action Bar with validation banner + tactile Save Expense button
        val isBusySaving = isSaving || localSubmitPending
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                val liveDuplicateMatch = remember(
                    existingExpenses,
                    amountText,
                    selectedCategory,
                    vendor,
                    title,
                    expenseDateMillis,
                    gallonsText,
                    stateCode,
                    existingExpense?.id,
                ) {
                    if (isEdit) {
                        null
                    } else {
                        DuplicateExpenseDetector.findPotentialDuplicate(
                            existingExpenses = existingExpenses,
                            amountCents = parseDollarsToCents(amountText),
                            category = selectedCategory,
                            vendorOrTitle = vendor.ifBlank { title },
                            dateMillis = expenseDateMillis,
                            gallons = gallonsText.trim().toDoubleOrNull(),
                            stateCode = stateCode.takeIf { it.isNotBlank() },
                            excludeExpenseId = existingExpense?.id,
                        )
                    }
                }
                var duplicateConfirmed by remember(amountText, selectedCategory, vendor, title, expenseDateMillis) {
                    mutableStateOf(false)
                }

                if (liveDuplicateMatch != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = WarningAmber.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, WarningAmber.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .testTag("expense_form_duplicate_warning"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "Possible Duplicate Expense",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Matches ${liveDuplicateMatch.summary}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                validationError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("expense_form_validation_error"),
                    )
                }

                TactilePrimaryButton(
                    text = when {
                        isEdit -> "Save Changes"
                        liveDuplicateMatch != null && duplicateConfirmed -> "Save Anyway"
                        else -> "Save Expense"
                    },
                    isLoading = isBusySaving,
                    loadingText = "Saving…",
                    onClick = {
                        val cents = parseDollarsToCents(amountText)
                        val cleanTitle = title.trim().ifEmpty { selectedCategory.label }
                        val gal = gallonsText.trim().toDoubleOrNull()
                        val odo = odometerText.trim().toLongOrNull()
                        val trimmedState = IftaJurisdictionValidator.normalize(stateCode)
                        val invalidFuelState = selectedCategory == ExpenseCategory.FUEL &&
                            trimmedState.isNotEmpty() &&
                            !IftaJurisdictionValidator.isValid(trimmedState)

                        when {
                            cents == null || cents < 1L -> {
                                validationError = "Enter an expense amount greater than $0.00."
                            }
                            cents > 1_000_000_000L -> {
                                validationError = "Amount exceeds maximum allowed value."
                            }
                            gal != null && (gal < 0.0 || gal > 10_000.0) -> {
                                validationError = "Gallons must be between 0 and 10,000."
                            }
                            invalidFuelState -> {
                                stateCodeError = IftaJurisdictionValidator.INVALID_STATE_MESSAGE
                                validationError = IftaJurisdictionValidator.INVALID_STATE_MESSAGE
                            }
                            odo != null && (odo < 0L || odo > 5_000_000L) -> {
                                validationError = "Odometer must be between 0 and 5,000,000 miles."
                            }
                            liveDuplicateMatch != null && !duplicateConfirmed -> {
                                duplicateConfirmed = true
                                validationError = "Possible duplicate detected — tap 'Save Anyway' to confirm."
                            }
                            else -> {
                                stateCodeError = null
                                validationError = null
                                localSubmitPending = true
                                val resolvedTruckExists = selectedTruckId == FLEET_GENERAL_TRUCK_ID ||
                                    trucks.any { it.id == selectedTruckId }
                                val finalTruckId = if (resolvedTruckExists) selectedTruckId else FLEET_GENERAL_TRUCK_ID
                                val finalTruckName = if (resolvedTruckExists) selectedTruckName else FLEET_GENERAL_TRUCK_NAME
                                val model = (existingExpense ?: Expense()).copy(
                                    truckId = finalTruckId,
                                    truckName = finalTruckName,
                                    category = selectedCategory.name,
                                    title = cleanTitle,
                                    amountCents = cents,
                                    expenseDateMillis = expenseDateMillis,
                                    vendor = vendor.trim().takeIf { it.isNotEmpty() },
                                    notes = notes.trim().takeIf { it.isNotEmpty() },
                                    paymentMethod = paymentMethod.name,
                                    recurring = recurring,
                                    taxDeductible = taxDeductible,
                                    gallons = if (selectedCategory == ExpenseCategory.FUEL) gal?.takeIf { it > 0.0 } else null,
                                    odometerMiles = odo,
                                    stateCode = if (selectedCategory == ExpenseCategory.FUEL) {
                                        IftaJurisdictionValidator.normalizeValidOrNull(trimmedState)
                                    } else {
                                        null
                                    },
                                    fuelCardProgram = if (selectedCategory == ExpenseCategory.FUEL) {
                                        fuelCardProgram.trim().takeIf { it.isNotEmpty() }
                                    } else {
                                        null
                                    },
                                    hasReceipt = !receiptPhotoBase64.isNullOrBlank() ||
                                        (!receiptModified && (existingExpense?.hasReceiptPhoto == true)),
                                    receiptPhotoBase64 = receiptPhotoBase64?.takeIf { it.isNotBlank() },
                                )
                                onSave(model, isEdit, receiptModified || !isEdit)
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_form_save_button"),
                )
            }
        }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = expenseDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { expenseDateMillis = it }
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

    if (showReceiptViewer && !receiptPhotoBase64.isNullOrBlank()) {
        ReceiptPhotoViewerDialog(
            title = title.trim().ifEmpty { selectedCategory.label },
            subtitle = formatDateShort(expenseDateMillis),
            receiptPhotoBase64 = receiptPhotoBase64!!,
            onDismiss = { showReceiptViewer = false },
            onRetakeWithCamera = {
                showReceiptViewer = false
                launchCameraCapture()
            },
            onRemovePhoto = {
                showReceiptViewer = false
                receiptPhotoBase64 = null
                receiptModified = true
                lastCapturedBitmap = null
            },
        )
    }

    if (showDeleteConfirm && existingExpense != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Expense?") },
            text = { Text("Remove \"${existingExpense.title}\" from your fleet ledger? You can tap Undo right after deleting.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(existingExpense.id)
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
