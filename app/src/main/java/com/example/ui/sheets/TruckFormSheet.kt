package com.example.ui.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Truck
import com.example.data.formatDollarsInput
import com.example.data.parseDollarsToCents

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TruckFormSheet(
    existingTruck: Truck?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (Truck, Boolean) -> Unit,
    onDelete: (String) -> Unit,
) {
    val isEdit = existingTruck != null
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember { mutableStateOf(existingTruck?.name.orEmpty()) }
    var unitNumber by remember { mutableStateOf(existingTruck?.unitNumber.orEmpty()) }
    var make by remember { mutableStateOf(existingTruck?.make.orEmpty()) }
    var model by remember { mutableStateOf(existingTruck?.model.orEmpty()) }
    var yearText by remember { mutableStateOf(existingTruck?.year?.toString().orEmpty()) }
    var plateNumber by remember { mutableStateOf(existingTruck?.plateNumber.orEmpty()) }
    var vin by remember { mutableStateOf(existingTruck?.vin.orEmpty()) }
    var odometerText by remember {
        mutableStateOf(existingTruck?.odometerMiles?.takeIf { it > 0L }?.toString().orEmpty())
    }
    var monthlyPaymentText by remember {
        mutableStateOf(existingTruck?.let { formatDollarsInput(it.monthlyPaymentCents) }.orEmpty())
    }
    var monthlyInsuranceText by remember {
        mutableStateOf(existingTruck?.let { formatDollarsInput(it.monthlyInsuranceCents) }.orEmpty())
    }

    var validationError by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (isEdit) "Edit Truck" else "Add Truck to Fleet",
                    style = MaterialTheme.typography.headlineSmall,
                )
                Row {
                    if (isEdit && existingTruck != null) {
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("truck_form_delete_button"),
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        if (it.length <= 60) {
                            name = it
                            validationError = null
                        }
                    },
                    label = { Text("Truck Name *") },
                    placeholder = { Text("e.g., Cascadia #104") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("truck_name_input"),
                )
                OutlinedTextField(
                    value = unitNumber,
                    onValueChange = { if (it.length <= 24) unitNumber = it },
                    label = { Text("Unit #") },
                    placeholder = { Text("#104") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(0.7f)
                        .testTag("truck_unit_input"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = make,
                    onValueChange = { if (it.length <= 40) make = it },
                    label = { Text("Make") },
                    placeholder = { Text("Freightliner") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = model,
                    onValueChange = { if (it.length <= 40) model = it },
                    label = { Text("Model") },
                    placeholder = { Text("Cascadia") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = yearText,
                    onValueChange = { yearText = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = { Text("Year") },
                    placeholder = { Text("2022") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(0.75f),
                )
                OutlinedTextField(
                    value = odometerText,
                    onValueChange = { odometerText = it.filter { ch -> ch.isDigit() }.take(7) },
                    label = { Text("Odometer (mi)") },
                    placeholder = { Text("250000") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.25f)
                        .testTag("truck_odometer_input"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = monthlyPaymentText,
                    onValueChange = { input ->
                        val f = input.filter { it.isDigit() || it == '.' }
                        if (f.count { it == '.' } <= 1) monthlyPaymentText = f
                    },
                    label = { Text("Monthly Payment") },
                    prefix = { Text("$") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("truck_payment_input"),
                )
                OutlinedTextField(
                    value = monthlyInsuranceText,
                    onValueChange = { input ->
                        val f = input.filter { it.isDigit() || it == '.' }
                        if (f.count { it == '.' } <= 1) monthlyInsuranceText = f
                    },
                    label = { Text("Monthly Insurance") },
                    prefix = { Text("$") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = plateNumber,
                    onValueChange = { if (it.length <= 24) plateNumber = it.uppercase() },
                    label = { Text("License Plate") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(0.9f),
                )
                OutlinedTextField(
                    value = vin,
                    onValueChange = { if (it.length <= 32) vin = it.uppercase() },
                    label = { Text("VIN (Optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.1f),
                )
            }

            validationError?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Button(
                onClick = {
                    val cleanName = name.trim()
                    val parsedYear = yearText.trim().toLongOrNull()
                    val parsedOdo = odometerText.trim().toLongOrNull() ?: 0L
                    val payCents = parseDollarsToCents(monthlyPaymentText) ?: 0L
                    val insCents = parseDollarsToCents(monthlyInsuranceText) ?: 0L

                    when {
                        cleanName.isEmpty() -> validationError = "Please enter a name for your truck."
                        parsedYear != null && parsedYear !in 1950L..2100L -> {
                            validationError = "Model year must be between 1950 and 2100."
                        }
                        parsedOdo !in 0L..5_000_000L -> {
                            validationError = "Odometer must be between 0 and 5,000,000 miles."
                        }
                        else -> {
                            val truck = (existingTruck ?: Truck()).copy(
                                name = cleanName,
                                make = make.trim().takeIf { it.isNotEmpty() },
                                model = model.trim().takeIf { it.isNotEmpty() },
                                year = parsedYear,
                                unitNumber = unitNumber.trim().takeIf { it.isNotEmpty() },
                                plateNumber = plateNumber.trim().takeIf { it.isNotEmpty() },
                                vin = vin.trim().takeIf { it.isNotEmpty() },
                                odometerMiles = parsedOdo,
                                monthlyPaymentCents = payCents.coerceIn(0L, 100_000_000L),
                                monthlyInsuranceCents = insCents.coerceIn(0L, 100_000_000L),
                            )
                            onSave(truck, isEdit)
                        }
                    }
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("truck_form_save_button"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text(
                        text = if (isEdit) "Save Truck" else "Add Truck",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }

    if (showDeleteConfirm && existingTruck != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Remove Truck?") },
            text = { Text("Remove \"${existingTruck.name}\" from your fleet? Previously logged expenses will remain in your ledger.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(existingTruck.id)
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
