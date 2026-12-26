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
import com.example.ai.DvirAiTipsResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates an official FMCSA 49 CFR 396.11 Driver Vehicle Inspection Report (DVIR) PDF
 * via Android's built-in PdfDocument + FileProvider (zero storage permissions required).
 */
object DvirPdfExporter {

    private const val PAGE_WIDTH = 612
    private const val PAGE_HEIGHT = 792
    private const val MARGIN = 36f

    suspend fun exportAndShareDvirPdf(
        context: Context,
        inspection: DvirInspection,
        truck: Truck?,
        carrierProfile: CarrierInvoiceProfile,
        driverProfile: DriverProfile? = null,
        aiTips: DvirAiTipsResult? = null,
    ): Result<String> {
        val fileResult = withContext(Dispatchers.IO) {
            runCatching {
                val pdf = PdfDocument()
                try {
                    val page = pdf.startPage(
                        PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
                    )
                    val canvas = page.canvas

                    val headerBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#111923")
                    }
                    val accentBar = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = when {
                            inspection.outOfServiceDefect -> Color.parseColor("#DC2626")
                            inspection.hasOpenDefects -> Color.parseColor("#D97706")
                            else -> Color.parseColor("#059669")
                        }
                    }
                    val cardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#F8FAFC")
                    }
                    val cardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#CBD5E1")
                        style = Paint.Style.STROKE
                        strokeWidth = 1f
                    }
                    val defectBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#FEF2F2")
                    }
                    val defectStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#FCA5A5")
                        style = Paint.Style.STROKE
                        strokeWidth = 1f
                    }
                    val whiteBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.WHITE
                        textSize = 16.5f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    val whiteSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#CBD5E1")
                        textSize = 10f
                    }
                    val sectionTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#0F172A")
                        textSize = 11f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#475569")
                        textSize = 9f
                    }
                    val valueBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#0F172A")
                        textSize = 10.5f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    val bodyText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#1E293B")
                        textSize = 9.5f
                    }
                    val passBadgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#047857")
                        textSize = 9f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    val defectBadgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#B91C1C")
                        textSize = 9f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    val mutedText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#64748B")
                        textSize = 8.5f
                    }

                    // Header Banner
                    canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 88f, headerBg)
                    canvas.drawRect(0f, 84f, PAGE_WIDTH.toFloat(), 88f, accentBar)

                    val carrierName = driverProfile?.companyName?.takeIf { it.isNotBlank() }
                        ?: carrierProfile.displayCompanyName
                    val mcVal = driverProfile?.mcNumber?.takeIf { it.isNotBlank() } ?: carrierProfile.mcNumber
                    val dotVal = driverProfile?.dotNumber?.takeIf { it.isNotBlank() } ?: carrierProfile.dotNumber

                    canvas.drawText(
                        "DRIVER VEHICLE INSPECTION REPORT (DVIR)",
                        MARGIN,
                        33f,
                        whiteBold,
                    )
                    val carrierLine = listOfNotNull(
                        carrierName.takeIf { it.isNotBlank() },
                        mcVal.takeIf { it.isNotBlank() }?.let { "MC# $it" },
                        dotVal.takeIf { it.isNotBlank() }?.let { "USDOT# $it" },
                    ).joinToString("  •  ")
                    canvas.drawText(carrierLine, MARGIN, 52f, whiteSub)

                    val dateStr = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.US)
                        .format(Date(inspection.inspectionDateMillis))
                    canvas.drawText(
                        "FMCSA 49 CFR 396.11  •  ${inspection.typeEnum.label}  •  $dateStr",
                        MARGIN,
                        70f,
                        whiteSub,
                    )

                    // Status Pill on Right of Header
                    val statusLabel = when {
                        inspection.outOfServiceDefect -> "OUT-OF-SERVICE RISK"
                        inspection.hasOpenDefects -> "DEFECTS NOTED"
                        inspection.statusEnum == DvirStatus.DEFECTS_CORRECTED -> "DEFECTS CORRECTED"
                        else -> "SATISFACTORY"
                    }
                    val pillWidth = 148f
                    val pillRect = RectF(PAGE_WIDTH - MARGIN - pillWidth, 20f, PAGE_WIDTH - MARGIN, 46f)
                    canvas.drawRoundRect(pillRect, 6f, 6f, accentBar)
                    val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.WHITE
                        textSize = 9.5f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        textAlign = Paint.Align.CENTER
                    }
                    canvas.drawText(statusLabel, pillRect.centerX(), pillRect.centerY() + 3.5f, pillTextPaint)

                    var y = 106f
                    val contentWidth = PAGE_WIDTH - MARGIN * 2

                    // Vehicle & Driver Metadata Card
                    val metaRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 76f)
                    canvas.drawRoundRect(metaRect, 8f, 8f, cardBg)
                    canvas.drawRoundRect(metaRect, 8f, 8f, cardStroke)

                    val col1 = MARGIN + 12f
                    val col2 = MARGIN + contentWidth * 0.36f
                    val col3 = MARGIN + contentWidth * 0.68f

                    canvas.drawText("TRACTOR / UNIT", col1, y + 18f, labelPaint)
                    canvas.drawText(inspection.truckName.take(26), col1, y + 32f, valueBold)
                    val vinPlate = listOfNotNull(
                        truck?.plateNumber?.takeIf { it.isNotBlank() }?.let { "Plate: $it" },
                        truck?.vin?.takeIf { it.isNotBlank() }?.let { "VIN: ${it.takeLast(8)}" },
                    ).joinToString(" · ").ifBlank { inspection.presetEnum.label }
                    canvas.drawText(vinPlate.take(30), col1, y + 46f, mutedText)

                    canvas.drawText("ODOMETER & TRAILER", col2, y + 18f, labelPaint)
                    canvas.drawText("${formatNumber(inspection.odometerMiles)} mi", col2, y + 32f, valueBold)
                    val trailerLine = inspection.trailerNumber?.takeIf { it.isNotBlank() }
                        ?.let { "Trailer: $it" }
                        ?: if (inspection.presetEnum.includesTrailer) "Trailer: Attached" else "Bobtail / Solo"
                    canvas.drawText(trailerLine.take(26), col2, y + 46f, mutedText)

                    canvas.drawText("DRIVER & LOCATION", col3, y + 18f, labelPaint)
                    canvas.drawText(inspection.driverName.ifBlank { "Driver" }.take(24), col3, y + 32f, valueBold)
                    val locLine = inspection.locationLabel?.takeIf { it.isNotBlank() } ?: "Location not specified"
                    canvas.drawText(locLine.take(26), col3, y + 46f, mutedText)

                    val cdlLine = listOfNotNull(
                        driverProfile?.cdlNumber?.takeIf { it.isNotBlank() }?.let { "CDL# $it" },
                        driverProfile?.cdlState?.takeIf { it.isNotBlank() }?.let { "State: $it" },
                        "Preset: ${inspection.presetEnum.label}",
                    ).joinToString("   •   ")
                    canvas.drawText(cdlLine, col1, y + 64f, mutedText)

                    y += 94f

                    // Checklist Table (2 columns)
                    val presetItems = DvirChecklistCatalog.itemsForPreset(inspection.presetEnum)
                    val extraDefectItems = inspection.defectItemIds
                        .filter { id -> presetItems.none { it.id == id } }
                        .mapNotNull { DvirChecklistCatalog.itemById(it) }
                    val displayItems = (presetItems + extraDefectItems).distinctBy { it.id }

                    canvas.drawText(
                        "INSPECTION CHECKLIST (${inspection.checkedItemIds.size} Passed  •  ${inspection.defectItemIds.size} Defect(s))",
                        MARGIN,
                        y,
                        sectionTitle,
                    )
                    y += 12f

                    val halfCount = (displayItems.size + 1) / 2
                    val rowH = 22f
                    val colGap = 12f
                    val colW = (contentWidth - colGap) / 2f
                    val tableHeight = halfCount * rowH + 14f
                    val tableRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + tableHeight)
                    canvas.drawRoundRect(tableRect, 8f, 8f, cardBg)
                    canvas.drawRoundRect(tableRect, 8f, 8f, cardStroke)

                    val checkedSet = inspection.checkedItemIds.toSet()
                    val defectSet = inspection.defectItemIds.toSet()

                    displayItems.forEachIndexed { idx, item ->
                        val isRight = idx >= halfCount
                        val row = if (isRight) idx - halfCount else idx
                        val xLeft = MARGIN + 10f + if (isRight) colW + colGap else 0f
                        val rowY = y + 20f + row * rowH

                        val isDefect = item.id in defectSet
                        val isPassed = item.id in checkedSet && !isDefect
                        val badge = when {
                            isDefect && item.outOfServiceRisk -> "[OOS DEFECT]"
                            isDefect -> "[DEFECT]"
                            isPassed -> "[PASS]"
                            else -> "[ -- ]"
                        }
                        val badgePaint = when {
                            isDefect -> defectBadgePaint
                            isPassed -> passBadgePaint
                            else -> mutedText
                        }
                        canvas.drawText(badge, xLeft, rowY, badgePaint)
                        val labelOffset = if (isDefect && item.outOfServiceRisk) 74f else 52f
                        canvas.drawText(item.label.take(30), xLeft + labelOffset, rowY, bodyText)
                    }

                    y += tableHeight + 18f

                    // Defect Notes & Corrective Action Box
                    canvas.drawText("DEFECT NOTES & MECHANIC / REPAIR CERTIFICATION", MARGIN, y, sectionTitle)
                    y += 12f

                    val hasDefectsOrNotes = inspection.defectItemIds.isNotEmpty() || !inspection.defectNotes.isNullOrBlank()
                    val notesRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 114f)
                    canvas.drawRoundRect(notesRect, 8f, 8f, if (inspection.hasOpenDefects) defectBg else cardBg)
                    canvas.drawRoundRect(notesRect, 8f, 8f, if (inspection.hasOpenDefects) defectStroke else cardStroke)

                    var ny = y + 18f
                    if (hasDefectsOrNotes) {
                        val defectSummary = if (inspection.defectLabels.isNotEmpty()) {
                            "Defects: ${inspection.defectLabels.joinToString(", ")}"
                        } else {
                            "Defect Notes:"
                        }
                        wrapPdfLine(defectSummary, 88).take(2).forEach { line ->
                            canvas.drawText(line, MARGIN + 12f, ny, defectBadgePaint)
                            ny += 13f
                        }
                        val driverNotes = inspection.defectNotes?.takeIf { it.isNotBlank() }
                            ?: "No additional defect remarks entered."
                        wrapPdfLine("Remarks: $driverNotes", 92).take(2).forEach { line ->
                            canvas.drawText(line, MARGIN + 12f, ny, bodyText)
                            ny += 13f
                        }
                    } else {
                        canvas.drawText(
                            "No defects or deficiencies discovered by or reported to the driver.",
                            MARGIN + 12f,
                            ny,
                            passBadgePaint,
                        )
                        ny += 16f
                    }

                    val repairLine = when {
                        inspection.statusEnum == DvirStatus.DEFECTS_CORRECTED ->
                            "Corrective Action: ${inspection.correctiveActionNotes.orEmpty()} (Signed: ${inspection.mechanicSignOff.orEmpty()})"
                        inspection.hasOpenDefects ->
                            "Corrective Action: Pending mechanic / shop sign-off before next dispatch if OOS."
                        else ->
                            "Corrective Action: Not required — vehicle certified satisfactory."
                    }
                    wrapPdfLine(repairLine, 92).take(2).forEach { line ->
                        canvas.drawText(line, MARGIN + 12f, ny + 4f, bodyText)
                        ny += 13f
                    }

                    y += 132f

                    // Optional AI DOT Tips Section
                    if (aiTips != null && y < PAGE_HEIGHT - 165f) {
                        canvas.drawText(
                            "AI DOT ROADSIDE & SAFETY INSIGHTS (${aiTips.readinessBadge} · ${aiTips.safetyScore}/100)",
                            MARGIN,
                            y,
                            sectionTitle,
                        )
                        y += 12f
                        val aiRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 84f)
                        canvas.drawRoundRect(aiRect, 8f, 8f, cardBg)
                        canvas.drawRoundRect(aiRect, 8f, 8f, cardStroke)
                        var ay = y + 17f
                        wrapPdfLine(aiTips.headlineSummary, 92).take(2).forEach { line ->
                            canvas.drawText(line, MARGIN + 12f, ay, bodyText)
                            ay += 13f
                        }
                        (aiTips.oosRiskAlerts + aiTips.roadsideTips).take(3).forEach { tip ->
                            wrapPdfLine("• $tip", 92).take(1).forEach { line ->
                                canvas.drawText(line, MARGIN + 12f, ay, mutedText)
                                ay += 12f
                            }
                        }
                        y += 98f
                    }

                    // Driver Certification Block (pinned near bottom)
                    val certY = (PAGE_HEIGHT - 96f).coerceAtLeast(y + 4f)
                    val certRect = RectF(MARGIN, certY, PAGE_WIDTH - MARGIN, certY + 54f)
                    canvas.drawRoundRect(certRect, 8f, 8f, cardBg)
                    canvas.drawRoundRect(certRect, 8f, 8f, cardStroke)
                    canvas.drawText("DRIVER CERTIFICATION (49 CFR 396.11)", MARGIN + 12f, certY + 17f, sectionTitle)
                    canvas.drawText(
                        "Condition of vehicle is ${inspection.statusEnum.label}. Driver Signature: ${inspection.driverName.ifBlank { "Driver" }} (${if (inspection.driverCertified) "Electronically Certified" else "Uncertified"})",
                        MARGIN + 12f,
                        certY + 34f,
                        bodyText,
                    )
                    canvas.drawText(
                        "Timestamp: $dateStr  •  Record ID: ${inspection.id.ifBlank { "DRAFT" }}",
                        MARGIN + 12f,
                        certY + 47f,
                        mutedText,
                    )

                    // Footer
                    canvas.drawText(
                        "Generated by Truck Ledger — Developed by a truck driver, with truckers in mind.",
                        MARGIN,
                        PAGE_HEIGHT - 20f,
                        mutedText,
                    )

                    pdf.finishPage(page)

                    val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
                    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date(inspection.inspectionDateMillis))
                    val safeTruck = inspection.truckName.replace(Regex("[^a-zA-Z0-9]+"), "_").take(24)
                    val outFile = File(reportsDir, "TruckLedger_DVIR_${safeTruck}_$stamp.pdf")
                    FileOutputStream(outFile).use { out -> pdf.writeTo(out) }
                    outFile
                } finally {
                    pdf.close()
                }
            }
        }

        return fileResult.mapCatching { file ->
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_SUBJECT,
                    "DVIR ${inspection.typeEnum.label} — ${inspection.truckName} (${inspection.statusEnum.shortLabel})",
                )
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Attached is my ${inspection.typeEnum.label} DVIR for ${inspection.truckName} (${formatNumber(inspection.odometerMiles)} mi) — ${inspection.statusEnum.label}.",
                )
                clipData = ClipData.newRawUri(null, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share DVIR Inspection PDF").apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(chooser)
            file.name
        }
    }

    private fun wrapPdfLine(text: String, maxChars: Int): List<String> {
        val words = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return emptyList()
        val result = mutableListOf<String>()
        var current = StringBuilder()
        words.forEach { word ->
            if (current.isEmpty()) {
                current.append(word)
            } else if (current.length + 1 + word.length <= maxChars) {
                current.append(' ').append(word)
            } else {
                result.add(current.toString())
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) result.add(current.toString())
        return result
    }
}
