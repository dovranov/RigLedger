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
import com.example.ai.RoadModeAiAuditResult
import com.example.viewmodel.FleetUiData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates a one-page shareable Weekly Road Operations & Cab Brief PDF
 * via Android's built-in PdfDocument + FileProvider (zero storage permissions).
 */
object RoadBriefExporter {

    private const val PAGE_WIDTH = 612
    private const val PAGE_HEIGHT = 792
    private const val MARGIN = 40f

    suspend fun exportAndShareRoadBriefPdf(
        context: Context,
        config: RoadModeConfig,
        fleetData: FleetUiData,
        carrierProfile: CarrierInvoiceProfile,
        aiAudit: RoadModeAiAuditResult? = null,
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
                        color = Color.parseColor("#D97706")
                    }
                    val cardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#F5F7FA")
                    }
                    val cardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#DCE3EC")
                        style = Paint.Style.STROKE
                        strokeWidth = 1f
                    }
                    val whiteBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.WHITE
                        textSize = 18f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    val whiteSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#CBD5E1")
                        textSize = 10.5f
                    }
                    val sectionTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#0F172A")
                        textSize = 12f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#475569")
                        textSize = 10f
                    }
                    val valueBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#0F172A")
                        textSize = 13f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    val emeraldBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#047857")
                        textSize = 13f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    val bodyText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#1E293B")
                        textSize = 10f
                    }
                    val mutedText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#64748B")
                        textSize = 9f
                    }

                    // Top Dark Header Banner
                    canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 96f, headerBg)
                    canvas.drawRect(0f, 92f, PAGE_WIDTH.toFloat(), 96f, accentBar)

                    val dateStamp = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.US).format(Date())
                    canvas.drawText(
                        "${carrierProfile.displayCompanyName} — Road Operations Brief",
                        MARGIN,
                        38f,
                        whiteBold,
                    )
                    val mcDot = listOfNotNull(
                        carrierProfile.mcNumber.takeIf { it.isNotBlank() }?.let { "MC# $it" },
                        carrierProfile.dotNumber.takeIf { it.isNotBlank() }?.let { "USDOT# $it" },
                        "Preset: ${config.preset.label}",
                    ).joinToString("  •  ")
                    canvas.drawText(mcDot, MARGIN, 58f, whiteSub)
                    canvas.drawText("Generated $dateStamp  •  Period: ${fleetData.periodDisplayLabel.ifBlank { "Current" }}", MARGIN, 76f, whiteSub)

                    var y = 118f
                    val contentWidth = PAGE_WIDTH - MARGIN * 2

                    // 4 KPI Summary Tiles
                    val tileGap = 10f
                    val tileW = (contentWidth - tileGap * 3) / 4f
                    val tileH = 56f
                    val cpm = fleetData.costPerMileProfile
                    val kpis = listOf(
                        Triple("Driver Take-Home", formatCurrency(fleetData.periodDriverTakeHomeCents), true),
                        Triple("Period Expenses", formatCurrency(fleetData.periodTotalCents), false),
                        Triple("Net Profit", formatSignedCurrency(fleetData.periodNetProfitCents), fleetData.periodNetProfitCents >= 0L),
                        Triple("Break-Even CPM", String.format(Locale.US, "$%.2f/mi", cpm.breakEvenCpm), false),
                    )
                    kpis.forEachIndexed { index, (lbl, valStr, isGreen) ->
                        val left = MARGIN + index * (tileW + tileGap)
                        val rect = RectF(left, y, left + tileW, y + tileH)
                        canvas.drawRoundRect(rect, 8f, 8f, cardBg)
                        canvas.drawRoundRect(rect, 8f, 8f, cardStroke)
                        canvas.drawText(lbl, left + 10f, y + 20f, labelPaint)
                        canvas.drawText(valStr, left + 10f, y + 41f, if (isGreen) emeraldBold else valueBold)
                    }
                    y += tileH + 22f

                    // Road Mode Setup & Pinned Dock Section
                    canvas.drawText("ACTIVE ROAD COMMAND CONFIGURATION", MARGIN, y, sectionTitle)
                    y += 16f
                    val setupBoxH = if (config.cabFocusNote.isNotBlank()) 76f else 58f
                    val setupRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + setupBoxH)
                    canvas.drawRoundRect(setupRect, 8f, 8f, cardBg)
                    canvas.drawRoundRect(setupRect, 8f, 8f, cardStroke)
                    canvas.drawText(
                        "Preset: ${config.preset.label}   •   Big-Button Cab Mode: ${if (config.bigButtonCabMode) "Enabled" else "Standard"}",
                        MARGIN + 12f,
                        y + 20f,
                        bodyText,
                    )
                    canvas.drawText(
                        "Quick-Launch Dock: ${config.effectiveQuickActions.joinToString("  |  ") { it.label }}",
                        MARGIN + 12f,
                        y + 39f,
                        bodyText,
                    )
                    if (config.cabFocusNote.isNotBlank()) {
                        canvas.drawText(
                            "Cab Focus Note: ${config.cabFocusNote.take(85)}",
                            MARGIN + 12f,
                            y + 58f,
                            labelPaint,
                        )
                    }
                    y += setupBoxH + 22f

                    // Operations & Compliance Readiness Snapshot
                    canvas.drawText("WEEKLY OPERATIONS & COMPLIANCE SNAPSHOT", MARGIN, y, sectionTitle)
                    y += 16f
                    val broker = fleetData.brokerLaneSummary
                    val vault = fleetData.complianceVaultSummary
                    val opsLines = listOf(
                        "Broker Receivables: ${formatCurrency(broker.totalPendingReceivablesCents)} pending (${broker.pendingInvoiceCount} loads) · ${broker.overdueInvoiceCount} overdue (${formatCurrency(broker.overdueReceivablesCents)})",
                        "DOT Cab-Card Vault: ${vault.totalCount} documents tracked · ${vault.expiredCount} expired · ${vault.expiringSoonCount} expiring soon · ${vault.missingPhotoCount} without photo",
                        "PM & DOT Maintenance: ${fleetData.overdueMaintenanceCount} overdue items · ${fleetData.dueSoonMaintenanceCount} due soon · ${fleetData.trucks.count { !it.archived }} active trucks",
                        "Unpaid Monthly Bills: ${fleetData.unpaidBillsThisMonth.size} bills totaling ${formatCurrency(fleetData.unpaidBillsTotalCents)}",
                    )
                    val opsH = opsLines.size * 20f + 16f
                    val opsRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + opsH)
                    canvas.drawRoundRect(opsRect, 8f, 8f, cardBg)
                    canvas.drawRoundRect(opsRect, 8f, 8f, cardStroke)
                    var oy = y + 22f
                    opsLines.forEach { line ->
                        canvas.drawText("•  $line", MARGIN + 12f, oy, bodyText)
                        oy += 20f
                    }
                    y += opsH + 22f

                    // AI Road Audit Tips (if available)
                    if (aiAudit != null) {
                        canvas.drawText(
                            "AI ROAD AUDIT — ${aiAudit.readinessBadge.uppercase(Locale.US)} (${aiAudit.readinessScore}/100)",
                            MARGIN,
                            y,
                            sectionTitle,
                        )
                        y += 16f
                        val wrappedLines = buildList {
                            addAll(wrapPdfLine(aiAudit.headlineSummary, 88))
                            aiAudit.workflowTips.take(3).forEach { tip ->
                                addAll(wrapPdfLine("Tip: $tip", 88))
                            }
                            aiAudit.priorityAlerts.take(2).forEach { alert ->
                                addAll(wrapPdfLine("Check: $alert", 88))
                            }
                            addAll(wrapPdfLine("Next Action: ${aiAudit.nextBestAction}", 88))
                        }.take(14)

                        val aiH = wrappedLines.size * 16f + 18f
                        val aiRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, (y + aiH).coerceAtMost(PAGE_HEIGHT - 56f))
                        canvas.drawRoundRect(aiRect, 8f, 8f, cardBg)
                        canvas.drawRoundRect(aiRect, 8f, 8f, cardStroke)
                        var ay = y + 20f
                        wrappedLines.forEach { line ->
                            if (ay < PAGE_HEIGHT - 64f) {
                                canvas.drawText(line, MARGIN + 12f, ay, bodyText)
                                ay += 16f
                            }
                        }
                    }

                    // Footer
                    canvas.drawText(
                        "Generated with Truck Ledger  •  Road Command & Tools Hub Brief",
                        MARGIN,
                        PAGE_HEIGHT - 24f,
                        mutedText,
                    )

                    pdf.finishPage(page)

                    val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
                    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                    val outFile = File(reportsDir, "TruckLedger_RoadBrief_$stamp.pdf")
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
                putExtra(Intent.EXTRA_SUBJECT, "${carrierProfile.displayCompanyName} — Road Operations Brief")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Attached is my Truck Ledger Road Operations Brief (${config.preset.label} preset).",
                )
                clipData = ClipData.newRawUri(null, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share Road Operations Brief PDF").apply {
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
