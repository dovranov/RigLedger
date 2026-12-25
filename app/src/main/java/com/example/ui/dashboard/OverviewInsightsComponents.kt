package com.example.ui.dashboard

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SettlementStatus
import com.example.data.formatCompactCurrency
import com.example.data.formatCurrency
import com.example.data.formatSignedCurrency
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CatFuelColor
import com.example.ui.theme.CatPaymentColor
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonAlertDark
import com.example.ui.theme.DieselEmerald
import com.example.ui.theme.DieselEmeraldDark
import com.example.ui.theme.HighwayAmber
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.FleetUiData
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OverviewModeToggleBar(
    isRoadView: Boolean,
    onToggleRoadView: (Boolean) -> Unit,
) {
    SingleChoiceSegmentedButtonRow(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("overview_mode_segmented_bar"),
    ) {
        SegmentedButton(
            selected = isRoadView,
            onClick = { onToggleRoadView(true) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Speed,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            },
            modifier = Modifier.testTag("overview_mode_road_button"),
        ) {
            Text(
                text = stringResource(R.string.overview_mode_road),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        SegmentedButton(
            selected = !isRoadView,
            onClick = { onToggleRoadView(false) },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Analytics,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            },
            modifier = Modifier.testTag("overview_mode_full_button"),
        ) {
            Text(
                text = stringResource(R.string.overview_mode_full),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private data class AttentionAlertItem(
    val id: String,
    val title: String,
    val badge: String,
    val icon: ImageVector,
    val accent: Color,
    val onClick: () -> Unit,
)

@Composable
internal fun NeedsAttentionStrip(
    data: FleetUiData,
    onOpenBills: () -> Unit,
    onOpenEarnings: () -> Unit,
    onOpenExpenses: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenMaintenance: () -> Unit,
    onOpenAddTruck: () -> Unit,
) {
    val pendingLoads = data.periodEarnings.filter { it.statusEnum == SettlementStatus.PENDING }
    val missingReceiptCount = (data.taxReportSummary.deductibleExpenseCount - data.taxReportSummary.receiptCoverageCount)
        .coerceAtLeast(0)
    val missingIftaStates = data.taxReportSummary.iftaUnassignedStateFills

    val alerts = buildList {
        if (data.overdueMaintenanceCount > 0) {
            add(
                AttentionAlertItem(
                    id = "pm_overdue",
                    title = "${data.overdueMaintenanceCount} PM/DOT Overdue",
                    badge = "Urgent",
                    icon = Icons.Rounded.VerifiedUser,
                    accent = CrimsonAlert,
                    onClick = onOpenMaintenance,
                )
            )
        }
        if (data.dueSoonMaintenanceCount > 0) {
            add(
                AttentionAlertItem(
                    id = "pm_due_soon",
                    title = "${data.dueSoonMaintenanceCount} PM/DOT Due Soon",
                    badge = "PM",
                    icon = Icons.Rounded.Build,
                    accent = HighwayAmber,
                    onClick = onOpenMaintenance,
                )
            )
        }
        if (data.unpaidBillsThisMonth.isNotEmpty()) {
            add(
                AttentionAlertItem(
                    id = "unpaid_bills",
                    title = "${data.unpaidBillsThisMonth.size} ${if (data.unpaidBillsThisMonth.size == 1) "Bill" else "Bills"} Due",
                    badge = formatCompactCurrency(data.unpaidBillsTotalCents),
                    icon = Icons.Rounded.CalendarMonth,
                    accent = CrimsonAlert,
                    onClick = onOpenBills,
                )
            )
        }
        if (pendingLoads.isNotEmpty()) {
            add(
                AttentionAlertItem(
                    id = "pending_loads",
                    title = "${pendingLoads.size} Unpaid ${if (pendingLoads.size == 1) "Load" else "Loads"}",
                    badge = formatCompactCurrency(data.pendingEarningsCents),
                    icon = Icons.Rounded.Payments,
                    accent = HighwayAmber,
                    onClick = onOpenEarnings,
                )
            )
        }
        if (missingIftaStates > 0) {
            add(
                AttentionAlertItem(
                    id = "missing_ifta",
                    title = "$missingIftaStates Fuel Need IFTA State",
                    badge = "IFTA",
                    icon = Icons.Rounded.LocalGasStation,
                    accent = CatFuelColor,
                    onClick = onOpenReports,
                )
            )
        }
        if (missingReceiptCount > 0) {
            add(
                AttentionAlertItem(
                    id = "missing_receipts",
                    title = "$missingReceiptCount Missing ${if (missingReceiptCount == 1) "Receipt" else "Receipts"}",
                    badge = "Audit",
                    icon = Icons.Rounded.CameraAlt,
                    accent = CatPaymentColor,
                    onClick = onOpenExpenses,
                )
            )
        }
        if (data.trucks.isEmpty()) {
            add(
                AttentionAlertItem(
                    id = "add_truck",
                    title = "Add Truck for Live CPM",
                    badge = "Setup",
                    icon = Icons.Rounded.LocalShipping,
                    accent = DieselEmerald,
                    onClick = onOpenAddTruck,
                )
            )
        }
    }

    if (alerts.isEmpty()) return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("overview_needs_attention_strip"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "Needs Attention (${alerts.size})",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            alerts.forEach { alert ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = alert.accent.copy(alpha = 0.11f),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .border(1.dp, alert.accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = alert.onClick)
                        .testTag("attention_pill_${alert.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(alert.accent.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = alert.icon,
                                contentDescription = null,
                                tint = alert.accent,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                        Text(
                            text = alert.title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = alert.accent.copy(alpha = 0.2f),
                        ) {
                            Text(
                                text = alert.badge,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = alert.accent,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Open ${alert.title}",
                            tint = alert.accent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun FleetHealthGaugesCard(
    data: FleetUiData,
    onOpenEarnings: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenBills: () -> Unit,
) {
    val marginPct = data.profitMarginPercent
    val marginProgress = ((marginPct ?: 0.0) / 100.0).toFloat().coerceIn(0f, 1f)
    val marginColor = when {
        marginPct == null -> MaterialTheme.colorScheme.outline
        marginPct >= 30.0 -> DieselEmerald
        marginPct >= 10.0 -> HighwayAmber
        else -> CrimsonAlert
    }

    val deductibleCount = data.taxReportSummary.deductibleExpenseCount
    val receiptCount = data.taxReportSummary.receiptCoverageCount
    val receiptProgress = if (deductibleCount > 0) {
        (receiptCount.toFloat() / deductibleCount.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val receiptColor = when {
        deductibleCount == 0 -> MaterialTheme.colorScheme.outline
        receiptProgress >= 0.8f -> DieselEmerald
        receiptProgress >= 0.4f -> HighwayAmber
        else -> CrimsonAlert
    }

    val totalBills = data.unpaidBillsThisMonth.size + data.paidBillsThisMonthCount
    val billsProgress = if (totalBills > 0) {
        (data.paidBillsThisMonthCount.toFloat() / totalBills.toFloat()).coerceIn(0f, 1f)
    } else {
        1f
    }
    val billsColor = when {
        totalBills == 0 -> MaterialTheme.colorScheme.outline
        billsProgress >= 1f -> DieselEmerald
        billsProgress >= 0.5f -> HighwayAmber
        else -> CrimsonAlert
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            .testTag("overview_health_gauges_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionHeader(title = "Fleet Health Gauges")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CircularRingGaugeTile(
                    title = "Profit Margin",
                    centerText = marginPct?.let { "${it.roundToInt()}%" } ?: "—",
                    subtitle = if (data.periodDriverTakeHomeCents > 0L) {
                        formatSignedCurrency(data.periodNetProfitCents)
                    } else {
                        "Log loads"
                    },
                    progress = marginProgress,
                    accentColor = marginColor,
                    onClick = onOpenEarnings,
                    testTag = "gauge_profit_margin",
                    modifier = Modifier.weight(1f),
                )
                CircularRingGaugeTile(
                    title = "Receipt Audit",
                    centerText = if (deductibleCount > 0) "${(receiptProgress * 100f).roundToInt()}%" else "—",
                    subtitle = if (deductibleCount > 0) "$receiptCount/$deductibleCount photos" else "No expenses",
                    progress = receiptProgress,
                    accentColor = receiptColor,
                    onClick = onOpenReports,
                    testTag = "gauge_receipt_audit",
                    modifier = Modifier.weight(1f),
                )
                CircularRingGaugeTile(
                    title = "Bills Paid",
                    centerText = if (totalBills > 0) "${data.paidBillsThisMonthCount}/$totalBills" else "0",
                    subtitle = if (totalBills > 0) {
                        if (data.unpaidBillsThisMonth.isEmpty()) "All clear" else "${formatCurrency(data.unpaidBillsTotalCents)} left"
                    } else {
                        "No bills"
                    },
                    progress = if (totalBills > 0) billsProgress else 0f,
                    accentColor = billsColor,
                    onClick = onOpenBills,
                    testTag = "gauge_bills_paid",
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun CircularRingGaugeTile(
    title: String,
    centerText: String,
    subtitle: String,
    progress: Float,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "gauge_sweep_$title",
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(64.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(64.dp)) {
                val strokeWidth = 6.5.dp.toPx()
                val inset = strokeWidth / 2f
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(inset, inset)
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
                if (animatedProgress > 0.01f) {
                    drawArc(
                        color = accentColor,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                }
            }
            Text(
                text = centerText,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
            color = if (subtitle == "All clear") DieselEmeraldDark else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
