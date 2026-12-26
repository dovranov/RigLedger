package com.example.ui.reports

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LedgerPeriodMode
import com.example.data.ReportExportType
import com.example.data.ReportExporter
import com.example.data.formatCurrency
import com.example.data.formatNumber
import com.example.data.formatSignedCurrency
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.TruckFilterRow
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.AsphaltElevated
import com.example.ui.theme.AsphaltSlate
import com.example.ui.theme.CatFuelColor
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonAlertDark
import com.example.ui.theme.DieselEmerald
import com.example.ui.theme.DieselEmeraldDark
import com.example.ui.theme.HighwayAmber
import com.example.ui.theme.HighwayAmberBright
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.FleetUiData
import com.example.viewmodel.IftaStateReportItem
import com.example.viewmodel.ScheduleCTaxLineItem
import java.util.Locale
import kotlin.math.roundToLong
import kotlinx.coroutines.launch

private enum class ReportTab(val label: String) {
    PNL_TAX("P&L & Tax"),
    IFTA("IFTA Fuel"),
    EXPORT("Export"),
}

@Composable
fun ReportsScreen(
    data: FleetUiData,
    onSelectPeriodMode: (LedgerPeriodMode) -> Unit,
    onPreviousPeriod: () -> Unit,
    onNextPeriod: () -> Unit,
    onToggleAllTime: () -> Unit,
    onSelectTruckFilter: (String?) -> Unit,
    onOpenExpenses: () -> Unit,
    onOpenFuelLog: () -> Unit,
    onOpenCabCardVault: () -> Unit = {},
    onOpenDvir: () -> Unit = {},
    onOpenIftaCalculator: () -> Unit = {},
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeTab by rememberSaveable { mutableStateOf(ReportTab.PNL_TAX) }
    var federalRatePercent by rememberSaveable { mutableIntStateOf(12) }
    var exportingType by remember { mutableStateOf<ReportExportType?>(null) }

    val tax = data.taxReportSummary

    val triggerExport: (ReportExportType) -> Unit = { type ->
        if (exportingType == null) {
            exportingType = type
            scope.launch {
                val result = ReportExporter.exportAndShare(
                    context = context,
                    data = data,
                    federalTaxRatePercent = federalRatePercent,
                    exportType = type,
                )
                exportingType = null
                result.onFailure { err ->
                    onShowMessage(err.localizedMessage ?: "Unable to export report")
                }
            }
        }
    }

    val copyPlainSummary: () -> Unit = {
        val text = ReportExporter.buildPlainTextSummary(data, federalRatePercent)
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Truck Ledger Tax & IFTA Report", text))
        onShowMessage("Report summary copied to clipboard")
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("reports_screen_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Period Selector: Month · Quarter · YTD · All Time
            item(key = "reports_period_selector") {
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

            // Per-Truck Filter (always available when at least one truck is registered for per-truck CPA exports)
            if (data.trucks.isNotEmpty()) {
                item(key = "reports_truck_filter") {
                    TruckFilterRow(
                        trucks = data.trucks,
                        selectedTruckId = data.selectedTruckId,
                        onSelectTruck = onSelectTruckFilter,
                    )
                }
            }

            // Owner-Operator P&L Hero + 1-Tap Export Actions
            item(key = "reports_pnl_hero") {
                OwnerOpPnlHeroCard(
                    data = data,
                    exportingType = exportingType,
                    onExportPdf = { triggerExport(ReportExportType.PDF_SUMMARY) },
                    onExportCsv = { triggerExport(ReportExportType.FULL_ACCOUNTING_CSV) },
                    onExportIftaCsv = { triggerExport(ReportExportType.IFTA_FUEL_CSV) },
                )
            }

            // 3-Tab Report Focus Switcher
            item(key = "reports_tab_switcher") {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ReportTab.entries.forEachIndexed { index, tab ->
                        SegmentedButton(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = ReportTab.entries.size,
                            ),
                            modifier = Modifier.testTag("reports_tab_${tab.name.lowercase()}"),
                        ) {
                            Text(
                                text = tab.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            when (activeTab) {
                ReportTab.PNL_TAX -> {
                    item(key = "reports_tax_reserve") {
                        TaxReserveEstimatorCard(
                            data = data,
                            federalRatePercent = federalRatePercent,
                            onSelectFederalRate = { federalRatePercent = it },
                        )
                    }

                    item(key = "reports_receipt_readiness") {
                        ReceiptAuditReadinessCard(
                            coveredCount = tax.receiptCoverageCount,
                            totalDeductibleCount = tax.deductibleExpenseCount,
                            onOpenExpenses = onOpenExpenses,
                        )
                    }

                    item(key = "reports_schedule_c_header") {
                        SectionHeader(
                            title = "IRS Schedule C Deductions",
                            actionLabel = formatCurrency(tax.taxDeductibleExpensesCents),
                        )
                    }

                    if (tax.scheduleCLines.isEmpty()) {
                        item(key = "reports_schedule_c_empty") {
                            EmptyReportSectionCard(
                                title = "No deductible expenses in ${data.periodDisplayLabel}",
                                subtitle = "Switch to Quarter, YTD, or All Time—or log expenses to populate your Schedule C tax lines.",
                            )
                        }
                    } else {
                        items(tax.scheduleCLines, key = { it.lineLabel }) { item ->
                            ScheduleCLineCard(item = item)
                        }
                    }
                }

                ReportTab.IFTA -> {
                    item(key = "reports_ifta_overview") {
                        IftaOverviewCard(
                            data = data,
                            isExporting = exportingType == ReportExportType.IFTA_FUEL_CSV,
                            onExportIftaCsv = { triggerExport(ReportExportType.IFTA_FUEL_CSV) },
                            onSwitchToQuarter = { onSelectPeriodMode(LedgerPeriodMode.QUARTER) },
                            onOpenIftaCalculator = onOpenIftaCalculator,
                        )
                    }

                    if (tax.iftaUnassignedStateFills > 0) {
                        item(key = "reports_ifta_missing_warning") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = HighwayAmber.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        1.dp,
                                        HighwayAmber.copy(alpha = 0.45f),
                                        RoundedCornerShape(16.dp),
                                    ),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = HighwayAmber,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${tax.iftaUnassignedStateFills} fuel fill-up${if (tax.iftaUnassignedStateFills == 1) "" else "s"} missing state code",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = "Add the 2-letter state (e.g. TX, OH, PA) on each diesel purchase for accurate IFTA filing.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    TextButton(onClick = onOpenExpenses) {
                                        Text("Fix")
                                    }
                                }
                            }
                        }
                    }

                    item(key = "reports_ifta_states_header") {
                        SectionHeader(
                            title = "IFTA Fuel by State",
                            actionLabel = "${tax.iftaStates.size} State${if (tax.iftaStates.size == 1) "" else "s"}",
                        )
                    }

                    if (tax.iftaStates.isEmpty()) {
                        item(key = "reports_ifta_empty") {
                            EmptyReportSectionCard(
                                title = "No state-tagged fuel purchases",
                                subtitle = "Log diesel fill-ups with gallons and 2-letter state codes to build your quarterly IFTA jurisdiction sheet automatically.",
                                actionLabel = "Log Fuel Fill-Up",
                                onActionClick = onOpenFuelLog,
                            )
                        }
                    } else {
                        val maxStateGallons = tax.iftaStates.maxOf { it.gallons }.coerceAtLeast(1.0)
                        items(tax.iftaStates, key = { it.stateCode }) { stateItem ->
                            IftaStateReportCard(
                                item = stateItem,
                                maxGallons = maxStateGallons,
                            )
                        }
                    }
                }

                ReportTab.EXPORT -> {
                    item(key = "reports_export_center") {
                        ExportCenterSection(
                            data = data,
                            exportingType = exportingType,
                            onExportPdf = { triggerExport(ReportExportType.PDF_SUMMARY) },
                            onExportCsv = { triggerExport(ReportExportType.FULL_ACCOUNTING_CSV) },
                            onExportIftaCsv = { triggerExport(ReportExportType.IFTA_FUEL_CSV) },
                            onOpenCabCardVault = onOpenCabCardVault,
                            onOpenDvir = onOpenDvir,
                            onOpenIftaCalculator = onOpenIftaCalculator,
                            onCopySummary = copyPlainSummary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnerOpPnlHeroCard(
    data: FleetUiData,
    exportingType: ReportExportType?,
    onExportPdf: () -> Unit,
    onExportCsv: () -> Unit,
    onExportIftaCsv: () -> Unit,
) {
    val tax = data.taxReportSummary
    val isProfitPositive = tax.netOperatingProfitCents >= 0L

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(AsphaltDeep, AsphaltSlate, AsphaltElevated)
                )
            )
            .border(1.dp, HighwayAmberBright.copy(alpha = 0.28f), RoundedCornerShape(24.dp))
            .padding(20.dp)
            .testTag("reports_pnl_hero_card"),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "OWNER-OPERATOR P&L",
                        style = MaterialTheme.typography.labelMedium,
                        color = HighwayAmberBright,
                    )
                    Text(
                        text = data.periodSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFB4C3D4),
                    )
                }
                data.profitMarginPercent?.let { margin ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = (if (margin >= 0.0) DieselEmeraldDark else CrimsonAlertDark).copy(alpha = 0.18f),
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.1f%% margin", margin),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = if (margin >= 0.0) DieselEmeraldDark else CrimsonAlertDark,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            // Net Operating Profit headline
            Column {
                Text(
                    text = "Net Operating Profit",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF9EB0C4),
                )
                Text(
                    text = formatSignedCurrency(tax.netOperatingProfitCents),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = if (isProfitPositive) DieselEmeraldDark else CrimsonAlertDark,
                    modifier = Modifier.testTag("reports_net_profit_value"),
                )
            }

            // P&L Mini Ledger inside Hero
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PnlHeroRow(
                    label = "Gross Load Revenue",
                    value = formatCurrency(tax.grossRevenueCents),
                    valueColor = Color.White,
                )
                if (tax.carrierDeductionsCents > 0L) {
                    PnlHeroRow(
                        label = "Carrier / Dispatch Split",
                        value = "-${formatCurrency(tax.carrierDeductionsCents)}",
                        valueColor = Color(0xFFB4C3D4),
                    )
                }
                PnlHeroRow(
                    label = "Owner-Op Take-Home",
                    value = formatCurrency(tax.driverTakeHomeCents),
                    valueColor = DieselEmeraldDark,
                )
                PnlHeroRow(
                    label = "Total Business Expenses",
                    value = "-${formatCurrency(tax.totalExpensesCents)}",
                    valueColor = HighwayAmberBright,
                )
            }

            // 1-Tap Shareable Export Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onExportPdf,
                    enabled = exportingType == null,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HighwayAmberBright,
                        contentColor = AsphaltDeep,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .heightIn(min = 48.dp)
                        .testTag("export_pdf_report_button"),
                ) {
                    if (exportingType == ReportExportType.PDF_SUMMARY) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = AsphaltDeep,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.reports_share_pdf),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }

                OutlinedButton(
                    onClick = onExportCsv,
                    enabled = exportingType == null,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("export_csv_report_button"),
                ) {
                    if (exportingType == ReportExportType.FULL_ACCOUNTING_CSV) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(15.dp),
                            strokeWidth = 2.dp,
                            color = Color.White,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.TableChart,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "CSV",
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                    )
                }

                OutlinedButton(
                    onClick = onExportIftaCsv,
                    enabled = exportingType == null,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("export_ifta_csv_button"),
                ) {
                    if (exportingType == ReportExportType.IFTA_FUEL_CSV) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(15.dp),
                            strokeWidth = 2.dp,
                            color = Color.White,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.LocalGasStation,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "IFTA",
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun PnlHeroRow(
    label: String,
    value: String,
    valueColor: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFD5DFEA),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.SemiBold,
            ),
            color = valueColor,
        )
    }
}

@Composable
private fun TaxReserveEstimatorCard(
    data: FleetUiData,
    federalRatePercent: Int,
    onSelectFederalRate: (Int) -> Unit,
) {
    val tax = data.taxReportSummary
    val federalReserveCents = (tax.estimatedTaxableIncomeCents.toDouble() * (federalRatePercent / 100.0)).roundToLong()
    val totalReserveCents = tax.estimatedSelfEmploymentTaxCents + federalReserveCents

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            .testTag("reports_tax_reserve_card"),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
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
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Quarterly Estimated Tax Reserve",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Solo owner-operator Schedule C & SE planning estimate",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Federal tax rate selector chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Fed Rate:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                listOf(10, 12, 15, 22).forEach { rate ->
                    FilterChip(
                        selected = federalRatePercent == rate,
                        onClick = { onSelectFederalRate(rate) },
                        label = {
                            Text(
                                text = "$rate%",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier.testTag("tax_fed_rate_$rate"),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TaxKeyValueRow(
                    label = "Tax-Deductible Expenses",
                    value = formatCurrency(tax.taxDeductibleExpensesCents),
                    valueColor = DieselEmerald,
                )
                TaxKeyValueRow(
                    label = "Est. Taxable Net Income",
                    value = formatCurrency(tax.estimatedTaxableIncomeCents),
                )
                TaxKeyValueRow(
                    label = "Self-Employment Tax (15.3%)",
                    value = formatCurrency(tax.estimatedSelfEmploymentTaxCents),
                )
                TaxKeyValueRow(
                    label = "Federal Income Reserve ($federalRatePercent%)",
                    value = formatCurrency(federalReserveCents),
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                TaxKeyValueRow(
                    label = "Recommended Tax Set-Aside",
                    value = formatCurrency(totalReserveCents),
                    valueColor = MaterialTheme.colorScheme.primary,
                    bold = true,
                )
            }

            Text(
                text = "Planning estimate only (SE tax applies 15.3% to 92.35% of net earnings). Confirm quarterly 1040-ES payments with your CPA.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TaxKeyValueRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    bold: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = if (bold) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = (if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge).copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
            ),
            color = valueColor,
        )
    }
}

@Composable
private fun ReceiptAuditReadinessCard(
    coveredCount: Int,
    totalDeductibleCount: Int,
    onOpenExpenses: () -> Unit,
) {
    val ratio = if (totalDeductibleCount > 0) {
        (coveredCount.toFloat() / totalDeductibleCount.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val pct = (ratio * 100f).toInt()
    val isComplete = totalDeductibleCount > 0 && coveredCount == totalDeductibleCount

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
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
                    Icon(
                        imageVector = if (isComplete) Icons.Rounded.CheckCircle else Icons.Rounded.ReceiptLong,
                        contentDescription = null,
                        tint = if (isComplete) DieselEmerald else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Column {
                        Text(
                            text = "Receipt Audit Readiness",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (totalDeductibleCount == 0) {
                                "No deductible expenses in this period"
                            } else {
                                "$coveredCount of $totalDeductibleCount deductible items have receipt photos ($pct%)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (totalDeductibleCount > coveredCount) {
                    TextButton(onClick = onOpenExpenses) {
                        Text("Attach")
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                if (ratio > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(ratio.coerceAtLeast(0.05f))
                            .height(7.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (isComplete) DieselEmerald else MaterialTheme.colorScheme.primary),
                    )
                }
            }
        }
    }
}

@Composable
private fun ScheduleCLineCard(item: ScheduleCTaxLineItem) {
    val accent = item.categories.firstOrNull()?.accentColor ?: MaterialTheme.colorScheme.primary
    val pct = (item.shareFraction * 100f).toInt()

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.lineLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${item.entryCount} entr${if (item.entryCount == 1) "y" else "ies"} · $pct% of deductions",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = formatCurrency(item.deductibleCents),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                if (item.shareFraction > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(item.shareFraction.coerceAtLeast(0.05f))
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(accent),
                    )
                }
            }
        }
    }
}

@Composable
private fun IftaOverviewCard(
    data: FleetUiData,
    isExporting: Boolean,
    onExportIftaCsv: () -> Unit,
    onSwitchToQuarter: () -> Unit,
    onOpenIftaCalculator: () -> Unit,
) {
    val tax = data.taxReportSummary

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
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
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(CatFuelColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalGasStation,
                            contentDescription = null,
                            tint = CatFuelColor,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    Column {
                        Text(
                            text = "IFTA Fuel Filing Summary",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = data.periodSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (data.periodMode != LedgerPeriodMode.QUARTER) {
                    TextButton(onClick = onSwitchToQuarter) {
                        Text("Use Quarter")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ReportMiniTile(
                    label = "Total Gallons",
                    value = String.format(Locale.US, "%.1f gal", tax.iftaTotalGallons),
                    modifier = Modifier.weight(1f),
                )
                ReportMiniTile(
                    label = "Fuel Spend",
                    value = formatCurrency(tax.iftaTotalFuelSpendCents),
                    modifier = Modifier.weight(1f),
                )
                ReportMiniTile(
                    label = "Fleet MPG",
                    value = tax.iftaEstimatedMpg?.let { String.format(Locale.US, "%.2f", it) } ?: "—",
                    modifier = Modifier.weight(1f),
                )
            }

            Button(
                onClick = onOpenIftaCalculator,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("reports_open_ifta_calculator_button"),
            ) {
                Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Open IFTA Tax Calculator & Printable PDF", fontWeight = FontWeight.SemiBold)
            }

            FilledTonalButton(
                onClick = onExportIftaCsv,
                enabled = !isExporting,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("ifta_tab_share_csv_button"),
            ) {
                if (isExporting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text("Share Quarterly IFTA Fuel CSV", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun IftaStateReportCard(
    item: IftaStateReportItem,
    maxGallons: Double,
) {
    val barFraction = (item.gallons / maxGallons).toFloat().coerceIn(0.06f, 1f)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(CatFuelColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = item.stateCode,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = CatFuelColor,
                        )
                    }
                    Column {
                        Text(
                            text = String.format(
                                Locale.US,
                                "%.1f gal (%.1f%%)",
                                item.gallons,
                                item.shareOfGallonsPercent,
                            ),
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = buildString {
                                append("${item.fillCount} fill${if (item.fillCount == 1) "" else "s"}")
                                item.avgPricePerGallon?.let {
                                    append(String.format(Locale.US, " · Avg $%.2f/gal", it))
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = formatCurrency(item.spendCents),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(barFraction)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(CatFuelColor),
                )
            }
        }
    }
}

@Composable
private fun ExportCenterSection(
    data: FleetUiData,
    exportingType: ReportExportType?,
    onExportPdf: () -> Unit,
    onExportCsv: () -> Unit,
    onExportIftaCsv: () -> Unit,
    onOpenCabCardVault: () -> Unit,
    onOpenDvir: () -> Unit,
    onOpenIftaCalculator: () -> Unit,
    onCopySummary: () -> Unit,
) {
    val vault = data.complianceVaultSummary
    val dvir = data.dvirSummary
    val selectedTruckLabel = data.selectedTruckId?.let { id ->
        data.trucks.firstOrNull { it.id == id }?.name ?: "Selected Unit"
    } ?: "All Fleet"
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ExportOptionCard(
            icon = Icons.Rounded.PictureAsPdf,
            iconTint = CrimsonAlert,
            title = "CPA Tax, P&L & Schedule C Packet (PDF)",
            description = "Clean formatted report filtered by the selected month/quarter and truck above — includes Profit & Loss, Schedule C deductions, quarterly tax reserve, and itemized ledger.",
            meta = "${data.periodDisplayLabel} · $selectedTruckLabel · ${data.periodExpenses.size} exp · ${data.periodEarnings.size} loads",
            buttonLabel = stringResource(R.string.reports_share_pdf),
            isLoading = exportingType == ReportExportType.PDF_SUMMARY,
            enabled = exportingType == null,
            onClick = onExportPdf,
            testTag = "export_center_pdf_button",
        )

        ExportOptionCard(
            icon = Icons.Rounded.Map,
            iconTint = CatFuelColor,
            title = "IFTA Quarterly Tax Return & State Breakdown (PDF / CSV)",
            description = "Auto-imports state-tagged diesel gallons, computes fleet MPG, taxable gallons, net tax due/credit across all 48 US states & 10 Canadian provinces, and exports a printable quarterly return PDF.",
            meta = "${data.taxReportSummary.iftaStates.size} fuel states logged · ${String.format(Locale.US, "%.1f gal", data.taxReportSummary.iftaTotalGallons)}",
            buttonLabel = "Open IFTA Quarterly Calculator",
            isLoading = false,
            enabled = true,
            onClick = onOpenIftaCalculator,
            testTag = "export_center_ifta_calculator_button",
        )

        ExportOptionCard(
            icon = Icons.Rounded.FactCheck,
            iconTint = if (dvir.outOfServiceCount > 0) CrimsonAlert else DieselEmerald,
            title = "FMCSA Pre-Trip / Post-Trip DVIR Logs (PDF)",
            description = "Signed 49 CFR 396.11 inspection reports with pass/defect checklists, mechanic repair sign-offs, and AI DOT safety notes.",
            meta = when {
                dvir.outOfServiceCount > 0 -> "${dvir.outOfServiceCount} OOS alert · ${dvir.totalInspections} logs saved"
                dvir.openDefectCount > 0 -> "${dvir.openDefectCount} open defect(s) · ${dvir.totalInspections} logs saved"
                dvir.totalInspections > 0 -> "${dvir.totalInspections} DVIR logs · ${if (dvir.todayPreTripDone) "Today's Pre-Trip done" else "Pre-Trip due today"}"
                else -> "Log your first Pre-Trip or Post-Trip inspection"
            },
            buttonLabel = "Open DVIR Log",
            isLoading = false,
            enabled = true,
            onClick = onOpenDvir,
            testTag = "export_center_dvir_button",
        )

        ExportOptionCard(
            icon = Icons.Rounded.FolderShared,
            iconTint = HighwayAmber,
            title = "DOT Roadside & Cab-Card Packet (PDF)",
            description = "Multi-page DOT inspection packet with carrier credentials table and full-page embedded photos of your CDL, IRP cab card, IFTA license, insurance COI, and permits.",
            meta = if (vault.totalCount > 0) {
                "${vault.readinessScorePercent}% roadside ready · ${vault.photosAttachedCount}/${vault.totalCount} scans saved"
            } else {
                "Set up 7 FMCSA cab-card docs in 1 tap"
            },
            buttonLabel = "Open Cab-Card Vault",
            isLoading = false,
            enabled = true,
            onClick = onOpenCabCardVault,
            testTag = "export_center_cab_card_vault_button",
        )

        ExportOptionCard(
            icon = Icons.Rounded.TableChart,
            iconTint = DieselEmerald,
            title = "Full Accounting Spreadsheet (CSV)",
            description = "Opens in Excel, Google Sheets, or QuickBooks with Schedule C totals, IFTA summary, plus every itemized expense and load settlement.",
            meta = "All ${data.periodExpenses.size + data.periodEarnings.size} records in ${data.periodDisplayLabel}",
            buttonLabel = stringResource(R.string.reports_export_csv),
            isLoading = exportingType == ReportExportType.FULL_ACCOUNTING_CSV,
            enabled = exportingType == null,
            onClick = onExportCsv,
            testTag = "export_center_csv_button",
        )

        ExportOptionCard(
            icon = Icons.Rounded.LocalGasStation,
            iconTint = CatFuelColor,
            title = "IFTA State Fuel Log (CSV)",
            description = "Focused quarterly IFTA workbook with state-by-state diesel gallons, average price per gallon, and fuel receipt log.",
            meta = "${data.taxReportSummary.iftaStates.size} states · ${String.format(Locale.US, "%.1f gal", data.taxReportSummary.iftaTotalGallons)}",
            buttonLabel = stringResource(R.string.reports_export_ifta_csv),
            isLoading = exportingType == ReportExportType.IFTA_FUEL_CSV,
            enabled = exportingType == null,
            onClick = onExportIftaCsv,
            testTag = "export_center_ifta_button",
        )

        OutlinedButton(
            onClick = onCopySummary,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("export_center_copy_summary_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.reports_copy_summary))
        }
    }
}

@Composable
private fun ExportOptionCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    description: String,
    meta: String,
    buttonLabel: String,
    isLoading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconTint.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onClick,
                enabled = enabled,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag(testTag),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text(buttonLabel, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun ReportMiniTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun EmptyReportSectionCard(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (actionLabel != null && onActionClick != null) {
                Spacer(Modifier.height(4.dp))
                FilledTonalButton(
                    onClick = onActionClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}
