package com.example.ui.dashboard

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CatFuelColor
import com.example.ui.theme.CatPaymentColor
import com.example.ui.theme.CatPermitsColor
import com.example.ui.theme.CrimsonAlertDark
import com.example.ui.theme.DieselEmerald
import com.example.ui.theme.DieselEmeraldDark
import com.example.ui.theme.HighwayAmber
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.CostPerMileProfile
import java.util.Locale

@Composable
internal fun OverviewQuickActionBar(
    onQuoteLoadClick: () -> Unit,
    onLogFuelClick: () -> Unit,
    onLogLoadClick: () -> Unit,
    onOpenReportsClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("overview_quick_action_bar"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        QuickActionTile(
            label = stringResource(R.string.quick_action_quote),
            icon = Icons.Rounded.Route,
            accentColor = HighwayAmber,
            onClick = onQuoteLoadClick,
            testTag = "overview_quick_quote_load",
            modifier = Modifier.weight(1f),
        )
        QuickActionTile(
            label = stringResource(R.string.quick_action_fuel),
            icon = Icons.Rounded.LocalGasStation,
            accentColor = CatFuelColor,
            onClick = onLogFuelClick,
            testTag = "overview_quick_log_fuel",
            modifier = Modifier.weight(1f),
        )
        QuickActionTile(
            label = stringResource(R.string.quick_action_load),
            icon = Icons.Rounded.LocalShipping,
            accentColor = DieselEmerald,
            onClick = onLogLoadClick,
            testTag = "overview_quick_log_load",
            modifier = Modifier.weight(1f),
        )
        QuickActionTile(
            label = stringResource(R.string.quick_action_reports),
            icon = Icons.Rounded.Assessment,
            accentColor = CatPaymentColor,
            onClick = onOpenReportsClick,
            testTag = "overview_quick_reports",
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
            .heightIn(min = 72.dp)
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(12.dp),
            )
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
internal fun BreakEvenCpmDashboardCard(
    profile: CostPerMileProfile,
    onOpenLoadQuote: () -> Unit,
    onOpenCostCalculator: () -> Unit = onOpenLoadQuote,
) {
    val spread = profile.marginSpreadPerMile
    val targetRate = profile.breakEvenCpm + 0.75

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(12.dp),
            )
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onOpenLoadQuote)
            .testTag("overview_cpm_summary_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(HighwayAmber.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Route,
                            contentDescription = null,
                            tint = HighwayAmber,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "Break-Even CPM",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (profile.isLiveSynced) {
                                    DieselEmerald.copy(alpha = 0.14f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                            ) {
                                Text(
                                    text = if (profile.isLiveSynced) "Live" else "Baseline",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (profile.isLiveSynced) {
                                        DieselEmeraldDark
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = "Evaluate broker offers before you book",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                Button(
                    onClick = onOpenLoadQuote,
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("overview_open_load_quote_button"),
                ) {
                    Text(
                        text = "Quote",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Open Load Profitability and CPM Evaluator",
                        modifier = Modifier.size(15.dp),
                    )
                }
            }

            // 3-Column CPM Metric Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CpmMetricTile(
                    label = "Break-Even",
                    value = String.format(Locale.US, "$%.2f/mi", profile.breakEvenCpm),
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                CpmMetricTile(
                    label = "Live Avg RPM",
                    value = profile.liveAvgTakeHomeRpm?.let {
                        String.format(Locale.US, "$%.2f/mi", it)
                    } ?: String.format(Locale.US, "$%.2f/mi", targetRate),
                    sublabel = if (profile.liveAvgTakeHomeRpm == null) "Target floor" else null,
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                CpmMetricTile(
                    label = if (spread != null) "Net Spread" else "Fuel CPM",
                    value = if (spread != null) {
                        val prefix = if (spread >= 0.0) "+" else "-"
                        String.format(Locale.US, "%s$%.2f", prefix, kotlin.math.abs(spread))
                    } else {
                        String.format(Locale.US, "$%.2f/mi", profile.fuelCostPerMile)
                    },
                    valueColor = when {
                        spread == null -> WarningAmber
                        spread >= 0.0 -> DieselEmeraldDark
                        else -> CrimsonAlertDark
                    },
                    modifier = Modifier.weight(1f),
                )
            }

            // Fuel / Fixed / PM / Other horizontal stacked breakdown bar
            CpmSplitStackedBar(
                profile = profile,
                compact = false,
            )

            OutlinedButton(
                onClick = onOpenCostCalculator,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("overview_open_cost_calculator_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Calculate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Open Full Trucking Cost Calculator",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
internal fun CpmSplitStackedBar(
    profile: CostPerMileProfile,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val fuel = profile.fuelCostPerMile.coerceAtLeast(0.0)
    val fixed = profile.fixedCostPerMile.coerceAtLeast(0.0)
    val pm = profile.maintenanceVariableCpm.coerceAtLeast(0.0)
    val other = (profile.breakEvenCpm - fuel - fixed - pm).coerceAtLeast(0.0)
    val total = (fuel + fixed + pm + other).takeIf { it > 0.0 } ?: return

    val segments = listOf(
        Triple("Fuel", fuel, CatFuelColor),
        Triple("Fixed", fixed, CatPaymentColor),
        Triple("PM", pm, DieselEmerald),
        Triple("Other", other, CatPermitsColor),
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag(if (compact) "overview_cpm_stacked_bar_compact" else "overview_cpm_stacked_bar"),
        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 6.dp else 8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            horizontalArrangement = Arrangement.spacedBy(1.5.dp),
        ) {
            segments.forEach { (_, value, color) ->
                if (value > 0.0001) {
                    val weight = (value / total).toFloat().coerceAtLeast(0.03f)
                    Box(
                        modifier = Modifier
                            .weight(weight)
                            .height(if (compact) 6.dp else 8.dp)
                            .background(color),
                    )
                }
            }
        }

        if (compact) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                segments.forEach { (label, value, color) ->
                    if (value > 0.0001 || label != "Other") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(color),
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                segments.forEach { (label, value, color) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(color),
                        )
                        Text(
                            text = String.format(Locale.US, "%s $%.2f", label, value),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontFeatureSettings = "tnum",
                                fontSize = 10.5.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CpmMetricTile(
    label: String,
    value: String,
    valueColor: Color,
    sublabel: String? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
            ),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (!sublabel.isNullOrBlank()) {
            Text(
                text = sublabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
