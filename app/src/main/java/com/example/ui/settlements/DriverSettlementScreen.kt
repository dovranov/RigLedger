package com.example.ui.settlements

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DRIVER_SETTLEMENT_PRESETS
import com.example.data.DriverPayStructure
import com.example.data.DriverSettlement
import com.example.data.DriverSettlementStatus
import com.example.data.FLEET_GENERAL_TRUCK_ID
import com.example.data.FLEET_GENERAL_TRUCK_NAME
import com.example.data.PaymentMethod
import com.example.data.Truck
import com.example.data.computeDriverSettlementMath
import com.example.data.defaultSettlementWeekRange
import com.example.data.formatCurrency
import com.example.data.formatNumber
import com.example.data.formatSettlementWeekRange
import com.example.data.generateDefaultSettlementNumber
import com.example.data.parseDollarsToCents
import com.example.data.shiftSettlementWeek
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.AsphaltElevated
import com.example.ui.theme.AsphaltSlate
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DieselEmeraldDark
import com.example.ui.theme.HighwayAmberBright
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.FleetUiData
import com.example.viewmodel.SettlementCoachUiState
import java.util.Locale
import kotlin.math.roundToLong

private enum class SettlementScreenTab {
    BUILDER,
    HISTORY,
}

private val SETTLEMENT_PAYMENT_METHODS = listOf(
    PaymentMethod.BANK_ACH,
    PaymentMethod.CHECK,
    PaymentMethod.DEBIT_CARD,
    PaymentMethod.CASH,
)

@Composable
fun DriverSettlementScreen(
    data: FleetUiData,
    coachState: SettlementCoachUiState,
    isSaving: Boolean,
    isExportingPdf: Boolean,
    onSaveSettlement: (settlement: DriverSettlement, isEdit: Boolean, onSaved: (String) -> Unit) -> Unit,
    onTogglePaid: (DriverSettlement) -> Unit,
    onDeleteSettlement: (String) -> Unit,
    onExportPdf: (DriverSettlement) -> Unit,
    onRunAiAudit: (DriverSettlement, Truck?) -> Unit,
    onClearAiAudit: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val activeTrucks = remember(data.trucks) { data.trucks.filter { !it.archived } }
    val initialTruck = remember(activeTrucks, data.selectedTruckId) {
        activeTrucks.firstOrNull { it.id == data.selectedTruckId } ?: activeTrucks.firstOrNull()
    }
    val initialWeek = remember { defaultSettlementWeekRange() }

    var activeTab by rememberSaveable { mutableStateOf(SettlementScreenTab.BUILDER) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedTruckId by rememberSaveable {
        mutableStateOf(initialTruck?.id ?: FLEET_GENERAL_TRUCK_ID)
    }
    var driverName by rememberSaveable { mutableStateOf("") }
    var settlementNumber by rememberSaveable {
        mutableStateOf(generateDefaultSettlementNumber(initialWeek.second, data.driverSettlements.size + 1))
    }
    var weekStartMillis by rememberSaveable { mutableLongStateOf(initialWeek.first) }
    var weekEndMillis by rememberSaveable { mutableLongStateOf(initialWeek.second) }
    var payStructure by rememberSaveable { mutableStateOf(DriverPayStructure.PERCENT_OF_GROSS) }
    var grossRevenueText by rememberSaveable { mutableStateOf("6500") }
    var driverPercentText by rememberSaveable { mutableStateOf("28") }
    var loadedMilesText by rememberSaveable { mutableStateOf("2450") }
    var ratePerMileText by rememberSaveable { mutableStateOf("0.65") }
    var flatPayText by rememberSaveable { mutableStateOf("1800") }
    var bonusText by rememberSaveable { mutableStateOf("") }
    var reimbursementText by rememberSaveable { mutableStateOf("") }
    var fuelAdvanceText by rememberSaveable { mutableStateOf("") }
    var escrowText by rememberSaveable { mutableStateOf("") }
    var insuranceText by rememberSaveable { mutableStateOf("") }
    var otherDeductionText by rememberSaveable { mutableStateOf("") }
    var otherDeductionNote by rememberSaveable { mutableStateOf("") }
    var status by rememberSaveable { mutableStateOf(DriverSettlementStatus.DRAFT) }
    var paymentMethod by rememberSaveable { mutableStateOf(PaymentMethod.BANK_ACH) }
    var notes by rememberSaveable { mutableStateOf("") }

    val selectedTruck = remember(data.trucks, selectedTruckId) {
        data.trucks.firstOrNull { it.id == selectedTruckId }
    }
    val effectiveTruckId = selectedTruck?.id ?: FLEET_GENERAL_TRUCK_ID
    val effectiveTruckName = selectedTruck?.name ?: FLEET_GENERAL_TRUCK_NAME

    val grossRevenueCents = (parseDollarsToCents(grossRevenueText) ?: 0L).coerceIn(0L, 1_000_000_000L)
    val driverPercent = (driverPercentText.trim().toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0)
    val loadedMiles = (loadedMilesText.trim().replace(",", "").toLongOrNull() ?: 0L).coerceIn(0L, 100_000L)
    val ratePerMileCents = ((ratePerMileText.trim().toDoubleOrNull() ?: 0.0) * 100.0)
        .roundToLong()
        .coerceIn(0L, 10_000L)
    val flatPayCents = (parseDollarsToCents(flatPayText) ?: 0L).coerceIn(0L, 100_000_000L)
    val bonusCents = (parseDollarsToCents(bonusText) ?: 0L).coerceIn(0L, 100_000_000L)
    val reimbCents = (parseDollarsToCents(reimbursementText) ?: 0L).coerceIn(0L, 100_000_000L)
    val fuelAdvCents = (parseDollarsToCents(fuelAdvanceText) ?: 0L).coerceIn(0L, 100_000_000L)
    val escrowCents = (parseDollarsToCents(escrowText) ?: 0L).coerceIn(0L, 100_000_000L)
    val insuranceCents = (parseDollarsToCents(insuranceText) ?: 0L).coerceIn(0L, 100_000_000L)
    val otherDedCents = (parseDollarsToCents(otherDeductionText) ?: 0L).coerceIn(0L, 100_000_000L)

    val math = computeDriverSettlementMath(
        payStructure = payStructure,
        grossRevenueCents = grossRevenueCents,
        driverPercent = driverPercent,
        loadedMiles = loadedMiles,
        ratePerMileCents = ratePerMileCents,
        flatPayCents = flatPayCents,
        bonusAccessorialCents = bonusCents,
        reimbursementCents = reimbCents,
        fuelAdvanceCents = fuelAdvCents,
        escrowDeductionCents = escrowCents,
        insuranceDeductionCents = insuranceCents,
        otherDeductionCents = otherDedCents,
    )

    val matchingWeekLoads = remember(data.earnings, effectiveTruckId, weekStartMillis, weekEndMillis) {
        data.earnings.filter { earning ->
            val inTruck = effectiveTruckId == FLEET_GENERAL_TRUCK_ID || earning.truckId == effectiveTruckId
            val inWeek = earning.earningDateMillis in weekStartMillis..weekEndMillis
            inTruck && inWeek
        }
    }

    fun buildCurrentSettlement(): DriverSettlement = DriverSettlement(
        id = editingId.orEmpty(),
        truckId = effectiveTruckId,
        truckName = effectiveTruckName,
        driverName = driverName.trim().ifBlank { "Driver" },
        settlementNumber = settlementNumber.trim().ifBlank {
            generateDefaultSettlementNumber(weekEndMillis, data.driverSettlements.size + 1)
        },
        payPeriodStartMillis = weekStartMillis,
        payPeriodEndMillis = weekEndMillis,
        payStructure = payStructure.name,
        grossRevenueCents = grossRevenueCents,
        driverPercent = driverPercent,
        loadedMiles = loadedMiles,
        ratePerMileCents = ratePerMileCents,
        flatPayCents = flatPayCents,
        bonusAccessorialCents = bonusCents,
        reimbursementCents = reimbCents,
        fuelAdvanceCents = fuelAdvCents,
        escrowDeductionCents = escrowCents,
        insuranceDeductionCents = insuranceCents,
        otherDeductionCents = otherDedCents,
        otherDeductionNote = otherDeductionNote.trim().takeIf { it.isNotEmpty() },
        basePayCents = math.basePayCents,
        totalDeductionsCents = math.totalDeductionsCents,
        netPayCents = math.netPayCents,
        status = status.name,
        paymentMethod = paymentMethod.name,
        notes = notes.trim().takeIf { it.isNotEmpty() },
    )

    fun loadSettlementIntoBuilder(item: DriverSettlement) {
        editingId = item.id
        selectedTruckId = item.truckId
        driverName = item.driverName
        settlementNumber = item.settlementNumber
        weekStartMillis = item.payPeriodStartMillis
        weekEndMillis = item.payPeriodEndMillis
        payStructure = item.payStructureEnum
        grossRevenueText = formatCentsForInput(item.grossRevenueCents)
        driverPercentText = formatNumberInput(item.driverPercent)
        loadedMilesText = if (item.loadedMiles > 0L) item.loadedMiles.toString() else ""
        ratePerMileText = String.format(Locale.US, "%.2f", item.ratePerMileCents / 100.0)
        flatPayText = formatCentsForInput(item.flatPayCents)
        bonusText = formatCentsForInput(item.bonusAccessorialCents)
        reimbursementText = formatCentsForInput(item.reimbursementCents)
        fuelAdvanceText = formatCentsForInput(item.fuelAdvanceCents)
        escrowText = formatCentsForInput(item.escrowDeductionCents)
        insuranceText = formatCentsForInput(item.insuranceDeductionCents)
        otherDeductionText = formatCentsForInput(item.otherDeductionCents)
        otherDeductionNote = item.otherDeductionNote.orEmpty()
        status = item.statusEnum
        paymentMethod = item.paymentMethodEnum
        notes = item.notes.orEmpty()
        activeTab = SettlementScreenTab.BUILDER
    }

    fun resetToBlankDraft() {
        val freshWeek = defaultSettlementWeekRange()
        editingId = null
        driverName = ""
        weekStartMillis = freshWeek.first
        weekEndMillis = freshWeek.second
        settlementNumber = generateDefaultSettlementNumber(freshWeek.second, data.driverSettlements.size + 1)
        bonusText = ""
        reimbursementText = ""
        fuelAdvanceText = ""
        escrowText = ""
        insuranceText = ""
        otherDeductionText = ""
        otherDeductionNote = ""
        status = DriverSettlementStatus.DRAFT
        notes = ""
        onClearAiAudit()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("driver_settlement_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Top Builder / Saved History Segmented Bar
        item {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settlement_tab_switcher"),
            ) {
                SegmentedButton(
                    selected = activeTab == SettlementScreenTab.BUILDER,
                    onClick = { activeTab = SettlementScreenTab.BUILDER },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("settlement_tab_builder"),
                ) {
                    Text(
                        text = if (editingId != null) "Editing Stub" else stringResource(R.string.settlement_tab_builder),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                SegmentedButton(
                    selected = activeTab == SettlementScreenTab.HISTORY,
                    onClick = { activeTab = SettlementScreenTab.HISTORY },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("settlement_tab_history"),
                ) {
                    Text(
                        text = "${stringResource(R.string.settlement_tab_history)} (${data.driverSettlements.size})",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        if (activeTab == SettlementScreenTab.HISTORY) {
            item {
                DriverSettlementHistorySection(
                    settlements = data.driverSettlements,
                    isSaving = isSaving,
                    isExportingPdf = isExportingPdf,
                    onEditSettlement = { loadSettlementIntoBuilder(it) },
                    onTogglePaid = onTogglePaid,
                    onExportPdf = onExportPdf,
                    onAuditSettlement = { item ->
                        loadSettlementIntoBuilder(item)
                        val linkedTruck = data.trucks.firstOrNull { it.id == item.truckId }
                        onRunAiAudit(item, linkedTruck)
                    },
                    onDeleteSettlement = { item ->
                        if (editingId == item.id) editingId = null
                        onDeleteSettlement(item.id)
                    },
                    onStartNewStub = {
                        resetToBlankDraft()
                        activeTab = SettlementScreenTab.BUILDER
                    },
                )
            }
        } else {
            // 1. Live Hero Pay Stub Payout Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settlement_hero_card"),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = AsphaltSlate),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(listOf(AsphaltDeep, AsphaltSlate, AsphaltElevated))
                            )
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = "NET DRIVER PAYOUT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HighwayAmberBright,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = formatCurrency(math.netPayCents),
                                    style = MaterialTheme.typography.displaySmall,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = if (math.netPayCents >= 0L) DieselEmeraldDark else CrimsonAlert,
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.1f),
                            ) {
                                Text(
                                    text = status.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (status == DriverSettlementStatus.PAID) {
                                        DieselEmeraldDark
                                    } else {
                                        HighwayAmberBright
                                    },
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            HeroMetricPill(
                                label = "Gross Pay",
                                value = formatCurrency(math.grossPayBeforeDeductionsCents),
                                valueColor = Color.White,
                                modifier = Modifier.weight(1f),
                            )
                            HeroMetricPill(
                                label = "Deductions",
                                value = "-${formatCurrency(math.totalDeductionsCents)}",
                                valueColor = if (math.totalDeductionsCents > 0L) {
                                    Color(0xFFFFA599)
                                } else {
                                    Color.White.copy(alpha = 0.78f)
                                },
                                modifier = Modifier.weight(1f),
                            )
                            HeroMetricPill(
                                label = "Net $/mi",
                                value = math.effectiveNetPerMile?.let {
                                    String.format(Locale.US, "$%.2f", it)
                                } ?: "—",
                                valueColor = HighwayAmberBright,
                                modifier = Modifier.weight(0.85f),
                            )
                        }

                        math.carrierRetainedCents?.let { retained ->
                            val pctText = math.carrierMarginPercent?.let {
                                String.format(Locale.US, " (%.1f%% of gross)", it)
                            }.orEmpty()
                            Text(
                                text = "Carrier retains ${formatCurrency(retained)}$pctText before truck fuel & fixed costs",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.78f),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = {
                                    if (driverName.trim().isEmpty()) {
                                        onShowMessage("Enter a driver name before saving this settlement")
                                        return@Button
                                    }
                                    val built = buildCurrentSettlement()
                                    onSaveSettlement(built, editingId != null) { savedId ->
                                        editingId = savedId
                                    }
                                },
                                enabled = !isSaving,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = HighwayAmberBright,
                                    contentColor = AsphaltDeep,
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(48.dp)
                                    .testTag("settlement_save_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Save,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (editingId != null) {
                                        stringResource(R.string.settlement_update_button)
                                    } else {
                                        stringResource(R.string.settlement_save_button)
                                    },
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }

                            OutlinedButton(
                                onClick = { onExportPdf(buildCurrentSettlement()) },
                                enabled = !isExportingPdf,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settlement_export_pdf_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PictureAsPdf,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp),
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = stringResource(R.string.settlement_pdf_button),
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                )
                            }

                            OutlinedButton(
                                onClick = { onRunAiAudit(buildCurrentSettlement(), selectedTruck) },
                                enabled = !coachState.isLoading,
                                border = BorderStroke(1.dp, HighwayAmberBright.copy(alpha = 0.65f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = HighwayAmberBright),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .weight(0.95f)
                                    .height(48.dp)
                                    .testTag("settlement_hero_ai_audit_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp),
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = stringResource(R.string.settlement_ai_audit_button),
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                )
                            }
                        }

                        if (editingId != null) {
                            TextButton(
                                onClick = { resetToBlankDraft() },
                                colors = ButtonDefaults.textButtonColors(contentColor = Color.White.copy(alpha = 0.85f)),
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .heightIn(min = 48.dp)
                                    .testTag("settlement_new_blank_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Start New Blank Stub")
                            }
                        }
                    }
                }
            }

            // 2. Inline Gemini AI Settlement Coach & Rate/Audit Advisor
            item {
                DriverSettlementCoachCard(
                    coachState = coachState,
                    onRunAudit = { onRunAiAudit(buildCurrentSettlement(), selectedTruck) },
                    onClearAudit = onClearAiAudit,
                )
            }

            // 3. Linked Truck Selector + Optional 1-Tap Pull Truck Week Loads
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalShipping,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = "Linked Truck",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            selectedTruck?.let { t ->
                                Text(
                                    text = "${formatNumber(t.odometerMiles)} mi",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = MonoFontFamily,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            activeTrucks.forEach { truck ->
                                val isSelected = effectiveTruckId == truck.id
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedTruckId = truck.id },
                                    label = {
                                        Text(
                                            text = truck.name,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        )
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("settlement_truck_chip_${truck.id}"),
                                )
                            }
                            FilterChip(
                                selected = effectiveTruckId == FLEET_GENERAL_TRUCK_ID,
                                onClick = { selectedTruckId = FLEET_GENERAL_TRUCK_ID },
                                label = { Text(FLEET_GENERAL_TRUCK_NAME) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("settlement_truck_chip_general"),
                            )
                        }

                        if (matchingWeekLoads.isNotEmpty()) {
                            val weekGross = matchingWeekLoads.sumOf { it.amountCents }
                            val weekMiles = matchingWeekLoads.sumOf { it.loadedMiles ?: 0L }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${matchingWeekLoads.size} logged ${if (matchingWeekLoads.size == 1) "load" else "loads"} in selected week",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = "${formatCurrency(weekGross)} gross · ${formatNumber(weekMiles)} mi",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            grossRevenueText = formatCentsForInput(weekGross)
                                            if (weekMiles > 0L) {
                                                loadedMilesText = weekMiles.toString()
                                            }
                                            onShowMessage("Filled ${formatCurrency(weekGross)} & ${formatNumber(weekMiles)} mi from week loads")
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("settlement_pull_week_loads_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Download,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Fill Totals", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Driver Details & Weekly Pay Period
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Driver & Pay Period",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )

                        // Week Period Switcher
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                IconButton(
                                    onClick = {
                                        val (nextStart, nextEnd) = shiftSettlementWeek(weekStartMillis, -1)
                                        weekStartMillis = nextStart
                                        weekEndMillis = nextEnd
                                        if (editingId == null) {
                                            settlementNumber = generateDefaultSettlementNumber(
                                                nextEnd,
                                                data.driverSettlements.size + 1,
                                            )
                                        }
                                    },
                                    modifier = Modifier.testTag("settlement_prev_week_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                        contentDescription = "Previous pay week",
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "PAY WEEK (MON–SUN)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = formatSettlementWeekRange(weekStartMillis, weekEndMillis),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val (nextStart, nextEnd) = shiftSettlementWeek(weekStartMillis, 1)
                                        weekStartMillis = nextStart
                                        weekEndMillis = nextEnd
                                        if (editingId == null) {
                                            settlementNumber = generateDefaultSettlementNumber(
                                                nextEnd,
                                                data.driverSettlements.size + 1,
                                            )
                                        }
                                    },
                                    modifier = Modifier.testTag("settlement_next_week_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = "Next pay week",
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = driverName,
                                onValueChange = { if (it.length <= 80) driverName = it },
                                label = { Text("Driver Name *") },
                                placeholder = { Text("e.g. Marcus Reed") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1.25f)
                                    .testTag("settlement_driver_name_input"),
                            )
                            OutlinedTextField(
                                value = settlementNumber,
                                onValueChange = { if (it.length <= 40) settlementNumber = it },
                                label = { Text("Stub #") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(0.95f)
                                    .testTag("settlement_number_input"),
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SETTLEMENT_PAYMENT_METHODS.forEach { method ->
                                FilterChip(
                                    selected = paymentMethod == method,
                                    onClick = { paymentMethod = method },
                                    label = { Text(method.label) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("settlement_method_${method.name.lowercase()}"),
                                )
                            }
                            FilterChip(
                                selected = status == DriverSettlementStatus.PAID,
                                onClick = {
                                    status = if (status == DriverSettlementStatus.PAID) {
                                        DriverSettlementStatus.DRAFT
                                    } else {
                                        DriverSettlementStatus.PAID
                                    }
                                },
                                leadingIcon = if (status == DriverSettlementStatus.PAID) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                } else {
                                    null
                                },
                                label = { Text(if (status == DriverSettlementStatus.PAID) "Paid" else "Mark Paid") },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("settlement_status_chip"),
                            )
                        }
                    }
                }
            }

            // 5. Pay Structure, Quick Presets & Manual Rate Inputs
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Pay Structure & Rates",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )

                        // Quick Presets Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            DRIVER_SETTLEMENT_PRESETS.forEach { preset ->
                                FilterChip(
                                    selected = payStructure == preset.payStructure &&
                                        ((preset.payStructure == DriverPayStructure.PERCENT_OF_GROSS && driverPercent == preset.driverPercent) ||
                                            (preset.payStructure == DriverPayStructure.CENTS_PER_MILE && ratePerMileCents == preset.ratePerMileCents) ||
                                            (preset.payStructure == DriverPayStructure.FLAT_WEEKLY && flatPayCents == preset.flatPayCents)),
                                    onClick = {
                                        payStructure = preset.payStructure
                                        driverPercentText = formatNumberInput(preset.driverPercent)
                                        ratePerMileText = String.format(Locale.US, "%.2f", preset.ratePerMileCents / 100.0)
                                        if (preset.flatPayCents > 0L) {
                                            flatPayText = formatCentsForInput(preset.flatPayCents)
                                        }
                                        escrowText = formatCentsForInput(preset.defaultEscrowCents)
                                        insuranceText = formatCentsForInput(preset.defaultInsuranceCents)
                                    },
                                    label = { Text(preset.label) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("settlement_preset_${preset.key}"),
                                )
                            }
                        }

                        // Structure Segmented Control
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            DriverPayStructure.entries.forEachIndexed { idx, option ->
                                SegmentedButton(
                                    selected = payStructure == option,
                                    onClick = { payStructure = option },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = idx,
                                        count = DriverPayStructure.entries.size,
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("settlement_structure_${option.name.lowercase()}"),
                                ) {
                                    Text(option.shortLabel, maxLines = 1)
                                }
                            }
                        }

                        // Primary rate inputs by selected structure
                        when (payStructure) {
                            DriverPayStructure.PERCENT_OF_GROSS -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    OutlinedTextField(
                                        value = grossRevenueText,
                                        onValueChange = { grossRevenueText = filterDecimalInput(it) },
                                        label = { Text("Truck Gross ($)") },
                                        prefix = { Text("$") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier
                                            .weight(1.2f)
                                            .testTag("settlement_gross_input"),
                                    )
                                    OutlinedTextField(
                                        value = driverPercentText,
                                        onValueChange = { driverPercentText = filterDecimalInput(it) },
                                        label = { Text("Driver Split (%)") },
                                        suffix = { Text("%") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier
                                            .weight(0.9f)
                                            .testTag("settlement_percent_input"),
                                    )
                                }
                                OutlinedTextField(
                                    value = loadedMilesText,
                                    onValueChange = { loadedMilesText = it.filter { ch -> ch.isDigit() }.take(6) },
                                    label = { Text("Weekly Loaded Miles (optional for $/mi)") },
                                    suffix = { Text("mi") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settlement_miles_input"),
                                )
                            }

                            DriverPayStructure.CENTS_PER_MILE -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    OutlinedTextField(
                                        value = loadedMilesText,
                                        onValueChange = { loadedMilesText = it.filter { ch -> ch.isDigit() }.take(6) },
                                        label = { Text("Loaded Miles") },
                                        suffix = { Text("mi") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier
                                            .weight(1.1f)
                                            .testTag("settlement_miles_input"),
                                    )
                                    OutlinedTextField(
                                        value = ratePerMileText,
                                        onValueChange = { ratePerMileText = filterDecimalInput(it) },
                                        label = { Text("Rate ($/mi)") },
                                        prefix = { Text("$") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settlement_cpm_input"),
                                    )
                                }
                                OutlinedTextField(
                                    value = grossRevenueText,
                                    onValueChange = { grossRevenueText = filterDecimalInput(it) },
                                    label = { Text("Truck Gross Revenue (optional for margin)") },
                                    prefix = { Text("$") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settlement_gross_input"),
                                )
                            }

                            DriverPayStructure.FLAT_WEEKLY -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    OutlinedTextField(
                                        value = flatPayText,
                                        onValueChange = { flatPayText = filterDecimalInput(it) },
                                        label = { Text("Flat Weekly Base ($)") },
                                        prefix = { Text("$") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier
                                            .weight(1.1f)
                                            .testTag("settlement_flat_input"),
                                    )
                                    OutlinedTextField(
                                        value = loadedMilesText,
                                        onValueChange = { loadedMilesText = it.filter { ch -> ch.isDigit() }.take(6) },
                                        label = { Text("Miles (opt)") },
                                        suffix = { Text("mi") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier
                                            .weight(0.9f)
                                            .testTag("settlement_miles_input"),
                                    )
                                }
                                OutlinedTextField(
                                    value = grossRevenueText,
                                    onValueChange = { grossRevenueText = filterDecimalInput(it) },
                                    label = { Text("Truck Gross Revenue (optional for margin)") },
                                    prefix = { Text("$") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settlement_gross_input"),
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                        Text(
                            text = "Add-Ons & Reimbursements",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = bonusText,
                                onValueChange = { bonusText = filterDecimalInput(it) },
                                label = { Text("Bonus / Detention") },
                                prefix = { Text("$") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settlement_bonus_input"),
                            )
                            OutlinedTextField(
                                value = reimbursementText,
                                onValueChange = { reimbursementText = filterDecimalInput(it) },
                                label = { Text("Reimbursements") },
                                prefix = { Text("$") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settlement_reimbursement_input"),
                            )
                        }
                    }
                }
            }

            // 6. Deductions & Advances Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Deductions & Advances",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "-${formatCurrency(math.totalDeductionsCents)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = if (math.totalDeductionsCents > 0L) {
                                    CrimsonAlert
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = fuelAdvanceText,
                                onValueChange = { fuelAdvanceText = filterDecimalInput(it) },
                                label = { Text("Fuel / Cash Adv") },
                                prefix = { Text("$") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settlement_fuel_advance_input"),
                            )
                            OutlinedTextField(
                                value = escrowText,
                                onValueChange = { escrowText = filterDecimalInput(it) },
                                label = { Text("Escrow Reserve") },
                                prefix = { Text("$") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settlement_escrow_input"),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = insuranceText,
                                onValueChange = { insuranceText = filterDecimalInput(it) },
                                label = { Text("Insurance / Occ") },
                                prefix = { Text("$") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settlement_insurance_input"),
                            )
                            OutlinedTextField(
                                value = otherDeductionText,
                                onValueChange = { otherDeductionText = filterDecimalInput(it) },
                                label = { Text("Other Deduction") },
                                prefix = { Text("$") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settlement_other_deduction_input"),
                            )
                        }

                        if (otherDedCents > 0L || otherDeductionNote.isNotEmpty()) {
                            OutlinedTextField(
                                value = otherDeductionNote,
                                onValueChange = { if (it.length <= 120) otherDeductionNote = it },
                                label = { Text("Other Deduction Description (Audit Trail)") },
                                placeholder = { Text("e.g. ELD fee, trailer rent, toll pass") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settlement_other_deduction_note_input"),
                            )
                        }

                        OutlinedTextField(
                            value = notes,
                            onValueChange = { if (it.length <= 400) notes = it },
                            label = { Text("Pay Stub Notes (printed on PDF)") },
                            placeholder = { Text("Load numbers, detention stops, or direct deposit memo…") },
                            minLines = 2,
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settlement_notes_input"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroMetricPill(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.08f),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.7f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun filterDecimalInput(raw: String): String {
    val sb = StringBuilder()
    var seenDot = false
    for (ch in raw) {
        if (ch.isDigit()) {
            sb.append(ch)
        } else if (ch == '.' && !seenDot) {
            seenDot = true
            sb.append(ch)
        }
    }
    return sb.toString().take(12)
}

private fun formatCentsForInput(cents: Long): String {
    if (cents <= 0L) return ""
    return if (cents % 100L == 0L) {
        (cents / 100L).toString()
    } else {
        String.format(Locale.US, "%.2f", cents / 100.0)
    }
}

private fun formatNumberInput(value: Double): String {
    if (value <= 0.0) return ""
    return if (value % 1.0 == 0.0) {
        value.toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", value)
    }
}
