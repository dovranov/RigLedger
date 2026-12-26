package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.util.Base64
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min

/**
 * Generates a carrier-ready DOT Roadside Inspection & Cab-Card Compliance PDF Packet
 * including summary credential table and embedded high-clarity document photos,
 * shared via Android FileProvider in cacheDir (zero storage permissions).
 */
object CompliancePacketExporter {

    private const val PAGE_WIDTH = 612
    private const val PAGE_HEIGHT = 792
    private const val MARGIN = 36f

    fun buildPlainTextSummary(
        summary: ComplianceVaultSummary,
        carrierProfile: CarrierInvoiceProfile,
        trucks: List<Truck>,
        selectedTruckId: String?,
    ): String {
        val today = SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date())
        val selectedTruck = selectedTruckId?.let { id -> trucks.firstOrNull { it.id == id } }
        return buildString {
            appendLine("${carrierProfile.displayCompanyName} — DOT Cab-Card Compliance Summary")
            val authority = listOfNotNull(
                carrierProfile.dotNumber.trim().takeIf { it.isNotEmpty() }?.let { "USDOT #$it" },
                carrierProfile.mcNumber.trim().takeIf { it.isNotEmpty() }?.let { "MC #$it" },
            ).joinToString(" · ")
            if (authority.isNotEmpty()) appendLine(authority)
            if (selectedTruck != null) {
                appendLine("Unit: ${selectedTruck.name} · Plate: ${selectedTruck.plateNumber ?: "—"} · VIN: ${selectedTruck.vin ?: "—"}")
            }
            appendLine("Generated: $today · Roadside Readiness: ${summary.readinessScorePercent}% (${summary.roadsideReadyCount}/${summary.roadsideTotalCount} ready)")
            appendLine()
            summary.statuses.forEach { item ->
                val doc = item.doc
                val numPart = doc.documentNumber?.takeIf { it.isNotBlank() }?.let { " [#$it]" }.orEmpty()
                val photoPart = if (doc.hasPhoto) "Photo OK" else "No Photo"
                appendLine("• ${doc.title}$numPart — ${item.statusBadgeText} (${item.expirySummaryText}) · $photoPart")
            }
        }
    }

    suspend fun exportAndShareInspectionPacketPdf(
        context: Context,
        summary: ComplianceVaultSummary,
        photosByDocId: Map<String, String>,
        carrierProfile: CarrierInvoiceProfile,
        trucks: List<Truck>,
        selectedTruckId: String?,
        roadsideOnly: Boolean = false,
    ): Result<String> {
        val targetItems = if (roadsideOnly) {
            summary.statuses.filter { it.doc.roadsideRequired }.ifEmpty { summary.statuses }
        } else {
            summary.statuses
        }

        val generatedFileResult = withContext(Dispatchers.IO) {
            runCatching {
                val today = SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date())
                val fileDate = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                val selectedTruck = selectedTruckId?.let { id -> trucks.firstOrNull { it.id == id } }
                val pdf = PdfDocument()

                try {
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
                        textSize = 16.5f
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
                        textSize = 8f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#1E293B")
                        textSize = 9f
                    }
                    val bodyBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#0F172A")
                        textSize = 9f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#0F172A")
                        textSize = 8.5f
                        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    }
                    val kpiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#0F172A")
                        textSize = 15f
                        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    }

                    // --- PAGE 1: ROADSIDE COMPLIANCE COVER & CREDENTIAL INDEX ---
                    var pageNum = 1
                    var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
                    var canvas = page.canvas

                    // Asphalt Banner
                    canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 98f, bgDark)
                    canvas.drawRect(0f, 94f, PAGE_WIDTH.toFloat(), 98f, accentAmber)
                    canvas.drawText(
                        carrierProfile.displayCompanyName.take(38),
                        MARGIN,
                        34f,
                        whiteBold,
                    )
                    val packetSubtitle = if (roadsideOnly) {
                        "DOT ROADSIDE INSPECTION CAB-CARD PACKET"
                    } else {
                        "FLEET DOT COMPLIANCE & CAB-CARD VAULT PACKET"
                    }
                    canvas.drawText(packetSubtitle, MARGIN, 52f, whiteSub)

                    val carrierMeta = buildList {
                        carrierProfile.dotNumber.trim().takeIf { it.isNotEmpty() }?.let { add("USDOT #$it") }
                        carrierProfile.mcNumber.trim().takeIf { it.isNotEmpty() }?.let { add("MC #$it") }
                        carrierProfile.remitPhone.trim().takeIf { it.isNotEmpty() }?.let { add(it) }
                        add("Issued $today")
                    }.joinToString("  •  ")
                    canvas.drawText(carrierMeta.take(86), MARGIN, 70f, whiteSub)

                    if (selectedTruck != null) {
                        val rigInfo = buildList {
                            add("Rig: ${selectedTruck.name}")
                            selectedTruck.unitNumber?.takeIf { it.isNotBlank() }?.let { add("Unit $it") }
                            selectedTruck.plateNumber?.takeIf { it.isNotBlank() }?.let { add("Plate $it") }
                            selectedTruck.vin?.takeIf { it.isNotBlank() }?.let { add("VIN $it") }
                        }.joinToString("  •  ")
                        canvas.drawText(rigInfo.take(86), MARGIN, 86f, whiteSub)
                    } else if (trucks.isNotEmpty()) {
                        val activeNames = trucks.filter { !it.archived }.take(3).joinToString(", ") { it.name }
                        canvas.drawText("Fleet Scope: All Trucks ($activeNames)".take(86), MARGIN, 86f, whiteSub)
                    }

                    // 3 KPI Summary Cards
                    var y = 114f
                    val cardW = (PAGE_WIDTH - MARGIN * 2 - 16f) / 3f
                    val kpis = listOf(
                        Triple("ROADSIDE READY", "${summary.readinessScorePercent}%", "${summary.roadsideReadyCount}/${summary.roadsideTotalCount} cab-card docs"),
                        Triple("DOCUMENTS INCLUDED", "${targetItems.size}", "${targetItems.count { photosByDocId[it.doc.id] != null }} photos embedded"),
                        Triple("ALERTS", if (summary.expiredCount > 0) "${summary.expiredCount} EXPIRED" else if (summary.expiringSoonCount > 0) "${summary.expiringSoonCount} DUE SOON" else "ALL CURRENT", "${summary.missingPhotoCount} without photo"),
                    )
                    kpis.forEachIndexed { idx, (label, big, sub) ->
                        val left = MARGIN + idx * (cardW + 8f)
                        val rect = RectF(left, y, left + cardW, y + 60f)
                        canvas.drawRoundRect(rect, 8f, 8f, cardBg)
                        canvas.drawRoundRect(rect, 8f, 8f, borderPaint)
                        canvas.drawText(label, left + 10f, y + 17f, labelPaint)
                        val valuePaint = Paint(kpiPaint).apply {
                            color = when {
                                idx == 2 && summary.expiredCount > 0 -> Color.parseColor("#B91C1C")
                                idx == 2 && summary.expiringSoonCount > 0 -> Color.parseColor("#B45309")
                                idx == 0 && summary.readinessScorePercent >= 90 -> Color.parseColor("#047857")
                                else -> Color.parseColor("#0F172A")
                            }
                            textSize = if (big.length > 9) 12.5f else 15f
                        }
                        canvas.drawText(big, left + 10f, y + 38f, valuePaint)
                        canvas.drawText(sub, left + 10f, y + 52f, labelPaint)
                    }

                    // Credential Index Table
                    y += 82f
                    canvas.drawText("CREDENTIAL INDEX", MARGIN, y, sectionPaint)
                    y += 12f
                    canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 22f, cardBg)
                    canvas.drawText("DOCUMENT", MARGIN + 8f, y + 14f, labelPaint)
                    canvas.drawText("NUMBER / ID", MARGIN + 190f, y + 14f, labelPaint)
                    canvas.drawText("TRUCK", MARGIN + 305f, y + 14f, labelPaint)
                    canvas.drawText("EXPIRES", MARGIN + 395f, y + 14f, labelPaint)
                    canvas.drawText("STATUS", MARGIN + 468f, y + 14f, labelPaint)
                    y += 28f

                    targetItems.forEach { item ->
                        if (y > PAGE_HEIGHT - 70f) {
                            drawPageFooter(canvas, pageNum, today)
                            pdf.finishPage(page)
                            pageNum++
                            page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
                            canvas = page.canvas
                            y = 48f
                        }
                        val doc = item.doc
                        val statusColor = when (item.urgency) {
                            ComplianceDocUrgency.EXPIRED -> Color.parseColor("#B91C1C")
                            ComplianceDocUrgency.EXPIRING_SOON -> Color.parseColor("#B45309")
                            ComplianceDocUrgency.CURRENT -> Color.parseColor("#047857")
                            ComplianceDocUrgency.NO_EXPIRY -> Color.parseColor("#334155")
                        }
                        val statusPaint = Paint(monoPaint).apply { color = statusColor }

                        canvas.drawText(doc.title.take(32), MARGIN + 8f, y + 10f, bodyBold)
                        canvas.drawText(
                            (doc.documentNumber?.takeIf { it.isNotBlank() } ?: "—").take(18),
                            MARGIN + 190f,
                            y + 10f,
                            monoPaint,
                        )
                        canvas.drawText(doc.truckName.take(15), MARGIN + 305f, y + 10f, bodyPaint)
                        val expStr = doc.expirationDateMillis?.let { formatDateShort(it) } ?: "No expiry"
                        canvas.drawText(expStr, MARGIN + 395f, y + 10f, bodyPaint)
                        canvas.drawText(item.statusBadgeText.take(12), MARGIN + 468f, y + 10f, statusPaint)

                        val subMeta = buildList {
                            add(doc.categoryEnum.shortLabel)
                            doc.issuingAuthority?.takeIf { it.isNotBlank() }?.let { add(it) }
                            add(if (photosByDocId[doc.id] != null) "Photo Attached" else "No Photo")
                        }.joinToString(" · ")
                        canvas.drawText(subMeta.take(78), MARGIN + 8f, y + 22f, labelPaint)

                        y += 28f
                        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, dividerPaint)
                        y += 6f
                    }

                    drawPageFooter(canvas, pageNum, today)
                    pdf.finishPage(page)

                    // --- EMBEDDED DOCUMENT PHOTO PAGES (1 crisp page per document with attached photo) ---
                    targetItems.forEach { item ->
                        val base64 = photosByDocId[item.doc.id] ?: return@forEach
                        val bitmap = decodeBase64Safe(base64) ?: return@forEach
                        try {
                            pageNum++
                            val photoPage = pdf.startPage(
                                PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create()
                            )
                            val pCanvas = photoPage.canvas
                            val doc = item.doc

                            // Header strip
                            pCanvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 76f, bgDark)
                            pCanvas.drawRect(0f, 72f, PAGE_WIDTH.toFloat(), 76f, accentAmber)
                            pCanvas.drawText(doc.title.take(44), MARGIN, 30f, whiteBold)
                            val docSub = buildList {
                                add(doc.categoryEnum.label)
                                doc.documentNumber?.takeIf { it.isNotBlank() }?.let { add("#$it") }
                                add(doc.truckName)
                            }.joinToString("  •  ")
                            pCanvas.drawText(docSub.take(86), MARGIN, 48f, whiteSub)
                            val validityLine = buildList {
                                add("Status: ${item.statusBadgeText}")
                                add(item.expirySummaryText)
                                doc.issuingAuthority?.takeIf { it.isNotBlank() }?.let { add(it) }
                            }.joinToString("  •  ")
                            pCanvas.drawText(validityLine.take(86), MARGIN, 64f, whiteSub)

                            // Framed image area
                            val frameTop = 94f
                            val frameBottom = PAGE_HEIGHT - 56f
                            val frameLeft = MARGIN
                            val frameRight = PAGE_WIDTH - MARGIN
                            val frameRect = RectF(frameLeft, frameTop, frameRight, frameBottom)
                            pCanvas.drawRoundRect(frameRect, 8f, 8f, cardBg)
                            pCanvas.drawRoundRect(frameRect, 8f, 8f, borderPaint)

                            val availW = (frameRight - frameLeft) - 20f
                            val availH = (frameBottom - frameTop) - 20f
                            val scale = min(availW / bitmap.width.toFloat(), availH / bitmap.height.toFloat())
                            val drawW = bitmap.width * scale
                            val drawH = bitmap.height * scale
                            val imgLeft = frameLeft + ((frameRight - frameLeft) - drawW) / 2f
                            val imgTop = frameTop + ((frameBottom - frameTop) - drawH) / 2f
                            val dstRect = RectF(imgLeft, imgTop, imgLeft + drawW, imgTop + drawH)
                            val srcRect = Rect(0, 0, bitmap.width, bitmap.height)
                            pCanvas.drawBitmap(bitmap, srcRect, dstRect, Paint(Paint.FILTER_BITMAP_FLAG))

                            drawPageFooter(pCanvas, pageNum, today)
                            pdf.finishPage(photoPage)
                        } finally {
                            bitmap.recycle()
                        }
                    }

                    val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
                    val fileName = if (roadsideOnly) {
                        "TruckLedger_DOT_Roadside_Packet_$fileDate.pdf"
                    } else {
                        "TruckLedger_Compliance_Vault_$fileDate.pdf"
                    }
                    val outFile = File(exportDir, fileName)
                    FileOutputStream(outFile).use { pdf.writeTo(it) }
                    outFile
                } finally {
                    pdf.close()
                }
            }
        }

        return generatedFileResult.mapCatching { file ->
            sharePdfFile(context, file, "Share DOT Inspection Packet PDF")
            file.name
        }
    }

    private fun drawPageFooter(canvas: android.graphics.Canvas, pageNum: Int, today: String) {
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 8f
        }
        canvas.drawText(
            "Truck Ledger DOT Compliance Cab-Card Vault  •  $today",
            MARGIN,
            PAGE_HEIGHT - 22f,
            footerPaint,
        )
        canvas.drawText(
            "Page $pageNum",
            PAGE_WIDTH - MARGIN - 36f,
            PAGE_HEIGHT - 22f,
            footerPaint,
        )
    }

    private fun decodeBase64Safe(base64: String): Bitmap? {
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    private fun sharePdfFile(context: Context, file: File, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.nameWithoutExtension.replace('_', ' '))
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
}
