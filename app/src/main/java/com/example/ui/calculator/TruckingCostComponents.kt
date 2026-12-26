package com.example.ui.calculator

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CostBreakdownLine
import com.example.data.PeriodProjectionRow
import com.example.data.SensitivityScenario
import com.example.data.TruckingCostResult
import com.example.data.formatCompactCurrency
import com.example.data.formatCurrency
import com.example.data.formatNumber
import com.example.data.formatSignedCurrency
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.AsphaltElevated
import com.example.ui.theme.AsphaltSlate
import com.example.ui.theme.CatFuelColor
import com.example.ui.theme.CatMaintenanceColor
import com.example.ui.theme.CatPaymentColor
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonAlertDark
import com.example.ui.theme.DieselEmerald
import com.example.ui.theme.DieselEmeraldDark
import com.example.ui.theme.HighwayAmber
import com.example.ui.theme.HighwayAmberBright
import com.example.ui.theme.MonoFontFamily
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToLong

@Composable
internal fun TruckingCostHeroCard(
    result: TruckingCostResult,
    isLiveSynced: Boolean,
    onSyncLiveFleet: () -> Unit,
    onUseInLoadQuote: () -> Unit,
    onExportPdf: () -> Unit,
    onCopySummary: () -> Unit,
) {
    val monthlyProfitPositive = result.monthlyNetProfitDollars >= 0.0
    val denom = max(result.allInOperatingCpm, 0.01)
    val fuelFrac = (result.fuelCpm / denom).toFloat().coerceIn(0f, 1f)
    val fixedFrac = (result.fixedCpm / denom).toFloat().coerceIn(0f, 1f)
    val maintFrac = (result.maintAndTiresCpm / denom).toFloat().coerceIn(0f, 1f)
    val otherFrac = ((result.otherVariableCpm + result.driverPayCpm) / denom).toFloat().coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(AsphaltDeep, AsphaltSlate, AsphaltElevated),
                )
            )
            .border(1.dp, HighwayAmberBright.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
            .padding(18.dp)
            .testTag("cost_calc_hero_card"),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Top Row: Label + Sync Live Fleet Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "TRUE COST PER MILE (ALL-IN)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = HighwayAmberBright,
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "${fmtRpm(result.allInOperatingCpm)}/mi",
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = Color.White,
                            modifier = Modifier.testTag("cost_calc_all_in_cpm"),
                        )
                        Text(
                            text = "${formatCompactCurrency((result.monthlyTotalOperatingCostDollars * 100).roundToLong())}/mo",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                            color = Color(0xFFCBD5E1),
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                }

                OutlinedButton(
                    onClick = onSyncLiveFleet,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (isLiveSynced) DieselEmeraldDark else Color.White,
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (isLiveSynced) DieselEmeraldDark.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.25f),
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("cost_calc_sync_live_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Sync,
                        contentDescription = "Sync live Truck Ledger fleet costs",
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (isLiveSynced) "Synced" else "Sync Fleet",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            // 3 Core Floor & Target Rate KPIs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HeroCostTile(
                    label = "Loaded Floor",
                    value = "${fmtRpm(result.minimumGrossFloorRpm)}/mi",
                    sub = "${result.profile.deadheadPercent.toInt()}% empty",
                    accent = HighwayAmberBright,
                    modifier = Modifier.weight(1f),
                )
                HeroCostTile(
                    label = "Target Rate",
                    value = "${fmtRpm(result.targetGrossRpm)}/mi",
                    sub = "+${fmtRpm(result.profile.targetNetProfitCpm)} net",
                    accent = DieselEmeraldDark,
                    modifier = Modifier.weight(1f),
                )
                HeroCostTile(
                    label = "Est. Net / Mo",
                    value = formatSignedCurrency((result.monthlyNetProfitDollars * 100).roundToLong()),
                    sub = "@ ${fmtRpm(result.profile.expectedGrossRpm)}/mi",
                    accent = if (monthlyProfitPositive) DieselEmeraldDark else CrimsonAlertDark,
                    modifier = Modifier.weight(1f),
                )
            }

            // Segmented Cost-Per-Mile Bar
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(9.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.1f)),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (fuelFrac > 0.01f) {
                        Box(
                            modifier = Modifier
                                .weight(fuelFrac)
                                .height(9.dp)
                                .background(HighwayAmberBright),
                        )
                    }
                    if (fixedFrac > 0.01f) {
                        Box(
                            modifier = Modifier
                                .weight(fixedFrac)
                                .height(9.dp)
                                .background(CatPaymentColor),
                        )
                    }
                    if (maintFrac > 0.01f) {
                        Box(
                            modifier = Modifier
                                .weight(maintFrac)
                                .height(9.dp)
                                .background(CatMaintenanceColor),
                        )
                    }
                    if (otherFrac > 0.01f) {
                        Box(
                            modifier = Modifier
                                .weight(otherFrac)
                                .height(9.dp)
                                .background(DieselEmeraldDark),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    CostLegendDot("Fuel ${fmtRpm(result.fuelCpm)}", HighwayAmberBright)
                    CostLegendDot("Fixed ${fmtRpm(result.fixedCpm)}", CatPaymentColor)
                    CostLegendDot("PM ${fmtRpm(result.maintAndTiresCpm)}", CatMaintenanceColor)
                    if (result.otherVariableCpm + result.driverPayCpm > 0.005) {
                        CostLegendDot("Other ${fmtRpm(result.otherVariableCpm + result.driverPayCpm)}", DieselEmeraldDark)
                    }
                }
            }

            // 1-Tap Action Row: Use in Load Quote + PDF + Copy
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onUseInLoadQuote,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DieselEmerald,
                        contentColor = Color.White,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1.35f)
                        .heightIn(min = 48.dp)
                        .testTag("cost_calc_use_in_quote_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Route,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Quote Load",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }

                OutlinedButton(
                    onClick = onExportPdf,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .weight(0.85f)
                        .heightIn(min = 48.dp)
                        .testTag("cost_calc_pdf_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PictureAsPdf,
                        contentDescription = "Share Cost Sheet PDF",
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("PDF", style = MaterialTheme.typography.labelMedium)
                }

                OutlinedButton(
                    onClick = onCopySummary,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .weight(0.85f)
                        .heightIn(min = 48.dp)
                        .testTag("cost_calc_copy_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copy Cost Summary",
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Copy", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun HeroCostTile(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFB4BCCA),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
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
            text = sub,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.62f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CostLegendDot(label: String, color: Color) {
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
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
            color = Color(0xFFD5DFEA),
            maxLines = 1,
        )
    }
}

@Composable
internal fun CostProjectionsCard(
    result: TruckingCostResult,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            .testTag("cost_calc_projections_card"),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TrendingUp,
                        contentDescription = null,
                        tint = DieselEmerald,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = "P&L Projections",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "At ${fmtRpm(result.profile.expectedGrossRpm)}/loaded mi · ${result.profile.estimatedTaxPercent.toInt()}% tax reserve",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Column headers
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
            ) {
                Text("Period", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.95f))
                Text("Gross", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("Op Cost", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("After Tax", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.05f))
            }

            result.projections.forEachIndexed { idx, row ->
                ProjectionRowItem(row = row)
                if (idx < result.projections.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                }
            }
        }
    }
}

@Composable
private fun ProjectionRowItem(row: PeriodProjectionRow) {
    val isMile = row.label == "Per Mile"
    val positive = row.afterTaxTakeHomeDollars >= 0.0
    fun fmt(v: Double): String = if (isMile) fmtRpm(v) else formatCompactCurrency((v * 100.0).roundToLong())
    fun fmtSigned(v: Double): String = if (isMile) {
        val sign = if (v >= 0.0) "+" else "-"
        "$sign${fmtRpm(abs(v))}"
    } else {
        formatSignedCurrency((v * 100.0).roundToLong())
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(0.95f)) {
            Text(
                text = row.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
            )
            if (!isMile) {
                Text(
                    text = "${formatNumber(row.miles.roundToLong())} mi",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            text = fmt(row.grossRevenueDollars),
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
            modifier = Modifier.weight(1f),
            maxLines = 1,
        )
        Text(
            text = fmt(row.totalOperatingCostDollars),
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
            maxLines = 1,
        )
        Text(
            text = fmtSigned(row.afterTaxTakeHomeDollars),
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
            ),
            color = if (positive) DieselEmerald else CrimsonAlert,
            modifier = Modifier.weight(1.05f),
            maxLines = 1,
        )
    }
}

@Composable
internal fun ItemizedCpmBreakdownCard(
    lines: List<CostBreakdownLine>,
    totalCpm: Double,
    totalMonthlyDollars: Double,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            .testTag("cost_calc_itemized_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Itemized Cost-Per-Mile Ledger",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${fmtRpm(totalCpm)}/mi",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            lines.forEach { line ->
                val accent = when (line.categoryGroup) {
                    "Fuel" -> CatFuelColor
                    "Fixed" -> CatPaymentColor
                    "Maint" -> CatMaintenanceColor
                    "Driver" -> DieselEmerald
                    else -> HighwayAmber
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = line.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${line.categoryGroup} · ${formatCurrency((line.monthlyDollars * 100).roundToLong())}/mo",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${fmtRpm(line.costPerMile)}/mi",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                            Text(
                                text = String.format(Locale.US, "%.1f%%", line.shareFraction * 100f),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = accent,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(line.shareFraction.coerceIn(0.03f, 1f))
                                .height(5.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(accent),
                        )
                    }
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Total Monthly Operating Budget",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = formatCurrency((totalMonthlyDollars * 100).roundToLong()),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
internal fun SensitivityCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    scenarios: List<SensitivityScenario>,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            scenarios.forEach { s ->
                val bg = if (s.isBaseline) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                }
                val profitColor = if (s.monthlyNetProfitDollars >= 0.0) DieselEmerald else CrimsonAlert
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(bg)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1.1f)) {
                        Text(
                            text = s.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (s.isBaseline) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${s.sublabel} · Floor ${fmtRpm(s.loadedBreakEvenRpm)}/mi",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${fmtRpm(s.allInCpm)}/mi",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        Text(
                            text = formatSignedCurrency((s.monthlyNetProfitDollars * 100).roundToLong()) + "/mo",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = profitColor,
                        )
                    }
                }
            }
        }
    }
}

internal fun fmtRpm(value: Double): String = String.format(Locale.US, "$%.2f", value)
