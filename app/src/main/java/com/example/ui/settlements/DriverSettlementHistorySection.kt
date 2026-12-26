package com.example.ui.settlements

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DriverPayStructure
import com.example.data.DriverSettlement
import com.example.data.DriverSettlementStatus
import com.example.data.formatCurrency
import com.example.data.formatNumber
import com.example.data.formatPercent
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DieselEmerald
import com.example.ui.theme.HighwayAmber
import com.example.ui.theme.MonoFontFamily
import java.util.Locale

private enum class SettlementHistoryFilter(val label: String) {
    ALL("All"),
    DRAFT("Drafts"),
    PAID("Paid"),
}

@Composable
fun DriverSettlementHistorySection(
    settlements: List<DriverSettlement>,
    isSaving: Boolean,
    isExportingPdf: Boolean,
    onEditSettlement: (DriverSettlement) -> Unit,
    onTogglePaid: (DriverSettlement) -> Unit,
    onExportPdf: (DriverSettlement) -> Unit,
    onAuditSettlement: (DriverSettlement) -> Unit,
    onDeleteSettlement: (DriverSettlement) -> Unit,
    onStartNewStub: () -> Unit,
) {
    var filter by remember { mutableStateOf(SettlementHistoryFilter.ALL) }
    var pendingDelete by remember { mutableStateOf<DriverSettlement?>(null) }

    val totalPaidOutCents = remember(settlements) {
        settlements.filter { it.statusEnum == DriverSettlementStatus.PAID }.sumOf { it.netPayCents }
    }
    val draftCount = remember(settlements) {
        settlements.count { it.statusEnum == DriverSettlementStatus.DRAFT }
    }
    val paidCount = remember(settlements) {
        settlements.count { it.statusEnum == DriverSettlementStatus.PAID }
    }

    val filtered = remember(settlements, filter) {
        when (filter) {
            SettlementHistoryFilter.ALL -> settlements
            SettlementHistoryFilter.DRAFT -> settlements.filter { it.statusEnum == DriverSettlementStatus.DRAFT }
            SettlementHistoryFilter.PAID -> settlements.filter { it.statusEnum == DriverSettlementStatus.PAID }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // KPI Summary Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HistoryKpiTile(
                label = "TOTAL PAID OUT",
                value = formatCurrency(totalPaidOutCents),
                accentColor = DieselEmerald,
                modifier = Modifier.weight(1.3f),
            )
            HistoryKpiTile(
                label = "DRAFTS",
                value = draftCount.toString(),
                accentColor = HighwayAmber,
                modifier = Modifier.weight(0.85f),
            )
            HistoryKpiTile(
                label = "PAID",
                value = paidCount.toString(),
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(0.85f),
            )
        }

        // Filter Chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SettlementHistoryFilter.entries.forEach { option ->
                val selected = filter == option
                FilterChip(
                    selected = selected,
                    onClick = { filter = option },
                    label = {
                        Text(
                            text = when (option) {
                                SettlementHistoryFilter.ALL -> "${option.label} (${settlements.size})"
                                SettlementHistoryFilter.DRAFT -> "${option.label} ($draftCount)"
                                SettlementHistoryFilter.PAID -> "${option.label} ($paidCount)"
                            },
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("settlement_history_filter_${option.name.lowercase()}"),
                )
            }
        }

        if (filtered.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(36.dp),
                    )
                    Text(
                        text = if (settlements.isEmpty()) {
                            "No saved driver settlements yet"
                        } else {
                            "No settlements match this filter"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Build a weekly driver pay stub with % of gross, $/mile, or flat weekly rates, then save it to cloud history or export a PDF stub.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (settlements.isEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = onStartNewStub,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("settlement_empty_create_button"),
                        ) {
                            Text("Build First Pay Stub")
                        }
                    }
                }
            }
        } else {
            filtered.forEach { item ->
                SettlementHistoryCard(
                    settlement = item,
                    isSaving = isSaving,
                    isExportingPdf = isExportingPdf,
                    onEdit = { onEditSettlement(item) },
                    onTogglePaid = { onTogglePaid(item) },
                    onExportPdf = { onExportPdf(item) },
                    onAudit = { onAuditSettlement(item) },
                    onRequestDelete = { pendingDelete = item },
                )
            }
        }
    }

    pendingDelete?.let { toDelete ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete Settlement?") },
            text = {
                Text(
                    "Remove ${toDelete.settlementNumber} for ${toDelete.driverName} (${formatCurrency(toDelete.netPayCents)}) from your cloud history?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSettlement(toDelete)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier.testTag("confirm_delete_settlement_button"),
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun HistoryKpiTile(
    label: String,
    value: String,
    accentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SettlementHistoryCard(
    settlement: DriverSettlement,
    isSaving: Boolean,
    isExportingPdf: Boolean,
    onEdit: () -> Unit,
    onTogglePaid: () -> Unit,
    onExportPdf: () -> Unit,
    onAudit: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    val isPaid = settlement.statusEnum == DriverSettlementStatus.PAID
    val statusColor = if (isPaid) DieselEmerald else HighwayAmber
    val payStructureSummary = when (settlement.payStructureEnum) {
        DriverPayStructure.PERCENT_OF_GROSS ->
            "${formatPercent(settlement.driverPercent)} of ${formatCurrency(settlement.grossRevenueCents)}"
        DriverPayStructure.CENTS_PER_MILE ->
            "${formatCurrency(settlement.ratePerMileCents)}/mi · ${formatNumber(settlement.loadedMiles)} mi"
        DriverPayStructure.FLAT_WEEKLY ->
            "Flat Weekly ${formatCurrency(settlement.flatPayCents)}"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settlement_history_card_${settlement.id}"),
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = settlement.driverName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = statusColor.copy(alpha = 0.14f),
                        ) {
                            Text(
                                text = settlement.statusEnum.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = "${settlement.settlementNumber} · ${settlement.periodRangeLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatCurrency(settlement.netPayCents),
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = if (settlement.netPayCents >= 0L) DieselEmerald else CrimsonAlert,
                    )
                    settlement.effectiveNetPerMile?.let { cpm ->
                        Text(
                            text = String.format(Locale.US, "$%.2f/mi net", cpm),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = MonoFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalShipping,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = settlement.truckName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = "•",
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
                Text(
                    text = payStructureSummary,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Gross Pay: ${formatCurrency(settlement.grossPayBeforeDeductionsCents)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Deductions: -${formatCurrency(settlement.totalDeductionsCents)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (settlement.totalDeductionsCents > 0L) {
                        CrimsonAlert
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("settlement_edit_${settlement.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Load", style = MaterialTheme.typography.labelMedium)
                }

                OutlinedButton(
                    onClick = onTogglePaid,
                    enabled = !isSaving,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("settlement_toggle_paid_${settlement.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = if (isPaid) MaterialTheme.colorScheme.onSurfaceVariant else DieselEmerald,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isPaid) "Draft" else "Mark Paid",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }

                Spacer(Modifier.weight(1f))

                IconButton(
                    onClick = onAudit,
                    modifier = Modifier.testTag("settlement_audit_${settlement.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "Run AI rate and audit check on ${settlement.settlementNumber}",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }

                IconButton(
                    onClick = onExportPdf,
                    enabled = !isExportingPdf,
                    modifier = Modifier.testTag("settlement_pdf_${settlement.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PictureAsPdf,
                        contentDescription = "Export PDF pay stub for ${settlement.settlementNumber}",
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                }

                IconButton(
                    onClick = onRequestDelete,
                    enabled = !isSaving,
                    modifier = Modifier.testTag("settlement_delete_${settlement.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete settlement ${settlement.settlementNumber}",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}
