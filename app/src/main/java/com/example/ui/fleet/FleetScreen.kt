package com.example.ui.fleet

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Truck
import com.example.data.formatCurrency
import com.example.data.formatNumber
import com.example.ui.components.EmptyLedgerBanner
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.FleetUiData
import com.example.viewmodel.TruckSpendSummary

@Composable
fun FleetScreen(
    data: FleetUiData,
    onAddTruckClick: () -> Unit,
    onEditTruckClick: (Truck) -> Unit,
    onUpdateOdometer: (truckId: String, miles: Long) -> Unit,
    onLogExpenseForTruck: (Truck) -> Unit,
) {
    var odometerDialogTruck by remember { mutableStateOf<Truck?>(null) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "fleet_header") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ACTIVE FLEET",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.height(2.dp))
                            val activeCount = data.trucks.count { !it.archived }
                            Text(
                                text = "$activeCount Truck${if (activeCount == 1) "" else "s"} Tracked",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            val totalMonthlyNotes = data.trucks
                                .filter { !it.archived }
                                .sumOf { it.monthlyPaymentCents + it.monthlyInsuranceCents }
                            if (totalMonthlyNotes > 0L) {
                                Text(
                                    text = "Notes + Ins: ${formatCurrency(totalMonthlyNotes)}/mo",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Button(
                            onClick = onAddTruckClick,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("add_truck_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.action_add_truck))
                        }
                    }
                }
            }

            if (data.truckSummaries.isEmpty()) {
                item(key = "fleet_empty") {
                    EmptyLedgerBanner(
                        title = "Add Your First Rig",
                        subtitle = "Track each truck's odometer, monthly payment, insurance cost, fuel totals, and repair spend in one place.",
                        buttonLabel = stringResource(R.string.action_add_truck),
                        onActionClick = onAddTruckClick,
                        buttonTestTag = "empty_fleet_add_truck_button",
                    )
                }
            } else {
                items(data.truckSummaries, key = { it.truck.id }) { summary ->
                    TruckProfileCard(
                        summary = summary,
                        onEdit = { onEditTruckClick(summary.truck) },
                        onUpdateMilesClick = { odometerDialogTruck = summary.truck },
                        onLogExpenseClick = { onLogExpenseForTruck(summary.truck) },
                    )
                }
            }
        }
    }

    odometerDialogTruck?.let { truck ->
        QuickOdometerDialog(
            truck = truck,
            onDismiss = { odometerDialogTruck = null },
            onConfirm = { newMiles ->
                onUpdateOdometer(truck.id, newMiles)
                odometerDialogTruck = null
            },
        )
    }
}

@Composable
private fun TruckProfileCard(
    summary: TruckSpendSummary,
    onEdit: () -> Unit,
    onUpdateMilesClick: () -> Unit,
    onLogExpenseClick: () -> Unit,
) {
    val truck = summary.truck
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onEdit)
            .testTag("truck_card_${truck.id}"),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalShipping,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = truck.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        truck.unitNumber?.takeIf { it.isNotBlank() }?.let { unit ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                            ) {
                                Text(
                                    text = unit,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    val subtitle = buildList {
                        truck.specLine.takeIf { it.isNotBlank() }?.let { add(it) }
                        truck.plateNumber?.takeIf { it.isNotBlank() }?.let { add("Plate $it") }
                    }.joinToString(" · ")
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("truck_edit_${truck.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.action_edit),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // 3 Telemetry stat tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TruckStatTile(
                    label = "Total Spend",
                    value = formatCurrency(summary.totalSpendCents),
                    modifier = Modifier.weight(1f),
                )
                TruckStatTile(
                    label = "Fuel Spend",
                    value = formatCurrency(summary.fuelSpendCents),
                    modifier = Modifier.weight(1f),
                )
                TruckStatTile(
                    label = "Repairs / PM",
                    value = formatCurrency(summary.repairsSpendCents),
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(10.dp))

            // Odometer + Monthly Payment reference bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${formatNumber(truck.odometerMiles)} mi",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (truck.monthlyPaymentCents > 0L) {
                    Text(
                        text = "Note: ${formatCurrency(truck.monthlyPaymentCents)}/mo",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onUpdateMilesClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("truck_odometer_button_${truck.id}"),
                ) {
                    Text("Update Miles", style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = onLogExpenseClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("truck_log_expense_button_${truck.id}"),
                ) {
                    Text("Log Expense", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun TruckStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun QuickOdometerDialog(
    truck: Truck,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
) {
    var milesText by remember { mutableStateOf(truck.odometerMiles.toString()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update Odometer · ${truck.name}") },
        text = {
            Column {
                OutlinedTextField(
                    value = milesText,
                    onValueChange = {
                        milesText = it.filter { ch -> ch.isDigit() }
                        error = null
                    },
                    label = { Text("Current Odometer (miles)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = error != null,
                    supportingText = error?.let { msg -> { Text(msg) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("odometer_dialog_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = milesText.toLongOrNull()
                    if (parsed == null || parsed !in 0L..5_000_000L) {
                        error = "Enter a valid reading (0 – 5,000,000)"
                    } else {
                        onConfirm(parsed)
                    }
                },
                modifier = Modifier.testTag("odometer_dialog_save"),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
