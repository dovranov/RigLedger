package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.viewmodel.FleetUiData
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class ReportExportType {
    PDF_SUMMARY,
    FULL_ACCOUNTING_CSV,
    IFTA_FUEL_CSV,
}

object ReportExporter {

    suspend fun exportAndShare(
        context: Context,
        data: FleetUiData,
        federalTaxRatePercent: Int,
        exportType: ReportExportType,
    ): Result<String> = runCatching {
        val file = withContext(Dispatchers.IO) {
            val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
            cleanupOldReports(reportsDir)
            val slug = data.periodDisplayLabel
                .lowercase(Locale.US)
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .ifBlank { "ledger" }

            when (exportType) {
                ReportExportType.PDF_SUMMARY -> {
                    val outFile = File(reportsDir, "TruckLedger_Tax_PnL_IFTA_$slug.pdf")
                    writePdfReport(outFile, data, federalTaxRatePercent)
                    outFile
                }
                ReportExportType.FULL_ACCOUNTING_CSV -> {
                    val outFile = File(reportsDir, "TruckLedger_Accounting_$slug.csv")
                    outFile.writeText(buildFullAccountingCsv(data, federalTaxRatePercent))
                    outFile
                }
                ReportExportType.IFTA_FUEL_CSV -> {
                    val outFile = File(reportsDir, "TruckLedger_IFTA_Fuel_$slug.csv")
                    outFile.writeText(buildIftaCsv(data))
                    outFile
                }
            }
        }

        val mimeType = when (exportType) {
            ReportExportType.PDF_SUMMARY -> "application/pdf"
            ReportExportType.FULL_ACCOUNTING_CSV,
            ReportExportType.IFTA_FUEL_CSV -> "text/csv"
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )

        val subject = when (exportType) {
            ReportExportType.PDF_SUMMARY -> "Truck Ledger Tax, P&L & IFTA Report — ${data.periodDisplayLabel}"
            ReportExportType.FULL_ACCOUNTING_CSV -> "Truck Ledger Accounting CSV — ${data.periodDisplayLabel}"
            ReportExportType.IFTA_FUEL_CSV -> "Truck Ledger IFTA Fuel CSV — ${data.periodDisplayLabel}"
        }

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, buildPlainTextSummary(data, federalTaxRatePercent))
            clipData = android.content.ClipData.newRawUri(null, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, subject).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        context.startActivity(chooser)
        file.name
    }

    fun buildPlainTextSummary(
        data: FleetUiData,
        federalTaxRatePercent: Int,
    ): String {
        val tax = data.taxReportSummary
        val federalReserveCents = (tax.estimatedTaxableIncomeCents.toDouble() * (federalTaxRatePercent / 100.0)).roundToLong()
        val totalTaxReserveCents = tax.estimatedSelfEmploymentTaxCents + federalReserveCents
        val truckLabel = data.selectedTruckId?.let { id ->
            data.trucks.firstOrNull { it.id == id }?.name
        } ?: "All Fleet"

        return buildString {
            appendLine("RIGLEDGER OWNER-OPERATOR TAX, P&L & IFTA SUMMARY")
            appendLine("Period: ${data.periodSubtitle} | Truck: $truckLabel")
            appendLine("------------------------------------------------")
            appendLine("PROFIT & LOSS")
            appendLine("Gross Load Revenue: ${formatCurrency(tax.grossRevenueCents)}")
            if (tax.carrierDeductionsCents > 0L) {
                appendLine("Carrier / Broker Share: -${formatCurrency(tax.carrierDeductionsCents)}")
            }
            appendLine("Owner-Op Take-Home: ${formatCurrency(tax.driverTakeHomeCents)}")
            appendLine("Total Expenses: -${formatCurrency(tax.totalExpensesCents)}")
            appendLine("Net Operating Profit: ${formatSignedCurrency(tax.netOperatingProfitCents)}")
            data.profitMarginPercent?.let {
                appendLine(String.format(Locale.US, "Profit Margin: %.1f%%", it))
            }
            appendLine()
            appendLine("TAX & SCHEDULE C ESTIMATE")
            appendLine("Tax-Deductible Expenses: ${formatCurrency(tax.taxDeductibleExpensesCents)} (${tax.deductibleExpenseCount} items)")
            appendLine("Receipt Photos Attached: ${tax.receiptCoverageCount} / ${tax.deductibleExpenseCount}")
            appendLine("Est. Taxable Net Income: ${formatCurrency(tax.estimatedTaxableIncomeCents)}")
            appendLine("Est. Self-Employment Tax (15.3%): ${formatCurrency(tax.estimatedSelfEmploymentTaxCents)}")
            appendLine("Est. Federal Reserve ($federalTaxRatePercent%): ${formatCurrency(federalReserveCents)}")
            appendLine("Total Quarterly Tax Set-Aside: ${formatCurrency(totalTaxReserveCents)}")
            if (tax.scheduleCLines.isNotEmpty()) {
                appendLine()
                appendLine("SCHEDULE C LINES:")
                tax.scheduleCLines.forEach { line ->
                    appendLine("  ${line.lineLabel}: ${formatCurrency(line.deductibleCents)} (${line.entryCount})")
                }
            }
            appendLine()
            appendLine("IFTA FUEL BY STATE")
            appendLine(
                String.format(
                    Locale.US,
                    "Total Diesel: %.1f gal | %s | Est. MPG: %s",
                    tax.iftaTotalGallons,
                    formatCurrency(tax.iftaTotalFuelSpendCents),
                    tax.iftaEstimatedMpg?.let { String.format(Locale.US, "%.2f", it) } ?: "N/A",
                )
            )
            if (tax.iftaStates.isEmpty()) {
                appendLine("  No state-tagged fuel purchases logged in this period.")
            } else {
                tax.iftaStates.forEach { st ->
                    val ppg = st.avgPricePerGallon?.let { String.format(Locale.US, "$%.2f/gal", it) } ?: "—"
                    appendLine(
                        String.format(
                            Locale.US,
                            "  %s: %.1f gal (%.1f%%) | %s | %s | %d fills",
                            st.stateCode,
                            st.gallons,
                            st.shareOfGallonsPercent,
                            formatCurrency(st.spendCents),
                            ppg,
                            st.fillCount,
                        )
                    )
                }
            }
            if (tax.iftaUnassignedStateFills > 0) {
                appendLine("  Note: ${tax.iftaUnassignedStateFills} fuel fill-up(s) missing 2-letter state code.")
            }
            val dvir = data.dvirSummary
            appendLine()
            appendLine("DOT DVIR INSPECTION LOGS (49 CFR 396.11)")
            appendLine(
                "Total Logged: ${dvir.totalInspections} | Today Pre-Trip: ${if (dvir.todayPreTripDone) "Done" else "Pending"} | Open Defects: ${dvir.openDefectCount}" +
                    if (dvir.outOfServiceCount > 0) " (${dvir.outOfServiceCount} OOS)" else ""
            )
            appendLine()
            appendLine("Estimate for planning & CPA review — not formal tax advice.")
        }
    }

    private fun buildFullAccountingCsv(
        data: FleetUiData,
        federalTaxRatePercent: Int,
    ): String {
        val tax = data.taxReportSummary
        val federalReserveCents = (tax.estimatedTaxableIncomeCents.toDouble() * (federalTaxRatePercent / 100.0)).roundToLong()
        val totalTaxReserveCents = tax.estimatedSelfEmploymentTaxCents + federalReserveCents
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

        return buildString {
            appendLine("RIGLEDGER TAX P&L AND ACCOUNTING EXPORT")
            appendLine("Period,${csvEscape(data.periodSubtitle)}")
            appendLine("Generated,${csvEscape(dateFmt.format(Date()))}")
            appendLine()

            appendLine("PROFIT AND LOSS SUMMARY")
            appendLine("Metric,Amount USD")
            appendLine("Gross Load Revenue,${dollarsStr(tax.grossRevenueCents)}")
            appendLine("Carrier / Broker Share,${dollarsStr(tax.carrierDeductionsCents)}")
            appendLine("Owner-Operator Take-Home,${dollarsStr(tax.driverTakeHomeCents)}")
            appendLine("Total Expenses,${dollarsStr(tax.totalExpensesCents)}")
            appendLine("Tax-Deductible Expenses,${dollarsStr(tax.taxDeductibleExpensesCents)}")
            appendLine("Non-Deductible Expenses,${dollarsStr(tax.nonDeductibleExpensesCents)}")
            appendLine("Net Operating Profit,${dollarsStr(tax.netOperatingProfitCents)}")
            appendLine("Estimated Taxable Net Income,${dollarsStr(tax.estimatedTaxableIncomeCents)}")
            appendLine("Estimated Self-Employment Tax (15.3%),${dollarsStr(tax.estimatedSelfEmploymentTaxCents)}")
            appendLine("Estimated Federal Reserve ($federalTaxRatePercent%),${dollarsStr(federalReserveCents)}")
            appendLine("Total Recommended Tax Reserve,${dollarsStr(totalTaxReserveCents)}")
            appendLine()

            appendLine("SCHEDULE C DEDUCTION LINES")
            appendLine("IRS Schedule C Line,Entries,Deductible USD,Total USD")
            tax.scheduleCLines.forEach { line ->
                appendLine(
                    listOf(
                        csvEscape(line.lineLabel),
                        line.entryCount.toString(),
                        dollarsStr(line.deductibleCents),
                        dollarsStr(line.totalCents),
                    ).joinToString(",")
                )
            }
            appendLine()

            appendLine("IFTA FUEL PURCHASES BY STATE")
            appendLine("State,Fill-Ups,Gallons,Share %,Avg Price/Gal USD,Total Spend USD")
            tax.iftaStates.forEach { st ->
                appendLine(
                    listOf(
                        csvEscape(st.stateCode),
                        st.fillCount.toString(),
                        String.format(Locale.US, "%.2f", st.gallons),
                        String.format(Locale.US, "%.1f", st.shareOfGallonsPercent),
                        st.avgPricePerGallon?.let { String.format(Locale.US, "%.3f", it) } ?: "",
                        dollarsStr(st.spendCents),
                    ).joinToString(",")
                )
            }
            appendLine()

            appendLine("ITEMIZED EXPENSES")
            appendLine("Date,Truck,Category,Schedule C Line,Title,Vendor,State,Gallons,Odometer,Payment Method,Tax Deductible,Receipt Photo,Amount USD,Notes")
            data.periodExpenses
                .sortedByDescending { it.expenseDateMillis }
                .forEach { exp ->
                    appendLine(
                        listOf(
                            dateFmt.format(Date(exp.expenseDateMillis)),
                            csvEscape(exp.truckName),
                            csvEscape(exp.categoryEnum.label),
                            csvEscape(exp.categoryEnum.scheduleCLine),
                            csvEscape(exp.title),
                            csvEscape(exp.vendor.orEmpty()),
                            csvEscape(exp.stateCode.orEmpty()),
                            exp.gallons?.let { String.format(Locale.US, "%.2f", it) } ?: "",
                            exp.odometerMiles?.toString() ?: "",
                            csvEscape(exp.paymentMethodEnum.label),
                            if (exp.taxDeductible) "Yes" else "No",
                            if (exp.hasReceiptPhoto) "Attached" else "None",
                            dollarsStr(exp.amountCents),
                            csvEscape(exp.notes.orEmpty()),
                        ).joinToString(",")
                    )
                }
            appendLine()

            appendLine("ITEMIZED EARNINGS AND LOADS")
            appendLine("Date,Truck,Category,Title,Broker,Load #,Origin,Destination,Loaded Miles,Gross USD,Driver %,Take-Home USD,Status,Notes")
            data.periodEarnings
                .sortedByDescending { it.earningDateMillis }
                .forEach { earn ->
                    appendLine(
                        listOf(
                            dateFmt.format(Date(earn.earningDateMillis)),
                            csvEscape(earn.truckName),
                            csvEscape(earn.categoryEnum.label),
                            csvEscape(earn.title),
                            csvEscape(earn.brokerOrClient.orEmpty()),
                            csvEscape(earn.loadNumber.orEmpty()),
                            csvEscape(earn.originState.orEmpty()),
                            csvEscape(earn.destinationState.orEmpty()),
                            earn.loadedMiles?.toString() ?: "",
                            dollarsStr(earn.amountCents),
                            String.format(Locale.US, "%.1f", earn.clampedDriverPercent),
                            dollarsStr(earn.driverTakeHomeCents),
                            csvEscape(earn.statusEnum.label),
                            csvEscape(earn.notes.orEmpty()),
                        ).joinToString(",")
                    )
                }
        }
    }

    private fun buildIftaCsv(data: FleetUiData): String {
        val tax = data.taxReportSummary
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val fuelEntries = data.periodExpenses
            .filter { it.categoryEnum == ExpenseCategory.FUEL }
            .sortedByDescending { it.expenseDateMillis }

        return buildString {
            appendLine("RIGLEDGER IFTA QUARTERLY FUEL REPORT")
            appendLine("Period,${csvEscape(data.periodSubtitle)}")
            appendLine("Total Gallons,${String.format(Locale.US, "%.2f", tax.iftaTotalGallons)}")
            appendLine("Total Fuel Spend USD,${dollarsStr(tax.iftaTotalFuelSpendCents)}")
            appendLine("Estimated Fleet MPG,${tax.iftaEstimatedMpg?.let { String.format(Locale.US, "%.2f", it) } ?: ""}")
            appendLine("Unassigned State Fill-Ups,${tax.iftaUnassignedStateFills}")
            appendLine()
            appendLine("STATE SUMMARY")
            appendLine("State,Fill-Ups,Gallons,Share %,Avg Price/Gal USD,Total Spend USD")
            tax.iftaStates.forEach { st ->
                appendLine(
                    listOf(
                        csvEscape(st.stateCode),
                        st.fillCount.toString(),
                        String.format(Locale.US, "%.2f", st.gallons),
                        String.format(Locale.US, "%.1f", st.shareOfGallonsPercent),
                        st.avgPricePerGallon?.let { String.format(Locale.US, "%.3f", it) } ?: "",
                        dollarsStr(st.spendCents),
                    ).joinToString(",")
                )
            }
            appendLine()
            appendLine("FUEL RECEIPT LOG")
            appendLine("Date,Truck,State,Vendor,Gallons,Price/Gal USD,Total USD,Odometer,Receipt Attached")
            fuelEntries.forEach { exp ->
                appendLine(
                    listOf(
                        dateFmt.format(Date(exp.expenseDateMillis)),
                        csvEscape(exp.truckName),
                        csvEscape(exp.stateCode ?: "MISSING"),
                        csvEscape(exp.vendor ?: exp.title),
                        exp.gallons?.let { String.format(Locale.US, "%.2f", it) } ?: "",
                        exp.pricePerGallon?.let { String.format(Locale.US, "%.3f", it) } ?: "",
                        dollarsStr(exp.amountCents),
                        exp.odometerMiles?.toString() ?: "",
                        if (exp.hasReceiptPhoto) "Yes" else "No",
                    ).joinToString(",")
                )
            }
        }
    }

    private fun writePdfReport(
        outFile: File,
        data: FleetUiData,
        federalTaxRatePercent: Int,
    ) {
        val tax = data.taxReportSummary
        val federalReserveCents = (tax.estimatedTaxableIncomeCents.toDouble() * (federalTaxRatePercent / 100.0)).roundToLong()
        val totalTaxReserveCents = tax.estimatedSelfEmploymentTaxCents + federalReserveCents

        val pageWidth = 612
        val pageHeight = 792
        val margin = 40f
        val contentRight = pageWidth - margin

        val document = PdfDocument()
        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var y = 48f

        val headerBgPaint = Paint().apply { color = Color.rgb(27, 35, 45) }
        val accentPaint = Paint().apply { color = Color.rgb(217, 107, 15) }
        val dividerPaint = Paint().apply {
            color = Color.rgb(215, 220, 226)
            strokeWidth = 1f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(213, 223, 234)
            textSize = 10.5f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(217, 107, 15)
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(27, 35, 45)
            textSize = 10.5f
        }
        val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(27, 35, 45)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(95, 108, 123)
            textSize = 9.5f
        }
        val rightPaint = Paint(bodyPaint).apply { textAlign = Paint.Align.RIGHT }
        val rightBoldPaint = Paint(bodyBoldPaint).apply { textAlign = Paint.Align.RIGHT }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > pageHeight - 44f) {
                canvas.drawText("Truck Ledger · Page $pageNumber", margin, pageHeight - 22f, mutedPaint)
                document.finishPage(page)
                pageNumber++
                page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = 48f
            }
        }

        fun drawKeyValueRow(label: String, value: String, bold: Boolean = false) {
            ensureSpace(18f)
            canvas.drawText(label, margin, y, if (bold) bodyBoldPaint else bodyPaint)
            canvas.drawText(value, contentRight, y, if (bold) rightBoldPaint else rightPaint)
            y += 17f
        }

        fun drawSectionHeader(title: String) {
            ensureSpace(32f)
            y += 8f
            canvas.drawText(title, margin, y, sectionPaint)
            y += 6f
            canvas.drawLine(margin, y, contentRight, y, dividerPaint)
            y += 16f
        }

        // Top Asphalt Banner
        canvas.drawRoundRect(margin, y - 16f, contentRight, y + 48f, 10f, 10f, headerBgPaint)
        canvas.drawRect(margin, y + 44f, contentRight, y + 48f, accentPaint)
        canvas.drawText("Truck Ledger — Tax, P&L & IFTA Report", margin + 16f, y + 10f, titlePaint)
        val truckScope = data.selectedTruckId?.let { id ->
            data.trucks.firstOrNull { it.id == id }?.name
        } ?: "All Fleet"
        val dateStamp = SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date())
        canvas.drawText(
            "Period: ${data.periodSubtitle}   |   Truck: $truckScope   |   Generated $dateStamp",
            margin + 16f,
            y + 30f,
            headerSubPaint,
        )
        y += 70f

        // Section 1: Profit & Loss
        drawSectionHeader("1. OWNER-OPERATOR PROFIT & LOSS")
        drawKeyValueRow("Gross Load Revenue (${data.periodEarnings.size} settlements)", formatCurrency(tax.grossRevenueCents))
        if (tax.carrierDeductionsCents > 0L) {
            drawKeyValueRow("Carrier / Broker Share", "-${formatCurrency(tax.carrierDeductionsCents)}")
        }
        drawKeyValueRow("Owner-Operator Take-Home", formatCurrency(tax.driverTakeHomeCents), bold = true)
        drawKeyValueRow("Total Business Expenses (${data.periodExpenses.size} entries)", "-${formatCurrency(tax.totalExpensesCents)}")
        drawKeyValueRow("Net Operating Profit", formatSignedCurrency(tax.netOperatingProfitCents), bold = true)
        data.profitMarginPercent?.let {
            drawKeyValueRow("Net Profit Margin", String.format(Locale.US, "%.1f%%", it))
        }
        if (data.activeFleetTrackedMiles > 0L) {
            drawKeyValueRow("Tracked Miles", "${formatNumber(data.activeFleetTrackedMiles)} mi")
        }

        // Section 2: Tax Reserve & Schedule C
        drawSectionHeader("2. IRS SCHEDULE C & ESTIMATED TAX RESERVE")
        drawKeyValueRow("Tax-Deductible Expenses (${tax.deductibleExpenseCount} entries)", formatCurrency(tax.taxDeductibleExpensesCents))
        drawKeyValueRow("Non-Deductible Expenses", formatCurrency(tax.nonDeductibleExpensesCents))
        drawKeyValueRow("Receipt Photo Audit Coverage", "${tax.receiptCoverageCount} of ${tax.deductibleExpenseCount} deductible entries")
        drawKeyValueRow("Estimated Taxable Net Income", formatCurrency(tax.estimatedTaxableIncomeCents), bold = true)
        drawKeyValueRow("Est. Self-Employment Tax (15.3% on 92.35%)", formatCurrency(tax.estimatedSelfEmploymentTaxCents))
        drawKeyValueRow("Est. Federal Income Tax Reserve ($federalTaxRatePercent%)", formatCurrency(federalReserveCents))
        drawKeyValueRow("Recommended Total Tax Set-Aside", formatCurrency(totalTaxReserveCents), bold = true)

        if (tax.scheduleCLines.isNotEmpty()) {
            y += 6f
            ensureSpace(22f)
            canvas.drawText("Schedule C Line Breakdown", margin, y, bodyBoldPaint)
            canvas.drawText("Deductible", contentRight, y, rightBoldPaint)
            y += 16f
            tax.scheduleCLines.forEach { line ->
                drawKeyValueRow("${line.lineLabel} (${line.entryCount})", formatCurrency(line.deductibleCents))
            }
        }

        // Section 3: IFTA State Summary
        drawSectionHeader("3. IFTA FUEL SUMMARY BY STATE")
        drawKeyValueRow("Total Diesel Gallons", String.format(Locale.US, "%.2f gal", tax.iftaTotalGallons))
        drawKeyValueRow("Total Fuel Spend", formatCurrency(tax.iftaTotalFuelSpendCents))
        tax.iftaEstimatedMpg?.let {
            drawKeyValueRow("Estimated Fleet MPG", String.format(Locale.US, "%.2f mpg", it))
        }
        if (tax.iftaUnassignedStateFills > 0) {
            drawKeyValueRow("Fill-Ups Missing State Code", "${tax.iftaUnassignedStateFills} fill-up(s)")
        }
        if (tax.iftaStates.isNotEmpty()) {
            y += 6f
            ensureSpace(22f)
            canvas.drawText("State  |  Fills  |  Gallons  |  Avg $/Gal", margin, y, bodyBoldPaint)
            canvas.drawText("Total Spend", contentRight, y, rightBoldPaint)
            y += 16f
            tax.iftaStates.forEach { st ->
                val ppgStr = st.avgPricePerGallon?.let { String.format(Locale.US, "$%.2f/gal", it) } ?: "—"
                val left = String.format(
                    Locale.US,
                    "%s   |   %d fills   |   %.1f gal (%.0f%%)   |   %s",
                    st.stateCode,
                    st.fillCount,
                    st.gallons,
                    st.shareOfGallonsPercent,
                    ppgStr,
                )
                drawKeyValueRow(left, formatCurrency(st.spendCents))
            }
        }

        // Section 4: Recent Itemized Expenses (top 40 for clean PDF packet)
        if (data.periodExpenses.isNotEmpty()) {
            drawSectionHeader("4. ITEMIZED EXPENSES (${data.periodExpenses.size} TOTAL)")
            val sortedExp = data.periodExpenses.sortedByDescending { it.expenseDateMillis }
            sortedExp.take(40).forEach { exp ->
                val lineText = buildString {
                    append(formatDateChip(exp.expenseDateMillis))
                    append(" · ")
                    append(exp.categoryEnum.shortLabel)
                    append(" · ")
                    append(exp.title.take(34))
                    exp.stateCode?.takeIf { it.isNotBlank() }?.let { append(" [$it]") }
                }
                drawKeyValueRow(lineText, formatCurrency(exp.amountCents))
            }
            if (sortedExp.size > 40) {
                ensureSpace(18f)
                canvas.drawText(
                    "+ ${sortedExp.size - 40} additional expenses included in the full CSV export.",
                    margin,
                    y,
                    mutedPaint,
                )
                y += 16f
            }
        }

        ensureSpace(28f)
        y += 8f
        canvas.drawText(
            "Note: Figures are compiled from logged Truck Ledger entries for CPA & IFTA preparation, not formal tax advice.",
            margin,
            y,
            mutedPaint,
        )
        canvas.drawText("Truck Ledger · Page $pageNumber", margin, pageHeight - 22f, mutedPaint)

        document.finishPage(page)
        FileOutputStream(outFile).use { fos ->
            document.writeTo(fos)
        }
        document.close()
    }

    private fun cleanupOldReports(dir: File) {
        val cutoff = System.currentTimeMillis() - 24L * 60L * 60L * 1000L
        dir.listFiles()?.forEach { file ->
            if (file.lastModified() < cutoff) {
                file.delete()
            }
        }
    }

    private fun dollarsStr(cents: Long): String = String.format(Locale.US, "%.2f", cents / 100.0)

    private fun csvEscape(raw: String): String {
        val clean = raw.replace("\r", " ").replace("\n", " ")
        return if (clean.contains(",") || clean.contains("\"")) {
            "\"${clean.replace("\"", "\"\"")}\""
        } else {
            clean
        }
    }
}
