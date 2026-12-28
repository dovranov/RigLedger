package com.example.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.data.AccessorialDockTab
import com.example.data.CabQuickCaptureHelpers
import com.example.data.DetentionTimerState
import com.example.data.formatCurrency
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.AsphaltSlate
import com.example.ui.theme.DieselEmerald
import com.example.ui.theme.DieselEmeraldDark
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.delay

/**
 * Live ticking dock-detention banner surfaced at the top of Overview whenever
 * the driver has a running or paused detention session.
 */
@Composable
fun ActiveDetentionLiveBanner(
    timerState: DetentionTimerState,
    onOpenDetention: () -> Unit,
    onTogglePauseResume: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!timerState.hasActiveSession) return

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(timerState.isRunning) {
        nowMillis = System.currentTimeMillis()
        while (timerState.isRunning) {
            delay(1_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val elapsedMillis = timerState.elapsedMillis(nowMillis)
    val isBillable = timerState.isBillable(nowMillis)
    val billableCents = timerState.billableAmountCents(nowMillis)
    val freeRemainingMillis = timerState.freeTimeRemainingMillis(nowMillis)

    val accentColor = when {
        isBillable -> DieselEmeraldDark
        timerState.isRunning -> WarningAmber
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = AsphaltDeep,
        border = BorderStroke(1.25.dp, accentColor.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onOpenDetention)
            .testTag("overview_active_detention_banner"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (timerState.isRunning) accentColor else Color(0xFF94A3B8)),
                    )
                    Text(
                        text = timerState.facilityName.ifBlank { "Dock Detention Clock" },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = CabQuickCaptureHelpers.formatDurationHms(elapsedMillis),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontFeatureSettings = "tnum",
                        ),
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = accentColor.copy(alpha = 0.18f),
                    ) {
                        val badgeText = when {
                            isBillable -> "+${formatCurrency(billableCents)} billable"
                            !timerState.isRunning -> "Paused"
                            else -> "Free ${CabQuickCaptureHelpers.formatDurationShort(freeRemainingMillis)} left"
                        }
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontFeatureSettings = "tnum",
                            ),
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            // 48dp touch target Pause / Resume toggle
            IconButton(
                onClick = onTogglePauseResume,
                modifier = Modifier.testTag("overview_detention_toggle_button"),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(AsphaltSlate)
                        .border(1.dp, accentColor.copy(alpha = 0.5f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (timerState.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (timerState.isRunning) "Pause detention clock" else "Resume detention clock",
                        tint = accentColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

/**
 * Unified cab-side 1-tap quick-capture deck for fuel receipt OCR, dock accessorials
 * (Detention Clock, Layover Pay, and Lumper Receipt + Broker Reimbursement), and
 * optional Road View / Customize header controls to keep Overview clutter-free.
 */
@Composable
fun CabQuickCaptureStrip(
    detentionTimerState: DetentionTimerState,
    onOpenExpressFuel: () -> Unit,
    onOpenAccessorials: (AccessorialDockTab) -> Unit,
    modifier: Modifier = Modifier,
    showHeaderControls: Boolean = false,
    isRoadView: Boolean = false,
    onToggleRoadView: ((Boolean) -> Unit)? = null,
    onOpenCustomizeRoadMode: (() -> Unit)? = null,
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(detentionTimerState.isRunning) {
        nowMillis = System.currentTimeMillis()
        while (detentionTimerState.isRunning) {
            delay(1_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val isActiveClock = detentionTimerState.hasActiveSession
    val isBillable = isActiveClock && detentionTimerState.isBillable(nowMillis)
    val detentionAccent = when {
        isBillable -> DieselEmeraldDark
        else -> WarningAmber
    }
    val detentionSubtitle = when {
        isBillable -> "+${formatCurrency(detentionTimerState.billableAmountCents(nowMillis))} · Tap to log"
        isActiveClock && detentionTimerState.isRunning ->
            "Live ${CabQuickCaptureHelpers.formatDurationHms(detentionTimerState.elapsedMillis(nowMillis))}"
        isActiveClock -> "Paused · Tap to resume"
        else -> "Live clock · $${detentionTimerState.hourlyRateDollars.toInt()}/hr"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("overview_cab_quick_deck"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (showHeaderControls) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Daily Cab Actions",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (onToggleRoadView != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isRoadView) {
                                DieselEmerald.copy(alpha = 0.16f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onToggleRoadView(!isRoadView) }
                                .testTag("road_banner_mode_pill"),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = if (isRoadView) "Road Mode" else "Road View",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isRoadView) DieselEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    if (onOpenCustomizeRoadMode != null) {
                        IconButton(
                            onClick = onOpenCustomizeRoadMode,
                            modifier = Modifier.testTag("road_banner_customize_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Customize Road Mode",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CabQuickCaptureTile(
                title = "1-Tap Fuel OCR",
                subtitle = "Gal · $/gal · State tax",
                icon = Icons.Rounded.LocalGasStation,
                badgeIcon = Icons.Rounded.PhotoCamera,
                accentColor = MaterialTheme.colorScheme.primary,
                onClick = onOpenExpressFuel,
                testTag = "cab_quick_fuel_ocr",
                modifier = Modifier.weight(1f),
            )
            CabQuickCaptureTile(
                title = "Detention Clock",
                subtitle = detentionSubtitle,
                icon = Icons.Rounded.Timer,
                badgeIcon = null,
                accentColor = detentionAccent,
                highlighted = isActiveClock,
                onClick = { onOpenAccessorials(AccessorialDockTab.DETENTION) },
                testTag = "cab_quick_detention_dock",
                modifier = Modifier.weight(1f),
            )
        }

        // Secondary 1-tap dock pills: Layover Pay + Lumper Receipt OCR
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CabQuickSecondaryPill(
                label = "Lumper Receipt · OCR",
                icon = Icons.Rounded.ReceiptLong,
                accentColor = DieselEmerald,
                onClick = { onOpenAccessorials(AccessorialDockTab.LUMPER) },
                testTag = "cab_quick_lumper",
                modifier = Modifier.weight(1f),
            )
            CabQuickSecondaryPill(
                label = "Log Layover Pay",
                icon = Icons.Rounded.Hotel,
                accentColor = WarningAmber,
                onClick = { onOpenAccessorials(AccessorialDockTab.LAYOVER) },
                testTag = "cab_quick_layover",
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun CabQuickCaptureTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badgeIcon: ImageVector?,
    accentColor: Color,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (highlighted) 1.25.dp else 1.dp,
            color = if (highlighted) accentColor.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = modifier
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(21.dp),
                )
                if (badgeIcon != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(2.dp)
                            .size(15.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = badgeIcon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(10.dp),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFeatureSettings = "tnum",
                        fontSize = 11.sp,
                    ),
                    color = if (highlighted) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CabQuickSecondaryPill(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
