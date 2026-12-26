package com.example.ui.ifta

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.IFTA_CORRIDOR_PRESETS
import com.example.data.IftaCalculationSummary
import com.example.data.IftaCalculatorEngine
import com.example.data.IftaCalculatorExporter
import com.example.data.IftaQuarterDeadline
import com.example.data.IftaStateEntry
import com.example.data.IftaStateTaxLine
import com.example.data.IftaWorksheetExportFormat
import com.example.data.LedgerPeriodMode
import com.example.data.formatCurrency
import com.example.data.formatSignedCurrency
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.AsphaltElevated
import com.example.ui.theme.AsphaltSlate
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DieselEmerald
import com.example.ui.theme.HighwayAmber
import com.example.ui.theme.HighwayAmberBright
import com.example.viewmodel.FleetUiData
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun IftaCalculatorScreen(
    data: FleetUiData,
    savedEntries: List<IftaStateEntry>,
    carrierName: String,
    onSaveEntries: (List<IftaStateEntry>) -> Unit,
    onSelectPeriodMode: (LedgerPeriodMode) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val ledgerStates = remember(data.taxReportSummary.iftaStates) {
        data.taxReportSummary.iftaStates.map { st ->
            Triple(st.stateCode, st.gallons, st.avgPricePerGallon)
        }
    }

    var entries by remember { mutableStateOf(savedEntries) }
    var initializedFromStore by remember { mutableStateOf(savedEntries.isNotEmpty()) }
    var useManualMpg by rememberSaveable { mutableStateOf(false) }
    var manualMpgInput by rememberSaveable { mutableStateOf("6.5") }
    var showStatePicker by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }

    // Seed once from saved worksheet or current ledger fuel states so the calculator is useful immediately
    LaunchedEffect(savedEntries, ledgerStates) {
        if (!initializedFromStore) {
            if (savedEntries.isNotEmpty()) {
                entries = savedEntries
                initializedFromStore = true
            } else if (ledgerStates.isNotEmpty()) {
                entries = IftaCalculatorEngine.mergeFuelLedgerStates(
                    existingEntries = emptyList(),
                    ledgerStates = ledgerStates,
                    estimatedMpgForNewStates = data.taxReportSummary.iftaEstimatedMpg,
                )
                initializedFromStore = true
            }
        }
    }

    fun updateEntries(updated: List<IftaStateEntry>) {
        entries = updated
        initializedFromStore = true
        onSaveEntries(updated)
    }

    val manualMpgValue = if (useManualMpg) manualMpgInput.toDoubleOrNull() else null
    val summary = remember(entries, manualMpgValue) {
        IftaCalculatorEngine.calculate(entries = entries, manualMpgOverride = manualMpgValue)
    }
    val deadline = remember { IftaCalculatorEngine.nextIftaQuarterDeadline() }
    val truckLabel = remember(data.selectedTruckId, data.trucks) {
        data.selectedTruckId?.let { id -> data.trucks.firstOrNull { it.id == id }?.name } ?: "All Fleet"
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("ifta_calculator_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Hero Net IFTA Tax Balance & Fleet MPG Summary
            item(key = "ifta_hero_card") {
                IftaHeroSummaryCard(
                    summary = summary,
                    deadline = deadline,
                    periodLabel = data.periodDisplayLabel,
                    truckLabel = truckLabel,
                    useManualMpg = useManualMpg,
                    manualMpgInput = manualMpgInput,
                    onToggleManualMpg = { enabled ->
                        useManualMpg = enabled
                        if (enabled) {
                            manualMpgInput = String.format(Locale.US, "%.1f", summary.effectiveMpgUsed)
                        }
                    },
                    onManualMpgChanged = { text ->
                        manualMpgInput = sanitizeDecimalInput(text, maxDecimals = 2)
                    },
                )
            }

            // Period selector + Fuel Ledger Sync + Add State CTA
            item(key = "ifta_controls_bar") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        listOf(
                            LedgerPeriodMode.QUARTER,
                            LedgerPeriodMode.MONTH,
                            LedgerPeriodMode.YTD,
                        ).forEach { mode ->
                            val selected = data.periodMode == mode
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectPeriodMode(mode) },
                                label = {
                                    Text(
                                        text = mode.label,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("ifta_period_${mode.name.lowercase()}"),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { showStatePicker = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("ifta_add_state_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.ifta_add_state_cta),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        FilledTonalButton(
                            onClick = {
                                if (ledgerStates.isEmpty()) {
                                    onShowMessage("No state-tagged fuel fills found in ${data.periodDisplayLabel}. Tag a state on fuel receipts to sync.")
                                } else {
                                    val merged = IftaCalculatorEngine.mergeFuelLedgerStates(
                                        existingEntries = entries,
                                        ledgerStates = ledgerStates,
                                        estimatedMpgForNewStates = data.taxReportSummary.iftaEstimatedMpg,
                                    )
                                    updateEntries(merged)
                                    onShowMessage("Synced ${ledgerStates.size} state(s) from ${data.periodDisplayLabel} fuel receipts.")
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("ifta_sync_fuel_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.ifta_sync_fuel_cta),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // 1-Tap Corridor Presets Strip
            item(key = "ifta_presets_strip") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Route,
                                contentDescription = null,
                                tint = HighwayAmber,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(R.string.ifta_presets_label),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (entries.isNotEmpty()) {
                            OutlinedButton(
                                onClick = {
                                    updateEntries(emptyList())
                                    onShowMessage("Cleared IFTA state worksheet.")
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("ifta_clear_all_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Clear")
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IFTA_CORRIDOR_PRESETS.forEach { preset ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    updateEntries(preset.entries)
                                    onShowMessage("Loaded ${preset.label} sample corridor.")
                                },
                                label = {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("ifta_preset_${preset.key}"),
                            )
                        }
                    }
                }
            }

            // Visual State Tax Impact Breakdown Chart
            if (summary.lines.isNotEmpty() && (summary.totalMiles > 0.0 || summary.totalTaxPaidGallons > 0.0)) {
                item(key = "ifta_impact_chart") {
                    IftaTaxImpactChartCard(summary = summary)
                }
            }

            // Empty State or State-by-State Interactive Cards
            if (entries.isEmpty()) {
                item(key = "ifta_empty_state") {
                    IftaEmptyWorksheetCard(
                        hasLedgerFuel = ledgerStates.isNotEmpty(),
                        onAddState = { showStatePicker = true },
                        onLoadSample = {
                            val firstPreset = IFTA_CORRIDOR_PRESETS.first()
                            updateEntries(firstPreset.entries)
                        },
                    )
                }
            } else {
                item(key = "ifta_states_section_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.ifta_states_header, entries.size),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Tap any field to edit",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                val linesByCode = summary.lines.associateBy { it.entry.normalizedCode }
                items(
                    items = entries,
                    key = { it.normalizedCode },
                ) { entry ->
                    val computedLine = linesByCode[entry.normalizedCode]
                    IftaStateBreakdownCard(
                        entry = entry,
                        line = computedLine,
                        onUpdateEntry = { updated ->
                            updateEntries(
                                entries.map { existing ->
                                    if (existing.normalizedCode == entry.normalizedCode) updated else existing
                                }
                            )
                        },
                        onRemove = {
                            updateEntries(entries.filterNot { it.normalizedCode == entry.normalizedCode })
                        },
                    )
                }

                // Export & Share Worksheet Card
                item(key = "ifta_export_card") {
                    IftaExportWorksheetCard(
                        isExporting = isExporting,
                        onExportPdf = {
                            scope.launch {
                                isExporting = true
                                val result = IftaCalculatorExporter.exportAndShare(
                                    context = context,
                                    summary = summary,
                                    periodLabel = data.periodDisplayLabel,
                                    truckLabel = truckLabel,
                                    carrierName = carrierName,
                                    format = IftaWorksheetExportFormat.PDF,
                                )
                                isExporting = false
                                result.fold(
                                    onSuccess = { file -> onShowMessage("IFTA PDF ready: $file") },
                                    onFailure = { e -> onShowMessage(e.localizedMessage ?: "Failed to export IFTA PDF") },
                                )
                            }
                        },
                        onExportCsv = {
                            scope.launch {
                                isExporting = true
                                val result = IftaCalculatorExporter.exportAndShare(
                                    context = context,
                                    summary = summary,
                                    periodLabel = data.periodDisplayLabel,
                                    truckLabel = truckLabel,
                                    carrierName = carrierName,
                                    format = IftaWorksheetExportFormat.CSV,
                                )
                                isExporting = false
                                result.fold(
                                    onSuccess = { file -> onShowMessage("IFTA CSV ready: $file") },
                                    onFailure = { e -> onShowMessage(e.localizedMessage ?: "Failed to export IFTA CSV") },
                                )
                            }
                        },
                        onCopySummary = {
                            val text = IftaCalculatorExporter.buildPlainTextSummary(
                                summary = summary,
                                periodLabel = data.periodDisplayLabel,
                                truckLabel = truckLabel,
                            )
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("IFTA Summary", text))
                            onShowMessage("IFTA worksheet summary copied to clipboard.")
                        },
                    )
                }
            }
        }
    }

    if (showStatePicker) {
        IftaStatePickerSheet(
            existingStateCodes = entries.map { it.normalizedCode }.toSet(),
            onSelectState = { jurisdiction ->
                val newEntry = IftaStateEntry(
                    stateCode = jurisdiction.stateCode,
                    taxableMiles = 0.0,
                    taxPaidGallons = 0.0,
                    taxRatePerGallon = jurisdiction.dieselTaxRatePerGallon,
                )
                updateEntries(entries + newEntry)
                showStatePicker = false
            },
            onDismiss = { showStatePicker = false },
        )
    }
}

@Composable
private fun IftaHeroSummaryCard(
    summary: IftaCalculationSummary,
    deadline: IftaQuarterDeadline,
    periodLabel: String,
    truckLabel: String,
    useManualMpg: Boolean,
    manualMpgInput: String,
    onToggleManualMpg: (Boolean) -> Unit,
    onManualMpgChanged: (String) -> Unit,
) {
    val balanceColor = when {
        summary.isNetRefundCredit -> Color(0xFF6EE7B7)
        summary.netTaxBalanceCents > 0L -> Color(0xFFFCA5A5)
        else -> Color.White
    }
    val balanceLabel = when {
        summary.isNetRefundCredit -> stringResource(R.string.ifta_net_credit_label)
        summary.netTaxBalanceCents > 0L -> stringResource(R.string.ifta_net_due_label)
        else -> stringResource(R.string.ifta_net_balanced_label)
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = AsphaltDeep,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, AsphaltSlate, RoundedCornerShape(22.dp))
            .testTag("ifta_hero_summary_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(AsphaltDeep, AsphaltElevated)))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = balanceLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = HighwayAmberBright,
                    )
                    Text(
                        text = formatSignedCurrency(summary.netTaxBalanceCents),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = balanceColor,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = HighwayAmber.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, HighwayAmberBright.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = HighwayAmberBright,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "${deadline.quarterLabel} · ${deadline.dueDateLabel.substringBefore(",")}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = HighwayAmberBright,
                        )
                    }
                }
            }

            Text(
                text = "$periodLabel · $truckLabel · ${summary.lines.size} state(s)",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFB8C4D4),
            )

            // 3-Column Metrics Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HeroMetricPill(
                    label = "Total Miles",
                    value = String.format(Locale.US, "%,.0f", summary.totalMiles),
                    modifier = Modifier.weight(1f),
                )
                HeroMetricPill(
                    label = "Fuel Bought",
                    value = String.format(Locale.US, "%,.1f gal", summary.totalTaxPaidGallons),
                    modifier = Modifier.weight(1f),
                )
                HeroMetricPill(
                    label = if (summary.isManualMpgOverride) "Manual MPG" else "Fleet MPG",
                    value = String.format(Locale.US, "%.2f", summary.effectiveMpgUsed),
                    modifier = Modifier.weight(1f),
                )
            }

            // Owed vs Credits Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CrimsonAlert.copy(alpha = 0.18f),
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Tax Owed",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFECACA),
                        )
                        Text(
                            text = formatCurrency(summary.totalTaxOwedCents),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFCA5A5),
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DieselEmerald.copy(alpha = 0.18f),
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Fuel Credits",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFA7F3D0),
                        )
                        Text(
                            text = "-${formatCurrency(summary.totalTaxCreditsCents)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF6EE7B7),
                        )
                    }
                }
            }

            // Optional Manual MPG Override Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FilterChip(
                    selected = useManualMpg,
                    onClick = { onToggleManualMpg(!useManualMpg) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = {
                        Text(
                            text = if (useManualMpg) "Manual MPG On" else "Auto Fleet MPG",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = Color.White.copy(alpha = 0.09f),
                        labelColor = Color(0xFFE2E8F0),
                        iconColor = HighwayAmberBright,
                        selectedContainerColor = HighwayAmber,
                        selectedLabelColor = AsphaltDeep,
                        selectedLeadingIconColor = AsphaltDeep,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("ifta_manual_mpg_toggle"),
                )

                if (useManualMpg) {
                    OutlinedTextField(
                        value = manualMpgInput,
                        onValueChange = onManualMpgChanged,
                        singleLine = true,
                        label = { Text("MPG", color = Color(0xFFCBD5E1)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ifta_manual_mpg_input"),
                    )
                } else {
                    Text(
                        text = if (summary.computedFleetMpg != null) {
                            "Auto-computed from Miles ÷ Gallons"
                        } else {
                            "Using 6.50 default MPG until miles & fuel entered"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.08f),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF9FB0C4),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun IftaStateBreakdownCard(
    entry: IftaStateEntry,
    line: IftaStateTaxLine?,
    onUpdateEntry: (IftaStateEntry) -> Unit,
    onRemove: () -> Unit,
) {
    var milesText by remember(entry.normalizedCode, entry.taxableMiles) {
        mutableStateOf(formatEditableNumber(entry.taxableMiles, decimals = 0))
    }
    var gallonsText by remember(entry.normalizedCode, entry.taxPaidGallons) {
        mutableStateOf(formatEditableNumber(entry.taxPaidGallons, decimals = 1))
    }
    var rateText by remember(entry.normalizedCode, entry.taxRatePerGallon) {
        mutableStateOf(String.format(Locale.US, "%.4f", entry.taxRatePerGallon))
    }

    val netTaxCents = line?.netTaxDueCents ?: 0L
    val statusColor = when {
        netTaxCents < 0L -> DieselEmerald
        netTaxCents > 0L -> CrimsonAlert
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ifta_state_card_${entry.normalizedCode.lowercase()}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Card Header: State Badge + Name + Net Tax Pill + Delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = HighwayAmber.copy(alpha = 0.16f),
                ) {
                    Text(
                        text = entry.normalizedCode,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = HighwayAmber,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = entry.stateName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (entry.ledgerSyncedGallons != null) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = DieselEmerald.copy(alpha = 0.14f),
                            ) {
                                Text(
                                    text = "Ledger",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = DieselEmerald,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    entry.surchargeNote?.let { note ->
                        Text(
                            text = note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statusColor.copy(alpha = 0.13f),
                ) {
                    Text(
                        text = formatSignedCurrency(netTaxCents),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }

                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.testTag("ifta_remove_state_${entry.normalizedCode.lowercase()}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Remove ${entry.stateName}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // 3 Editable Numeric Fields: Miles, Fuel Gallons, Diesel Tax Rate
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = milesText,
                    onValueChange = { raw ->
                        val cleaned = sanitizeDecimalInput(raw, maxDecimals = 1)
                        milesText = cleaned
                        onUpdateEntry(entry.copy(taxableMiles = cleaned.toDoubleOrNull() ?: 0.0))
                    },
                    label = { Text("Miles") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("ifta_miles_input_${entry.normalizedCode.lowercase()}"),
                )

                OutlinedTextField(
                    value = gallonsText,
                    onValueChange = { raw ->
                        val cleaned = sanitizeDecimalInput(raw, maxDecimals = 2)
                        gallonsText = cleaned
                        onUpdateEntry(entry.copy(taxPaidGallons = cleaned.toDoubleOrNull() ?: 0.0))
                    },
                    label = { Text("Fuel (gal)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.0f)
                        .testTag("ifta_gallons_input_${entry.normalizedCode.lowercase()}"),
                )

                OutlinedTextField(
                    value = rateText,
                    onValueChange = { raw ->
                        val cleaned = sanitizeDecimalInput(raw, maxDecimals = 4)
                        rateText = cleaned
                        onUpdateEntry(entry.copy(taxRatePerGallon = cleaned.toDoubleOrNull() ?: 0.0))
                    },
                    label = { Text("Tax $/g") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(0.95f)
                        .testTag("ifta_rate_input_${entry.normalizedCode.lowercase()}"),
                )
            }

            // Quick Mile Stepper Chips for Fast Cab Entry
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf(100.0, 250.0, 500.0).forEach { step ->
                    FilterChip(
                        selected = false,
                        onClick = {
                            val updatedMiles = entry.taxableMiles + step
                            milesText = formatEditableNumber(updatedMiles, decimals = 0)
                            onUpdateEntry(entry.copy(taxableMiles = updatedMiles))
                        },
                        label = {
                            Text(
                                text = "+${step.toInt()} mi",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("ifta_add_miles_${entry.normalizedCode.lowercase()}_${step.toInt()}"),
                    )
                }
                Spacer(Modifier.weight(1f))
                entry.netBaseFuelPricePerGallon?.let { basePrice ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalGasStation,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = String.format(Locale.US, "Base $%.2f", basePrice),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            // Computed Per-State Fuel Tax Breakdown Footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val consumed = line?.taxableGallonsConsumed ?: 0.0
                val netGal = line?.netTaxableGallons ?: 0.0
                Text(
                    text = String.format(Locale.US, "Consumed: %.1f gal", consumed),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = String.format(Locale.US, "Net Gal: %+.1f", netGal),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = statusColor,
                )
                Text(
                    text = when {
                        netTaxCents < 0L -> "Credit"
                        netTaxCents > 0L -> "Tax Due"
                        else -> "Even"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = statusColor,
                )
            }
        }
    }
}

@Composable
private fun IftaEmptyWorksheetCard(
    hasLedgerFuel: Boolean,
    onAddState: () -> Unit,
    onLoadSample: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ifta_empty_state_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Map,
                contentDescription = null,
                tint = HighwayAmber,
                modifier = Modifier.size(40.dp),
            )
            Text(
                text = stringResource(R.string.ifta_empty_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = if (hasLedgerFuel) {
                    "Tap Sync Fuel Ledger above to pull your state-tagged diesel gallons, or add states manually."
                } else {
                    stringResource(R.string.ifta_empty_body)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onAddState,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.ifta_add_state_cta))
                }
                OutlinedButton(
                    onClick = onLoadSample,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Text("Load Sample Run")
                }
            }
        }
    }
}

@Composable
private fun IftaExportWorksheetCard(
    isExporting: Boolean,
    onExportPdf: () -> Unit,
    onExportCsv: () -> Unit,
    onCopySummary: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ifta_export_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.ifta_export_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(R.string.ifta_export_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onExportPdf,
                    enabled = !isExporting,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HighwayAmber,
                        contentColor = AsphaltDeep,
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("ifta_export_pdf_button"),
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = AsphaltDeep,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Spacer(Modifier.width(5.dp))
                    Text("PDF", fontWeight = FontWeight.Bold)
                }

                FilledTonalButton(
                    onClick = onExportCsv,
                    enabled = !isExporting,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("ifta_export_csv_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text("CSV", fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = onCopySummary,
                    enabled = !isExporting,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("ifta_copy_summary_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text("Copy")
                }
            }

            Text(
                text = stringResource(R.string.ifta_rate_disclaimer),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun sanitizeDecimalInput(raw: String, maxDecimals: Int): String {
    val sb = StringBuilder()
    var hasDot = false
    var decimals = 0
    for (ch in raw) {
        when {
            ch.isDigit() -> {
                if (!hasDot || decimals < maxDecimals) {
                    sb.append(ch)
                    if (hasDot) decimals++
                }
            }
            ch == '.' && !hasDot -> {
                hasDot = true
                if (sb.isEmpty()) sb.append('0')
                sb.append('.')
            }
        }
    }
    return sb.toString()
}

private fun formatEditableNumber(value: Double, decimals: Int): String {
    if (value == 0.0) return ""
    val whole = value.toLong().toDouble()
    return if (decimals == 0 || kotlin.math.abs(value - whole) < 0.005) {
        value.toLong().toString()
    } else {
        String.format(Locale.US, "%.${decimals}f", value)
    }
}
