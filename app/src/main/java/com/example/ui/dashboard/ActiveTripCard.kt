package com.example.ui.dashboard

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ActiveTripLiveSummary
import com.example.data.ActiveTripState
import com.example.data.formatCurrency
import com.example.data.formatNumber
import com.example.data.formatSignedCurrency
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.AsphaltElevated
import com.example.ui.theme.AsphaltSlate
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DieselEmeraldDark
import com.example.ui.theme.HighwayAmber
import com.example.ui.theme.HighwayAmberBright
import com.example.ui.theme.MonoFontFamily
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Cab-first Active Trip command card on Overview.
 * - Idle: clean 1-row CTA to start a tracked haul.
 * - Active: live load profit, net $/mi, state-by-state IFTA mile chips, linked fuel summary,
 *   and 1-tap Cross State / Fuel Stop / Finish controls.
 */
@Composable
fun ActiveTripCommandCard(
    trip: ActiveTripState,
    summary: ActiveTripLiveSummary,
    onStartTrip: () -> Unit,
    onCrossState: () -> Unit,
    onLogTripFuel: () -> Unit,
    onManageOrFinishTrip: () -> Unit,
    modifier: Modifier = Modifier,
    onScanRateConToStartTrip: (() -> Unit)? = null,
) {
    if (!trip.isActive) {
        ActiveTripIdleBanner(
            onStartTrip = onStartTrip,
            onScanRateCon = onScanRateConToStartTrip,
            modifier = modifier,
        )
        return
    }

    val isProfitable = summary.netTripProfitCents >= 0L
    val profitColor = if (isProfitable) DieselEmeraldDark else CrimsonAlert
    val borderAccent = if (isProfitable) DieselEmeraldDark.copy(alpha = 0.55f) else CrimsonAlert.copy(alpha = 0.6f)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AsphaltDeep,
        border = BorderStroke(1.25.dp, borderAccent),
        modifier = modifier
            .fillMaxWidth()
            .testTag("active_trip_live_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header row: LIVE pulse + route + current state badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onManageOrFinishTrip),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(HighwayAmber.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Route,
                            contentDescription = null,
                            tint = HighwayAmberBright,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(DieselEmeraldDark),
                            )
                            Text(
                                text = "ACTIVE TRIP · ${trip.routeBadge}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                                color = HighwayAmberBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = trip.displayTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val metaParts = buildList {
                            if (trip.truckName.isNotBlank()) add(trip.truckName)
                            if (trip.loadNumber.isNotBlank()) add("#${trip.loadNumber}")
                        }
                        if (metaParts.isNotEmpty()) {
                            Text(
                                text = metaParts.joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF94A3B8),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                if (trip.effectiveCurrentState.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = AsphaltSlate,
                        border = BorderStroke(1.dp, HighwayAmberBright.copy(alpha = 0.45f)),
                    ) {
                        Text(
                            text = "IN ${trip.effectiveCurrentState}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontFeatureSettings = "tnum",
                            ),
                            fontWeight = FontWeight.Bold,
                            color = HighwayAmberBright,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        )
                    }
                }
            }

            // 3-column live telemetry strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(AsphaltElevated)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TripTelemetryCell(
                    label = "TRIP NET",
                    value = formatSignedCurrency(summary.netTripProfitCents),
                    valueColor = profitColor,
                    subtext = if (trip.grossRateCents > 0L) "Pay ${formatCurrency(summary.driverTakeHomeCents)}" else "Set load rate",
                    testTag = "active_trip_net_profit",
                    modifier = Modifier.weight(1.15f),
                )
                TripTelemetryCell(
                    label = "NET / MI",
                    value = summary.netProfitPerMile?.let { formatSignedRatePerMile(it) } ?: "—",
                    valueColor = if (summary.netProfitPerMile != null) profitColor else Color(0xFF94A3B8),
                    subtext = summary.estimatedTripMpg?.let { String.format(Locale.US, "%.1f mpg", it) }
                        ?: if (summary.totalTripCostsCents > 0L) "Costs ${formatCurrency(summary.totalTripCostsCents)}" else "Log miles",
                    testTag = "active_trip_net_rpm",
                    modifier = Modifier.weight(0.95f),
                )
                TripTelemetryCell(
                    label = "IFTA MILES",
                    value = "${formatNumber(summary.loggedStateMiles.roundToLong())} mi",
                    valueColor = Color.White,
                    subtext = when (val count = summary.stateTotals.size) {
                        0 -> "Tap Cross State"
                        1 -> "1 state logged"
                        else -> "$count states logged"
                    },
                    testTag = "active_trip_ifta_miles",
                    modifier = Modifier.weight(0.95f),
                )
            }

            // State-by-state IFTA mile chips + linked fuel line
            if (summary.stateTotals.isNotEmpty() || summary.linkedFuelCents > 0L) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (summary.stateTotals.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            summary.stateTotals.forEach { (stateCode, miles) ->
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = AsphaltSlate,
                                    border = BorderStroke(1.dp, Color(0xFF334155)),
                                    modifier = Modifier.testTag("active_trip_state_chip_$stateCode"),
                                ) {
                                    Text(
                                        text = "$stateCode · ${formatNumber(miles.roundToLong())} mi",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = MonoFontFamily,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFFE2E8F0),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }

                    if (summary.linkedFuelCents > 0L || summary.linkedOtherTripExpensesCents > 0L) {
                        val costParts = buildList {
                            if (summary.linkedFuelCents > 0L) {
                                val galStr = if (summary.linkedFuelGallons > 0.0) {
                                    String.format(Locale.US, " (%.1f gal)", summary.linkedFuelGallons)
                                } else {
                                    ""
                                }
                                add("Fuel ${formatCurrency(summary.linkedFuelCents)}$galStr")
                            }
                            if (summary.linkedOtherTripExpensesCents > 0L) {
                                add("Other ${formatCurrency(summary.linkedOtherTripExpensesCents)}")
                            }
                        }
                        Text(
                            text = "Linked since start: ${costParts.joinToString(" · ")}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = Color(0xFF94A3B8),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // 3 Cab-ready action buttons (>= 48dp touch height)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ActiveTripActionPill(
                    label = "Cross State",
                    icon = Icons.Rounded.AddLocationAlt,
                    containerColor = HighwayAmber,
                    contentColor = Color.White,
                    borderColor = HighwayAmberBright.copy(alpha = 0.45f),
                    onClick = onCrossState,
                    testTag = "active_trip_cross_state_button",
                    modifier = Modifier.weight(1.15f),
                )
                ActiveTripActionPill(
                    label = "Fuel Stop",
                    icon = Icons.Rounded.LocalGasStation,
                    containerColor = AsphaltSlate,
                    contentColor = Color.White,
                    borderColor = Color(0xFF475569),
                    onClick = onLogTripFuel,
                    testTag = "active_trip_fuel_stop_button",
                    modifier = Modifier.weight(1f),
                )
                ActiveTripActionPill(
                    label = "Finish",
                    icon = Icons.Rounded.Flag,
                    containerColor = DieselEmeraldDark.copy(alpha = 0.2f),
                    contentColor = DieselEmeraldDark,
                    borderColor = DieselEmeraldDark.copy(alpha = 0.55f),
                    onClick = onManageOrFinishTrip,
                    testTag = "active_trip_manage_button",
                    modifier = Modifier.weight(0.9f),
                )
            }
        }
    }
}

@Composable
private fun ActiveTripIdleBanner(
    onStartTrip: () -> Unit,
    onScanRateCon: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onStartTrip)
            .testTag("active_trip_idle_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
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
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Route,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Active Trip & IFTA Miles",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (onScanRateCon != null) {
                            "Scan a Rate Con or start manually to track live profit & state miles"
                        } else {
                            "Track live load profit, linked fuel & state crossings"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (onScanRateCon == null) {
                    Button(
                        onClick = onStartTrip,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("active_trip_start_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Start",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            if (onScanRateCon != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onScanRateCon,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .weight(1.15f)
                            .heightIn(min = 48.dp)
                            .testTag("active_trip_scan_rate_con_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DocumentScanner,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Scan Rate Con",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Button(
                        onClick = onStartTrip,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .weight(0.95f)
                            .heightIn(min = 48.dp)
                            .testTag("active_trip_start_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Start Trip",
                            style = MaterialTheme.typography.labelLarge,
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
private fun TripTelemetryCell(
    label: String,
    value: String,
    valueColor: Color,
    subtext: String,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            letterSpacing = 0.5.sp,
            color = Color(0xFF94A3B8),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = MonoFontFamily,
                fontFeatureSettings = "tnum",
            ),
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag(testTag),
        )
        Text(
            text = subtext,
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            fontSize = 10.sp,
            color = Color(0xFF94A3B8),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ActiveTripActionPill(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun formatSignedRatePerMile(ratePerMile: Double): String {
    val sign = if (ratePerMile >= 0.0) "+" else "-"
    return String.format(Locale.US, "%s$%.2f", sign, abs(ratePerMile))
}
