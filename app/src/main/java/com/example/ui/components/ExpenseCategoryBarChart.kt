package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ExpenseCategory
import com.example.data.LedgerPeriodMode
import com.example.data.formatCompactCurrency
import com.example.data.formatCurrency
import com.example.data.formatMonthLabel
import com.example.data.formatMonthShort
import com.example.data.formatPeriodLabel
import com.example.ui.theme.CatOtherColor
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.CategoryBreakdownItem
import com.example.viewmodel.MonthlyTrendPoint
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

enum class ExpenseChartViewMode {
    BY_CATEGORY,
    SIX_MONTH_STACKED,
}

internal data class StackedLegendSeries(
    val category: ExpenseCategory?, // null represents the aggregated "Other" bucket
    val label: String,
    val color: Color,
)

/**
 * Interactive visual bar chart card showing monthly expense breakdowns by category
 * (fuel, repairs, tolls, payments, insurance, etc.), with:
 * - "By Category" vertical bar chart with Y-axis dollar ticks, dashed Cartesian gridlines,
 *   rounded-top category bars, value labels, interactive tooltip callout, and 1-tap ledger filter.
 * - "6-Mo Trend" stacked vertical bar chart comparing monthly category totals across 6 months.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthlyExpenseCategoryBarChartCard(
    breakdown: List<CategoryBreakdownItem>,
    sixMonthTrend: List<MonthlyTrendPoint>,
    periodMode: LedgerPeriodMode,
    activeMonthKey: String,
    modifier: Modifier = Modifier,
    selectedCategories: Set<ExpenseCategory> = emptySet(),
    onToggleCategoryFilter: ((ExpenseCategory) -> Unit)? = null,
    collapsible: Boolean = false,
    initiallyExpanded: Boolean = true,
) {
    var expanded by rememberSaveable(collapsible) { mutableStateOf(initiallyExpanded) }
    var viewMode by rememberSaveable { mutableStateOf(ExpenseChartViewMode.BY_CATEGORY) }
    val hasTrendData = remember(sixMonthTrend) {
        sixMonthTrend.any { it.totalCents > 0L }
    }
    val periodLabel = remember(periodMode, activeMonthKey) {
        formatPeriodLabel(periodMode, activeMonthKey)
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .testTag("expense_bar_chart_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Card Header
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
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BarChart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.expense_chart_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = buildString {
                                append(periodLabel)
                                if (breakdown.isNotEmpty()) {
                                    append(" · ${breakdown.size} ")
                                    append(if (breakdown.size == 1) "category" else "categories")
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (collapsible) {
                    IconButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier.testTag("expense_bar_chart_collapse_toggle"),
                    ) {
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = stringResource(R.string.cd_toggle_expense_chart),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            AnimatedVisibility(visible = !collapsible || expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Mode Switcher: By Category vs 6-Mo Trend
                    if (hasTrendData) {
                        SingleChoiceSegmentedButtonRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("expense_bar_chart_mode_toggle"),
                        ) {
                            SegmentedButton(
                                selected = viewMode == ExpenseChartViewMode.BY_CATEGORY,
                                onClick = { viewMode = ExpenseChartViewMode.BY_CATEGORY },
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                modifier = Modifier.testTag("expense_bar_chart_mode_category"),
                            ) {
                                Text(
                                    text = stringResource(R.string.expense_chart_mode_category),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            SegmentedButton(
                                selected = viewMode == ExpenseChartViewMode.SIX_MONTH_STACKED,
                                onClick = { viewMode = ExpenseChartViewMode.SIX_MONTH_STACKED },
                                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                modifier = Modifier.testTag("expense_bar_chart_mode_stacked"),
                            ) {
                                Text(
                                    text = stringResource(R.string.expense_chart_mode_stacked),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    when (viewMode) {
                        ExpenseChartViewMode.BY_CATEGORY -> {
                            CategoryVerticalBarChartSection(
                                breakdown = breakdown,
                                selectedCategories = selectedCategories,
                                onToggleCategoryFilter = onToggleCategoryFilter,
                            )
                        }

                        ExpenseChartViewMode.SIX_MONTH_STACKED -> {
                            SixMonthStackedCategoryBarChartSection(
                                points = sixMonthTrend,
                                activeMonthKey = activeMonthKey,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryVerticalBarChartSection(
    breakdown: List<CategoryBreakdownItem>,
    selectedCategories: Set<ExpenseCategory>,
    onToggleCategoryFilter: ((ExpenseCategory) -> Unit)?,
) {
    if (breakdown.isEmpty()) {
        EmptyChartPlaceholder()
        return
    }

    // Track which bar is actively inspected in the tooltip callout.
    var inspectedCategory by remember(breakdown) {
        mutableStateOf(
            selectedCategories.firstOrNull { sel -> breakdown.any { it.category == sel } }
                ?: breakdown.first().category,
        )
    }

    // Sync inspected bar when external filter chips select a single category
    LaunchedEffect(selectedCategories) {
        val singleSelected = selectedCategories.singleOrNull()
        if (singleSelected != null && breakdown.any { it.category == singleSelected }) {
            inspectedCategory = singleSelected
        }
    }

    val inspectedItem = breakdown.firstOrNull { it.category == inspectedCategory } ?: breakdown.first()
    val rawMaxCents = breakdown.maxOf { it.totalCents }.coerceAtLeast(100L)
    val chartMaxCents = remember(rawMaxCents) { computeNiceChartMaxCents(rawMaxCents) }
    val midCents = chartMaxCents / 2L

    // Entrance / period-change bar animation
    var animationTriggered by remember(breakdown) { mutableStateOf(false) }
    LaunchedEffect(breakdown) { animationTriggered = true }
    val animProgress by animateFloatAsState(
        targetValue = if (animationTriggered) 1f else 0f,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "expense_category_bar_growth",
    )

    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val axisColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
    val valueLabelColor = MaterialTheme.colorScheme.onSurface
    val mutedValueColor = MaterialTheme.colorScheme.onSurfaceVariant
    val highlightSlotBg = inspectedItem.category.accentColor.copy(alpha = 0.10f)
    val textMeasurer = rememberTextMeasurer()
    val barValueTextStyle = MaterialTheme.typography.labelSmall.copy(
        fontFamily = MonoFontFamily,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum",
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Recharts-style Tooltip Callout Banner for the inspected category bar
        CategoryBarTooltipCard(
            item = inspectedItem,
            isFiltered = inspectedItem.category in selectedCategories,
            onToggleFilter = onToggleCategoryFilter?.let { toggle -> { toggle(inspectedItem.category) } },
        )

        // Y-Axis + Cartesian Grid + Vertical Category Bars + X-Axis Labels
        val yAxisWidth = 48.dp
        val chartHeight = 168.dp
        val topPadDp = 22.dp
        val bottomPadDp = 4.dp

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            // Left Y-Axis Dollar Ticks
            Column(
                modifier = Modifier
                    .width(yAxisWidth)
                    .height(chartHeight)
                    .padding(top = topPadDp - 6.dp, bottom = bottomPadDp, end = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End,
            ) {
                YAxisTickLabel(formatAxisCurrency(chartMaxCents))
                YAxisTickLabel(formatAxisCurrency(midCents))
                YAxisTickLabel("$0")
            }

            // Plot Area + Tappable X-Axis Labels (auto-scrolls smoothly if 7+ categories)
            BoxWithConstraints(modifier = Modifier.weight(1f)) {
                val minSlotWidth = 58.dp
                val needsScroll = minSlotWidth * breakdown.size > maxWidth
                val plotWidth = if (needsScroll) minSlotWidth * breakdown.size else maxWidth
                val horizontalScrollState = rememberScrollState()

                Column(
                    modifier = if (needsScroll) {
                        Modifier.horizontalScroll(horizontalScrollState)
                    } else {
                        Modifier
                    },
                ) {
                    Canvas(
                        modifier = Modifier
                            .width(plotWidth)
                            .height(chartHeight)
                            .pointerInput(breakdown) {
                                detectTapGestures { offset ->
                                    if (breakdown.isNotEmpty() && size.width > 0) {
                                        val slotW = size.width.toFloat() / breakdown.size.toFloat()
                                        val tappedIdx = (offset.x / slotW).toInt()
                                            .coerceIn(0, breakdown.lastIndex)
                                        inspectedCategory = breakdown[tappedIdx].category
                                    }
                                }
                            }
                            .testTag("expense_category_bar_canvas"),
                    ) {
                        val topPadPx = topPadDp.toPx()
                        val bottomPadPx = bottomPadDp.toPx()
                        val plotH = (size.height - topPadPx - bottomPadPx).coerceAtLeast(1f)
                        val baselineY = topPadPx + plotH
                        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)

                        // Dashed horizontal Cartesian gridlines (top & middle)
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, topPadPx),
                            end = Offset(size.width, topPadPx),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = dashEffect,
                        )
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, topPadPx + plotH / 2f),
                            end = Offset(size.width, topPadPx + plotH / 2f),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = dashEffect,
                        )
                        // Solid X-axis baseline
                        drawLine(
                            color = axisColor,
                            start = Offset(0f, baselineY),
                            end = Offset(size.width, baselineY),
                            strokeWidth = 1.2.dp.toPx(),
                        )

                        val slotW = size.width / breakdown.size.toFloat()
                        val barW = (slotW * 0.56f).coerceIn(18.dp.toPx(), 40.dp.toPx())
                        val cornerPx = 6.dp.toPx()

                        breakdown.forEachIndexed { idx, item ->
                            val isSelected = item.category == inspectedItem.category
                            val isFilteredOut = selectedCategories.isNotEmpty() && item.category !in selectedCategories
                            val slotLeft = idx * slotW

                            if (isSelected) {
                                drawRoundRect(
                                    color = highlightSlotBg,
                                    topLeft = Offset(slotLeft + 3.dp.toPx(), 2.dp.toPx()),
                                    size = Size((slotW - 6.dp.toPx()).coerceAtLeast(1f), baselineY - 2.dp.toPx()),
                                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                                )
                            }

                            val ratio = (item.totalCents.toFloat() / chartMaxCents.toFloat()).coerceIn(0f, 1f)
                            val targetBarH = (plotH * ratio).coerceAtLeast(6.dp.toPx())
                            val animatedBarH = (targetBarH * animProgress).coerceAtLeast(2.dp.toPx())
                            val barLeft = slotLeft + (slotW - barW) / 2f
                            val barTop = baselineY - animatedBarH

                            val alpha = when {
                                isSelected -> 1f
                                isFilteredOut -> 0.32f
                                else -> 0.78f
                            }
                            val baseColor = item.category.accentColor
                            val topColor = baseColor.copy(alpha = alpha)
                            val bottomColor = baseColor.copy(alpha = (alpha * 0.76f).coerceIn(0.22f, 1f))

                            val barPath = Path().apply {
                                addRoundRect(
                                    RoundRect(
                                        rect = Rect(barLeft, barTop, barLeft + barW, baselineY),
                                        topLeft = CornerRadius(cornerPx, cornerPx),
                                        topRight = CornerRadius(cornerPx, cornerPx),
                                        bottomLeft = CornerRadius.Zero,
                                        bottomRight = CornerRadius.Zero,
                                    )
                                )
                            }
                            drawPath(
                                path = barPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(topColor, bottomColor),
                                    startY = barTop,
                                    endY = baselineY,
                                ),
                            )

                            // Compact dollar label right above the bar
                            val valueLabel = formatCompactCurrency(item.totalCents)
                            val measured = textMeasurer.measure(
                                text = valueLabel,
                                style = barValueTextStyle.copy(
                                    color = if (isSelected) valueLabelColor else mutedValueColor,
                                ),
                            )
                            val textX = (slotLeft + (slotW - measured.size.width) / 2f)
                                .coerceIn(0f, (size.width - measured.size.width).coerceAtLeast(0f))
                            val textY = (barTop - measured.size.height - 3.dp.toPx()).coerceAtLeast(0f)
                            drawText(
                                textLayoutResult = measured,
                                topLeft = Offset(textX, textY),
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    // Tappable X-Axis Category Labels Row (each >= 48.dp touch target)
                    Row(
                        modifier = Modifier.width(plotWidth),
                        horizontalArrangement = Arrangement.SpaceAround,
                    ) {
                        breakdown.forEach { item ->
                            val isSelected = item.category == inspectedItem.category
                            val isFiltered = item.category in selectedCategories
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isSelected) {
                                            item.category.accentColor.copy(alpha = 0.14f)
                                        } else {
                                            Color.Transparent
                                        }
                                    )
                                    .clickable { inspectedCategory = item.category }
                                    .padding(horizontal = 2.dp, vertical = 4.dp)
                                    .testTag("expense_bar_cat_${item.category.name.lowercase()}"),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(if (isSelected || isFiltered) 8.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(item.category.accentColor),
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = item.category.shortLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = "${(item.shareFraction * 100f).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = MonoFontFamily,
                                        fontSize = 9.5.sp,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = if (isSelected) {
                                        item.category.accentColor
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryBarTooltipCard(
    item: CategoryBreakdownItem,
    isFiltered: Boolean,
    onToggleFilter: (() -> Unit)?,
) {
    val pctLabel = String.format(Locale.US, "%.1f%%", item.shareFraction * 100f)
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                item.category.accentColor.copy(alpha = 0.40f),
                RoundedCornerShape(10.dp),
            )
            .testTag("expense_bar_chart_tooltip"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CategoryIconBadge(category = item.category, size = 34.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.category.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${item.count} ${if (item.count == 1) "entry" else "entries"} · $pctLabel of spend",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = formatCurrency(item.totalCents),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            if (onToggleFilter != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isFiltered) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onToggleFilter)
                        .testTag("expense_bar_chart_filter_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (isFiltered) Icons.Rounded.Check else Icons.Rounded.FilterAlt,
                            contentDescription = if (isFiltered) {
                                "Remove ${item.category.label} filter"
                            } else {
                                "Filter ledger by ${item.category.label}"
                            },
                            tint = if (isFiltered) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(
                                if (isFiltered) R.string.expense_chart_filtered_action else R.string.expense_chart_filter_action
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isFiltered) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SixMonthStackedCategoryBarChartSection(
    points: List<MonthlyTrendPoint>,
    activeMonthKey: String,
) {
    if (points.isEmpty() || points.all { it.totalCents <= 0L }) {
        EmptyChartPlaceholder()
        return
    }

    var inspectedMonthKey by remember(activeMonthKey, points) {
        mutableStateOf(
            points.firstOrNull { it.monthKey == activeMonthKey }?.monthKey
                ?: points.last().monthKey,
        )
    }

    val otherLabel = stringResource(R.string.expense_chart_other_bucket)
    val series = remember(points, otherLabel) {
        buildStackedSeries(points, otherLabel)
    }
    val topCategorySet = remember(series) {
        series.mapNotNull { it.category }.toSet()
    }

    val rawMaxCents = points.maxOf { it.totalCents }.coerceAtLeast(100L)
    val chartMaxCents = remember(rawMaxCents) { computeNiceChartMaxCents(rawMaxCents) }
    val midCents = chartMaxCents / 2L

    var animationTriggered by remember(points) { mutableStateOf(false) }
    LaunchedEffect(points) { animationTriggered = true }
    val animProgress by animateFloatAsState(
        targetValue = if (animationTriggered) 1f else 0f,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "expense_stacked_bar_growth",
    )

    val inspectedPoint = points.firstOrNull { it.monthKey == inspectedMonthKey } ?: points.last()
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val axisColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
    val selectedSlotBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.30f)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Tooltip Callout for Selected Month
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                .testTag("expense_stacked_chart_tooltip"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = formatMonthLabel(inspectedPoint.monthKey),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = formatCurrency(inspectedPoint.totalCents),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                val topCats = inspectedPoint.categoryTotals.entries
                    .sortedByDescending { it.value }
                    .take(4)
                if (topCats.isEmpty()) {
                    Text(
                        text = "No expenses logged in this month.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        topCats.forEach { (cat, cents) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(cat.accentColor),
                                )
                                Text(
                                    text = "${cat.shortLabel} ${formatCompactCurrency(cents)}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = MonoFontFamily,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Stacked Bar Chart Canvas + Y-Axis
        val yAxisWidth = 48.dp
        val chartHeight = 160.dp
        val topPadDp = 10.dp
        val bottomPadDp = 4.dp

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                modifier = Modifier
                    .width(yAxisWidth)
                    .height(chartHeight)
                    .padding(top = topPadDp - 6.dp, bottom = bottomPadDp, end = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End,
            ) {
                YAxisTickLabel(formatAxisCurrency(chartMaxCents))
                YAxisTickLabel(formatAxisCurrency(midCents))
                YAxisTickLabel("$0")
            }

            Column(modifier = Modifier.weight(1f)) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(chartHeight)
                        .pointerInput(points) {
                            detectTapGestures { offset ->
                                if (points.isNotEmpty() && size.width > 0) {
                                    val slotW = size.width.toFloat() / points.size.toFloat()
                                    val idx = (offset.x / slotW).toInt().coerceIn(0, points.lastIndex)
                                    inspectedMonthKey = points[idx].monthKey
                                }
                            }
                        }
                        .testTag("expense_stacked_bar_canvas"),
                ) {
                    val topPadPx = topPadDp.toPx()
                    val bottomPadPx = bottomPadDp.toPx()
                    val plotH = (size.height - topPadPx - bottomPadPx).coerceAtLeast(1f)
                    val baselineY = topPadPx + plotH
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)

                    drawLine(
                        color = gridColor,
                        start = Offset(0f, topPadPx),
                        end = Offset(size.width, topPadPx),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dashEffect,
                    )
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, topPadPx + plotH / 2f),
                        end = Offset(size.width, topPadPx + plotH / 2f),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dashEffect,
                    )
                    drawLine(
                        color = axisColor,
                        start = Offset(0f, baselineY),
                        end = Offset(size.width, baselineY),
                        strokeWidth = 1.2.dp.toPx(),
                    )

                    val slotW = size.width / points.size.toFloat()
                    val barW = (slotW * 0.52f).coerceIn(14.dp.toPx(), 34.dp.toPx())
                    val segGapPx = 1.5.dp.toPx()
                    val topCornerPx = 5.dp.toPx()

                    points.forEachIndexed { idx, pt ->
                        val isSelected = pt.monthKey == inspectedPoint.monthKey
                        val slotLeft = idx * slotW

                        if (isSelected) {
                            drawRoundRect(
                                color = selectedSlotBg,
                                topLeft = Offset(slotLeft + 3.dp.toPx(), 2.dp.toPx()),
                                size = Size((slotW - 6.dp.toPx()).coerceAtLeast(1f), baselineY - 2.dp.toPx()),
                                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                            )
                        }

                        val barLeft = slotLeft + (slotW - barW) / 2f
                        val segments = series.mapNotNull { s ->
                            val segCents = if (s.category != null) {
                                pt.categoryTotals[s.category] ?: 0L
                            } else {
                                pt.categoryTotals
                                    .filterKeys { it !in topCategorySet }
                                    .values
                                    .sum()
                            }
                            if (segCents > 0L) s to segCents else null
                        }

                        if (segments.isEmpty()) {
                            // Subtle zero-month tick
                            drawRoundRect(
                                color = gridColor,
                                topLeft = Offset(barLeft, baselineY - 3.dp.toPx()),
                                size = Size(barW, 3.dp.toPx()),
                                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                            )
                        } else {
                            val totalBarH = (plotH * (pt.totalCents.toFloat() / chartMaxCents.toFloat()))
                                .coerceIn(8.dp.toPx(), plotH) * animProgress
                            val totalSegCents = segments.sumOf { it.second }.coerceAtLeast(1L)
                            val totalGaps = ((segments.size - 1).coerceAtLeast(0) * segGapPx)
                                .coerceAtMost(totalBarH * 0.25f)
                            val usableBarH = (totalBarH - totalGaps).coerceAtLeast(2f)
                            val alpha = if (isSelected) 1f else 0.72f

                            var currentBottom = baselineY
                            segments.forEachIndexed { segIdx, (s, segCents) ->
                                val isTopSegment = segIdx == segments.lastIndex
                                val rawSegH = usableBarH * (segCents.toFloat() / totalSegCents.toFloat())
                                val segTop = (currentBottom - rawSegH).coerceAtLeast(topPadPx)
                                val segHeight = (currentBottom - segTop).coerceAtLeast(1.5f)
                                val corner = if (isTopSegment) CornerRadius(topCornerPx, topCornerPx) else CornerRadius.Zero

                                val path = Path().apply {
                                    addRoundRect(
                                        RoundRect(
                                            rect = Rect(barLeft, segTop, barLeft + barW, segTop + segHeight),
                                            topLeft = corner,
                                            topRight = corner,
                                            bottomLeft = CornerRadius.Zero,
                                            bottomRight = CornerRadius.Zero,
                                        )
                                    )
                                }
                                drawPath(path = path, color = s.color.copy(alpha = alpha))
                                currentBottom = segTop - if (segments.size > 1) totalGaps / (segments.size - 1) else 0f
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                // Tappable Month Axis Labels Row (48.dp min height)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround,
                ) {
                    points.forEach { pt ->
                        val isSelected = pt.monthKey == inspectedPoint.monthKey
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                    } else {
                                        Color.Transparent
                                    }
                                )
                                .clickable { inspectedMonthKey = pt.monthKey }
                                .padding(vertical = 4.dp, horizontal = 2.dp)
                                .testTag("expense_stacked_month_${pt.monthKey}"),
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
                                text = if (pt.totalCents > 0L) formatCompactCurrency(pt.totalCents) else "—",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontSize = 9.5.sp,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        // Color-Coded Category Legend
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            series.forEach { s ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(s.color),
                    )
                    Text(
                        text = s.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun YAxisTickLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = MonoFontFamily,
            fontSize = 10.sp,
            fontFeatureSettings = "tnum",
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
    )
}

@Composable
private fun EmptyChartPlaceholder() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 16.dp, vertical = 20.dp)
            .testTag("expense_bar_chart_empty"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.BarChart,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.size(28.dp),
        )
        Text(
            text = stringResource(R.string.expense_chart_empty_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(R.string.expense_chart_empty_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Computes a clean, human-friendly upper Y-axis bound in cents so the 0 / mid / max ticks
 * land on crisp round numbers (e.g. $100, $500, $1k, $2.5k, $5k, $10k).
 */
internal fun computeNiceChartMaxCents(rawMaxCents: Long): Long {
    val rawDollars = (rawMaxCents.coerceAtLeast(100L) / 100.0) * 1.12
    val magnitude = 10.0.pow(floor(log10(rawDollars.coerceAtLeast(1.0))))
    val normalized = rawDollars / magnitude
    val niceMultiplier = when {
        normalized <= 1.0 -> 1.0
        normalized <= 1.5 -> 1.5
        normalized <= 2.0 -> 2.0
        normalized <= 2.5 -> 2.5
        normalized <= 3.0 -> 3.0
        normalized <= 4.0 -> 4.0
        normalized <= 5.0 -> 5.0
        normalized <= 6.0 -> 6.0
        normalized <= 8.0 -> 8.0
        else -> 10.0
    }
    val niceDollars = ceil(niceMultiplier * magnitude).toLong().coerceAtLeast(10L)
    return niceDollars * 100L
}

internal fun formatAxisCurrency(cents: Long): String {
    if (cents <= 0L) return "$0"
    val dollars = cents / 100.0
    return when {
        dollars >= 100_000.0 -> String.format(Locale.US, "$%.0fk", dollars / 1_000.0)
        dollars >= 1_000.0 -> {
            val k = dollars / 1_000.0
            if (kotlin.math.abs(k - k.roundToInt()) < 0.05) {
                String.format(Locale.US, "$%dk", k.roundToInt())
            } else {
                String.format(Locale.US, "$%.1fk", k)
            }
        }
        else -> String.format(Locale.US, "$%.0f", dollars)
    }
}

internal fun buildStackedSeries(
    points: List<MonthlyTrendPoint>,
    otherLabel: String,
    maxNamedCategories: Int = 5,
): List<StackedLegendSeries> {
    val totalsByCategory = mutableMapOf<ExpenseCategory, Long>()
    points.forEach { pt ->
        pt.categoryTotals.forEach { (cat, cents) ->
            if (cents > 0L) {
                totalsByCategory[cat] = (totalsByCategory[cat] ?: 0L) + cents
            }
        }
    }
    val sorted = totalsByCategory.entries.sortedByDescending { it.value }
    val named = sorted.take(maxNamedCategories).map { (cat, _) ->
        StackedLegendSeries(
            category = cat,
            label = cat.shortLabel,
            color = cat.accentColor,
        )
    }
    val hasOther = sorted.size > maxNamedCategories
    return if (hasOther) {
        named + StackedLegendSeries(
            category = null,
            label = otherLabel,
            color = CatOtherColor,
        )
    } else {
        named
    }
}
