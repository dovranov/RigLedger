package com.example.data

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class IftaWorksheetExportFormat {
    PDF,
    CSV,
}

object IftaCalculatorExporter {

    suspend fun exportAndShare(
        context: Context,
        summary: IftaCalculationSummary,
        periodLabel: String,
        truckLabel: String,
        carrierName: String,
        format: IftaWorksheetExportFormat,
    ): Result<String> = runCatching {
        val file = withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "reports").apply { mkdirs() }
            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            val slug = periodLabel
                .lowercase(Locale.US)
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .ifBlank { "quarter" }

            when (format) {
                IftaWorksheetExportFormat.PDF -> {
                    val out = File(dir, "TruckLedger_IFTA_Worksheet_${slug}_$stamp.pdf")
                    writePdfWorksheet(out, summary, periodLabel, truckLabel, carrierName)
                    out
                }
                IftaWorksheetExportFormat.CSV -> {
                    val out = File(dir, "TruckLedger_IFTA_Worksheet_${slug}_$stamp.csv")
                    out.writeText(buildCsvWorksheet(summary, periodLabel, truckLabel, carrierName))
                    out
                }
            }
        }

        val mime = when (format) {
            IftaWorksheetExportFormat.PDF -> "application/pdf"
            IftaWorksheetExportFormat.CSV -> "text/csv"
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )

        val subject = "Truck Ledger IFTA Mileage & Fuel Tax Worksheet — $periodLabel"
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, buildPlainTextSummary(summary, periodLabel, truckLabel))
            clipData = ClipData.newRawUri(null, uri)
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
        summary: IftaCalculationSummary,
        periodLabel: String,
        truckLabel: String,
    ): String = buildString {
        appendLine("TRUCK LEDGER — IFTA STATE MILEAGE & FUEL TAX WORKSHEET")
        appendLine("Period: $periodLabel | Unit: $truckLabel")
        appendLine("--------------------------------------------------------")
        appendLine(
            String.format(
                Locale.US,
                "Total Miles: %,.1f mi | Tax-Paid Fuel: %,.2f gal | Fleet MPG: %.2f%s",
                summary.totalMiles,
                summary.totalTaxPaidGallons,
                summary.effectiveMpgUsed,
                if (summary.isManualMpgOverride) " (manual)" else "",
            )
        )
        appendLine("Total Tax Owed (Positive States): ${formatCurrency(summary.totalTaxOwedCents)}")
        appendLine("Total Tax Credits (Over-Purchased): -${formatCurrency(summary.totalTaxCreditsCents)}")
        val netLabel = if (summary.isNetRefundCredit) "NET IFTA CREDIT / REFUND" else "NET IFTA TAX DUE"
        appendLine("$netLabel: ${formatSignedCurrency(summary.netTaxBalanceCents)}")
        appendLine()
        appendLine("STATE BREAKDOWN:")
        summary.lines.forEach { line ->
            val e = line.entry
            appendLine(
                String.format(
                    Locale.US,
                    "  %s (%s): %,.0f mi | Consumed %.1f gal | Bought %.1f gal | Net %+.1f gal @ $%.4f = %s",
                    e.normalizedCode,
                    e.stateName,
                    e.taxableMiles,
                    line.taxableGallonsConsumed,
                    e.taxPaidGallons,
                    line.netTaxableGallons,
                    e.taxRatePerGallon,
                    formatSignedCurrency(line.netTaxDueCents),
                )
            )
        }
        appendLine()
        appendLine("Note: Verify quarterly jurisdiction rates on IFTA, Inc. before filing.")
    }

    fun buildCsvWorksheet(
        summary: IftaCalculationSummary,
        periodLabel: String,
        truckLabel: String,
        carrierName: String,
    ): String = buildString {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        appendLine("TRUCK LEDGER IFTA STATE MILEAGE AND FUEL TAX WORKSHEET")
        if (carrierName.isNotBlank()) {
            appendLine("Carrier,${csvEscape(carrierName)}")
        }
        appendLine("Period,${csvEscape(periodLabel)}")
        appendLine("Unit,${csvEscape(truckLabel)}")
        appendLine("Generated,${csvEscape(dateFmt.format(Date()))}")
        appendLine(
            String.format(
                Locale.US,
                "Fleet MPG Used,%.2f",
                summary.effectiveMpgUsed,
            )
        )
        appendLine()
        appendLine("State Code,Jurisdiction,Taxable Miles,Consumed Gallons,Tax-Paid Gallons,Net Taxable Gallons,Diesel Tax Rate ($/gal),Net Tax Due / Credit (USD)")
        summary.lines.forEach { line ->
            val e = line.entry
            appendLine(
                String.format(
                    Locale.US,
                    "%s,%s,%.1f,%.2f,%.2f,%.2f,%.4f,%.2f",
                    e.normalizedCode,
                    csvEscape(e.stateName),
                    e.taxableMiles,
                    line.taxableGallonsConsumed,
                    e.taxPaidGallons,
                    line.netTaxableGallons,
                    e.taxRatePerGallon,
                    line.netTaxDueCents / 100.0,
                )
            )
        }
        appendLine()
        appendLine(
            String.format(
                Locale.US,
                "TOTAL,,%.1f,%.2f,%.2f,%.2f,,%.2f",
                summary.totalMiles,
                summary.totalTaxableGallonsConsumed,
                summary.totalTaxPaidGallons,
                summary.totalTaxableGallonsConsumed - summary.totalTaxPaidGallons,
                summary.netTaxBalanceCents / 100.0,
            )
        )
    }

    private fun writePdfWorksheet(
        outFile: File,
        summary: IftaCalculationSummary,
        periodLabel: String,
        truckLabel: String,
        carrierName: String,
    ) {
        val document = PdfDocument()
        val pageWidth = 612
        val pageHeight = 792
        val margin = 36f
        val contentWidth = pageWidth - margin * 2f

        val headerBgPaint = Paint().apply { color = Color.rgb(19, 25, 34) }
        val accentPaint = Paint().apply { color = Color.rgb(217, 119, 6) }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 17f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.rgb(203, 213, 225)
            textSize = 10f
            isAntiAlias = true
        }
        val sectionPaint = Paint().apply {
            color = Color.rgb(19, 25, 34)
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 9.5f
            isAntiAlias = true
        }
        val bodyBoldPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val creditPaint = Paint().apply {
            color = Color.rgb(5, 150, 105)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val owedPaint = Paint().apply {
            color = Color.rgb(185, 28, 28)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val mutedPaint = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 8.5f
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            strokeWidth = 1f
        }
        val zebraPaint = Paint().apply { color = Color.rgb(248, 250, 252) }

        var pageNum = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas

        // Header banner
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 88f, headerBgPaint)
        canvas.drawRect(0f, 84f, pageWidth.toFloat(), 88f, accentPaint)
        canvas.drawText("TRUCK LEDGER — IFTA FUEL TAX WORKSHEET", margin, 36f, titlePaint)
        val carrierLine = listOfNotNull(
            carrierName.takeIf { it.isNotBlank() },
            "Period: $periodLabel",
            "Unit: $truckLabel",
        ).joinToString("  •  ")
        canvas.drawText(carrierLine, margin, 56f, subtitlePaint)
        val dateStamp = SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date())
        canvas.drawText("Generated $dateStamp  •  Estimate for IFTA quarterly filing prep", margin, 72f, subtitlePaint)

        var y = 112f

        // Summary KPI strip
        canvas.drawText("QUARTERLY SUMMARY", margin, y, sectionPaint)
        y += 16f
        val netLabel = if (summary.isNetRefundCredit) "Net Credit / Refund" else "Net IFTA Tax Due"
        val summaryRows = listOf(
            "Total Taxable Miles" to String.format(Locale.US, "%,.1f mi", summary.totalMiles),
            "Tax-Paid Diesel Purchased" to String.format(Locale.US, "%,.2f gal", summary.totalTaxPaidGallons),
            "Fleet Average MPG" to String.format(
                Locale.US,
                "%.2f mpg%s",
                summary.effectiveMpgUsed,
                if (summary.isManualMpgOverride) " (manual override)" else "",
            ),
            "Total Tax Owed (Positive States)" to formatCurrency(summary.totalTaxOwedCents),
            "Total Tax Credits (Over-Purchased)" to "-${formatCurrency(summary.totalTaxCreditsCents)}",
            netLabel to formatSignedCurrency(summary.netTaxBalanceCents),
        )
        summaryRows.forEachIndexed { idx, (label, value) ->
            val isLast = idx == summaryRows.lastIndex
            canvas.drawText(label, margin, y, if (isLast) bodyBoldPaint else bodyPaint)
            val valPaint = when {
                isLast && summary.isNetRefundCredit -> creditPaint
                isLast && summary.netTaxBalanceCents > 0L -> owedPaint
                isLast -> bodyBoldPaint
                else -> bodyBoldPaint
            }
            val vw = valPaint.measureText(value)
            canvas.drawText(value, margin + contentWidth - vw, y, valPaint)
            y += 16f
        }

        y += 8f
        canvas.drawLine(margin, y, margin + contentWidth, y, linePaint)
        y += 20f

        // State table header
        fun drawTableHeader() {
            canvas.drawText("STATE-BY-STATE BREAKDOWN", margin, y, sectionPaint)
            y += 16f
            canvas.drawText("State", margin, y, bodyBoldPaint)
            canvas.drawText("Miles", margin + 122f, y, bodyBoldPaint)
            canvas.drawText("Consumed", margin + 195f, y, bodyBoldPaint)
            canvas.drawText("Purchased", margin + 275f, y, bodyBoldPaint)
            canvas.drawText("Net Gal", margin + 355f, y, bodyBoldPaint)
            canvas.drawText("Rate", margin + 425f, y, bodyBoldPaint)
            canvas.drawText("Tax / Credit", margin + 485f, y, bodyBoldPaint)
            y += 6f
            canvas.drawLine(margin, y, margin + contentWidth, y, linePaint)
            y += 14f
        }

        drawTableHeader()

        summary.lines.forEachIndexed { index, line ->
            if (y > pageHeight - 64f) {
                document.finishPage(page)
                pageNum++
                page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = 48f
                drawTableHeader()
            }

            if (index % 2 == 1) {
                canvas.drawRect(margin - 4f, y - 11f, margin + contentWidth + 4f, y + 5f, zebraPaint)
            }

            val e = line.entry
            val stateText = "${e.normalizedCode} · ${e.stateName.take(14)}"
            canvas.drawText(stateText, margin, y, bodyBoldPaint)
            canvas.drawText(String.format(Locale.US, "%,.0f", e.taxableMiles), margin + 122f, y, bodyPaint)
            canvas.drawText(String.format(Locale.US, "%.1f", line.taxableGallonsConsumed), margin + 195f, y, bodyPaint)
            canvas.drawText(String.format(Locale.US, "%.1f", e.taxPaidGallons), margin + 275f, y, bodyPaint)
            canvas.drawText(String.format(Locale.US, "%+.1f", line.netTaxableGallons), margin + 355f, y, bodyPaint)
            canvas.drawText(String.format(Locale.US, "$%.3f", e.taxRatePerGallon), margin + 425f, y, bodyPaint)

            val amountText = formatSignedCurrency(line.netTaxDueCents)
            val amtPaint = when {
                line.isCredit -> creditPaint
                line.isOwed -> owedPaint
                else -> bodyPaint
            }
            canvas.drawText(amountText, margin + 485f, y, amtPaint)
            y += 18f
        }

        y += 8f
        canvas.drawLine(margin, y, margin + contentWidth, y, linePaint)
        y += 18f
        canvas.drawText(
            "Disclaimer: Built-in jurisdiction diesel rates are reference values. Verify official quarterly rates on IFTA, Inc. before filing.",
            margin,
            y,
            mutedPaint,
        )

        document.finishPage(page)
        FileOutputStream(outFile).use { fos -> document.writeTo(fos) }
        document.close()
    }

    private fun csvEscape(value: String): String {
        val cleaned = value.replace("\r", " ").replace("\n", " ")
        return if (cleaned.contains(",") || cleaned.contains("\"")) {
            "\"${cleaned.replace("\"", "\"\"")}\""
        } else {
            cleaned
        }
    }
}
