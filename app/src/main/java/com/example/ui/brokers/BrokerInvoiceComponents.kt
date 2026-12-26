package com.example.ui.brokers

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BrokerLaneSummary
import com.example.data.BrokerScorecardItem
import com.example.data.CarrierInvoiceProfile
import com.example.data.InvoiceAgingBucket
import com.example.data.LaneProfitabilityItem
import com.example.data.PendingInvoiceItem
import com.example.data.formatCompactCurrency
import com.example.data.formatCurrency
import com.example.data.formatDateShort
import com.example.data.formatNumber
import com.example.data.formatSignedCurrency
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.AsphaltElevated
import com.example.ui.theme.AsphaltSlate
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonAlertDark
import com.example.ui.theme.DieselEmerald
import com.example.ui.theme.DieselEmeraldDark
import com.example.ui.theme.HighwayAmber
import com.example.ui.theme.HighwayAmberBright
import com.example.ui.theme.MonoFontFamily
import java.util.Locale

@Composable
internal fun BrokerAgingHeroCard(
    summary: BrokerLaneSummary,
    profile: CarrierInvoiceProfile,
    onEditProfileClick: () -> Unit,
) {
    val hasOverdue = summary.overdueInvoiceCount > 0
    val totalPendingCents = summary.totalPendingReceivablesCents.coerceAtLeast(0L)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(AsphaltDeep, AsphaltSlate, AsphaltElevated)
                )
            )
            .border(
                width = 1.dp,
                color = if (hasOverdue) CrimsonAlertDark.copy(alpha = 0.45f) else HighwayAmberBright.copy(alpha = 0.25f),
                shape = RoundedCornerShape(22.dp),
            )
            .padding(18.dp)
            .testTag("brokers_aging_hero_card"),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Top bar: Title + Invoice Profile setup button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "OPEN RECEIVABLES · NET ${summary.paymentTermsDays}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = HighwayAmberBright,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = formatCurrency(totalPendingCents),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = Color.White,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.1f),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onEditProfileClick)
                        .testTag("brokers_invoice_profile_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Badge,
                            contentDescription = "Configure Carrier Invoice Profile",
                            tint = HighwayAmberBright,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (profile.isConfigured) "MC / Terms" else "Setup MC#",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
                    }
                }
            }

            // Status summary strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (hasOverdue) CrimsonAlert.copy(alpha = 0.28f) else DieselEmerald.copy(alpha = 0.28f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = if (hasOverdue) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (hasOverdue) CrimsonAlertDark else DieselEmeraldDark,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = if (hasOverdue) {
                                "${summary.overdueInvoiceCount} Overdue · ${formatCompactCurrency(summary.overdueReceivablesCents)}"
                            } else if (summary.pendingInvoiceCount > 0) {
                                "${summary.pendingInvoiceCount} Open · All Within Terms"
                            } else {
                                "All Loads Settled"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            fontWeight = FontWeight.Bold,
                            color = if (hasOverdue) CrimsonAlertDark else DieselEmeraldDark,
                        )
                    }
                }
                Text(
                    text = String.format(Locale.US, "CPM Est: $%.2f/mi", summary.fleetCpmUsedForEstimate),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // 4-Bucket Aging Distribution Bar + Tiles
            if (totalPendingCents > 0L) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.12f)),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    InvoiceAgingBucket.entries.forEach { bucket ->
                        val bucketCents = summary.agingBuckets[bucket]?.second ?: 0L
                        if (bucketCents > 0L) {
                            val weight = (bucketCents.toFloat() / totalPendingCents.toFloat()).coerceAtLeast(0.05f)
                            Box(
                                modifier = Modifier
                                    .weight(weight)
                                    .height(8.dp)
                                    .background(agingBucketColor(bucket, onDark = true))
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                InvoiceAgingBucket.entries.forEach { bucket ->
                    val (count, cents) = summary.agingBuckets[bucket] ?: (0 to 0L)
                    val tint = agingBucketColor(bucket, onDark = true)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = bucket.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = tint,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                        Text(
                            text = formatCompactCurrency(cents),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = Color.White,
                            maxLines = 1,
                        )
                        Text(
                            text = "$count inv",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.6f),
                            maxLines = 1,
                        )
                    }
                }
            }

            // Top Broker & Top Lane Highlight Strip
            if (summary.topBroker != null || summary.topLane != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    summary.topBroker?.let { topB ->
                        HeroHighlightChip(
                            label = "Top Broker",
                            title = topB.brokerName,
                            metric = topB.estimatedNetRpm?.let {
                                String.format(Locale.US, "Net $%.2f/mi", it)
                            } ?: formatCompactCurrency(topB.totalDriverTakeHomeCents),
                            accent = DieselEmeraldDark,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    summary.topLane?.let { topL ->
                        HeroHighlightChip(
                            label = "Best Lane",
                            title = topL.laneKey,
                            metric = topL.estimatedNetRpm?.let {
                                String.format(Locale.US, "Net $%.2f/mi", it)
                            } ?: formatCompactCurrency(topL.estimatedNetProfitCents),
                            accent = HighwayAmberBright,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroHighlightChip(
    label: String,
    title: String,
    metric: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.65f),
            maxLines = 1,
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = metric,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
            ),
            color = accent,
            maxLines = 1,
        )
    }
}

@Composable
internal fun PendingInvoiceCard(
    item: PendingInvoiceItem,
    isSaving: Boolean,
    onExportPdf: () -> Unit,
    onSendReminder: () -> Unit,
    onMarkPaid: () -> Unit,
    onEditLoad: () -> Unit,
) {
    val badgeColor = agingBucketColor(item.agingBucket, onDark = false)
    val badgeText = when {
        item.isOverdue -> "${item.daysOverdue}d OVERDUE (${item.ageDays}d)"
        item.daysUntilDue <= 5 -> "Due in ${item.daysUntilDue}d"
        else -> "${item.ageDays}d open"
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (item.isOverdue) 1.5.dp else 1.dp,
                color = if (item.isOverdue) CrimsonAlert.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(18.dp),
            )
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onEditLoad)
            .testTag("pending_invoice_card_${item.earning.id}"),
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
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = item.brokerName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                    val subline = buildList {
                        add(item.invoiceNumber)
                        item.laneLabel?.let { add(it) }
                        add(formatDateShort(item.earning.earningDateMillis))
                    }.joinToString(" · ")
                    Text(
                        text = subline,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${item.earning.truckName}${item.earning.loadedMiles?.takeIf { it > 0L }?.let { " · ${formatNumber(it)} mi" } ?: ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(Modifier.width(10.dp))

                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = formatCurrency(item.earning.amountCents),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = badgeColor.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            // 1-Tap Action Row (48.dp touch targets)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onExportPdf,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("invoice_pdf_${item.earning.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PictureAsPdf,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("PDF", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                }

                OutlinedButton(
                    onClick = onSendReminder,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("invoice_remind_${item.earning.id}"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Remind", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                }

                FilledTonalButton(
                    onClick = onMarkPaid,
                    enabled = !isSaving,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = DieselEmerald.copy(alpha = 0.16f),
                        contentColor = DieselEmerald,
                    ),
                    modifier = Modifier
                        .weight(1.1f)
                        .heightIn(min = 48.dp)
                        .testTag("invoice_mark_paid_${item.earning.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Paid", maxLines = 1, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
internal fun BrokerScorecardCard(
    rank: Int,
    item: BrokerScorecardItem,
    isSaving: Boolean,
    onExportStatementPdf: () -> Unit,
    onMarkAllPaid: () -> Unit,
) {
    val netPositive = item.estimatedNetProfitCents >= 0L
    val healthTint = when {
        item.overdueCount > 0 -> CrimsonAlert
        item.pendingCount > 0 -> HighwayAmber
        else -> DieselEmerald
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .testTag("broker_scorecard_$rank"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "#$rank",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.brokerName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val meta = buildList {
                            add("${item.loadCount} ${if (item.loadCount == 1) "load" else "loads"}")
                            if (item.totalLoadedMiles > 0L) add("${formatNumber(item.totalLoadedMiles)} mi")
                            item.topLaneLabel?.let { add(it) }
                        }.joinToString(" · ")
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = healthTint.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = item.settlementHealthLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = healthTint,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }

            // 3 Metrics Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BrokerStatTile(
                    label = "Gross",
                    value = formatCompactCurrency(item.totalGrossCents),
                    detail = item.avgGrossRpm?.let { String.format(Locale.US, "$%.2f/mi", it) } ?: "No miles",
                    accent = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                BrokerStatTile(
                    label = "Est. Net",
                    value = formatSignedCurrency(item.estimatedNetProfitCents),
                    detail = item.estimatedNetRpm?.let { String.format(Locale.US, "$%.2f/mi", it) } ?: "Log miles",
                    accent = if (netPositive) DieselEmerald else CrimsonAlert,
                    modifier = Modifier.weight(1f),
                )
                BrokerStatTile(
                    label = "Open A/R",
                    value = formatCompactCurrency(item.pendingCents),
                    detail = if (item.oldestPendingDays > 0) "Oldest ${item.oldestPendingDays}d" else "Settled",
                    accent = if (item.overdueCount > 0) CrimsonAlert else if (item.pendingCount > 0) HighwayAmber else DieselEmerald,
                    modifier = Modifier.weight(1f),
                )
            }

            // Action row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onExportStatementPdf,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("broker_statement_pdf_$rank"),
                ) {
                    Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("PDF Statement", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                }

                if (item.pendingEarningIds.isNotEmpty()) {
                    FilledTonalButton(
                        onClick = onMarkAllPaid,
                        enabled = !isSaving,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = DieselEmerald.copy(alpha = 0.16f),
                            contentColor = DieselEmerald,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("broker_mark_all_paid_$rank"),
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Mark ${item.pendingEarningIds.size} Paid",
                            maxLines = 1,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun LaneProfitabilityCard(
    rank: Int,
    item: LaneProfitabilityItem,
    maxNetRpm: Double,
    fleetCpm: Double,
) {
    val netPositive = item.estimatedNetProfitCents >= 0L
    val netRpm = item.estimatedNetRpm
    val barFraction = if (netRpm != null && netRpm > 0.0 && maxNetRpm > 0.0) {
        (netRpm / maxNetRpm).toFloat().coerceIn(0.08f, 1f)
    } else {
        0.06f
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .testTag("lane_card_$rank"),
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background((if (netPositive) DieselEmerald else CrimsonAlert).copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Route,
                            contentDescription = null,
                            tint = if (netPositive) DieselEmerald else CrimsonAlert,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "#$rank  ${item.laneKey}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        val subtitle = buildList {
                            add("${item.loadCount} ${if (item.loadCount == 1) "load" else "loads"}")
                            if (item.totalLoadedMiles > 0L) add("${formatNumber(item.totalLoadedMiles)} mi")
                            item.bestBrokerName?.let { add("Top: $it") }
                        }.joinToString(" · ")
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = netRpm?.let { String.format(Locale.US, "$%.2f/mi", it) } ?: formatSignedCurrency(item.estimatedNetProfitCents),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = if (netPositive) DieselEmerald else CrimsonAlert,
                    )
                    Text(
                        text = "Est. Net / Mi",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Relative profitability bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(barFraction)
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (netPositive) DieselEmerald else CrimsonAlert),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BrokerStatTile(
                    label = "Gross RPM",
                    value = item.avgGrossRpm?.let { String.format(Locale.US, "$%.2f", it) } ?: "—",
                    detail = formatCompactCurrency(item.totalGrossCents),
                    accent = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                BrokerStatTile(
                    label = "Est. Trip Cost",
                    value = formatCompactCurrency(item.estimatedTripCostCents),
                    detail = String.format(Locale.US, "@ $%.2f CPM", fleetCpm),
                    accent = HighwayAmber,
                    modifier = Modifier.weight(1f),
                )
                BrokerStatTile(
                    label = "Est. Net Profit",
                    value = formatSignedCurrency(item.estimatedNetProfitCents),
                    detail = "After live CPM",
                    accent = if (netPositive) DieselEmerald else CrimsonAlert,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun BrokerStatTile(
    label: String,
    value: String,
    detail: String,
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
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = detail,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CarrierInvoiceProfileSheet(
    currentProfile: CarrierInvoiceProfile,
    onDismiss: () -> Unit,
    onSave: (CarrierInvoiceProfile) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var companyName by remember(currentProfile) { mutableStateOf(currentProfile.companyName) }
    var mcNumber by remember(currentProfile) { mutableStateOf(currentProfile.mcNumber) }
    var dotNumber by remember(currentProfile) { mutableStateOf(currentProfile.dotNumber) }
    var remitEmail by remember(currentProfile) { mutableStateOf(currentProfile.remitEmail) }
    var remitPhone by remember(currentProfile) { mutableStateOf(currentProfile.remitPhone) }
    var paymentTermsDays by remember(currentProfile) { mutableIntStateOf(currentProfile.clampedPaymentTermsDays) }
    var remitNotes by remember(currentProfile) { mutableStateOf(currentProfile.remitNotes) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalance,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Column {
                    Text(
                        text = "Carrier Invoice Profile",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Printed on PDF Freight Invoices & used for Net overdue alerts",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            OutlinedTextField(
                value = companyName,
                onValueChange = { companyName = it },
                label = { Text("Carrier / LLC Name") },
                placeholder = { Text("e.g. Iron Horse Logistics LLC") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("carrier_profile_company_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = mcNumber,
                    onValueChange = { mcNumber = it },
                    label = { Text("MC #") },
                    placeholder = { Text("1234567") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("carrier_profile_mc_input"),
                )
                OutlinedTextField(
                    value = dotNumber,
                    onValueChange = { dotNumber = it },
                    label = { Text("USDOT #") },
                    placeholder = { Text("3456789") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("carrier_profile_dot_input"),
                )
            }

            OutlinedTextField(
                value = remitEmail,
                onValueChange = { remitEmail = it },
                label = { Text("Billing / Remit Email") },
                placeholder = { Text("billing@yourcarrier.com") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("carrier_profile_email_input"),
            )

            OutlinedTextField(
                value = remitPhone,
                onValueChange = { remitPhone = it },
                label = { Text("Dispatch / Billing Phone") },
                placeholder = { Text("(555) 234-5678") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("carrier_profile_phone_input"),
            )

            // Payment terms 1-tap presets
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Default Broker Payment Terms (Overdue Threshold)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(15, 30, 45, 60).forEach { days ->
                        FilterChip(
                            selected = paymentTermsDays == days,
                            onClick = { paymentTermsDays = days },
                            label = { Text("Net $days") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("carrier_terms_net_$days"),
                        )
                    }
                }
            }

            OutlinedTextField(
                value = remitNotes,
                onValueChange = { remitNotes = it },
                label = { Text("Remittance / Factoring Note (Optional)") },
                placeholder = { Text("ACH preferred · Include Load # on remittance") },
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("carrier_profile_notes_input"),
            )

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("carrier_profile_cancel_button"),
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        onSave(
                            CarrierInvoiceProfile(
                                companyName = companyName,
                                mcNumber = mcNumber,
                                dotNumber = dotNumber,
                                remitEmail = remitEmail,
                                remitPhone = remitPhone,
                                paymentTermsDays = paymentTermsDays,
                                remitNotes = remitNotes,
                            )
                        )
                    },
                    modifier = Modifier
                        .weight(1.3f)
                        .heightIn(min = 48.dp)
                        .testTag("carrier_profile_save_button"),
                ) {
                    Text("Save Invoice Profile")
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

internal fun agingBucketColor(bucket: InvoiceAgingBucket, onDark: Boolean): Color {
    return when (bucket) {
        InvoiceAgingBucket.CURRENT_0_15 -> if (onDark) DieselEmeraldDark else DieselEmerald
        InvoiceAgingBucket.WATCH_16_30 -> if (onDark) HighwayAmberBright else HighwayAmber
        InvoiceAgingBucket.OVERDUE_31_45 -> if (onDark) CrimsonAlertDark else CrimsonAlert
        InvoiceAgingBucket.CRITICAL_45_PLUS -> if (onDark) CrimsonAlertDark else CrimsonAlert
    }
}
