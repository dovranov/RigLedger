package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.FLEET_GENERAL_TRUCK_ID
import com.example.data.LedgerPeriodMode
import com.example.data.Truck
import com.example.data.formatCompactCurrency
import com.example.data.formatCurrency
import com.example.data.formatDateChip
import com.example.data.formatMonthLabel
import com.example.data.formatMonthShort
import com.example.data.formatNumber
import com.example.data.formatPeriodLabel
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.CategoryBreakdownItem
import com.example.viewmodel.MonthlyTrendPoint
import java.util.Locale

@Composable
fun CategoryIconBadge(
    category: ExpenseCategory,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(13.dp))
            .background(category.accentColor.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = category.icon,
            contentDescription = category.label,
            tint = category.accentColor,
            modifier = Modifier.size(size * 0.5f),
        )
    }
}

@Composable
fun MonthSelectorBar(
    selectedMonthKey: String?,
    activeMonthKey: String,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onToggleAllTime: () -> Unit,
    modifier: Modifier = Modifier,
    periodMode: LedgerPeriodMode = if (selectedMonthKey == null) LedgerPeriodMode.ALL_TIME else LedgerPeriodMode.MONTH,
    onSelectPeriodMode: ((LedgerPeriodMode) -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.border(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant,
                    RoundedCornerShape(14.dp),
                ),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                ) {
                    IconButton(
                        onClick = onPreviousMonth,
                        modifier = Modifier.testTag("prev_month_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.cd_previous_month),
                        )
                    }
                    Text(
                        text = formatPeriodLabel(periodMode, activeMonthKey),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 6.dp),
                    )
                    IconButton(
                        onClick = onNextMonth,
                        modifier = Modifier.testTag("next_month_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.cd_next_month),
                        )
                    }
                }
            }

            if (onSelectPeriodMode == null) {
                FilterChip(
                    selected = periodMode == LedgerPeriodMode.ALL_TIME,
                    onClick = onToggleAllTime,
                    label = {
                        Text(
                            text = stringResource(R.string.all_time),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                    modifier = Modifier.testTag("all_time_toggle_chip"),
                )
            }
        }

        if (onSelectPeriodMode != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LedgerPeriodMode.entries.forEach { mode ->
                    val isSelected = periodMode == mode
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectPeriodMode(mode) },
                        label = {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier.testTag("period_mode_${mode.name.lowercase()}"),
                    )
                }
            }
        }
    }
}

@Composable
fun TruckFilterRow(
    trucks: List<Truck>,
    selectedTruckId: String?,
    onSelectTruck: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (trucks.isEmpty()) return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = selectedTruckId == null,
            onClick = { onSelectTruck(null) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.LocalShipping,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            },
            label = { Text(stringResource(R.string.all_fleet)) },
            modifier = Modifier.testTag("filter_truck_all"),
        )
        trucks.filter { !it.archived }.forEach { truck ->
            FilterChip(
                selected = selectedTruckId == truck.id,
                onClick = { onSelectTruck(if (selectedTruckId == truck.id) null else truck.id) },
                label = {
                    Text(
                        text = truck.unitNumber?.takeIf { it.isNotBlank() }?.let { "$it · ${truck.name}" }
                            ?: truck.name,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                modifier = Modifier.testTag("filter_truck_${truck.id}"),
            )
        }
        FilterChip(
            selected = selectedTruckId == FLEET_GENERAL_TRUCK_ID,
            onClick = {
                onSelectTruck(if (selectedTruckId == FLEET_GENERAL_TRUCK_ID) null else FLEET_GENERAL_TRUCK_ID)
            },
            label = { Text("Fleet General") },
            modifier = Modifier.testTag("filter_truck_general"),
        )
    }
}

@Composable
fun ExpenseListCard(
    expense: Expense,
    onClick: () -> Unit,
    onCaptureReceiptClick: (() -> Unit)? = null,
    onViewReceiptClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val category = expense.categoryEnum
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("expense_card_${expense.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CategoryIconBadge(category = category, size = 46.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = expense.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (expense.recurring) {
                        Icon(
                            imageVector = Icons.Rounded.Repeat,
                            contentDescription = "Recurring",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                val metaParts = buildList {
                    add(expense.truckName)
                    expense.vendor?.takeIf { it.isNotBlank() }?.let { add(it) }
                    add(formatDateChip(expense.expenseDateMillis))
                }
                Text(
                    text = metaParts.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                // Fuel or Odometer telemetry pill row
                val telemetryParts = buildList {
                    if (expense.gallons != null && expense.gallons > 0.0) {
                        val galStr = String.format(Locale.US, "%.1f gal", expense.gallons)
                        val ppgStr = expense.pricePerGallon?.let {
                            String.format(Locale.US, "$%.2f/gal", it)
                        }
                        add(if (ppgStr != null) "$galStr ($ppgStr)" else galStr)
                    }
                    expense.stateCode?.takeIf { it.isNotBlank() }?.let { add("IFTA $it") }
                    expense.odometerMiles?.takeIf { it > 0L }?.let { add("${formatNumber(it)} mi") }
                }
                if (telemetryParts.isNotEmpty()) {
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = telemetryParts.joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = category.accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatCurrency(expense.amountCents),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = if (expense.taxDeductible) "Deductible" else expense.paymentMethodEnum.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (expense.taxDeductible) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            if (expense.hasReceiptPhoto && onViewReceiptClick != null) {
                IconButton(
                    onClick = onViewReceiptClick,
                    modifier = Modifier.testTag("view_receipt_card_${expense.id}"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Receipt,
                            contentDescription = stringResource(R.string.cd_view_receipt_photo),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            } else if (onCaptureReceiptClick != null) {
                IconButton(
                    onClick = onCaptureReceiptClick,
                    modifier = Modifier.testTag("capture_receipt_card_${expense.id}"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddAPhoto,
                            contentDescription = stringResource(R.string.cd_capture_receipt_photo),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            } else {
                Spacer(Modifier.width(8.dp))
            }
        }
    }
}

@Composable
fun SegmentedCategoryBar(
    breakdown: List<CategoryBreakdownItem>,
    modifier: Modifier = Modifier,
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp)
            .clip(RoundedCornerShape(50)),
    ) {
        if (breakdown.isEmpty()) {
            drawRoundRect(
                color = trackColor,
                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
            )
            return@Canvas
        }
        val gapPx = 3.dp.toPx()
        val totalGaps = (breakdown.size - 1).coerceAtLeast(0) * gapPx
        val usableWidth = (size.width - totalGaps).coerceAtLeast(0f)
        var currentX = 0f
        breakdown.forEach { item ->
            val segWidth = (usableWidth * item.shareFraction).coerceAtLeast(6f)
            drawRoundRect(
                color = item.category.accentColor,
                topLeft = Offset(currentX, 0f),
                size = Size(segWidth.coerceAtMost(size.width - currentX), size.height),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            )
            currentX += segWidth + gapPx
        }
    }
}

@Composable
fun MonthlyTrendChart(
    points: List<MonthlyTrendPoint>,
    activeMonthKey: String,
    modifier: Modifier = Modifier,
) {
    val maxCents = (points.maxOfOrNull { it.totalCents } ?: 0L).coerceAtLeast(1L)
    val primaryColor = MaterialTheme.colorScheme.primary
    val mutedBarColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val gridLineColor = MaterialTheme.colorScheme.outlineVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp),
        ) {
            val topPad = 10.dp.toPx()
            val bottomPad = 6.dp.toPx()
            val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)

            // Subtle horizontal guide lines
            for (i in 0..2) {
                val y = topPad + (chartHeight / 2f) * i
                drawLine(
                    color = gridLineColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx(),
                )
            }

            if (points.isEmpty()) return@Canvas
            val slotWidth = size.width / points.size
            val barWidth = (slotWidth * 0.48f).coerceIn(14.dp.toPx(), 36.dp.toPx())

            points.forEachIndexed { idx, pt ->
                val ratio = (pt.totalCents.toFloat() / maxCents.toFloat()).coerceIn(0f, 1f)
                val barHeight = if (pt.totalCents > 0L) {
                    (chartHeight * ratio).coerceAtLeast(6.dp.toPx())
                } else {
                    4.dp.toPx()
                }
                val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                val top = topPad + (chartHeight - barHeight)
                val isSelected = pt.monthKey == activeMonthKey
                drawRoundRect(
                    color = if (isSelected) primaryColor else mutedBarColor,
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            points.forEach { pt ->
                val isSelected = pt.monthKey == activeMonthKey
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = formatMonthShort(pt.monthKey),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                    Text(
                        text = if (pt.totalCents > 0L) formatCompactCurrency(pt.totalCents) else "—",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyLedgerBanner(
    title: String,
    subtitle: String,
    buttonLabel: String,
    onActionClick: () -> Unit,
    buttonTestTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_fleet_1797407347716),
                contentDescription = stringResource(R.string.cd_empty_fleet),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(16.dp)),
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onActionClick,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag(buttonTestTag),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(text = buttonLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (actionLabel != null && onActionClick != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }
    }
}
