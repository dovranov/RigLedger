package com.example.data

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates a professional, carrier-ready Weekly Driver Settlement & Pay Stub PDF
 * via Android's built-in PdfDocument + FileProvider (zero storage permissions).
 */
object DriverSettlementExporter {

    private const val PAGE_WIDTH = 612
    private const val PAGE_HEIGHT = 792
    private const val MARGIN = 40f

    fun buildPlainTextSummary(
        settlement: DriverSettlement,
        carrierProfile: CarrierInvoiceProfile,
    ): String {
        val payDesc = when (settlement.payStructureEnum) {
            DriverPayStructure.PERCENT_OF_GROSS ->
                "${formatPercent(settlement.driverPercent)} of ${formatCurrency(settlement.grossRevenueCents)} gross"
            DriverPayStructure.CENTS_PER_MILE ->
                "${formatNumber(settlement.loadedMiles)} mi × ${formatCurrency(settlement.ratePerMileCents)}/mi"
            DriverPayStructure.FLAT_WEEKLY ->
                "Flat weekly base (${formatCurrency(settlement.flatPayCents)})"
        }
        return buildString {
            appendLine("${carrierProfile.displayCompanyName} — DRIVER SETTLEMENT & PAY STUB")
            appendLine("Settlement #: ${settlement.settlementNumber} · Status: ${settlement.statusEnum.label}")
            appendLine("Driver: ${settlement.driverName} · Truck: ${settlement.truckName}")
            appendLine("Pay Period: ${settlement.periodRangeLabel}")
            appendLine("------------------------------------------------")
            appendLine("EARNINGS")
            appendLine("  Base Pay ($payDesc): ${formatCurrency(settlement.basePayCents)}")
            if (settlement.bonusAccessorialCents > 0L) {
                appendLine("  Bonuses / Detention / Stops: ${formatCurrency(settlement.bonusAccessorialCents)}")
            }
            if (settlement.reimbursementCents > 0L) {
                appendLine("  Reimbursements (Lumper/Scales/Tolls): ${formatCurrency(settlement.reimbursementCents)}")
            }
            appendLine("  Gross Pay Total: ${formatCurrency(settlement.grossPayBeforeDeductionsCents)}")
            appendLine("DEDUCTIONS")
            if (settlement.fuelAdvanceCents > 0L) {
                appendLine("  Fuel / Cash Advances: -${formatCurrency(settlement.fuelAdvanceCents)}")
            }
            if (settlement.escrowDeductionCents > 0L) {
                appendLine("  Maintenance / Escrow Reserve: -${formatCurrency(settlement.escrowDeductionCents)}")
            }
            if (settlement.insuranceDeductionCents > 0L) {
                appendLine("  Insurance (Occ/Acc / Bobtail): -${formatCurrency(settlement.insuranceDeductionCents)}")
            }
            if (settlement.otherDeductionCents > 0L) {
                val note = settlement.otherDeductionNote?.let { " ($it)" }.orEmpty()
                appendLine("  Other Deductions$note: -${formatCurrency(settlement.otherDeductionCents)}")
            }
            appendLine("  Total Deductions: -${formatCurrency(settlement.totalDeductionsCents)}")
            appendLine("------------------------------------------------")
            appendLine("NET SETTLEMENT PAYOUT: ${formatCurrency(settlement.netPayCents)} via ${settlement.paymentMethodEnum.label}")
            settlement.effectiveNetPerMile?.let {
                appendLine(String.format(Locale.US, "Effective Net Rate: $%.2f / mi (%s mi)", it, formatNumber(settlement.loadedMiles)))
            }
            if (!settlement.notes.isNullOrBlank()) {
                appendLine("Notes: ${settlement.notes}")
            }
        }
    }

    suspend fun exportAndSharePayStubPdf(
        context: Context,
        settlement: DriverSettlement,
        carrierProfile: CarrierInvoiceProfile,
    ): Result<String> {
        val fileResult = withContext(Dispatchers.IO) {
            runCatching {
                val pdf = PdfDocument()
                try {
                    val page = pdf.startPage(
                        PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
                    )
                    val canvas = page.canvas

                    val darkHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#111923")
                    }
                    val accentBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#D97706")
                    }
                    val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#F8FAFC")
                    }
                    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#CBD5E1")
                        style = Paint.Style.STROKE
                        strokeWidth = 1f
                    }
                    val heroNetBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (settlement.netPayCents >= 0L) {
                            Color.parseColor("#ECFDF5")
                        } else {
                            Color.parseColor("#FEF2F2")
                        }
                    }
                    val heroNetBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (settlement.netPayCents >= 0L) {
                            Color.parseColor("#10B981")
                        } else {
                            Color.parseColor("#EF4444")
                        }
                        style = Paint.Style.STROKE
                        strokeWidth = 1.5f
                    }
                    val whiteTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.WHITE
                        textSize = 18f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    val whiteSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#CBD5E1")
                        textSize = 10f
                    }
                    val amberBadgeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#FBBF24")
                        textSize = 10f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    val sectionHeader = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#0F172A")
                        textSize = 11.5f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    val bodyText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#1E293B")
                        textSize = 10.5f
                    }
                    val bodyBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#0F172A")
                        textSize = 10.5f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    val mutedText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#64748B")
                        textSize = 9.5f
                    }
                    val amountRight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#0F172A")
                        textSize = 10.5f
                        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                        textAlign = Paint.Align.RIGHT
                    }
                    val deductionRight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#B91C1C")
                        textSize = 10.5f
                        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                        textAlign = Paint.Align.RIGHT
                    }
                    val netHeroAmount = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (settlement.netPayCents >= 0L) {
                            Color.parseColor("#047857")
                        } else {
                            Color.parseColor("#B91C1C")
                        }
                        textSize = 24f
                        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                        textAlign = Paint.Align.RIGHT
                    }
                    val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#E2E8F0")
                        strokeWidth = 1f
                    }

                    // Header banner
                    canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 112f, darkHeaderPaint)
                    canvas.drawRect(0f, 112f, PAGE_WIDTH.toFloat(), 116f, accentBarPaint)

                    canvas.drawText(carrierProfile.displayCompanyName.take(44), MARGIN, 40f, whiteTitle)
                    val carrierMeta = listOfNotNull(
                        carrierProfile.dotNumber.takeIf { it.isNotBlank() }?.let { "USDOT $it" },
                        carrierProfile.mcNumber.takeIf { it.isNotBlank() }?.let { "MC $it" },
                        carrierProfile.remitPhone.takeIf { it.isNotBlank() },
                    ).joinToString("  •  ").ifBlank { "Truck Ledger Commercial Settlement Statement" }
                    canvas.drawText(carrierMeta.take(78), MARGIN, 58f, whiteSub)
                    canvas.drawText("WEEKLY DRIVER SETTLEMENT & PAY STUB", MARGIN, 86f, amberBadgeText)

                    val rightHeaderPaint = Paint(whiteSub).apply { textAlign = Paint.Align.RIGHT }
                    val rightHeaderBold = Paint(whiteTitle).apply {
                        textSize = 13f
                        textAlign = Paint.Align.RIGHT
                    }
                    canvas.drawText(settlement.settlementNumber, PAGE_WIDTH - MARGIN, 40f, rightHeaderBold)
                    canvas.drawText("STATUS: ${settlement.statusEnum.label.uppercase(Locale.US)}", PAGE_WIDTH - MARGIN, 58f, rightHeaderPaint)
                    val today = SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date())
                    canvas.drawText("Issued: $today", PAGE_WIDTH - MARGIN, 76f, rightHeaderPaint)

                    // Driver & Truck Info Card
                    var y = 136f
                    val infoRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 84f)
                    canvas.drawRoundRect(infoRect, 8f, 8f, cardBgPaint)
                    canvas.drawRoundRect(infoRect, 8f, 8f, borderPaint)

                    canvas.drawText("DRIVER / OPERATOR", MARGIN + 14f, y + 20f, mutedText)
                    canvas.drawText(settlement.driverName.take(36), MARGIN + 14f, y + 36f, bodyBold)
                    canvas.drawText("ASSIGNED TRUCK", MARGIN + 14f, y + 56f, mutedText)
                    canvas.drawText(settlement.truckName.take(36), MARGIN + 14f, y + 72f, bodyText)

                    val midX = PAGE_WIDTH / 2f + 10f
                    canvas.drawText("PAY PERIOD", midX, y + 20f, mutedText)
                    canvas.drawText(settlement.periodRangeLabel, midX, y + 36f, bodyBold)
                    canvas.drawText("PAY STRUCTURE & METHOD", midX, y + 56f, mutedText)
                    canvas.drawText(
                        "${settlement.payStructureEnum.label}  •  ${settlement.paymentMethodEnum.label}",
                        midX,
                        y + 72f,
                        bodyText,
                    )

                    y += 106f

                    // Section 1: Earnings Breakdown
                    canvas.drawText("EARNINGS & CREDITS", MARGIN, y, sectionHeader)
                    y += 8f
                    canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, dividerPaint)
                    y += 20f

                    val basePaySubtitle = when (settlement.payStructureEnum) {
                        DriverPayStructure.PERCENT_OF_GROSS ->
                            "${formatPercent(settlement.driverPercent)} of ${formatCurrency(settlement.grossRevenueCents)} gross revenue"
                        DriverPayStructure.CENTS_PER_MILE ->
                            "${formatNumber(settlement.loadedMiles)} loaded miles × ${formatCurrency(settlement.ratePerMileCents)}/mi"
                        DriverPayStructure.FLAT_WEEKLY ->
                            "Guaranteed flat weekly rate"
                    }

                    fun drawLineItem(label: String, detail: String?, amountText: String, paintAmount: Paint) {
                        canvas.drawText(label, MARGIN + 6f, y, bodyBold)
                        canvas.drawText(amountText, PAGE_WIDTH - MARGIN - 6f, y, paintAmount)
                        if (!detail.isNullOrBlank()) {
                            y += 13f
                            canvas.drawText(detail.take(78), MARGIN + 6f, y, mutedText)
                        }
                        y += 20f
                    }

                    drawLineItem(
                        "Base Driver Pay",
                        basePaySubtitle,
                        formatCurrency(settlement.basePayCents),
                        amountRight,
                    )
                    if (settlement.bonusAccessorialCents > 0L) {
                        drawLineItem(
                            "Accessorials, Detention & Safety Bonus",
                            "Extra stops, detention, layover, or clean inspection bonus",
                            formatCurrency(settlement.bonusAccessorialCents),
                            amountRight,
                        )
                    }
                    if (settlement.reimbursementCents > 0L) {
                        drawLineItem(
                            "Driver Reimbursements",
                            "Non-taxable out-of-pocket lumper, CAT scale, or toll receipts",
                            formatCurrency(settlement.reimbursementCents),
                            amountRight,
                        )
                    }

                    canvas.drawLine(MARGIN, y - 8f, PAGE_WIDTH - MARGIN, y - 8f, dividerPaint)
                    canvas.drawText("Gross Driver Pay Subtotal", MARGIN + 6f, y + 8f, bodyBold)
                    canvas.drawText(
                        formatCurrency(settlement.grossPayBeforeDeductionsCents),
                        PAGE_WIDTH - MARGIN - 6f,
                        y + 8f,
                        amountRight,
                    )

                    y += 38f

                    // Section 2: Deductions & Advances
                    canvas.drawText("DEDUCTIONS & ADVANCES", MARGIN, y, sectionHeader)
                    y += 8f
                    canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, dividerPaint)
                    y += 20f

                    var hasDeductions = false
                    if (settlement.fuelAdvanceCents > 0L) {
                        hasDeductions = true
                        drawLineItem(
                            "Fuel Card / Cash Advances",
                            "Weekly fuel card draws or road cash advances",
                            "-${formatCurrency(settlement.fuelAdvanceCents)}",
                            deductionRight,
                        )
                    }
                    if (settlement.escrowDeductionCents > 0L) {
                        hasDeductions = true
                        drawLineItem(
                            "Maintenance / Security Escrow",
                            "Escrow reserve contribution held per lease/driver agreement",
                            "-${formatCurrency(settlement.escrowDeductionCents)}",
                            deductionRight,
                        )
                    }
                    if (settlement.insuranceDeductionCents > 0L) {
                        hasDeductions = true
                        drawLineItem(
                            "Insurance Deductions",
                            "Occupational accident, bobtail, or physical damage coverage",
                            "-${formatCurrency(settlement.insuranceDeductionCents)}",
                            deductionRight,
                        )
                    }
                    if (settlement.otherDeductionCents > 0L) {
                        hasDeductions = true
                        drawLineItem(
                            "Other Deductions",
                            settlement.otherDeductionNote ?: "Itemized weekly carrier charge",
                            "-${formatCurrency(settlement.otherDeductionCents)}",
                            deductionRight,
                        )
                    }
                    if (!hasDeductions) {
                        canvas.drawText("No deductions recorded for this pay period.", MARGIN + 6f, y, mutedText)
                        y += 20f
                    }

                    canvas.drawLine(MARGIN, y - 8f, PAGE_WIDTH - MARGIN, y - 8f, dividerPaint)
                    canvas.drawText("Total Deductions", MARGIN + 6f, y + 8f, bodyBold)
                    canvas.drawText(
                        "-${formatCurrency(settlement.totalDeductionsCents)}",
                        PAGE_WIDTH - MARGIN - 6f,
                        y + 8f,
                        deductionRight,
                    )

                    y += 34f

                    // Net Payout Hero Box
                    val netRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 72f)
                    canvas.drawRoundRect(netRect, 10f, 10f, heroNetBgPaint)
                    canvas.drawRoundRect(netRect, 10f, 10f, heroNetBorderPaint)

                    canvas.drawText("NET SETTLEMENT PAYOUT", MARGIN + 16f, y + 26f, sectionHeader)
                    val payoutSub = buildString {
                        append("Method: ${settlement.paymentMethodEnum.label}")
                        settlement.effectiveNetPerMile?.let {
                            append(String.format(Locale.US, "  •  $%.2f/mi net (%s mi)", it, formatNumber(settlement.loadedMiles)))
                        }
                    }
                    canvas.drawText(payoutSub, MARGIN + 16f, y + 48f, mutedText)
                    canvas.drawText(
                        formatCurrency(settlement.netPayCents),
                        PAGE_WIDTH - MARGIN - 16f,
                        y + 44f,
                        netHeroAmount,
                    )

                    y += 94f

                    // Optional Carrier Margin & Notes Box
                    val metaLines = mutableListOf<String>()
                    if (settlement.grossRevenueCents > 0L) {
                        val retained = settlement.grossRevenueCents - settlement.netPayCents
                        metaLines += "Truck Weekly Gross: ${formatCurrency(settlement.grossRevenueCents)}  •  Carrier Retained After Driver Net: ${formatCurrency(retained)}"
                    }
                    if (!settlement.notes.isNullOrBlank()) {
                        metaLines += "Notes: ${settlement.notes.take(160)}"
                    }
                    if (metaLines.isNotEmpty() && y < PAGE_HEIGHT - 110f) {
                        val noteRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + (metaLines.size * 18f) + 20f)
                        canvas.drawRoundRect(noteRect, 8f, 8f, cardBgPaint)
                        canvas.drawRoundRect(noteRect, 8f, 8f, borderPaint)
                        var ny = y + 20f
                        metaLines.forEach { line ->
                            canvas.drawText(line.take(88), MARGIN + 12f, ny, mutedText)
                            ny += 18f
                        }
                    }

                    // Footer & Signature Line
                    val sigY = PAGE_HEIGHT - 64f
                    canvas.drawLine(MARGIN, sigY, MARGIN + 210f, sigY, dividerPaint)
                    canvas.drawLine(PAGE_WIDTH - MARGIN - 210f, sigY, PAGE_WIDTH - MARGIN, sigY, dividerPaint)
                    canvas.drawText("Driver Acknowledgment / Date", MARGIN, sigY + 14f, mutedText)
                    canvas.drawText("Carrier Authorized Signature / Date", PAGE_WIDTH - MARGIN - 210f, sigY + 14f, mutedText)

                    canvas.drawText(
                        "Generated with Truck Ledger  •  Keep for 1099 / Payroll & Truth-in-Leasing Records",
                        MARGIN,
                        PAGE_HEIGHT - 22f,
                        mutedText,
                    )

                    pdf.finishPage(page)

                    val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
                    val safeDriver = settlement.driverName
                        .replace(Regex("[^A-Za-z0-9_-]"), "_")
                        .replace(Regex("_+"), "_")
                        .trim('_')
                        .take(22)
                        .ifBlank { "Driver" }
                    val safeNum = settlement.settlementNumber
                        .replace(Regex("[^A-Za-z0-9_-]"), "_")
                        .take(24)
                        .ifBlank { "Settlement" }
                    val outFile = File(reportsDir, "PayStub_${safeDriver}_$safeNum.pdf")
                    FileOutputStream(outFile).use { out -> pdf.writeTo(out) }
                    outFile
                } finally {
                    pdf.close()
                }
            }
        }

        return fileResult.mapCatching { file ->
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val subject = "Driver Pay Stub ${settlement.settlementNumber} — ${settlement.driverName}"
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, buildPlainTextSummary(settlement, carrierProfile))
                clipData = ClipData.newRawUri(null, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share Driver Pay Stub PDF").apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(chooser)
            file.name
        }
    }
}
