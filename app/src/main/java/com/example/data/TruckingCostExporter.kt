package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

/**
 * Exports a clean, carrier-ready Trucking Cost-Per-Mile (CPM) & Operating Budget PDF
 * via Android's built-in PdfDocument + FileProvider (zero storage permissions).
 */
object TruckingCostExporter {

    private const val PAGE_WIDTH = 612
    private const val PAGE_HEIGHT = 792
    private const val MARGIN = 40f

    fun buildTextSummary(result: TruckingCostResult, carrierName: String = "Truck Ledger Fleet"): String {
        val p = result.profile
        return buildString {
            appendLine("$carrierName — Trucking Cost Per Mile (CPM) Sheet")
            appendLine("Utilization: ${formatNumber(result.monthlyMiles.roundToLong())} mi/mo (${p.deadheadPercent.toInt()}% deadhead · ${formatNumber(result.loadedMilesPerMonth.roundToLong())} loaded mi)")
            appendLine("All-In Operating CPM: ${fmtRpm(result.allInOperatingCpm)}/mi")
            appendLine("  • Fixed Overhead: ${fmtRpm(result.fixedCpm)}/mi (${formatCurrency((result.totalFixedMonthlyDollars * 100).roundToLong())}/mo)")
            appendLine("  • Diesel Fuel (${String.format(Locale.US, "%.1f", p.truckMpg)} MPG @ ${fmtRpm(p.fuelPricePerGallon)}): ${fmtRpm(result.fuelCpm)}/mi")
            appendLine("  • Maint & Tires: ${fmtRpm(result.maintAndTiresCpm)}/mi")
            appendLine("  • DEF, Tolls & Other: ${fmtRpm(result.otherVariableCpm)}/mi")
            if (result.driverPayCpm > 0.0) {
                appendLine("  • Driver Wages: ${fmtRpm(result.driverPayCpm)}/mi")
            }
            appendLine("Loaded Break-Even Floor: ${fmtRpm(result.minimumGrossFloorRpm)}/loaded mi")
            appendLine("Target Gross Rate (+${fmtRpm(p.targetNetProfitCpm)}/mi profit): ${fmtRpm(result.targetGrossRpm)}/loaded mi")
            appendLine("Projected Monthly Net (at ${fmtRpm(p.expectedGrossRpm)}/loaded mi): ${formatSignedCurrency((result.monthlyNetProfitDollars * 100).roundToLong())} pre-tax · ${formatSignedCurrency((result.monthlyAfterTaxDollars * 100).roundToLong())} after tax")
        }
    }

    fun exportAndShareCostSheetPdf(
        context: Context,
        result: TruckingCostResult,
        carrierProfile: CarrierInvoiceProfile,
    ): Result<String> {
        return runCatching {
            val today = SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date())
            val pdf = PdfDocument()
            try {
                val page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create())
                val canvas = page.canvas

                val bgDark = Paint().apply { color = Color.parseColor("#111720") }
                val accentAmber = Paint().apply { color = Color.parseColor("#F59E0B") }
                val cardBg = Paint().apply { color = Color.parseColor("#F4F6F9") }
                val borderPaint = Paint().apply {
                    color = Color.parseColor("#D8DFE8")
                    style = Paint.Style.STROKE
                    strokeWidth = 1f
                }
                val dividerPaint = Paint().apply {
                    color = Color.parseColor("#E2E8F0")
                    strokeWidth = 1f
                }

                val whiteBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 17f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val whiteSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#CBD5E1")
                    textSize = 9.5f
                }
                val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#111720")
                    textSize = 11f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#64748B")
                    textSize = 8.5f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#1E293B")
                    textSize = 9.5f
                }
                val monoBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#0F172A")
                    textSize = 10f
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                }
                val kpiBig = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#0F172A")
                    textSize = 16f
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                }

                // Header Banner
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 96f, bgDark)
                canvas.drawRect(0f, 92f, PAGE_WIDTH.toFloat(), 96f, accentAmber)
                canvas.drawText(carrierProfile.displayCompanyName.take(36), MARGIN, 36f, whiteBold)
                canvas.drawText("Trucking Cost-Per-Mile (CPM) & Operating Budget", MARGIN, 56f, whiteSub)
                canvas.drawText(
                    "Generated $today  •  ${formatNumber(result.monthlyMiles.roundToLong())} mi/mo  •  ${result.profile.deadheadPercent.toInt()}% Deadhead",
                    MARGIN,
                    74f,
                    whiteSub,
                )

                // 3 KPI Summary Cards
                var y = 116f
                val cardW = (PAGE_WIDTH - MARGIN * 2 - 20f) / 3f
                val kpis = listOf(
                    Triple("ALL-IN OPERATING CPM", "${fmtRpm(result.allInOperatingCpm)}/mi", "Total cost per mile"),
                    Triple("LOADED BREAK-EVEN", "${fmtRpm(result.minimumGrossFloorRpm)}/mi", "Incl. deadhead & fees"),
                    Triple("TARGET GROSS RATE", "${fmtRpm(result.targetGrossRpm)}/mi", "+${fmtRpm(result.profile.targetNetProfitCpm)}/mi net target"),
                )
                kpis.forEachIndexed { idx, (lbl, value, sub) ->
                    val left = MARGIN + idx * (cardW + 10f)
                    val rect = RectF(left, y, left + cardW, y + 66f)
                    canvas.drawRoundRect(rect, 8f, 8f, cardBg)
                    canvas.drawRoundRect(rect, 8f, 8f, borderPaint)
                    canvas.drawText(lbl, left + 10f, y + 18f, labelPaint)
                    canvas.drawText(value, left + 10f, y + 40f, kpiBig)
                    canvas.drawText(sub, left + 10f, y + 56f, labelPaint)
                }

                // Itemized Cost Breakdown Table
                y = 204f
                canvas.drawText("ITEMIZED COST-PER-MILE BREAKDOWN", MARGIN, y, sectionPaint)
                y += 12f

                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 22f, bgDark)
                val th = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 8.5f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                canvas.drawText("COST LINE ITEM", MARGIN + 8f, y + 14f, th)
                canvas.drawText("GROUP", MARGIN + 240f, y + 14f, th)
                canvas.drawText("SHARE", MARGIN + 320f, y + 14f, th)
                canvas.drawText("MONTHLY", MARGIN + 390f, y + 14f, th)
                th.textAlign = Paint.Align.RIGHT
                canvas.drawText("COST / MI", PAGE_WIDTH - MARGIN - 8f, y + 14f, th)
                th.textAlign = Paint.Align.LEFT
                y += 26f

                result.costLines.take(12).forEach { line ->
                    canvas.drawText(line.label.take(32), MARGIN + 8f, y + 11f, bodyPaint)
                    canvas.drawText(line.categoryGroup, MARGIN + 240f, y + 11f, labelPaint)
                    canvas.drawText(String.format(Locale.US, "%.1f%%", line.shareFraction * 100f), MARGIN + 320f, y + 11f, bodyPaint)
                    canvas.drawText(formatCurrency((line.monthlyDollars * 100).roundToLong()), MARGIN + 390f, y + 11f, bodyPaint)
                    monoBold.textAlign = Paint.Align.RIGHT
                    canvas.drawText(fmtRpm(line.costPerMile), PAGE_WIDTH - MARGIN - 8f, y + 11f, monoBold)
                    monoBold.textAlign = Paint.Align.LEFT
                    canvas.drawLine(MARGIN, y + 18f, PAGE_WIDTH - MARGIN, y + 18f, dividerPaint)
                    y += 22f
                }

                // Total Row
                canvas.drawText("TOTAL OPERATING COST", MARGIN + 8f, y + 12f, sectionPaint)
                canvas.drawText(formatCurrency((result.monthlyTotalOperatingCostDollars * 100).roundToLong()), MARGIN + 390f, y + 12f, monoBold)
                monoBold.textAlign = Paint.Align.RIGHT
                canvas.drawText(fmtRpm(result.allInOperatingCpm), PAGE_WIDTH - MARGIN - 8f, y + 12f, monoBold)
                monoBold.textAlign = Paint.Align.LEFT

                // Multi-Period P&L Projections Table
                y += 34f
                canvas.drawText(
                    "PROFITABILITY PROJECTIONS (AT ${fmtRpm(result.profile.expectedGrossRpm)}/LOADED MI)",
                    MARGIN,
                    y,
                    sectionPaint,
                )
                y += 12f

                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 22f, bgDark)
                canvas.drawText("PERIOD", MARGIN + 8f, y + 14f, th)
                canvas.drawText("GROSS REV", MARGIN + 115f, y + 14f, th)
                canvas.drawText("OP COST", MARGIN + 225f, y + 14f, th)
                canvas.drawText("NET PROFIT", MARGIN + 335f, y + 14f, th)
                th.textAlign = Paint.Align.RIGHT
                canvas.drawText("AFTER TAX", PAGE_WIDTH - MARGIN - 8f, y + 14f, th)
                th.textAlign = Paint.Align.LEFT
                y += 26f

                result.projections.forEach { row ->
                    val isMile = row.label == "Per Mile"
                    fun fmtVal(v: Double): String = if (isMile) fmtRpm(v) else formatCurrency((v * 100).roundToLong())
                    fun fmtSigned(v: Double): String = if (isMile) {
                        val sign = if (v >= 0.0) "+" else "-"
                        "$sign${fmtRpm(kotlin.math.abs(v))}"
                    } else {
                        formatSignedCurrency((v * 100).roundToLong())
                    }

                    canvas.drawText(row.label, MARGIN + 8f, y + 11f, bodyPaint)
                    canvas.drawText(fmtVal(row.grossRevenueDollars), MARGIN + 115f, y + 11f, bodyPaint)
                    canvas.drawText(fmtVal(row.totalOperatingCostDollars), MARGIN + 225f, y + 11f, bodyPaint)
                    canvas.drawText(fmtSigned(row.netProfitBeforeTaxDollars), MARGIN + 335f, y + 11f, monoBold)
                    monoBold.textAlign = Paint.Align.RIGHT
                    canvas.drawText(fmtSigned(row.afterTaxTakeHomeDollars), PAGE_WIDTH - MARGIN - 8f, y + 11f, monoBold)
                    monoBold.textAlign = Paint.Align.LEFT
                    canvas.drawLine(MARGIN, y + 18f, PAGE_WIDTH - MARGIN, y + 18f, dividerPaint)
                    y += 22f
                }

                // Footer
                canvas.drawLine(MARGIN, PAGE_HEIGHT - 42f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 42f, dividerPaint)
                canvas.drawText(
                    "Prepared with Truck Ledger Cost Calculator · Est. Tax ${result.profile.estimatedTaxPercent.toInt()}% · ${String.format(Locale.US, "%.1f", result.profile.truckMpg)} MPG @ ${fmtRpm(result.profile.fuelPricePerGallon)}/gal",
                    MARGIN,
                    PAGE_HEIGHT - 24f,
                    labelPaint,
                )

                pdf.finishPage(page)

                val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                val fileName = "Trucking_Cost_Sheet_$stamp.pdf"
                val dir = File(context.cacheDir, "reports").apply { mkdirs() }
                val file = File(dir, fileName)
                FileOutputStream(file).use { out -> pdf.writeTo(out) }
                file
            } finally {
                pdf.close()
            }
        }.mapCatching { file ->
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Trucking Cost-Per-Mile Sheet — ${carrierProfile.displayCompanyName}")
                clipData = android.content.ClipData.newRawUri(null, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share Trucking Cost Sheet PDF").apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (context !is android.app.Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(chooser)
            file.name
        }
    }

    private fun fmtRpm(value: Double): String = String.format(Locale.US, "$%.2f", value)
}
