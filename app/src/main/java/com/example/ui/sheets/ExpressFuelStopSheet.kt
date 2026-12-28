package com.example.ui.sheets

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CabQuickCaptureHelpers
import com.example.data.DuplicateExpenseDetector
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.FLEET_GENERAL_TRUCK_ID
import com.example.data.FLEET_GENERAL_TRUCK_NAME
import com.example.data.FUEL_CARD_LOYALTY_PRESETS
import com.example.data.FuelStopTaxSummary
import com.example.data.IftaJurisdictionValidator
import com.example.data.PaymentMethod
import com.example.data.QuickFuelDefaults
import com.example.data.Truck
import com.example.data.formatCurrency
import com.example.data.formatDollarsInput
import com.example.data.formatNumber
import com.example.data.parseDollarsToCents
import com.example.ui.components.TactilePrimaryButton
import com.example.ui.components.decodeReceiptUriToBitmap
import com.example.ui.components.encodeReceiptBitmapToBase64
import com.example.ui.components.rememberCameraReceiptCapture
import com.example.ui.components.rememberReceiptImageBitmap
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.AsphaltSlate
import com.example.ui.theme.DieselEmerald
import com.example.ui.theme.DieselEmeraldDark
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.ReceiptParseState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpressFuelStopSheet(
    trucks: List<Truck>,
    initialTruckId: String?,
    quickDefaults: QuickFuelDefaults,
    isSaving: Boolean,
    receiptParseState: ReceiptParseState,
    initialReceiptBase64: String? = null,
    initialCaptureError: String? = null,
    onToggleAutoLogOcr: (Boolean) -> Unit = {},
    onScanReceiptBitmap: (Bitmap) -> Unit,
    onConsumeParseState: () -> Unit,
    onOpenFullExpenseForm: () -> Unit,
    onDismiss: () -> Unit,
    onSaveFuelStop: (
        expense: Expense,
        fuelCardProgram: String?,
        stateCode: String?,
        toastSummary: String?,
    ) -> Unit,
    existingExpenses: List<Expense> = emptyList(),
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val activeTrucks = remember(trucks) { trucks.filter { !it.archived } }
    val defaultTruck = remember(activeTrucks, initialTruckId) {
        activeTrucks.firstOrNull { it.id == initialTruckId } ?: activeTrucks.firstOrNull()
    }

    var selectedTruckId by remember { mutableStateOf(defaultTruck?.id ?: FLEET_GENERAL_TRUCK_ID) }
    var vendorText by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var gallonsText by remember { mutableStateOf("") }
    var pricePerGallonText by remember { mutableStateOf("") }
    var stateCodeText by remember { mutableStateOf(quickDefaults.lastStateCode.orEmpty()) }
    var customTaxRateText by remember { mutableStateOf("") }
    var ocrTaxPaidCents by remember { mutableStateOf<Long?>(null) }
    var defGallons by remember { mutableStateOf<Double?>(null) }
    var ocrExtraNote by remember { mutableStateOf<String?>(null) }
    var odometerText by remember { mutableStateOf("") }
    var fuelCardProgram by remember { mutableStateOf(quickDefaults.lastFuelCardProgram.orEmpty()) }
    var receiptPhotoBase64 by remember(initialReceiptBase64) { mutableStateOf(initialReceiptBase64) }
    var ocrStatusBanner by remember { mutableStateOf<String?>(null) }
    var captureError by remember(initialCaptureError) { mutableStateOf(initialCaptureError) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var stateValidationError by remember { mutableStateOf<String?>(null) }
    var showTaxRateEditor by remember { mutableStateOf(false) }
    var hasAutoLoggedThisScan by remember { mutableStateOf(false) }
    var duplicateConfirmed by remember(amountText, vendorText, gallonsText, stateCodeText) {
        mutableStateOf(false)
    }

    val selectedTruck = activeTrucks.firstOrNull { it.id == selectedTruckId }

    val parsedAmountCents = parseDollarsToCents(amountText)
    val parsedGallons = gallonsText.toDoubleOrNull()?.takeIf { it > 0.0 }
    val parsedPpg = pricePerGallonText.toDoubleOrNull()?.takeIf { it > 0.0 }
    val customTaxRate = customTaxRateText.toDoubleOrNull()?.takeIf { it >= 0.0 && it <= 5.0 }

    val effectivePpg = parsedPpg ?: if (parsedAmountCents != null && parsedAmountCents > 0L && parsedGallons != null) {
        (parsedAmountCents / 100.0) / parsedGallons
    } else {
        null
    }

    val liveTaxSummary = remember(
        stateCodeText,
        parsedGallons,
        parsedAmountCents,
        effectivePpg,
        customTaxRate,
        ocrTaxPaidCents,
    ) {
        CabQuickCaptureHelpers.calculateFuelStopTaxSummary(
            stateCodeRaw = stateCodeText,
            gallons = parsedGallons,
            amountCents = parsedAmountCents,
            explicitPricePerGallon = effectivePpg,
            receiptTaxRatePerGallon = customTaxRate,
            receiptTaxPaidCents = if (customTaxRate == null) ocrTaxPaidCents else null,
        )
    }

    fun buildFuelExpenseAndSave(
        cents: Long,
        gallons: Double?,
        ppg: Double?,
        cleanState: String,
        vendor: String?,
        card: String?,
        odometer: Long?,
        taxSummary: FuelStopTaxSummary?,
        defGal: Double?,
        extraNote: String?,
        isAutoLogged: Boolean,
    ) {
        val chosenTruck = activeTrucks.firstOrNull { it.id == selectedTruckId }
        val cleanVendor = vendor?.trim()?.takeIf { it.isNotEmpty() }
        val cleanCard = card?.trim()?.takeIf { it.isNotEmpty() }
        val stopTitle = when {
            cleanVendor != null && cleanState.isNotEmpty() -> "$cleanVendor Fuel ($cleanState)"
            cleanVendor != null -> "$cleanVendor Fuel"
            cleanState.isNotEmpty() -> "Diesel Fill-Up ($cleanState)"
            else -> "Diesel Fill-Up"
        }
        val auditNote = CabQuickCaptureHelpers.buildFuelStopIftaNote(
            gallons = gallons,
            pricePerGallon = ppg,
            taxSummary = taxSummary,
            defGallons = defGal,
            extraNote = extraNote,
        )
        val expense = Expense(
            truckId = chosenTruck?.id ?: FLEET_GENERAL_TRUCK_ID,
            truckName = chosenTruck?.name ?: FLEET_GENERAL_TRUCK_NAME,
            category = ExpenseCategory.FUEL.name,
            title = stopTitle,
            amountCents = cents,
            expenseDateMillis = System.currentTimeMillis(),
            vendor = cleanVendor,
            notes = auditNote,
            paymentMethod = if (cleanCard != null) PaymentMethod.FUEL_CARD.name else PaymentMethod.CREDIT_CARD.name,
            recurring = false,
            taxDeductible = true,
            gallons = gallons?.takeIf { it > 0.0 },
            odometerMiles = odometer?.takeIf { it > 0L },
            stateCode = cleanState.takeIf { it.isNotEmpty() },
            fuelCardProgram = cleanCard,
            hasReceipt = !receiptPhotoBase64.isNullOrBlank(),
            receiptPhotoBase64 = receiptPhotoBase64,
        )

        val toastSummary = buildString {
            append(if (isAutoLogged) "OCR Auto-Logged: " else "Fuel Logged: ")
            if (gallons != null && gallons > 0.0 && ppg != null && ppg > 0.0) {
                append(String.format(Locale.US, "%.1f gal @ $%.3f/gal", gallons, ppg))
            } else {
                append(formatCurrency(cents))
            }
            if (taxSummary != null && taxSummary.estimatedStateTaxCents > 0L) {
                append(" · ${taxSummary.stateCode} tax ${formatCurrency(taxSummary.estimatedStateTaxCents)}")
            } else if (cleanState.isNotEmpty()) {
                append(" · $cleanState IFTA")
            }
        }
        onSaveFuelStop(expense, cleanCard, cleanState.takeIf { it.isNotEmpty() }, toastSummary)
    }

    val launchCameraCapture = rememberCameraReceiptCapture(
        onCaptured = { bitmap, base64 ->
            receiptPhotoBase64 = base64
            captureError = null
            ocrStatusBanner = null
            hasAutoLoggedThisScan = false
            onScanReceiptBitmap(bitmap)
        },
        onError = { err -> captureError = err },
    )

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val decoded = withContext(Dispatchers.IO) {
                    val bitmap = decodeReceiptUriToBitmap(context, uri)
                    val base64 = bitmap?.let { encodeReceiptBitmapToBase64(it) }
                    if (bitmap != null && base64 != null) bitmap to base64 else null
                }
                if (decoded != null) {
                    receiptPhotoBase64 = decoded.second
                    captureError = null
                    ocrStatusBanner = null
                    hasAutoLoggedThisScan = false
                    onScanReceiptBitmap(decoded.first)
                } else {
                    captureError = "Could not load selected receipt image."
                }
            }
        }
    }

    // Apply OCR draft as soon as Gemini finishes parsing the fuel receipt
    LaunchedEffect(receiptParseState) {
        if (receiptParseState is ReceiptParseState.Success) {
            val draft = receiptParseState.draft
            val resolvedCents = draft.amountCents?.takeIf { it > 0L }
            val resolvedGallons = draft.gallons?.takeIf { it > 0.0 }
            val resolvedPpg = draft.pricePerGallon?.takeIf { it > 0.0 }
                ?: if (resolvedCents != null && resolvedGallons != null) {
                    (resolvedCents / 100.0) / resolvedGallons
                } else {
                    null
                }

            resolvedCents?.let { amountText = formatDollarsInput(it) }
            resolvedGallons?.let { gallonsText = String.format(Locale.US, "%.2f", it) }
            resolvedPpg?.let { pricePerGallonText = String.format(Locale.US, "%.3f", it) }

            val resolvedVendor = draft.vendor?.takeIf { it.isNotBlank() }
                ?: draft.title.takeIf { it.isNotBlank() && !it.equals("Truck Expense", ignoreCase = true) }
            resolvedVendor?.let { vendorText = it }

            val resolvedCard = draft.fuelCardProgram?.takeIf { it.isNotBlank() }
                ?: resolvedVendor?.let { CabQuickCaptureHelpers.inferFuelCardFromVendor(it) }
                ?: fuelCardProgram.takeIf { it.isNotBlank() }
            if (!resolvedCard.isNullOrBlank()) {
                fuelCardProgram = resolvedCard
            }

            val parsedValidState = draft.stateCode
                ?.let { IftaJurisdictionValidator.normalizeValidOrNull(it) }
            if (parsedValidState != null) {
                stateCodeText = parsedValidState
                stateValidationError = null
            }

            draft.stateTaxRatePerGallon?.takeIf { it >= 0.0 }?.let { rate ->
                customTaxRateText = String.format(Locale.US, "%.3f", rate)
            }
            ocrTaxPaidCents = draft.stateFuelTaxCents
            defGallons = draft.defGallons
            ocrExtraNote = draft.notes
            draft.odometerMiles?.takeIf { it > 0L }?.let { odometerText = it.toString() }

            val effectiveState = parsedValidState
                ?: IftaJurisdictionValidator.normalizeValidOrNull(stateCodeText)
                ?: ""

            val ocrTaxSummary = CabQuickCaptureHelpers.calculateFuelStopTaxSummary(
                stateCodeRaw = effectiveState,
                gallons = resolvedGallons,
                amountCents = resolvedCents,
                explicitPricePerGallon = resolvedPpg,
                receiptTaxRatePerGallon = draft.stateTaxRatePerGallon,
                receiptTaxPaidCents = draft.stateFuelTaxCents,
            )

            validationError = null
            onConsumeParseState()

            val ocrDuplicate = DuplicateExpenseDetector.findPotentialDuplicate(
                existingExpenses = existingExpenses,
                amountCents = resolvedCents,
                category = ExpenseCategory.FUEL,
                vendorOrTitle = resolvedVendor,
                dateMillis = System.currentTimeMillis(),
                gallons = resolvedGallons,
                stateCode = effectiveState.takeIf { it.isNotBlank() },
            )

            // True 1-tap auto-log: when Auto-Log is enabled, OCR cleanly extracted
            // total, gallons, and a valid 2-letter IFTA state, AND no duplicate exists, log automatically!
            if (
                quickDefaults.autoLogCleanOcr &&
                !hasAutoLoggedThisScan &&
                !isSaving &&
                ocrDuplicate == null &&
                resolvedCents != null &&
                resolvedCents > 0L &&
                resolvedGallons != null &&
                resolvedGallons > 0.0 &&
                parsedValidState != null
            ) {
                hasAutoLoggedThisScan = true
                buildFuelExpenseAndSave(
                    cents = resolvedCents,
                    gallons = resolvedGallons,
                    ppg = resolvedPpg,
                    cleanState = parsedValidState,
                    vendor = resolvedVendor,
                    card = resolvedCard,
                    odometer = draft.odometerMiles,
                    taxSummary = ocrTaxSummary,
                    defGal = draft.defGallons,
                    extraNote = draft.notes,
                    isAutoLogged = true,
                )
            } else {
                ocrStatusBanner = when {
                    ocrDuplicate != null -> "Possible duplicate receipt found — review warning before saving"
                    parsedValidState == null -> "OCR filled fuel receipt — confirm 2-letter IFTA state & Save"
                    else -> "OCR read gallons, $/gal & ${parsedValidState} tax — verify & Save"
                }
            }
        }
    }

    val liveDuplicateMatch = remember(
        existingExpenses,
        parsedAmountCents,
        parsedGallons,
        effectivePpg,
        vendorText,
        stateCodeText,
    ) {
        val candidateCents = parsedAmountCents
            ?: if (parsedGallons != null && effectivePpg != null) {
                (parsedGallons * effectivePpg * 100.0).roundToLong()
            } else {
                null
            }
        DuplicateExpenseDetector.findPotentialDuplicate(
            existingExpenses = existingExpenses,
            amountCents = candidateCents,
            category = ExpenseCategory.FUEL,
            vendorOrTitle = vendorText,
            dateMillis = System.currentTimeMillis(),
            gallons = parsedGallons,
            stateCode = stateCodeText.takeIf { it.isNotBlank() },
        )
    }

    val receiptBitmap = rememberReceiptImageBitmap(receiptPhotoBase64)
    val stateSuggestions: List<String> = remember(stateCodeText) {
        val clean = stateCodeText.trim().uppercase(Locale.US)
        if (clean.isEmpty() || IftaJurisdictionValidator.isValid(clean)) {
            emptyList()
        } else {
            IftaJurisdictionValidator.allJurisdictions
                .map { it.first }
                .filter { it.startsWith(clean) }
                .take(6)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .testTag("express_fuel_stop_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Sheet Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalGasStation,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column {
                        Text(
                            text = "1-Tap Fuel Stop OCR",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Auto-logs gallons, $/gal & state IFTA tax",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("express_fuel_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close Fuel Stop OCR",
                    )
                }
            }

            // Camera-First AI Receipt OCR Hero Panel
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AsphaltDeep,
                border = BorderStroke(
                    1.dp,
                    if (receiptBitmap != null) DieselEmeraldDark.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.12f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = launchCameraCapture,
                            enabled = receiptParseState !is ReceiptParseState.Parsing,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier
                                .weight(1.4f)
                                .heightIn(min = 48.dp)
                                .testTag("express_fuel_snap_ocr_button"),
                        ) {
                            if (receiptParseState is ReceiptParseState.Parsing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Parsing Fuel OCR…", maxLines = 1)
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoCamera,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (receiptBitmap == null) "Snap Receipt" else "Retake",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                try {
                                    galleryPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                } catch (_: Exception) {
                                    captureError = "Photo picker unavailable on this device."
                                }
                            },
                            enabled = receiptParseState !is ReceiptParseState.Parsing,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("express_fuel_gallery_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Gallery", maxLines = 1)
                        }
                    }

                    // Auto-Log toggle for hands-free 1-tap fuel capture
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(AsphaltSlate)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Auto-log complete OCR scans",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                            )
                            Text(
                                text = "Saves immediately when gallons, $/gal & state read cleanly",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFB4C3D4),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = quickDefaults.autoLogCleanOcr,
                            onCheckedChange = onToggleAutoLogOcr,
                            modifier = Modifier.testTag("express_fuel_auto_log_switch"),
                        )
                    }

                    if (receiptBitmap != null || ocrStatusBanner != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(AsphaltSlate)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (receiptBitmap != null) {
                                Image(
                                    bitmap = receiptBitmap,
                                    contentDescription = "Fuel receipt preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = if (ocrStatusBanner != null) Icons.Rounded.AutoAwesome else Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = DieselEmeraldDark,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        text = ocrStatusBanner ?: if (receiptParseState is ReceiptParseState.Parsing) {
                                            "Extracting gallons, $/gal & state fuel tax…"
                                        } else {
                                            "Receipt attached"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 2,
                                    )
                                }
                            }
                        }
                    }

                    val errorText = captureError ?: (receiptParseState as? ReceiptParseState.Error)?.message
                    if (!errorText.isNullOrBlank()) {
                        Text(
                            text = errorText,
                            style = MaterialTheme.typography.labelSmall,
                            color = WarningAmber,
                        )
                    }
                }
            }

            // 1-Tap Truck Stop Presets (auto-fills vendor + matching fuel card)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CabQuickCaptureHelpers.FUEL_STOP_PRESETS.forEach { (label, cardName) ->
                    val selected = vendorText.equals(label, ignoreCase = true)
                    FilterChip(
                        selected = selected,
                        onClick = {
                            vendorText = label
                            fuelCardProgram = cardName
                        },
                        shape = RoundedCornerShape(8.dp),
                        label = { Text(label, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("express_fuel_preset_${label.lowercase(Locale.US).replace(" ", "_")}"),
                    )
                }
            }

            // 3-Way Linked Fuel Inputs: Total ($), Gallons, and $/Gal
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        val clean = input.filter { it.isDigit() || it == '.' }
                        if (clean.count { it == '.' } <= 1) {
                            amountText = clean
                            validationError = null
                            val newCents = parseDollarsToCents(clean)
                            val gal = gallonsText.toDoubleOrNull()?.takeIf { it > 0.0 }
                            val ppg = pricePerGallonText.toDoubleOrNull()?.takeIf { it > 0.0 }
                            if (newCents != null && newCents > 0L) {
                                if (gal != null) {
                                    pricePerGallonText = String.format(Locale.US, "%.3f", (newCents / 100.0) / gal)
                                } else if (ppg != null) {
                                    gallonsText = String.format(Locale.US, "%.2f", (newCents / 100.0) / ppg)
                                }
                            }
                        }
                    },
                    label = { Text("Total ($)") },
                    placeholder = { Text("485.50") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1.05f)
                        .testTag("express_fuel_amount_input"),
                )
                OutlinedTextField(
                    value = gallonsText,
                    onValueChange = { input ->
                        val clean = input.filter { it.isDigit() || it == '.' }
                        if (clean.count { it == '.' } <= 1) {
                            gallonsText = clean
                            validationError = null
                            val gal = clean.toDoubleOrNull()?.takeIf { it > 0.0 }
                            val cents = parseDollarsToCents(amountText)?.takeIf { it > 0L }
                            val ppg = pricePerGallonText.toDoubleOrNull()?.takeIf { it > 0.0 }
                            if (gal != null) {
                                if (cents != null) {
                                    pricePerGallonText = String.format(Locale.US, "%.3f", (cents / 100.0) / gal)
                                } else if (ppg != null) {
                                    amountText = formatDollarsInput((gal * ppg * 100.0).roundToLong())
                                }
                            }
                        }
                    },
                    label = { Text("Gallons") },
                    placeholder = { Text("126.4") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("express_fuel_gallons_input"),
                )
                OutlinedTextField(
                    value = pricePerGallonText,
                    onValueChange = { input ->
                        val clean = input.filter { it.isDigit() || it == '.' }
                        if (clean.count { it == '.' } <= 1) {
                            pricePerGallonText = clean
                            validationError = null
                            val ppg = clean.toDoubleOrNull()?.takeIf { it > 0.0 }
                            val gal = gallonsText.toDoubleOrNull()?.takeIf { it > 0.0 }
                            val cents = parseDollarsToCents(amountText)?.takeIf { it > 0L }
                            if (ppg != null) {
                                if (gal != null) {
                                    amountText = formatDollarsInput((gal * ppg * 100.0).roundToLong())
                                } else if (cents != null) {
                                    gallonsText = String.format(Locale.US, "%.2f", (cents / 100.0) / ppg)
                                }
                            }
                        }
                    },
                    label = { Text("$/Gal") },
                    placeholder = { Text("3.841") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(0.95f)
                        .testTag("express_fuel_ppg_input"),
                )
            }

            // State (IFTA) & Odometer Side-by-Side
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = stateCodeText,
                    onValueChange = { input ->
                        stateCodeText = input.filter { it.isLetter() }.uppercase(Locale.US).take(2)
                        stateValidationError = null
                        customTaxRateText = ""
                        ocrTaxPaidCents = null
                    },
                    label = { Text("State (IFTA)") },
                    placeholder = { Text("TX") },
                    isError = stateValidationError != null,
                    supportingText = stateValidationError?.let { msg ->
                        { Text(text = msg, color = WarningAmber) }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        errorBorderColor = WarningAmber,
                        errorLabelColor = WarningAmber,
                        errorSupportingTextColor = WarningAmber,
                    ),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier
                        .weight(0.85f)
                        .testTag("express_fuel_state_input"),
                )
                OutlinedTextField(
                    value = odometerText,
                    onValueChange = { input ->
                        odometerText = input.filter { it.isDigit() }.take(7)
                    },
                    label = { Text("Odometer") },
                    placeholder = {
                        Text(
                            selectedTruck?.odometerMiles?.takeIf { it > 0L }?.let { formatNumber(it) } ?: "Optional"
                        )
                    },
                    supportingText = selectedTruck?.odometerMiles?.takeIf { it > 0L }?.let { last ->
                        { Text("Last: ${formatNumber(last)} mi") }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1.15f)
                        .testTag("express_fuel_odometer_input"),
                )
            }

            if (stateSuggestions.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    stateSuggestions.forEach { code ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                stateCodeText = code
                                stateValidationError = null
                                customTaxRateText = ""
                                ocrTaxPaidCents = null
                            },
                            shape = RoundedCornerShape(8.dp),
                            label = {
                                Text(
                                    text = code,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                )
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
            }

            // Live State Fuel Tax & Net Base Price Card
            AnimatedVisibility(visible = liveTaxSummary != null) {
                liveTaxSummary?.let { tax ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DieselEmerald.copy(alpha = 0.11f),
                        border = BorderStroke(1.dp, DieselEmerald.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("express_fuel_state_tax_card"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ReceiptLong,
                                        contentDescription = null,
                                        tint = DieselEmeraldDark,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "${tax.stateCode} · ${tax.stateName} Fuel Tax",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                TextButton(
                                    onClick = { showTaxRateEditor = !showTaxRateEditor },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("express_fuel_edit_tax_rate_button"),
                                ) {
                                    Text(
                                        text = if (showTaxRateEditor) "Done" else if (tax.isFromReceiptOcr) "OCR Rate" else "Edit Rate",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = DieselEmeraldDark,
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FuelTaxMetricCell(
                                    label = "TAX RATE",
                                    value = String.format(Locale.US, "$%.3f/gal", tax.taxRatePerGallon),
                                    testTag = "express_fuel_tax_rate_value",
                                    modifier = Modifier.weight(1f),
                                )
                                FuelTaxMetricCell(
                                    label = "STATE TAX PAID",
                                    value = if (tax.estimatedStateTaxCents > 0L) {
                                        formatCurrency(tax.estimatedStateTaxCents)
                                    } else {
                                        "$0.00"
                                    },
                                    testTag = "express_fuel_tax_paid_value",
                                    modifier = Modifier.weight(1f),
                                )
                                FuelTaxMetricCell(
                                    label = "NET BASE $/GAL",
                                    value = tax.preTaxBasePricePerGallon?.let {
                                        String.format(Locale.US, "$%.3f", it)
                                    } ?: "—",
                                    testTag = "express_fuel_net_base_ppg",
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            if (!tax.surchargeNote.isNullOrBlank()) {
                                Text(
                                    text = tax.surchargeNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            if (showTaxRateEditor) {
                                OutlinedTextField(
                                    value = customTaxRateText,
                                    onValueChange = { input ->
                                        val clean = input.filter { it.isDigit() || it == '.' }
                                        if (clean.count { it == '.' } <= 1) {
                                            customTaxRateText = clean
                                        }
                                    },
                                    label = { Text("Override ${tax.stateCode} Tax Rate ($/gal)") },
                                    placeholder = {
                                        Text(String.format(Locale.US, "%.3f", tax.taxRatePerGallon))
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("express_fuel_custom_tax_rate_input"),
                                )
                            }
                        }
                    }
                }
            }

            // Truck Stop / Station Name
            OutlinedTextField(
                value = vendorText,
                onValueChange = { input ->
                    vendorText = input
                    if (fuelCardProgram.isBlank()) {
                        CabQuickCaptureHelpers.inferFuelCardFromVendor(input)?.let { inferred ->
                            fuelCardProgram = inferred
                        }
                    }
                },
                label = { Text("Truck Stop / Station") },
                placeholder = { Text("Pilot #418, Love's, TA…") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("express_fuel_vendor_input"),
            )

            // Truck Selector Chips (only when 2+ trucks exist)
            if (activeTrucks.size > 1) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "TRUCK",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 0.7.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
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
                                onClick = { selectedTruckId = truck.id },
                                shape = RoundedCornerShape(8.dp),
                                label = { Text(truck.name, maxLines = 1) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                }
            }

            // Fuel Card / Loyalty Program Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "FUEL CARD / LOYALTY",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        letterSpacing = 0.7.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FUEL_CARD_LOYALTY_PRESETS.forEach { preset ->
                        val isSelected = fuelCardProgram.equals(preset, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                fuelCardProgram = if (isSelected) "" else preset
                            },
                            shape = RoundedCornerShape(8.dp),
                            label = { Text(preset, maxLines = 1) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
            }

            if (liveDuplicateMatch != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = WarningAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("express_fuel_duplicate_warning"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = "Duplicate receipt warning",
                            tint = WarningAmber,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "Possible Duplicate Receipt",
                                style = MaterialTheme.typography.labelLarge,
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
            }

            if (!validationError.isNullOrBlank()) {
                Text(
                    text = validationError.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = WarningAmber,
                )
            }

            // Primary Tactile Save CTA
            TactilePrimaryButton(
                text = if (liveDuplicateMatch != null && duplicateConfirmed) "Save Anyway" else "Save Fuel Stop",
                onClick = {
                    val cents = parseDollarsToCents(amountText)
                        ?: if (parsedGallons != null && effectivePpg != null) {
                            (parsedGallons * effectivePpg * 100.0).roundToLong()
                        } else {
                            null
                        }
                    val cleanState = stateCodeText.trim().uppercase(Locale.US)
                    if (cents == null || cents <= 0L) {
                        validationError = "Enter a valid fuel total above $0.00"
                        return@TactilePrimaryButton
                    }
                    if (cleanState.isNotEmpty() && !IftaJurisdictionValidator.isValid(cleanState)) {
                        stateValidationError = "Use a 2-letter state like TX"
                        return@TactilePrimaryButton
                    }
                    if (liveDuplicateMatch != null && !duplicateConfirmed) {
                        duplicateConfirmed = true
                        validationError = "Possible duplicate found — tap 'Save Anyway' to confirm this is a separate fill-up."
                        return@TactilePrimaryButton
                    }
                    buildFuelExpenseAndSave(
                        cents = cents,
                        gallons = parsedGallons,
                        ppg = effectivePpg,
                        cleanState = cleanState,
                        vendor = vendorText,
                        card = fuelCardProgram,
                        odometer = odometerText.toLongOrNull(),
                        taxSummary = liveTaxSummary,
                        defGal = defGallons,
                        extraNote = ocrExtraNote,
                        isAutoLogged = false,
                    )
                },
                enabled = receiptParseState !is ReceiptParseState.Parsing,
                isLoading = isSaving,
                loadingText = "Saving Fuel Stop…",
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("express_fuel_save_button"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
            ) {
                TextButton(
                    onClick = onOpenFullExpenseForm,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("express_fuel_open_full_form"),
                ) {
                    Text(
                        text = "Need date, notes, or another category? Open Full Form",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun FuelTaxMetricCell(
    label: String,
    value: String,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                letterSpacing = 0.5.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
            ),
            color = DieselEmeraldDark,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag(testTag),
        )
    }
}
