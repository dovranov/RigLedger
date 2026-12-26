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
import java.util.concurrent.TimeUnit

/**
 * Generates clean, carrier-ready single-load Freight Invoices and multi-load Broker Statements
 * using Android's built-in PdfDocument API and shares them via FileProvider (zero storage permissions).
 */
object FreightInvoiceExporter {

    private const val PAGE_WIDTH = 612   // US Letter 8.5 x 11 in @ 72 dpi
    private const val PAGE_HEIGHT = 792
    private const val MARGIN = 40f

    fun exportAndShareLoadInvoicePdf(
        context: Context,
        earning: Earning,
        profile: CarrierInvoiceProfile,
        invoiceNumberOverride: String? = null,
    ): Result<String> {
        return runCatching {
            val invoiceNumber = invoiceNumberOverride?.takeIf { it.isNotBlank() }
                ?: deriveInvoiceNumber(earning)
            val terms = profile.clampedPaymentTermsDays
            val issueDate = formatInvoiceDate(earning.earningDateMillis)
            val dueMillis = earning.earningDateMillis + TimeUnit.DAYS.toMillis(terms.toLong())
            val dueDate = formatInvoiceDate(dueMillis)
            val ageDays = TimeUnit.MILLISECONDS.toDays(
                (System.currentTimeMillis() - earning.earningDateMillis).coerceAtLeast(0L)
            ).toInt()
            val isOverdue = earning.statusEnum == SettlementStatus.PENDING && ageDays > terms

            val pdf = PdfDocument()
            try {
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
                val page = pdf.startPage(pageInfo)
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
                    textSize = 18f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val whiteSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#CBD5E1")
                    textSize = 9.5f
                }
                val amberLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#FBBF24")
                    textSize = 10f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#111720")
                    textSize = 11.5f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#64748B")
                    textSize = 8.5f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#1E293B")
                    textSize = 10f
                }
                val bodyBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#0F172A")
                    textSize = 10.5f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val monoBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#0F172A")
                    textSize = 11f
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                }
                val totalAmountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#065F46")
                    textSize = 18f
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                }

                // Header Banner
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 112f, bgDark)
                canvas.drawRect(0f, 108f, PAGE_WIDTH.toFloat(), 112f, accentAmber)

                canvas.drawText(profile.displayCompanyName.take(38), MARGIN, 40f, whiteBold)
                val authorityLine = buildList {
                    if (profile.mcNumber.isNotBlank()) add("MC# ${profile.mcNumber.trim()}")
                    if (profile.dotNumber.isNotBlank()) add("DOT# ${profile.dotNumber.trim()}")
                    if (profile.remitPhone.isNotBlank()) add(profile.remitPhone.trim())
                }.joinToString("  •  ").ifBlank { "Commercial Freight Carrier Invoice" }
                canvas.drawText(authorityLine.take(66), MARGIN, 60f, whiteSub)
                if (profile.remitEmail.isNotBlank()) {
                    canvas.drawText("Remit / Billing: ${profile.remitEmail.trim()}", MARGIN, 76f, whiteSub)
                } else {
                    canvas.drawText("Generated by Truck Ledger Fleet Accounting", MARGIN, 76f, whiteSub)
                }

                // Right-aligned FREIGHT INVOICE title
                val rightX = PAGE_WIDTH - MARGIN
                whiteBold.textAlign = Paint.Align.RIGHT
                amberLabel.textAlign = Paint.Align.RIGHT
                whiteSub.textAlign = Paint.Align.RIGHT
                canvas.drawText("FREIGHT INVOICE", rightX, 40f, whiteBold)
                canvas.drawText(invoiceNumber, rightX, 58f, amberLabel)
                val statusText = when {
                    earning.statusEnum == SettlementStatus.PAID -> "STATUS: PAID"
                    earning.statusEnum == SettlementStatus.FACTORED -> "STATUS: FACTORED"
                    isOverdue -> "STATUS: OVERDUE (${ageDays - terms}d PAST DUE)"
                    else -> "STATUS: OPEN · NET $terms"
                }
                canvas.drawText(statusText, rightX, 76f, whiteSub)
                whiteBold.textAlign = Paint.Align.LEFT
                amberLabel.textAlign = Paint.Align.LEFT
                whiteSub.textAlign = Paint.Align.LEFT

                // Bill-To + Invoice Meta Two-Column Cards
                var y = 132f
                val halfW = (PAGE_WIDTH - MARGIN * 2 - 14f) / 2f
                val leftRect = RectF(MARGIN, y, MARGIN + halfW, y + 92f)
                val rightRect = RectF(MARGIN + halfW + 14f, y, PAGE_WIDTH - MARGIN, y + 92f)
                canvas.drawRoundRect(leftRect, 8f, 8f, cardBg)
                canvas.drawRoundRect(leftRect, 8f, 8f, borderPaint)
                canvas.drawRoundRect(rightRect, 8f, 8f, cardBg)
                canvas.drawRoundRect(rightRect, 8f, 8f, borderPaint)

                canvas.drawText("BILL TO (BROKER / SHIPPER)", leftRect.left + 12f, leftRect.top + 20f, labelPaint)
                canvas.drawText(normalizeBrokerLabel(earning).take(34), leftRect.left + 12f, leftRect.top + 38f, bodyBold)
                canvas.drawText("Load Ref: ${earning.loadNumber?.takeIf { it.isNotBlank() } ?: "—"}", leftRect.left + 12f, leftRect.top + 56f, bodyPaint)
                canvas.drawText("Assigned Unit: ${earning.truckName.take(30)}", leftRect.left + 12f, leftRect.top + 74f, bodyPaint)

                canvas.drawText("INVOICE DETAILS", rightRect.left + 12f, rightRect.top + 20f, labelPaint)
                canvas.drawText("Invoice Date: $issueDate", rightRect.left + 12f, rightRect.top + 38f, bodyPaint)
                canvas.drawText("Payment Terms: Net $terms Days", rightRect.left + 12f, rightRect.top + 56f, bodyPaint)
                canvas.drawText("Due Date: $dueDate", rightRect.left + 12f, rightRect.top + 74f, bodyBold)

                // Freight Line Item Table
                y = 248f
                canvas.drawText("FREIGHT & SETTLEMENT SUMMARY", MARGIN, y, sectionPaint)
                y += 14f

                val tableHeaderRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 26f)
                canvas.drawRect(tableHeaderRect, bgDark)
                val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 9f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                canvas.drawText("DESCRIPTION / LANE", MARGIN + 10f, y + 16f, thPaint)
                canvas.drawText("MILES", MARGIN + 315f, y + 16f, thPaint)
                canvas.drawText("RATE / MI", MARGIN + 380f, y + 16f, thPaint)
                thPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText("AMOUNT", PAGE_WIDTH - MARGIN - 10f, y + 16f, thPaint)
                y += 26f

                // Primary Freight Row
                val laneText = listOfNotNull(
                    earning.originState?.trim()?.uppercase()?.takeIf { it.isNotEmpty() },
                    earning.destinationState?.trim()?.uppercase()?.takeIf { it.isNotEmpty() },
                ).joinToString(" → ").ifBlank { earning.categoryEnum.label }

                val milesText = earning.loadedMiles?.takeIf { it > 0L }?.let { "${formatNumber(it)} mi" } ?: "—"
                val rpmText = earning.ratePerMile?.let { String.format(Locale.US, "$%.2f/mi", it) } ?: "Flat"

                val rowHeight = 46f
                canvas.drawLine(MARGIN, y + rowHeight, PAGE_WIDTH - MARGIN, y + rowHeight, dividerPaint)
                canvas.drawText(earning.title.take(42), MARGIN + 10f, y + 18f, bodyBold)
                canvas.drawText("Corridor: $laneText  •  ${earning.categoryEnum.label}", MARGIN + 10f, y + 34f, labelPaint)
                canvas.drawText(milesText, MARGIN + 315f, y + 24f, bodyPaint)
                canvas.drawText(rpmText, MARGIN + 380f, y + 24f, bodyPaint)
                monoBold.textAlign = Paint.Align.RIGHT
                canvas.drawText(formatCurrency(earning.amountCents), PAGE_WIDTH - MARGIN - 10f, y + 24f, monoBold)
                monoBold.textAlign = Paint.Align.LEFT
                y += rowHeight

                // Optional Carrier Split Row (only if < 100%)
                val carrierDeductionCents = (earning.amountCents - earning.driverTakeHomeCents).coerceAtLeast(0L)
                if (earning.clampedDriverPercent < 99.99 && carrierDeductionCents > 0L) {
                    val splitRowH = 34f
                    canvas.drawLine(MARGIN, y + splitRowH, PAGE_WIDTH - MARGIN, y + splitRowH, dividerPaint)
                    canvas.drawText(
                        String.format(
                            Locale.US,
                            "Carrier / Dispatch Split (Driver Share %.0f%%)",
                            earning.clampedDriverPercent,
                        ),
                        MARGIN + 10f,
                        y + 21f,
                        bodyPaint,
                    )
                    bodyPaint.textAlign = Paint.Align.RIGHT
                    canvas.drawText(
                        "-${formatCurrency(carrierDeductionCents)}",
                        PAGE_WIDTH - MARGIN - 10f,
                        y + 21f,
                        bodyPaint,
                    )
                    bodyPaint.textAlign = Paint.Align.LEFT
                    y += splitRowH
                }

                // Totals Box
                y += 20f
                val totalBoxRect = RectF(PAGE_WIDTH - MARGIN - 240f, y, PAGE_WIDTH - MARGIN, y + 74f)
                canvas.drawRoundRect(totalBoxRect, 10f, 10f, cardBg)
                canvas.drawRoundRect(totalBoxRect, 10f, 10f, borderPaint)

                canvas.drawText("TOTAL INVOICE AMOUNT", totalBoxRect.left + 14f, totalBoxRect.top + 22f, labelPaint)
                totalAmountPaint.textAlign = Paint.Align.RIGHT
                val invoiceAmountCents = earning.amountCents
                canvas.drawText(formatCurrency(invoiceAmountCents), totalBoxRect.right - 14f, totalBoxRect.top + 48f, totalAmountPaint)
                totalAmountPaint.textAlign = Paint.Align.LEFT

                val balanceNote = if (earning.statusEnum == SettlementStatus.PAID) {
                    "Balance Due: $0.00 (Paid in Full)"
                } else {
                    "Balance Due: ${formatCurrency(invoiceAmountCents)}"
                }
                canvas.drawText(balanceNote, totalBoxRect.left + 14f, totalBoxRect.top + 64f, bodyBold)

                // Notes & Remittance Box
                y += 100f
                if (!earning.notes.isNullOrBlank()) {
                    canvas.drawText("LOAD NOTES / REFERENCE", MARGIN, y, sectionPaint)
                    y += 16f
                    canvas.drawText(earning.notes.trim().take(90), MARGIN, y, bodyPaint)
                    y += 26f
                }

                canvas.drawText("REMITTANCE & PAYMENT INSTRUCTIONS", MARGIN, y, sectionPaint)
                y += 12f
                val remitRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 86f)
                canvas.drawRoundRect(remitRect, 8f, 8f, cardBg)
                canvas.drawRoundRect(remitRect, 8f, 8f, borderPaint)

                val remitLine1 = "Please remit payment payable to ${profile.displayCompanyName} referencing $invoiceNumber."
                val remitLine2 = buildList {
                    if (profile.remitEmail.isNotBlank()) add("Billing Email: ${profile.remitEmail.trim()}")
                    if (profile.remitPhone.isNotBlank()) add("Phone: ${profile.remitPhone.trim()}")
                }.joinToString("   •   ").ifBlank { "Include Load # and Invoice # on ACH / Check remittance advice." }
                val remitLine3 = profile.remitNotes.trim().ifBlank {
                    "Standard payment terms: Net $terms days from delivery / invoice date."
                }

                canvas.drawText(remitLine1.take(86), remitRect.left + 12f, remitRect.top + 24f, bodyBold)
                canvas.drawText(remitLine2.take(88), remitRect.left + 12f, remitRect.top + 46f, bodyPaint)
                canvas.drawText(remitLine3.take(88), remitRect.left + 12f, remitRect.top + 68f, labelPaint)

                // Footer
                canvas.drawLine(MARGIN, PAGE_HEIGHT - 44f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 44f, dividerPaint)
                canvas.drawText(
                    "Thank you for your business · Generated with Truck Ledger",
                    MARGIN,
                    PAGE_HEIGHT - 26f,
                    labelPaint,
                )

                pdf.finishPage(page)

                val fileName = "${sanitizeFileName(invoiceNumber)}_${sanitizeFileName(normalizeBrokerLabel(earning))}.pdf"
                val file = writePdfToCache(context, pdf, fileName)
                sharePdfFile(
                    context = context,
                    file = file,
                    subject = "Freight Invoice $invoiceNumber — ${profile.displayCompanyName}",
                    chooserTitle = "Share Freight Invoice PDF",
                )
                fileName
            } finally {
                pdf.close()
            }
        }
    }

    fun exportAndShareBrokerStatementPdf(
        context: Context,
        scorecard: BrokerScorecardItem,
        profile: CarrierInvoiceProfile,
    ): Result<String> {
        return runCatching {
            val terms = profile.clampedPaymentTermsDays
            val statementLoads = scorecard.loads
                .filter { it.statusEnum == SettlementStatus.PENDING }
                .ifEmpty { scorecard.loads }
                .sortedBy { it.earningDateMillis }
            val isOpenOnly = scorecard.pendingCount > 0
            val todayStr = formatInvoiceDate(System.currentTimeMillis())

            val pdf = PdfDocument()
            try {
                var pageNum = 1
                var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
                var canvas = page.canvas

                val bgDark = Paint().apply { color = Color.parseColor("#111720") }
                val accentAmber = Paint().apply { color = Color.parseColor("#F59E0B") }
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
                val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 8.5f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#1E293B")
                    textSize = 9.5f
                }
                val bodyBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#0F172A")
                    textSize = 10f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val overduePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#B91C1C")
                    textSize = 9.5f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#64748B")
                    textSize = 8.5f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }

                // Header
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 102f, bgDark)
                canvas.drawRect(0f, 98f, PAGE_WIDTH.toFloat(), 102f, accentAmber)
                canvas.drawText(profile.displayCompanyName.take(38), MARGIN, 36f, whiteBold)
                val authInfo = listOfNotNull(
                    profile.mcNumber.takeIf { it.isNotBlank() }?.let { "MC# $it" },
                    profile.dotNumber.takeIf { it.isNotBlank() }?.let { "DOT# $it" },
                    profile.remitEmail.takeIf { it.isNotBlank() },
                ).joinToString(" • ").ifBlank { "Carrier Accounts Receivable Statement" }
                canvas.drawText(authInfo.take(72), MARGIN, 56f, whiteSub)
                canvas.drawText(
                    "Broker: ${scorecard.brokerName.take(40)}  •  Statement Date: $todayStr",
                    MARGIN,
                    76f,
                    whiteSub,
                )

                whiteBold.textAlign = Paint.Align.RIGHT
                canvas.drawText(if (isOpenOnly) "AGING STATEMENT" else "LOAD STATEMENT", PAGE_WIDTH - MARGIN, 36f, whiteBold)
                whiteBold.textAlign = Paint.Align.LEFT

                var y = 124f
                val summaryTitle = if (isOpenOnly) {
                    "Open Balance Due: ${formatCurrency(scorecard.pendingCents)} (${scorecard.pendingCount} unpaid loads · ${scorecard.overdueCount} overdue)"
                } else {
                    "Total Gross Billed: ${formatCurrency(scorecard.totalGrossCents)} (${scorecard.loadCount} loads · All Settled)"
                }
                canvas.drawText(summaryTitle, MARGIN, y, bodyBold)
                y += 18f

                fun drawTableHeader(atY: Float) {
                    canvas.drawRect(MARGIN, atY, PAGE_WIDTH - MARGIN, atY + 24f, bgDark)
                    canvas.drawText("INVOICE / LOAD", MARGIN + 8f, atY + 15f, thPaint)
                    canvas.drawText("DATE", MARGIN + 150f, atY + 15f, thPaint)
                    canvas.drawText("LANE", MARGIN + 230f, atY + 15f, thPaint)
                    canvas.drawText("AGE / STATUS", MARGIN + 330f, atY + 15f, thPaint)
                    thPaint.textAlign = Paint.Align.RIGHT
                    canvas.drawText("AMOUNT", PAGE_WIDTH - MARGIN - 8f, atY + 15f, thPaint)
                    thPaint.textAlign = Paint.Align.LEFT
                }

                drawTableHeader(y)
                y += 28f

                val now = System.currentTimeMillis()
                statementLoads.forEach { load ->
                    if (y > PAGE_HEIGHT - 84f) {
                        pdf.finishPage(page)
                        pageNum++
                        page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
                        canvas = page.canvas
                        y = MARGIN
                        drawTableHeader(y)
                        y += 28f
                    }
                    val invNo = deriveInvoiceNumber(load)
                    val dateStr = formatDateShort(load.earningDateMillis)
                    val lane = listOfNotNull(
                        load.originState?.uppercase()?.takeIf { it.isNotBlank() },
                        load.destinationState?.uppercase()?.takeIf { it.isNotBlank() },
                    ).joinToString("→").ifBlank { "—" }
                    val ageDays = TimeUnit.MILLISECONDS.toDays((now - load.earningDateMillis).coerceAtLeast(0L)).toInt()
                    val isOverdue = load.statusEnum == SettlementStatus.PENDING && ageDays > terms
                    val statusLabel = when {
                        load.statusEnum == SettlementStatus.PAID -> "PAID"
                        load.statusEnum == SettlementStatus.FACTORED -> "FACTORED"
                        isOverdue -> "${ageDays}d OVERDUE"
                        else -> "${ageDays}d OPEN"
                    }

                    canvas.drawText(invNo.take(18), MARGIN + 8f, y + 12f, bodyBold)
                    canvas.drawText(dateStr, MARGIN + 150f, y + 12f, bodyPaint)
                    canvas.drawText(lane.take(14), MARGIN + 230f, y + 12f, bodyPaint)
                    canvas.drawText(statusLabel, MARGIN + 330f, y + 12f, if (isOverdue) overduePaint else bodyPaint)
                    bodyBold.textAlign = Paint.Align.RIGHT
                    canvas.drawText(formatCurrency(load.amountCents), PAGE_WIDTH - MARGIN - 8f, y + 12f, bodyBold)
                    bodyBold.textAlign = Paint.Align.LEFT

                    canvas.drawLine(MARGIN, y + 22f, PAGE_WIDTH - MARGIN, y + 22f, dividerPaint)
                    y += 26f
                }

                y += 14f
                val totalCents = statementLoads.sumOf { it.amountCents }
                canvas.drawText("TOTAL STATEMENT AMOUNT:", MARGIN + 260f, y, bodyBold)
                bodyBold.textAlign = Paint.Align.RIGHT
                canvas.drawText(formatCurrency(totalCents), PAGE_WIDTH - MARGIN - 8f, y, bodyBold)
                bodyBold.textAlign = Paint.Align.LEFT

                canvas.drawText(
                    "Terms: Net $terms Days · Remit to ${profile.displayCompanyName} ${profile.remitEmail}".trim().take(90),
                    MARGIN,
                    PAGE_HEIGHT - 28f,
                    labelPaint,
                )

                pdf.finishPage(page)

                val fileName = "Statement_${sanitizeFileName(scorecard.brokerName)}_${SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())}.pdf"
                val file = writePdfToCache(context, pdf, fileName)
                sharePdfFile(
                    context = context,
                    file = file,
                    subject = "Broker Statement — ${scorecard.brokerName} (${profile.displayCompanyName})",
                    chooserTitle = "Share Broker Statement PDF",
                )
                fileName
            } finally {
                pdf.close()
            }
        }
    }

    fun buildPaymentReminderText(
        item: PendingInvoiceItem,
        profile: CarrierInvoiceProfile,
    ): String {
        val lane = item.laneLabel?.let { " ($it)" } ?: ""
        val loadRef = item.earning.loadNumber?.takeIf { it.isNotBlank() }?.let { " / Load #$it" } ?: ""
        val statusSentence = if (item.isOverdue) {
            "This invoice is currently ${item.daysOverdue} day(s) past our Net ${profile.clampedPaymentTermsDays} payment terms (aged ${item.ageDays} days)."
        } else {
            "This invoice is currently open (${item.ageDays} days since delivery, due ${formatDateShort(item.dueDateMillis)})."
        }
        val carrierFooter = buildList {
            add(profile.displayCompanyName)
            if (profile.mcNumber.isNotBlank()) add("MC# ${profile.mcNumber.trim()}")
            if (profile.dotNumber.isNotBlank()) add("DOT# ${profile.dotNumber.trim()}")
            if (profile.remitEmail.isNotBlank()) add("Billing: ${profile.remitEmail.trim()}")
            if (profile.remitPhone.isNotBlank()) add("Phone: ${profile.remitPhone.trim()}")
        }.joinToString(" | ")

        return buildString {
            appendLine("Hello ${item.brokerName} Accounts Payable,")
            appendLine()
            appendLine("Following up on Freight Invoice ${item.invoiceNumber}$loadRef$lane dated ${formatInvoiceDate(item.earning.earningDateMillis)} for ${formatCurrency(item.earning.amountCents)}.")
            appendLine(statusSentence)
            appendLine()
            appendLine("Could you please confirm payment status and expected remittance date?")
            appendLine()
            appendLine("Thank you,")
            append(carrierFooter)
        }
    }

    fun sharePaymentReminder(
        context: Context,
        item: PendingInvoiceItem,
        profile: CarrierInvoiceProfile,
    ): Result<Unit> {
        return runCatching {
            val subject = if (item.isOverdue) {
                "PAST DUE Payment Follow-Up: Invoice ${item.invoiceNumber} (${formatCurrency(item.earning.amountCents)})"
            } else {
                "Payment Status Check: Invoice ${item.invoiceNumber} (${formatCurrency(item.earning.amountCents)})"
            }
            val body = buildPaymentReminderText(item, profile)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
            }
            val chooser = Intent.createChooser(intent, "Send Payment Follow-Up").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    private fun writePdfToCache(context: Context, pdf: PdfDocument, fileName: String): File {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(reportsDir, fileName)
        FileOutputStream(file).use { out ->
            pdf.writeTo(out)
        }
        return file
    }

    private fun sharePdfFile(
        context: Context,
        file: File,
        subject: String,
        chooserTitle: String,
    ) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            clipData = android.content.ClipData.newRawUri(null, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        context.startActivity(chooser)
    }

    private fun formatInvoiceDate(millis: Long): String {
        return SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date(millis))
    }

    private fun sanitizeFileName(raw: String): String {
        return raw.trim()
            .replace(Regex("[^A-Za-z0-9_-]"), "_")
            .replace(Regex("_+"), "_")
            .trim('_')
            .take(28)
            .ifBlank { "Freight" }
    }
}
