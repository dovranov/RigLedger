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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalPolice
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.FleetUiData
import java.util.Locale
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
    onOpenBrokers: () -> Unit = {},
    onOpenCabCardVault: () -> Unit = {},
    onOpenDvir: () -> Unit = {},
    onOpenAddTruck: () -> Unit,
) {
    val brokerSummary = data.brokerLaneSummary
    val vault = data.complianceVaultSummary
    val dvir = data.dvirSummary
    val missingReceiptCount = (data.taxReportSummary.deductibleExpenseCount - data.taxReportSummary.receiptCoverageCount)
        .coerceAtLeast(0)
    val missingIftaStates = data.taxReportSummary.iftaUnassignedStateFills

    val alerts = buildList {
        if (dvir.outOfServiceCount > 0) {
            add(
                AttentionAlertItem(
                    id = "dvir_oos",
                    title = "${dvir.outOfServiceCount} DVIR Out-of-Service ${if (dvir.outOfServiceCount == 1) "Defect" else "Defects"}",
                    badge = "OOS",
                    icon = Icons.Rounded.FactCheck,
                    accent = CrimsonAlert,
                    onClick = onOpenDvir,
                )
            )
        } else if (dvir.openDefectCount > 0) {
            add(
                AttentionAlertItem(
                    id = "dvir_open_defects",
                    title = "${dvir.openDefectCount} Open DVIR ${if (dvir.openDefectCount == 1) "Defect" else "Defects"}",
                    badge = "DVIR",
                    icon = Icons.Rounded.FactCheck,
                    accent = WarningAmber,
                    onClick = onOpenDvir,
                )
            )
        }
        if (vault.expiredCount > 0) {
            add(
                AttentionAlertItem(
                    id = "vault_expired",
                    title = "${vault.expiredCount} Cab-Card ${if (vault.expiredCount == 1) "Doc" else "Docs"} Expired",
                    badge = "DOT",
                    icon = Icons.Rounded.LocalPolice,
                    accent = CrimsonAlert,
                    onClick = onOpenCabCardVault,
                )
            )
        }
        if (brokerSummary.overdueInvoiceCount > 0) {
            add(
                AttentionAlertItem(
                    id = "overdue_invoices",
                    title = "${brokerSummary.overdueInvoiceCount} Broker ${if (brokerSummary.overdueInvoiceCount == 1) "Invoice" else "Invoices"} Overdue",
                    badge = formatCompactCurrency(brokerSummary.overdueReceivablesCents),
                    icon = Icons.Rounded.WarningAmber,
                    accent = CrimsonAlert,
                    onClick = onOpenBrokers,
                )
            )
        }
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
        if (vault.expiringSoonCount > 0) {
            add(
                AttentionAlertItem(
                    id = "vault_expiring",
                    title = "${vault.expiringSoonCount} Cab-Card Expiring",
                    badge = "≤30d",
                    icon = Icons.Rounded.FolderShared,
                    accent = WarningAmber,
                    onClick = onOpenCabCardVault,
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
                    accent = WarningAmber,
                    onClick = onOpenMaintenance,
                )
            )
        }
        if (data.activeTruckCount > 0 && !dvir.todayPreTripDone) {
            add(
                AttentionAlertItem(
                    id = "dvir_pretrip_due",
                    title = "Pre-Trip DVIR Due Today",
                    badge = "Pending",
                    icon = Icons.Rounded.FactCheck,
                    accent = WarningAmber,
                    onClick = onOpenDvir,
                )
            )
        }
        if (vault.roadsideMissingPhotoCount > 0) {
            add(
                AttentionAlertItem(
                    id = "vault_missing_photos",
                    title = "${vault.roadsideMissingPhotoCount} Roadside Need Photo",
                    badge = "Scan",
                    icon = Icons.Rounded.CameraAlt,
                    accent = CatPaymentColor,
                    onClick = onOpenCabCardVault,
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
        if (brokerSummary.pendingInvoiceCount > 0 && brokerSummary.overdueInvoiceCount == 0) {
            add(
                AttentionAlertItem(
                    id = "pending_loads",
                    title = "${brokerSummary.pendingInvoiceCount} Open ${if (brokerSummary.pendingInvoiceCount == 1) "Invoice" else "Invoices"}",
                    badge = formatCompactCurrency(brokerSummary.totalPendingReceivablesCents),
                    icon = Icons.Rounded.Payments,
                    accent = WarningAmber,
                    onClick = onOpenBrokers,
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
                    shape = RoundedCornerShape(8.dp),
                    color = alert.accent.copy(alpha = 0.11f),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .border(1.dp, alert.accent.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                        .clip(RoundedCornerShape(8.dp))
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
        marginPct >= 10.0 -> WarningAmber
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
        receiptProgress >= 0.4f -> WarningAmber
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
        billsProgress >= 0.5f -> WarningAmber
        else -> CrimsonAlert
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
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

@Composable
internal fun ReservesGoalOverviewCard(
    data: FleetUiData,
    onOpenReserves: () -> Unit,
) {
    val summary = data.profitReservesSummary
    val weeklyGoalMet = summary.thisWeekNetProfitCents >= summary.goal.weeklyProfitGoalCents
    val animatedWeekProgress by animateFloatAsState(
        targetValue = summary.weeklyGoalProgressFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "overview_weekly_goal_sweep",
    )

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onOpenReserves)
            .testTag("overview_reserves_goal_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionHeader(
                title = "Weekly Goal & Reserves",
                actionLabel = "Open Vaults",
                onActionClick = onOpenReserves,
            )

            // Live Weekly Profit Goal Progress
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Flag,
                            contentDescription = null,
                            tint = if (weeklyGoalMet) DieselEmerald else HighwayAmber,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "This Week · Day ${summary.weekDayIndex}/7",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Text(
                        text = "${formatSignedCurrency(summary.thisWeekNetProfitCents)} / ${formatCompactCurrency(summary.goal.weeklyProfitGoalCents)}",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = if (weeklyGoalMet) DieselEmeraldDark else MaterialTheme.colorScheme.onSurface,
                    )
                }

                LinearProgressIndicator(
                    progress = { animatedWeekProgress.coerceAtLeast(0.02f) },
                    color = if (weeklyGoalMet) DieselEmerald else HighwayAmber,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp)),
                )
            }

            // 3 Live Allocation Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OverviewReserveStatPill(
                    label = "Safe Pay",
                    value = formatCompactCurrency(summary.safeToSpendOwnerPayCents),
                    accent = if (summary.safeToSpendOwnerPayCents >= 0L) DieselEmeraldDark else CrimsonAlert,
                    modifier = Modifier.weight(1f),
                )
                OverviewReserveStatPill(
                    label = "Set Aside",
                    value = formatCompactCurrency(summary.totalRecommendedReserveCents),
                    accent = HighwayAmber,
                    modifier = Modifier.weight(1f),
                )
                OverviewReserveStatPill(
                    label = "In Vaults",
                    value = formatCompactCurrency(summary.totalSavedReservesCents),
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = "${summary.nextIrsDeadline.label}: ${summary.nextIrsDeadline.dueDateLabel} (${summary.nextIrsDeadline.daysRemaining}d)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Open Reserves and Goals",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun OverviewReserveStatPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
            ),
            color = accent,
            maxLines = 1,
        )
    }
}

@Composable
internal fun BrokerReceivablesOverviewCard(
    data: FleetUiData,
    onOpenBrokers: () -> Unit,
) {
    val summary = data.brokerLaneSummary
    val hasOverdue = summary.overdueInvoiceCount > 0
    val topLaneLabel = summary.topLane?.laneKey ?: "—"
    val topBrokerFooter = when {
        summary.topBroker != null -> {
            val rpm = summary.topBroker.estimatedNetRpm?.let {
                String.format(Locale.US, " · Net $%.2f/mi", it)
            } ?: ""
            "Top Broker: ${summary.topBroker.brokerName}$rpm"
        }
        summary.pendingInvoiceCount > 0 -> {
            "${summary.pendingInvoiceCount} open broker ${if (summary.pendingInvoiceCount == 1) "invoice" else "invoices"} · Net ${summary.paymentTermsDays}"
        }
        else -> "Log loads to track broker aging, PDF invoices & best lanes"
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (hasOverdue) 1.5.dp else 1.dp,
                color = if (hasOverdue) CrimsonAlert.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(12.dp),
            )
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onOpenBrokers)
            .testTag("overview_brokers_receivables_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionHeader(
                title = "Brokers, Invoices & Lanes",
                actionLabel = "Open A/R",
                onActionClick = onOpenBrokers,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OverviewReserveStatPill(
                    label = "Open A/R (${summary.pendingInvoiceCount})",
                    value = formatCompactCurrency(summary.totalPendingReceivablesCents),
                    accent = if (summary.pendingInvoiceCount > 0) HighwayAmber else DieselEmeraldDark,
                    modifier = Modifier.weight(1f),
                )
                OverviewReserveStatPill(
                    label = "Overdue (>${summary.paymentTermsDays}d)",
                    value = if (hasOverdue) {
                        formatCompactCurrency(summary.overdueReceivablesCents)
                    } else {
                        "None"
                    },
                    accent = if (hasOverdue) CrimsonAlert else DieselEmeraldDark,
                    modifier = Modifier.weight(1f),
                )
                OverviewReserveStatPill(
                    label = "Best Lane",
                    value = topLaneLabel,
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = if (hasOverdue) Icons.Rounded.WarningAmber else Icons.Rounded.BusinessCenter,
                        contentDescription = null,
                        tint = if (hasOverdue) CrimsonAlert else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = if (hasOverdue) {
                            "${summary.overdueInvoiceCount} past-due ${if (summary.overdueInvoiceCount == 1) "invoice needs" else "invoices need"} follow-up"
                        } else {
                            topBrokerFooter
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasOverdue) CrimsonAlert else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Open Brokers and Invoices",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
internal fun ComplianceVaultOverviewCard(
    data: FleetUiData,
    onOpenCabCardVault: () -> Unit,
) {
    val vault = data.complianceVaultSummary
    val hasExpired = vault.expiredCount > 0
    val hasAttention = hasExpired || vault.expiringSoonCount > 0 || vault.roadsideMissingPhotoCount > 0
    val readinessProgress by animateFloatAsState(
        targetValue = (vault.readinessScorePercent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "overview_vault_readiness",
    )
    val readinessColor = when {
        vault.totalCount == 0 -> MaterialTheme.colorScheme.outline
        hasExpired -> CrimsonAlert
        vault.readinessScorePercent >= 90 -> DieselEmerald
        vault.readinessScorePercent >= 60 -> WarningAmber
        else -> CrimsonAlert
    }
    val footerText = when {
        vault.totalCount == 0 -> "1-tap FMCSA 7-doc cab-card starter pack, roadside deck & PDF packet"
        hasExpired -> "${vault.expiredCount} expired ${if (vault.expiredCount == 1) "document needs" else "documents need"} immediate renewal"
        vault.roadsideMissingPhotoCount > 0 -> "${vault.roadsideMissingPhotoCount} roadside ${if (vault.roadsideMissingPhotoCount == 1) "doc needs" else "docs need"} a cab-card scan"
        vault.nextExpiringItem != null -> "Next: ${vault.nextExpiringItem.doc.title} (${vault.nextExpiringItem.statusBadgeText})"
        else -> "All roadside DOT cab-card credentials verified & inspection-ready"
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (hasExpired) 1.5.dp else 1.dp,
                color = if (hasExpired) CrimsonAlert.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(12.dp),
            )
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onOpenCabCardVault)
            .testTag("overview_cab_card_vault_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionHeader(
                title = "DOT Cab-Card Photo Vault",
                actionLabel = if (vault.totalCount > 0) "Open Vault" else "Set Up",
                onActionClick = onOpenCabCardVault,
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalPolice,
                            contentDescription = null,
                            tint = readinessColor,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (vault.totalCount > 0) "Roadside Inspection Readiness" else "FMCSA Cab-Card Folder",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Text(
                        text = if (vault.totalCount > 0) "${vault.readinessScorePercent}%" else "Empty",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = readinessColor,
                    )
                }

                LinearProgressIndicator(
                    progress = { if (vault.totalCount > 0) readinessProgress.coerceAtLeast(0.03f) else 0f },
                    color = readinessColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp)),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OverviewReserveStatPill(
                    label = "Roadside Ready",
                    value = "${vault.roadsideReadyCount}/${vault.roadsideTotalCount}",
                    accent = if (vault.roadsideTotalCount > 0 && vault.roadsideReadyCount == vault.roadsideTotalCount) {
                        DieselEmeraldDark
                    } else if (vault.roadsideTotalCount == 0) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        WarningAmber
                    },
                    modifier = Modifier.weight(1f),
                )
                OverviewReserveStatPill(
                    label = "Scans Saved",
                    value = "${vault.photosAttachedCount}/${vault.totalCount}",
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                OverviewReserveStatPill(
                    label = "Alerts",
                    value = if (vault.expiredCount + vault.expiringSoonCount > 0) {
                        "${vault.expiredCount + vault.expiringSoonCount}"
                    } else {
                        "Clear"
                    },
                    accent = when {
                        vault.expiredCount > 0 -> CrimsonAlert
                        vault.expiringSoonCount > 0 -> WarningAmber
                        else -> DieselEmeraldDark
                    },
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = if (hasExpired) Icons.Rounded.WarningAmber else Icons.Rounded.FolderShared,
                        contentDescription = null,
                        tint = if (hasExpired) CrimsonAlert else if (hasAttention) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = footerText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasExpired) CrimsonAlert else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Open DOT Cab-Card Photo Vault",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

