package com.example.ui.dvir

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DvirInspection
import com.example.data.DvirStatus
import com.example.data.formatDateShort
import com.example.data.formatNumber
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DieselEmerald
import com.example.ui.theme.HighwayAmber
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.DvirTipsUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun DvirAiTipsCard(
    state: DvirTipsUiState,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!state.isLoading && state.result == null && state.errorMessage == null) return

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dvir_ai_tips_card"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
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
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = HighwayAmber,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.dvir_ai_tips_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        state.auditedLabel?.let { lbl ->
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("dvir_ai_tips_dismiss"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.dvir_ai_tips_dismiss),
                    )
                }
            }

            if (state.isLoading) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(vertical = 6.dp),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.5.dp,
                        color = HighwayAmber,
                    )
                    Text(
                        text = stringResource(R.string.dvir_ai_tips_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else if (state.errorMessage != null) {
                Text(
                    text = state.errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CrimsonAlert,
                )
            } else if (state.result != null) {
                val res = state.result
                val badgeColor = when {
                    res.safetyScore < 60 -> CrimsonAlert
                    res.safetyScore < 85 -> WarningAmber
                    else -> DieselEmerald
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        color = badgeColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = res.readinessBadge,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Text(
                        text = "Safety Score ${res.safetyScore}/100",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Text(
                    text = res.headlineSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                if (res.oosRiskAlerts.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = "CVSA / OOS Risk Watch",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = CrimsonAlert,
                    )
                    res.oosRiskAlerts.forEach { alert ->
                        Text(
                            text = "• $alert",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                if (res.roadsideTips.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = "Roadside Walk-Around Tips",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    res.roadsideTips.forEach { tip ->
                        Text(
                            text = "• $tip",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Next Step: ${res.recommendedShopAction}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DvirHistoryCard(
    inspection: DvirInspection,
    isExportingPdf: Boolean,
    onSharePdf: () -> Unit,
    onRunAiTips: () -> Unit,
    onSignOffCorrection: () -> Unit,
    onCreatePmTask: () -> Unit,
    onDelete: () -> Unit,
) {
    val statusColor = when {
        inspection.outOfServiceDefect -> CrimsonAlert
        inspection.hasOpenDefects -> WarningAmber
        else -> DieselEmerald
    }
    val statusBadgeText = when {
        inspection.outOfServiceDefect -> "OOS Risk"
        inspection.hasOpenDefects -> "Defects Open"
        inspection.statusEnum == DvirStatus.DEFECTS_CORRECTED -> "Corrected"
        else -> "Safe / Pass"
    }
    val timeLabel = remember(inspection.inspectionDateMillis) {
        SimpleDateFormat("h:mm a", Locale.US).format(Date(inspection.inspectionDateMillis))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dvir_history_card_${inspection.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (inspection.outOfServiceDefect) {
                CrimsonAlert.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "${inspection.typeEnum.label} · ${inspection.truckName}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = buildString {
                            append(formatDateShort(inspection.inspectionDateMillis))
                            append(" · ")
                            append(timeLabel)
                            if (inspection.odometerMiles > 0L) {
                                append(" · ")
                                append("${formatNumber(inspection.odometerMiles)} mi")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = MonoFontFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val secondaryMeta = listOfNotNull(
                        inspection.presetEnum.shortLabel,
                        inspection.trailerNumber?.takeIf { it.isNotBlank() }?.let { "Trl $it" },
                        inspection.locationLabel?.takeIf { it.isNotBlank() },
                    ).joinToString(" · ")
                    if (secondaryMeta.isNotBlank()) {
                        Text(
                            text = secondaryMeta,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Surface(
                    color = statusColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (inspection.hasOpenDefects) {
                                Icons.Rounded.WarningAmber
                            } else {
                                Icons.Rounded.CheckCircle
                            },
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = statusBadgeText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = statusColor,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            if (inspection.defectLabels.isNotEmpty()) {
                Surface(
                    color = statusColor.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Defects (${inspection.defectLabels.size}): ${inspection.defectLabels.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = statusColor,
                        )
                        inspection.defectNotes?.takeIf { it.isNotBlank() }?.let { note ->
                            Text(
                                text = note,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            if (inspection.statusEnum == DvirStatus.DEFECTS_CORRECTED &&
                !inspection.correctiveActionNotes.isNullOrBlank()
            ) {
                Surface(
                    color = DieselEmerald.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Corrected: ${inspection.correctiveActionNotes} (Signed: ${inspection.mechanicSignOff.orEmpty()})",
                        style = MaterialTheme.typography.bodySmall,
                        color = DieselEmerald,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedButton(
                    onClick = onSharePdf,
                    enabled = !isExportingPdf,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dvir_share_pdf_${inspection.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PictureAsPdf,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.dvir_share_pdf))
                }

                OutlinedButton(
                    onClick = onRunAiTips,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dvir_ai_tips_${inspection.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.dvir_ai_tips_action))
                }

                if (inspection.hasOpenDefects) {
                    Button(
                        onClick = onSignOffCorrection,
                        colors = ButtonDefaults.buttonColors(containerColor = DieselEmerald),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("dvir_signoff_${inspection.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.dvir_mark_corrected))
                    }

                    OutlinedButton(
                        onClick = onCreatePmTask,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("dvir_create_pm_${inspection.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Build,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.dvir_create_pm_task))
                    }
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("dvir_delete_${inspection.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.dvir_delete_action),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
internal fun DvirCorrectiveSignOffDialog(
    inspection: DvirInspection,
    defaultSigner: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (notes: String, mechanicName: String) -> Unit,
) {
    var repairNotes by remember(inspection.id) { mutableStateOf("") }
    var mechanicName by remember(inspection.id, defaultSigner) { mutableStateOf(defaultSigner) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dvir_signoff_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Certify that defects on ${inspection.truckName} (${inspection.defectLabels.joinToString(", ")}) have been repaired or do not affect safe operation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = repairNotes,
                    onValueChange = { repairNotes = it.take(500) },
                    label = { Text(stringResource(R.string.dvir_repair_notes_label)) },
                    placeholder = { Text("e.g., Replaced marker light & glad hand seal at TA Shop") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dvir_signoff_notes_input"),
                )
                OutlinedTextField(
                    value = mechanicName,
                    onValueChange = { mechanicName = it.take(80) },
                    label = { Text(stringResource(R.string.dvir_mechanic_signoff_label)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dvir_signoff_mechanic_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(repairNotes.trim(), mechanicName.trim()) },
                enabled = !isSaving && repairNotes.isNotBlank() && mechanicName.isNotBlank(),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("dvir_signoff_confirm"),
            ) {
                Text(stringResource(R.string.dvir_certify_repair_cta))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
