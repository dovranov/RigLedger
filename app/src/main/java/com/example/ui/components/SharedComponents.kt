package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CabQuickCaptureHelpers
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
import com.example.data.formatSignedCurrency
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DieselEmerald
import com.example.ui.theme.DieselEmeraldDark
import com.example.ui.theme.HighwayAmber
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
            .clip(RoundedCornerShape(8.dp))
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
    var showPeriodMenu by remember { mutableStateOf(false) }

    Row(
        modifier = modifier.fillMaxWidth(),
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
                modifier = Modifier.padding(horizontal = 2.dp, vertical = 1.dp),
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
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 4.dp),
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

        if (onSelectPeriodMode != null) {
            Box {
                FilterChip(
                    selected = periodMode != LedgerPeriodMode.MONTH,
                    onClick = { showPeriodMenu = true },
                    label = {
                        Text(
                            text = periodMode.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = "Select time period",
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("period_mode_dropdown_chip"),
                )

                DropdownMenu(
                    expanded = showPeriodMenu,
                    onDismissRequest = { showPeriodMenu = false },
                    shape = RoundedCornerShape(14.dp),
                ) {
                    LedgerPeriodMode.entries.forEach { mode ->
                        val isSelected = periodMode == mode
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = mode.label,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            },
                            trailingIcon = if (isSelected) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            } else {
                                null
                            },
                            onClick = {
                                onSelectPeriodMode(mode)
                                showPeriodMenu = false
                            },
                            modifier = Modifier.testTag("period_mode_${mode.name.lowercase()}"),
                        )
                    }
                }
            }
        } else {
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
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("all_time_toggle_chip"),
            )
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
            shape = RoundedCornerShape(8.dp),
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.LocalShipping,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            },
            label = { Text(stringResource(R.string.all_fleet)) },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("filter_truck_all"),
        )
        trucks.filter { !it.archived }.forEach { truck ->
            FilterChip(
                selected = selectedTruckId == truck.id,
                onClick = { onSelectTruck(if (selectedTruckId == truck.id) null else truck.id) },
                shape = RoundedCornerShape(8.dp),
                label = {
                    Text(
                        text = truck.unitNumber?.takeIf { it.isNotBlank() }?.let { "$it · ${truck.name}" }
                            ?: truck.name,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 2.dp),
                    )
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("filter_truck_${truck.id}"),
            )
        }
        FilterChip(
            selected = selectedTruckId == FLEET_GENERAL_TRUCK_ID,
            onClick = {
                onSelectTruck(if (selectedTruckId == FLEET_GENERAL_TRUCK_ID) null else FLEET_GENERAL_TRUCK_ID)
            },
            shape = RoundedCornerShape(8.dp),
            label = { Text("Fleet General") },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("filter_truck_general"),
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
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("expense_card_${expense.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CategoryIconBadge(category = category, size = 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                // Line 1: Title + bold right-aligned amount
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = expense.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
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
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = formatCurrency(expense.amountCents),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }

                // Line 2: date · truck · fuel card (muted small text)
                val lineTwoParts = buildList {
                    add(formatDateChip(expense.expenseDateMillis))
                    add(expense.truckName)
                    val fuelCardOrDetail = expense.fuelCardProgram?.takeIf { it.isNotBlank() }
                        ?: expense.stateCode?.takeIf { it.isNotBlank() }?.let { "IFTA $it" }
                        ?: expense.vendor?.takeIf { it.isNotBlank() }
                    fuelCardOrDetail?.let { add(it) }
                }
                Text(
                    text = lineTwoParts.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                // Line 3 (Fuel entries): gallons · $/gal · State IFTA tax paid
                if (expense.categoryEnum == ExpenseCategory.FUEL && (expense.gallons != null || !expense.stateCode.isNullOrBlank())) {
                    val fuelTax = remember(expense.stateCode, expense.gallons, expense.amountCents) {
                        CabQuickCaptureHelpers.calculateFuelStopTaxSummary(
                            stateCodeRaw = expense.stateCode,
                            gallons = expense.gallons,
                            amountCents = expense.amountCents,
                        )
                    }
                    val fuelMetricsLine = buildList {
                        expense.gallons?.takeIf { it > 0.0 }?.let { gal ->
                            add(String.format(Locale.US, "%.1f gal", gal))
                        }
                        expense.pricePerGallon?.takeIf { it > 0.0 }?.let { ppg ->
                            add(String.format(Locale.US, "$%.3f/gal", ppg))
                        }
                        if (fuelTax != null) {
                            if (fuelTax.estimatedStateTaxCents > 0L) {
                                add("${fuelTax.stateCode} tax ${formatCurrency(fuelTax.estimatedStateTaxCents)}")
                            } else {
                                add("${fuelTax.stateCode} ${String.format(Locale.US, "$%.2f/gal", fuelTax.taxRatePerGallon)}")
                            }
                        }
                    }.joinToString(" · ")
                    if (fuelMetricsLine.isNotEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = fuelMetricsLine,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontFeatureSettings = "tnum",
                            ),
                            color = DieselEmeraldDark,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (expense.hasReceiptPhoto && onViewReceiptClick != null) {
                IconButton(
                    onClick = onViewReceiptClick,
                    modifier = Modifier.testTag("view_receipt_card_${expense.id}"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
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
                            .clip(RoundedCornerShape(8.dp))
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
    var inspectedMonthKey by androidx.compose.runtime.remember(activeMonthKey, points) {
        androidx.compose.runtime.mutableStateOf(
            points.firstOrNull { it.monthKey == activeMonthKey }?.monthKey
                ?: points.lastOrNull()?.monthKey
                ?: activeMonthKey
        )
    }

    val inspectedPoint = points.firstOrNull { it.monthKey == inspectedMonthKey } ?: points.lastOrNull()
    val maxCents = (points.maxOfOrNull { maxOf(it.totalCents, it.earningsCents) } ?: 0L).coerceAtLeast(1L)
    val revenueColor = DieselEmerald
    val expenseColor = HighwayAmber
    val mutedRevenueColor = DieselEmerald.copy(alpha = 0.42f)
    val mutedExpenseColor = HighwayAmber.copy(alpha = 0.42f)
    val selectedSlotBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
    val gridLineColor = MaterialTheme.colorScheme.outlineVariant

    Column(modifier = modifier.fillMaxWidth()) {
        // Legend + Interactive Selected Month Callout
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(revenueColor),
                    )
                    Text(
                        text = "Revenue",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(expenseColor),
                    )
                    Text(
                        text = "Expenses",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = "Tap a month",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (inspectedPoint != null) {
            val netProfit = inspectedPoint.earningsCents - inspectedPoint.totalCents
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trend_chart_selected_summary"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = formatMonthLabel(inspectedPoint.monthKey),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Rev ${formatCompactCurrency(inspectedPoint.earningsCents)} · Exp ${formatCompactCurrency(inspectedPoint.totalCents)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Net Profit",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = formatSignedCurrency(netProfit),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = if (netProfit >= 0L) DieselEmeraldDark else CrimsonAlert,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(144.dp),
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
            val pairGap = 3.dp.toPx()
            val barWidth = ((slotWidth * 0.64f - pairGap) / 2f).coerceIn(8.dp.toPx(), 20.dp.toPx())
            val pairWidth = barWidth * 2f + pairGap

            points.forEachIndexed { idx, pt ->
                val isSelected = pt.monthKey == inspectedMonthKey
                val slotLeft = idx * slotWidth
                if (isSelected) {
                    drawRoundRect(
                        color = selectedSlotBg,
                        topLeft = Offset(slotLeft + 3.dp.toPx(), 2.dp.toPx()),
                        size = Size((slotWidth - 6.dp.toPx()).coerceAtLeast(1f), size.height - 4.dp.toPx()),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                    )
                }

                val pairStart = slotLeft + (slotWidth - pairWidth) / 2f

                // Revenue bar (left)
                val revRatio = (pt.earningsCents.toFloat() / maxCents.toFloat()).coerceIn(0f, 1f)
                val revHeight = if (pt.earningsCents > 0L) {
                    (chartHeight * revRatio).coerceAtLeast(6.dp.toPx())
                } else {
                    3.dp.toPx()
                }
                drawRoundRect(
                    color = if (isSelected) revenueColor else mutedRevenueColor,
                    topLeft = Offset(pairStart, topPad + (chartHeight - revHeight)),
                    size = Size(barWidth, revHeight),
                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                )

                // Expense bar (right)
                val expRatio = (pt.totalCents.toFloat() / maxCents.toFloat()).coerceIn(0f, 1f)
                val expHeight = if (pt.totalCents > 0L) {
                    (chartHeight * expRatio).coerceAtLeast(6.dp.toPx())
                } else {
                    3.dp.toPx()
                }
                drawRoundRect(
                    color = if (isSelected) expenseColor else mutedExpenseColor,
                    topLeft = Offset(pairStart + barWidth + pairGap, topPad + (chartHeight - expHeight)),
                    size = Size(barWidth, expHeight),
                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // Tappable Month Labels Row (48.dp min height touch target for each month)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            points.forEach { pt ->
                val isSelected = pt.monthKey == inspectedMonthKey
                val net = pt.earningsCents - pt.totalCents
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                Color.Transparent
                            }
                        )
                        .clickable { inspectedMonthKey = pt.monthKey }
                        .padding(vertical = 4.dp, horizontal = 2.dp)
                        .testTag("trend_month_${pt.monthKey}"),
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
                        maxLines = 1,
                    )
                    Text(
                        text = when {
                            pt.earningsCents > 0L || pt.totalCents > 0L -> formatCompactCurrency(net)
                            else -> "—"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = when {
                            pt.earningsCents == 0L && pt.totalCents == 0L -> MaterialTheme.colorScheme.onSurfaceVariant
                            net >= 0L -> DieselEmeraldDark
                            else -> CrimsonAlert
                        },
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
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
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
                    .clip(RoundedCornerShape(12.dp)),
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
                shape = RoundedCornerShape(999.dp),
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

/**
 * Shared period/scope header label bound directly to the active [LedgerPeriodMode] and
 * [activeMonthKey] state that drives [MonthSelectorBar], rendered with crisp bold typography
 * so the month and year stay identical and legible across Overview, Expenses, and Earnings.
 */
@Composable
fun PeriodScopeHeaderLabel(
    periodMode: LedgerPeriodMode,
    activeMonthKey: String,
    scopeSuffix: String? = null,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val resolvedPeriod = formatPeriodLabel(periodMode, activeMonthKey)
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = resolvedPeriod,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (!scopeSuffix.isNullOrBlank()) {
            Text(
                text = scopeSuffix.uppercase(Locale.US),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                ),
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Primary action button with immediate tactile pressed-state feedback (<100ms):
 * scale-down animation, visible container color dim, elevation lift, Material ripple,
 * haptic feedback, and a built-in saving spinner state.
 */
@Composable
fun TactilePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    loadingText: String = "Saving…",
    leadingIcon: ImageVector? = null,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    cornerRadius: Dp = 999.dp,
    minHeight: Dp = 52.dp,
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !isLoading) 0.97f else 1f,
        animationSpec = tween(durationMillis = 75),
        label = "tactile_primary_btn_scale",
    )
    val pressedContainer = remember(containerColor) {
        lerp(containerColor, Color.Black, 0.16f)
    }
    val animatedContainerColor by animateColorAsState(
        targetValue = if (isPressed && enabled && !isLoading) pressedContainer else containerColor,
        animationSpec = tween(durationMillis = 75),
        label = "tactile_primary_btn_color",
    )

    Button(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
        enabled = enabled && !isLoading,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(cornerRadius),
        colors = ButtonDefaults.buttonColors(
            containerColor = animatedContainerColor,
            contentColor = contentColor,
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 2.dp,
            pressedElevation = 6.dp,
        ),
        modifier = modifier
            .heightIn(min = minHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = contentColor,
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = loadingText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        } else {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
