package com.example.ui.reserves

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FinancialGoalPreset
import com.example.data.LedgerPeriodMode
import com.example.data.OWNER_OPERATOR_GOAL_PRESETS
import com.example.data.ReserveBucketType
import com.example.data.formatCompactCurrency
import com.example.data.formatCurrency
import com.example.data.formatDollarsInput
import com.example.data.formatSignedCurrency
import com.example.data.parseDollarsToCents
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.TruckFilterRow
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.AsphaltElevated
import com.example.ui.theme.AsphaltSlate
import com.example.ui.theme.CrimsonAlertDark
import com.example.ui.theme.DieselEmerald
import com.example.ui.theme.DieselEmeraldDark
import com.example.ui.theme.HighwayAmber
import com.example.ui.theme.HighwayAmberBright
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.FleetUiData
import com.example.viewmodel.ProfitReservesSummary
import com.example.viewmodel.ReserveBucketSnapshot
import kotlin.math.roundToInt

private enum class BucketAdjustMode(val label: String) {
    DEPOSIT("Deposit"),
    WITHDRAW("Withdraw"),
    SET_BALANCE("Set Balance"),
}

@Composable
fun ReservesScreen(
    data: FleetUiData,
    isSaving: Boolean,
    onPreviousPeriod: () -> Unit,
    onNextPeriod: () -> Unit,
    onToggleAllTime: () -> Unit,
    onSelectPeriodMode: (LedgerPeriodMode) -> Unit,
    onSelectTruckFilter: (String?) -> Unit,
    onOpenEditTargets: () -> Unit,
    onApplyPreset: (FinancialGoalPreset) -> Unit,
    onTransferAllRecommended: () -> Unit,
    onAdjustBucket: (bucket: ReserveBucketType, deltaCents: Long, newAbsoluteCents: Long?, onDone: () -> Unit) -> Unit,
) {
    val summary = data.profitReservesSummary
    var adjustingBucket by remember { mutableStateOf<ReserveBucketSnapshot?>(null) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("reserves_screen_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Period selector (Month / Quarter / YTD / All Time)
            item(key = "reserves_period_bar") {
                MonthSelectorBar(
                    selectedMonthKey = data.selectedMonthKey,
                    activeMonthKey = data.activeMonthKey,
                    onPreviousMonth = onPreviousPeriod,
                    onNextMonth = onNextPeriod,
                    onToggleAllTime = onToggleAllTime,
                    periodMode = data.periodMode,
                    onSelectPeriodMode = onSelectPeriodMode,
                )
            }

            if (data.trucks.isNotEmpty()) {
                item(key = "reserves_truck_filter") {
                    TruckFilterRow(
                        trucks = data.trucks,
                        selectedTruckId = data.selectedTruckId,
                        onSelectTruck = onSelectTruckFilter,
                    )
                }
            }

            // Hero Asphalt Safe-to-Spend & Reserve Allocation Card
            item(key = "reserves_hero") {
                ReservesHeroCard(
                    periodLabel = data.periodDisplayLabel,
                    periodNetProfitCents = data.periodNetProfitCents,
                    summary = summary,
                    isSaving = isSaving,
                    onTransferAllRecommended = onTransferAllRecommended,
                    onOpenEditTargets = onOpenEditTargets,
                )
            }

            // Live Weekly & Monthly Profit Goals Card
            item(key = "reserves_profit_goals") {
                ProfitGoalsCard(
                    summary = summary,
                    onOpenEditTargets = onOpenEditTargets,
                )
            }

            // 1-Tap Quick Presets Strip
            item(key = "reserves_presets") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(
                        title = "1-Tap Owner-Op Presets",
                        actionLabel = "Customize",
                        onActionClick = onOpenEditTargets,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OWNER_OPERATOR_GOAL_PRESETS.forEach { preset ->
                            val isSelected = summary.goal.presetKey == preset.key
                            PresetCard(
                                preset = preset,
                                isSelected = isSelected,
                                enabled = !isSaving,
                                onClick = { onApplyPreset(preset) },
                            )
                        }
                    }
                }
            }

            // Reserve Buckets Section Header
            item(key = "reserves_buckets_header") {
                SectionHeader(
                    title = "Reserve Buckets (${formatCurrency(summary.totalSavedReservesCents)} saved)",
                    actionLabel = "Edit Rules",
                    onActionClick = onOpenEditTargets,
                )
            }

            // 3 Interactive Reserve Vault Cards
            items(summary.buckets, key = { it.type.name }) { bucket ->
                ReserveBucketCard(
                    bucket = bucket,
                    isSaving = isSaving,
                    onQuickDepositRecommended = {
                        if (bucket.recommendedPeriodCents > 0L) {
                            onAdjustBucket(bucket.type, bucket.recommendedPeriodCents, null) {}
                        }
                    },
                    onAdjustClick = { adjustingBucket = bucket },
                )
            }
        }
    }

    adjustingBucket?.let { bucket ->
        AdjustBucketBalanceDialog(
            bucket = bucket,
            isSaving = isSaving,
            onDismiss = { adjustingBucket = null },
            onConfirm = { delta, absVal ->
                onAdjustBucket(bucket.type, delta, absVal) {
                    adjustingBucket = null
                }
            },
        )
    }
}

@Composable
private fun ReservesHeroCard(
    periodLabel: String,
    periodNetProfitCents: Long,
    summary: ProfitReservesSummary,
    isSaving: Boolean,
    onTransferAllRecommended: () -> Unit,
    onOpenEditTargets: () -> Unit,
) {
    val safePositive = summary.safeToSpendOwnerPayCents >= 0L

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = AsphaltSlate,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reserves_hero_card"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(AsphaltDeep, AsphaltSlate, AsphaltElevated)
                    )
                )
                .padding(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(DieselEmerald.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = DieselEmerald,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Column {
                            Text(
                                text = "SAFE-TO-SPEND OWNER PAY",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.72f),
                            )
                            Text(
                                text = "$periodLabel · After tax, PM & emergency set-asides",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.56f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Surface(
                        onClick = onOpenEditTargets,
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier.testTag("reserves_hero_edit_targets"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Edit reserve rules",
                                tint = HighwayAmberBright,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Rules",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                            )
                        }
                    }
                }

                Text(
                    text = formatSignedCurrency(summary.safeToSpendOwnerPayCents),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = if (safePositive) DieselEmerald else CrimsonAlertDark,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HeroStatBox(
                        label = "Net Profit",
                        value = formatCompactCurrency(periodNetProfitCents),
                        valueColor = Color.White,
                        modifier = Modifier.weight(1f),
                    )
                    HeroStatBox(
                        label = "Set Aside",
                        value = formatCompactCurrency(summary.totalRecommendedReserveCents),
                        valueColor = HighwayAmberBright,
                        modifier = Modifier.weight(1f),
                    )
                    HeroStatBox(
                        label = "In Vaults",
                        value = formatCompactCurrency(summary.totalSavedReservesCents),
                        valueColor = DieselEmerald,
                        modifier = Modifier.weight(1f),
                    )
                }

                if (summary.totalRecommendedReserveCents > 0L) {
                    Button(
                        onClick = onTransferAllRecommended,
                        enabled = !isSaving,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HighwayAmber,
                            contentColor = AsphaltDeep,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("transfer_all_recommended_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Savings,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Transfer Recommended (${formatCurrency(summary.totalRecommendedReserveCents)})",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroStatBox(
    label: String,
    value: String,
    valueColor: Color,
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
                color = Color.White.copy(alpha = 0.68f),
                maxLines = 1,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = valueColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ProfitGoalsCard(
    summary: ProfitReservesSummary,
    onOpenEditTargets: () -> Unit,
) {
    val weekProgress by animateFloatAsState(
        targetValue = summary.weeklyGoalProgressFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "weekly_goal_bar",
    )
    val monthProgress by animateFloatAsState(
        targetValue = summary.monthlyGoalProgressFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "monthly_goal_bar",
    )
    val weeklyGoalMet = summary.thisWeekNetProfitCents >= summary.goal.weeklyProfitGoalCents

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            .testTag("reserves_profit_goals_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SectionHeader(
                title = "Profit Goals",
                actionLabel = "Edit Goals",
                onActionClick = onOpenEditTargets,
            )

            // Weekly Profit Goal Block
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
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "This Week · Day ${summary.weekDayIndex}/7",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = "${(summary.weeklyGoalProgressFraction * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = if (weeklyGoalMet) DieselEmeraldDark else HighwayAmber,
                    )
                }

                LinearProgressIndicator(
                    progress = { weekProgress.coerceAtLeast(0.02f) },
                    color = if (weeklyGoalMet) DieselEmerald else HighwayAmber,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(9.dp)
                        .clip(RoundedCornerShape(999.dp)),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${formatSignedCurrency(summary.thisWeekNetProfitCents)} / ${formatCurrency(summary.goal.weeklyProfitGoalCents)}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (weeklyGoalMet) {
                            "Goal hit! +${formatCurrency(summary.thisWeekNetProfitCents - summary.goal.weeklyProfitGoalCents)}"
                        } else {
                            "${formatCurrency(summary.weeklyRemainingToGoalCents)} to go"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                        color = if (weeklyGoalMet) DieselEmeraldDark else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = "${summary.weekRangeLabel} · Take-Home ${formatCurrency(summary.thisWeekEarningsCents)} − Expenses ${formatCurrency(summary.thisWeekExpensesCents)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Monthly Profit Goal Block
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "This Month Net Profit Goal",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "${(summary.monthlyGoalProgressFraction * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = if (summary.monthlyGoalProgressFraction >= 1f) DieselEmeraldDark else MaterialTheme.colorScheme.primary,
                    )
                }
                LinearProgressIndicator(
                    progress = { monthProgress.coerceAtLeast(0.02f) },
                    color = if (summary.monthlyGoalProgressFraction >= 1f) DieselEmerald else MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp)),
                )
                Text(
                    text = "${formatSignedCurrency(summary.thisMonthNetProfitCents)} of ${formatCurrency(summary.goal.monthlyProfitGoalCents)} monthly target",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PresetCard(
    preset: FinancialGoalPreset,
    isSelected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        modifier = Modifier
            .width(195.dp)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(16.dp),
            )
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag("reserve_preset_card_${preset.key}"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = preset.name,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Active preset",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Text(
                text = preset.description,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ReserveBucketCard(
    bucket: ReserveBucketSnapshot,
    isSaving: Boolean,
    onQuickDepositRecommended: () -> Unit,
    onAdjustClick: () -> Unit,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = bucket.progressFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "bucket_bar_${bucket.type.name}",
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            .testTag("reserve_bucket_card_${bucket.type.name.lowercase()}"),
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
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(bucket.type.accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = bucket.type.icon,
                        contentDescription = null,
                        tint = bucket.type.accentColor,
                        modifier = Modifier.size(22.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = bucket.type.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = bucket.ruleLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatCurrency(bucket.savedCents),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (bucket.targetCents > 0L) {
                        Text(
                            text = "of ${formatCompactCurrency(bucket.targetCents)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { animatedProgress.coerceAtLeast(0.02f) },
                color = bucket.type.accentColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(999.dp)),
            )

            // Recommended this period callout
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(bucket.type.accentColor.copy(alpha = 0.08f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Recommended set-aside",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = bucket.helperNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "+${formatCurrency(bucket.recommendedPeriodCents)}",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = bucket.type.accentColor,
                )
            }

            // Actions: 1-tap Deposit Recommended + Manual Adjust
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FilledTonalButton(
                    onClick = onQuickDepositRecommended,
                    enabled = !isSaving && bucket.recommendedPeriodCents > 0L,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("bucket_add_rec_${bucket.type.name.lowercase()}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (bucket.recommendedPeriodCents > 0L) {
                            "Add ${formatCompactCurrency(bucket.recommendedPeriodCents)}"
                        } else {
                            "No Profit Yet"
                        },
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = onAdjustClick,
                    enabled = !isSaving,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("bucket_adjust_${bucket.type.name.lowercase()}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Adjust")
                }
            }
        }
    }
}

@Composable
private fun AdjustBucketBalanceDialog(
    bucket: ReserveBucketSnapshot,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (deltaCents: Long, newAbsoluteCents: Long?) -> Unit,
) {
    var mode by remember { mutableStateOf(BucketAdjustMode.DEPOSIT) }
    var amountText by remember {
        mutableStateOf(
            if (bucket.recommendedPeriodCents > 0L) {
                formatDollarsInput(bucket.recommendedPeriodCents)
            } else {
                ""
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = bucket.type.label,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Current Balance: ${formatCurrency(bucket.savedCents)}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BucketAdjustMode.entries.forEach { m ->
                        FilterChip(
                            selected = mode == m,
                            onClick = {
                                mode = m
                                if (m == BucketAdjustMode.SET_BALANCE) {
                                    amountText = formatDollarsInput(bucket.savedCents)
                                }
                            },
                            label = { Text(m.label) },
                            modifier = Modifier.testTag("adjust_mode_${m.name.lowercase()}"),
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        val f = input.filter { it.isDigit() || it == '.' }
                        if (f.count { it == '.' } <= 1) amountText = f
                    },
                    label = {
                        Text(
                            when (mode) {
                                BucketAdjustMode.DEPOSIT -> "Amount to Deposit ($)"
                                BucketAdjustMode.WITHDRAW -> "Amount to Withdraw ($)"
                                BucketAdjustMode.SET_BALANCE -> "New Vault Balance ($)"
                            }
                        )
                    },
                    prefix = { Text("$") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("adjust_bucket_amount_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cents = parseDollarsToCents(amountText) ?: 0L
                    when (mode) {
                        BucketAdjustMode.DEPOSIT -> onConfirm(cents, null)
                        BucketAdjustMode.WITHDRAW -> onConfirm(-cents, null)
                        BucketAdjustMode.SET_BALANCE -> onConfirm(0L, cents)
                    }
                },
                enabled = !isSaving,
                modifier = Modifier.testTag("confirm_adjust_bucket_button"),
            ) {
                Text("Update Vault")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
