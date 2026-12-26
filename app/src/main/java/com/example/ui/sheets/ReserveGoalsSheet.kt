package com.example.ui.sheets

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FinancialGoal
import com.example.data.OWNER_OPERATOR_GOAL_PRESETS
import com.example.data.formatDollarsInput
import com.example.data.parseDollarsToCents
import java.util.Locale
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReserveGoalsSheet(
    existingGoal: FinancialGoal,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (FinancialGoal) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var presetKey by remember { mutableStateOf(existingGoal.presetKey) }
    var weeklyGoalText by remember {
        mutableStateOf(formatDollarsInput(existingGoal.weeklyProfitGoalCents))
    }
    var monthlyGoalText by remember {
        mutableStateOf(formatDollarsInput(existingGoal.monthlyProfitGoalCents))
    }
    var taxPctText by remember {
        mutableStateOf(
            if (existingGoal.taxReservePercent % 1.0 == 0.0) {
                existingGoal.taxReservePercent.toInt().toString()
            } else {
                String.format(Locale.US, "%.1f", existingGoal.taxReservePercent)
            }
        )
    }
    var maintCpmText by remember {
        mutableStateOf(String.format(Locale.US, "%.2f", existingGoal.maintenanceDollarsPerMile))
    }
    var emergencyPctText by remember {
        mutableStateOf(
            if (existingGoal.emergencyReservePercent % 1.0 == 0.0) {
                existingGoal.emergencyReservePercent.toInt().toString()
            } else {
                String.format(Locale.US, "%.1f", existingGoal.emergencyReservePercent)
            }
        )
    }
    var taxVaultGoalText by remember {
        mutableStateOf(formatDollarsInput(existingGoal.taxGoalCents))
    }
    var maintVaultGoalText by remember {
        mutableStateOf(formatDollarsInput(existingGoal.maintenanceGoalCents))
    }
    var emergencyVaultGoalText by remember {
        mutableStateOf(formatDollarsInput(existingGoal.emergencyGoalCents))
    }
    var validationError by remember { mutableStateOf<String?>(null) }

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
                    text = "Customize Goals & Reserves",
                    style = MaterialTheme.typography.headlineSmall,
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close),
                    )
                }
            }

            Text(
                text = "1-Tap Owner-Operator Presets",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OWNER_OPERATOR_GOAL_PRESETS.forEach { preset ->
                    AssistChip(
                        onClick = {
                            presetKey = preset.key
                            weeklyGoalText = formatDollarsInput(preset.weeklyProfitGoalCents)
                            monthlyGoalText = formatDollarsInput(preset.monthlyProfitGoalCents)
                            taxPctText = preset.taxReservePercent.toInt().toString()
                            maintCpmText = String.format(Locale.US, "%.2f", preset.maintenanceReserveCentsPerMile / 100.0)
                            emergencyPctText = preset.emergencyReservePercent.toInt().toString()
                            taxVaultGoalText = formatDollarsInput(preset.taxGoalCents)
                            maintVaultGoalText = formatDollarsInput(preset.maintenanceGoalCents)
                            emergencyVaultGoalText = formatDollarsInput(preset.emergencyGoalCents)
                            validationError = null
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = { Text(preset.shortName) },
                        modifier = Modifier.testTag("sheet_goal_preset_${preset.key}"),
                    )
                }
            }

            Text(
                text = "Net Profit Targets",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = weeklyGoalText,
                    onValueChange = { input ->
                        val f = input.filter { it.isDigit() || it == '.' }
                        if (f.count { it == '.' } <= 1) {
                            weeklyGoalText = f
                            presetKey = "custom"
                            validationError = null
                        }
                    },
                    label = { Text("Weekly Goal ($)") },
                    prefix = { Text("$") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("goal_weekly_input"),
                )
                OutlinedTextField(
                    value = monthlyGoalText,
                    onValueChange = { input ->
                        val f = input.filter { it.isDigit() || it == '.' }
                        if (f.count { it == '.' } <= 1) {
                            monthlyGoalText = f
                            presetKey = "custom"
                            validationError = null
                        }
                    },
                    label = { Text("Monthly Goal ($)") },
                    prefix = { Text("$") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("goal_monthly_input"),
                )
            }

            Text(
                text = "Auto-Allocation Rules",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = taxPctText,
                    onValueChange = { input ->
                        val f = input.filter { it.isDigit() || it == '.' }
                        if (f.count { it == '.' } <= 1) {
                            taxPctText = f
                            presetKey = "custom"
                            validationError = null
                        }
                    },
                    label = { Text("IRS Tax %") },
                    suffix = { Text("%") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("goal_tax_pct_input"),
                )
                OutlinedTextField(
                    value = maintCpmText,
                    onValueChange = { input ->
                        val f = input.filter { it.isDigit() || it == '.' }
                        if (f.count { it == '.' } <= 1) {
                            maintCpmText = f
                            presetKey = "custom"
                            validationError = null
                        }
                    },
                    label = { Text("PM $/mi") },
                    prefix = { Text("$") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("goal_maint_cpm_input"),
                )
                OutlinedTextField(
                    value = emergencyPctText,
                    onValueChange = { input ->
                        val f = input.filter { it.isDigit() || it == '.' }
                        if (f.count { it == '.' } <= 1) {
                            emergencyPctText = f
                            presetKey = "custom"
                            validationError = null
                        }
                    },
                    label = { Text("Emerg. %") },
                    suffix = { Text("%") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("goal_emergency_pct_input"),
                )
            }

            Text(
                text = "Vault Savings Targets",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = taxVaultGoalText,
                onValueChange = { input ->
                    val f = input.filter { it.isDigit() || it == '.' }
                    if (f.count { it == '.' } <= 1) {
                        taxVaultGoalText = f
                        presetKey = "custom"
                    }
                },
                label = { Text("Quarterly Tax Vault Target ($)") },
                prefix = { Text("$") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = maintVaultGoalText,
                    onValueChange = { input ->
                        val f = input.filter { it.isDigit() || it == '.' }
                        if (f.count { it == '.' } <= 1) {
                            maintVaultGoalText = f
                            presetKey = "custom"
                        }
                    },
                    label = { Text("PM Fund Target ($)") },
                    prefix = { Text("$") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = emergencyVaultGoalText,
                    onValueChange = { input ->
                        val f = input.filter { it.isDigit() || it == '.' }
                        if (f.count { it == '.' } <= 1) {
                            emergencyVaultGoalText = f
                            presetKey = "custom"
                        }
                    },
                    label = { Text("Emergency Target ($)") },
                    prefix = { Text("$") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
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
                    val weeklyCents = parseDollarsToCents(weeklyGoalText)
                    val monthlyCents = parseDollarsToCents(monthlyGoalText)
                    val taxPct = taxPctText.toDoubleOrNull()
                    val maintDollars = maintCpmText.toDoubleOrNull()
                    val emergPct = emergencyPctText.toDoubleOrNull()

                    if (weeklyCents == null || weeklyCents < 10_000L) {
                        validationError = "Weekly profit goal must be at least $100."
                        return@Button
                    }
                    if (monthlyCents == null || monthlyCents < 10_000L) {
                        validationError = "Monthly profit goal must be at least $100."
                        return@Button
                    }
                    if (taxPct == null || taxPct !in 0.0..60.0) {
                        validationError = "IRS Tax reserve must be between 0% and 60%."
                        return@Button
                    }
                    val maintCentsPerMile = maintDollars?.let { (it * 100.0).roundToLong() }
                    if (maintCentsPerMile == null || maintCentsPerMile !in 0L..200L) {
                        validationError = "Maintenance reserve must be between $0.00 and $2.00 per mile."
                        return@Button
                    }
                    if (emergPct == null || emergPct !in 0.0..50.0) {
                        validationError = "Emergency reserve must be between 0% and 50%."
                        return@Button
                    }

                    val updated = existingGoal.copy(
                        presetKey = presetKey,
                        weeklyProfitGoalCents = weeklyCents,
                        monthlyProfitGoalCents = monthlyCents,
                        taxReservePercent = taxPct,
                        maintenanceReserveCentsPerMile = maintCentsPerMile,
                        emergencyReservePercent = emergPct,
                        taxGoalCents = parseDollarsToCents(taxVaultGoalText) ?: existingGoal.taxGoalCents,
                        maintenanceGoalCents = parseDollarsToCents(maintVaultGoalText) ?: existingGoal.maintenanceGoalCents,
                        emergencyGoalCents = parseDollarsToCents(emergencyVaultGoalText) ?: existingGoal.emergencyGoalCents,
                    )
                    onSave(updated)
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("goal_save_targets_button"),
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
                    text = "Save Reserve Targets",
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
