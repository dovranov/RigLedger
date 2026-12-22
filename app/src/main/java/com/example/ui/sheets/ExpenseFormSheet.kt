package com.example.ui.sheets

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DocumentScanner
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.FLEET_GENERAL_TRUCK_ID
import com.example.data.FLEET_GENERAL_TRUCK_NAME
import com.example.data.PaymentMethod
import com.example.data.Truck
import com.example.data.formatDateShort
import com.example.data.formatDollarsInput
import com.example.data.parseDollarsToCents
import com.example.ui.theme.MonoFontFamily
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
    onScanReceiptBitmap: (Bitmap) -> Unit,
    onQuickParseNote: (String) -> Unit,
    onConsumeParseState: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (Expense, Boolean) -> Unit,
    onDelete: (String) -> Unit,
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

    var validationError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showQuickParseInput by remember { mutableStateOf(false) }
    var quickParseNote by remember { mutableStateOf("") }
    var aiAutoFillNotice by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val bitmap = withContext(Dispatchers.IO) {
                    try {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            val source = ImageDecoder.createSource(context.contentResolver, uri)
                            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                            }
                        } else {
                            context.contentResolver.openInputStream(uri)?.use { stream ->
                                BitmapFactory.decodeStream(stream)
                            }
                        }
                    } catch (_: Exception) {
                        null
                    }
                }
                if (bitmap != null) {
                    aiAutoFillNotice = null
                    onScanReceiptBitmap(bitmap)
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
            draft.stateCode?.let { stateCode = it }
            draft.notes?.let { notes = it }
            paymentMethod = draft.paymentMethod
            taxDeductible = draft.taxDeductible
            recurring = draft.recurring
            validationError = null
            showQuickParseInput = false
            quickParseNote = ""
            aiAutoFillNotice = "Fields auto-filled by Gemini — review and tap Save."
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
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = receiptParseState !is ReceiptParseState.Parsing,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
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
                            .height(44.dp)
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
                    OutlinedTextField(
                        value = stateCode,
                        onValueChange = { input ->
                            if (input.length <= 4) stateCode = input.uppercase()
                        },
                        label = { Text("State (IFTA)") },
                        placeholder = { Text("TX") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(0.75f)
                            .testTag("expense_state_input"),
                    )
                }
                if (livePpg != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = String.format(
                                Locale.US,
                                "Calculated fuel rate: $%.3f / gallon",
                                livePpg,
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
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

            validationError?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            // Save Button
            Button(
                onClick = {
                    val cents = parseDollarsToCents(amountText)
                    val cleanTitle = title.trim().ifEmpty { selectedCategory.label }
                    val gal = gallonsText.trim().toDoubleOrNull()
                    val odo = odometerText.trim().toLongOrNull()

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
                        odo != null && (odo < 0L || odo > 5_000_000L) -> {
                            validationError = "Odometer must be between 0 and 5,000,000 miles."
                        }
                        else -> {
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
                                    stateCode.trim().uppercase().takeIf { it.isNotEmpty() }
                                } else {
                                    null
                                },
                            )
                            onSave(model, isEdit)
                        }
                    }
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("expense_form_save_button"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text(
                        text = if (isEdit) "Save Changes" else "Save Expense",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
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

    if (showDeleteConfirm && existingExpense != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Expense?") },
            text = { Text("Remove \"${existingExpense.title}\" from your fleet ledger? This cannot be undone.") },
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
