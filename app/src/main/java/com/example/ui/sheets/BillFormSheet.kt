package com.example.ui.sheets

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import com.example.data.BillFrequency
import com.example.data.ExpenseCategory
import com.example.data.FLEET_GENERAL_TRUCK_ID
import com.example.data.FLEET_GENERAL_TRUCK_NAME
import com.example.data.RecurringBill
import com.example.data.Truck
import com.example.data.formatDollarsInput
import com.example.data.parseDollarsToCents

private val BILL_CATEGORIES = listOf(
    ExpenseCategory.MONTHLY_PAYMENT,
    ExpenseCategory.INSURANCE,
    ExpenseCategory.DISPATCH_SOFTWARE,
    ExpenseCategory.PARKING_LUMPER,
    ExpenseCategory.PERMITS_TAXES,
    ExpenseCategory.MAINTENANCE,
    ExpenseCategory.OTHER,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillFormSheet(
    existingBill: RecurringBill?,
    trucks: List<Truck>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (RecurringBill, Boolean) -> Unit,
    onDelete: (String) -> Unit,
) {
    val isEdit = existingBill != null
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val activeTrucks = remember(trucks) { trucks.filter { !it.archived } }

    var title by remember { mutableStateOf(existingBill?.title.orEmpty()) }
    var amountText by remember {
        mutableStateOf(existingBill?.let { formatDollarsInput(it.amountCents) }.orEmpty())
    }
    var dueDayText by remember {
        mutableStateOf((existingBill?.dueDayOfMonth ?: 1L).toString())
    }
    var category by remember {
        mutableStateOf(existingBill?.categoryEnum ?: ExpenseCategory.MONTHLY_PAYMENT)
    }
    var frequency by remember {
        mutableStateOf(existingBill?.frequencyEnum ?: BillFrequency.MONTHLY)
    }
    var selectedTruckId by remember {
        mutableStateOf(existingBill?.truckId ?: activeTrucks.singleOrNull()?.id ?: FLEET_GENERAL_TRUCK_ID)
    }
    var selectedTruckName by remember {
        mutableStateOf(existingBill?.truckName ?: activeTrucks.singleOrNull()?.name ?: FLEET_GENERAL_TRUCK_NAME)
    }
    var vendor by remember { mutableStateOf(existingBill?.vendor.orEmpty()) }
    var active by remember { mutableStateOf(existingBill?.active ?: true) }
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
                    text = if (isEdit) "Edit Monthly Bill" else "Schedule Monthly Payment",
                    style = MaterialTheme.typography.headlineSmall,
                )
                Row {
                    if (isEdit && existingBill != null) {
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("bill_form_delete_button"),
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

            OutlinedTextField(
                value = title,
                onValueChange = {
                    if (it.length <= 80) {
                        title = it
                        validationError = null
                    }
                },
                label = { Text("Payment Name *") },
                placeholder = { Text("e.g., Truck Loan, Trailer Lease, Progressive Insurance") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bill_title_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        val f = input.filter { it.isDigit() || it == '.' }
                        if (f.count { it == '.' } <= 1) {
                            amountText = f
                            validationError = null
                        }
                    },
                    label = { Text("Amount ($)") },
                    prefix = { Text("$") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("bill_amount_input"),
                )
                OutlinedTextField(
                    value = dueDayText,
                    onValueChange = {
                        dueDayText = it.filter { ch -> ch.isDigit() }.take(2)
                        validationError = null
                    },
                    label = { Text("Due Day (1–31)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(0.8f)
                        .testTag("bill_due_day_input"),
                )
            }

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
                BILL_CATEGORIES.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        leadingIcon = {
                            Icon(
                                imageVector = cat.icon,
                                contentDescription = null,
                                tint = cat.accentColor,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = { Text(cat.shortLabel) },
                    )
                }
            }

            Text(
                text = "Billing Cycle",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BillFrequency.entries.forEach { freq ->
                    FilterChip(
                        selected = frequency == freq,
                        onClick = { frequency = freq },
                        label = { Text(freq.label) },
                    )
                }
            }

            Text(
                text = "Assign to Truck",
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

            OutlinedTextField(
                value = vendor,
                onValueChange = { if (it.length <= 80) vendor = it },
                label = { Text("Lender / Provider (Optional)") },
                placeholder = { Text("Daimler Truck Financial, Progressive, Motive…") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            if (isEdit) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Schedule Active", style = MaterialTheme.typography.titleSmall)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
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
                    val cleanTitle = title.trim()
                    val cents = parseDollarsToCents(amountText)
                    val dueDay = dueDayText.trim().toLongOrNull()

                    when {
                        cleanTitle.isEmpty() -> validationError = "Please enter a payment name."
                        cents == null || cents < 1L -> validationError = "Enter an amount greater than $0.00."
                        dueDay == null || dueDay !in 1L..31L -> validationError = "Due day must be between 1 and 31."
                        else -> {
                            val truckValid = selectedTruckId == FLEET_GENERAL_TRUCK_ID ||
                                trucks.any { it.id == selectedTruckId }
                            val bill = (existingBill ?: RecurringBill()).copy(
                                truckId = if (truckValid) selectedTruckId else FLEET_GENERAL_TRUCK_ID,
                                truckName = if (truckValid) selectedTruckName else FLEET_GENERAL_TRUCK_NAME,
                                title = cleanTitle,
                                category = category.name,
                                amountCents = cents,
                                dueDayOfMonth = dueDay,
                                frequency = frequency.name,
                                vendor = vendor.trim().takeIf { it.isNotEmpty() },
                                active = active,
                            )
                            onSave(bill, isEdit)
                        }
                    }
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("bill_form_save_button"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text(
                        text = if (isEdit) "Save Bill" else "Schedule Payment",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }

    if (showDeleteConfirm && existingBill != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Recurring Bill?") },
            text = { Text("Delete \"${existingBill.title}\" from your monthly payment schedule?") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(existingBill.id)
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
