package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.ExpenseCategory
import com.example.data.PaymentMethod
import com.example.data.formatCurrency
import com.example.data.formatMonthLabel
import com.example.data.formatNumber
import com.example.data.formatPercent
import com.example.viewmodel.FleetUiData
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private const val TAG = "FleetAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_BITMAP_EDGE_PX = 1280

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class ParsedExpenseDraft(
    val title: String,
    val amountCents: Long?,
    val category: ExpenseCategory,
    val vendor: String?,
    val gallons: Double?,
    val odometerMiles: Long?,
    val stateCode: String?,
    val paymentMethod: PaymentMethod,
    val notes: String?,
    val taxDeductible: Boolean,
    val recurring: Boolean,
)

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
)

class FleetAiService {

    private val expenseExtractSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string(
                    description = "Short, clear expense title (e.g., 'Pilot Diesel Fill-up', 'Alternator Replacement', 'Monthly Truck Payment')."
                ),
                "amountDollars" to Schema.double(
                    description = "Total expense amount in US dollars as a positive number (e.g., 438.90).",
                    nullable = true,
                ),
                "category" to Schema.enumeration(
                    values = ExpenseCategory.entries.map { it.name },
                    description = "Best matching trucking expense category.",
                ),
                "vendor" to Schema.string(
                    description = "Merchant, truck stop, repair shop, lender, or insurer name if mentioned.",
                    nullable = true,
                ),
                "gallons" to Schema.double(
                    description = "Diesel or fuel gallons purchased, if this is a fuel receipt/note.",
                    nullable = true,
                ),
                "odometerMiles" to Schema.integer(
                    description = "Truck odometer reading in miles if shown.",
                    nullable = true,
                ),
                "stateCode" to Schema.string(
                    description = "Two-letter US state or Canadian province abbreviation for IFTA fuel tracking (e.g., TX, OH).",
                    nullable = true,
                ),
                "paymentMethod" to Schema.enumeration(
                    values = PaymentMethod.entries.map { it.name },
                    description = "Best matching payment method.",
                ),
                "notes" to Schema.string(
                    description = "Brief extra details such as invoice number, DEF amount, or work performed.",
                    nullable = true,
                ),
                "taxDeductible" to Schema.boolean(
                    description = "True if this is a typical business tax-deductible trucking expense."
                ),
                "recurring" to Schema.boolean(
                    description = "True if this is a fixed monthly or recurring bill (truck loan, lease, insurance, ELD)."
                ),
            ),
            optionalProperties = listOf(
                "amountDollars",
                "vendor",
                "gallons",
                "odometerMiles",
                "stateCode",
                "notes",
            ),
        )
    }

    private val extractorSystemInstruction: Content by lazy {
        content {
            text(
                "You are a precision trucking bookkeeping parser for RigLedger. " +
                    "Extract commercial truck expense details accurately from receipt photos or short driver notes. " +
                    "Never invent numbers not present in the input. Leave optional numeric fields null if absent. " +
                    "Map fuel/diesel/DEF/reefer to FUEL, loan/lease notes to MONTHLY_PAYMENT, breakdown/parts/labor to REPAIRS, " +
                    "PM/oil/wash/inspection to MAINTENANCE, tires/alignment to TIRES, insurance to INSURANCE, " +
                    "tolls/scales to TOLLS_SCALES, IFTA/IRP/2290/permits to PERMITS_TAXES, parking/lumper to PARKING_LUMPER, " +
                    "ELD/load board/dispatch/factoring to DISPATCH_SOFTWARE, meals/showers/motels to DRIVER_LODGING."
            )
        }
    }

    private val advisorSystemInstruction: Content by lazy {
        content {
            text(
                "You are the RigLedger Fleet Expense Advisor for owner-operators and small trucking fleets. " +
                    "Give concise, practical, numbers-first advice grounded strictly in the user's real ledger metrics provided in context. " +
                    "Highlight actionable savings on diesel fuel, IFTA tracking, preventive maintenance, monthly fixed commitments, " +
                    "cost-per-mile awareness, and business tax write-off organization. " +
                    "Use short bullet points and clear headings; avoid fluff or legal/tax guarantees (remind users to confirm tax filings with a CPA)."
            )
        }
    }

    private fun createExtractorModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = expenseExtractSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = extractorSystemInstruction,
        )

    private fun createAdvisorModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = advisorSystemInstruction,
        )

    private val primaryExtractorModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW minimizes latency safely.
        createExtractorModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackExtractorModel by lazy {
        createExtractorModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private val primaryAdvisorModel by lazy {
        createAdvisorModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackAdvisorModel by lazy {
        createAdvisorModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    /**
     * Extracts structured truck expense fields from a receipt or invoice photo using multimodal Gemini.
     */
    suspend fun parseExpenseFromReceipt(bitmap: Bitmap): ParsedExpenseDraft {
        val scaledBitmap = scaleBitmapForAi(bitmap)
        val prompt = content {
            image(scaledBitmap)
            text("Extract the truck expense details from this receipt or invoice into the required JSON schema.")
        }
        val jsonString = runWithFallback(primaryExtractorModel, fallbackExtractorModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }
        if (jsonString.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response for this receipt.")
        }
        return parseDraftJson(jsonString)
    }

    /**
     * Extracts structured truck expense fields from a short natural-language driver note.
     */
    suspend fun parseExpenseFromText(rawNote: String): ParsedExpenseDraft {
        val cleanNote = rawNote.trim()
        require(cleanNote.isNotEmpty()) { "Enter a brief note or receipt line to parse." }
        val prompt = "Extract the truck expense details from this driver note:\n$cleanNote"
        val jsonString = runWithFallback(primaryExtractorModel, fallbackExtractorModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }
        if (jsonString.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response.")
        }
        return parseDraftJson(jsonString)
    }

    /**
     * Streams a multi-turn Fleet Expense Advisor reply grounded in live Firestore ledger metrics.
     */
    suspend fun streamAdvisorTurn(
        fleetContextSummary: String,
        history: List<AiChatMessage>,
        userMessage: String,
        onPartialText: (String) -> Unit,
    ): String {
        val chatHistory = buildList {
            add(
                content("user") {
                    text("Here is my live RigLedger fleet expense snapshot:\n$fleetContextSummary")
                }
            )
            add(
                content("model") {
                    text("Got it — I have your live RigLedger fleet metrics ready. What would you like to review?")
                }
            )
            history.forEach { msg ->
                add(content(if (msg.isUser) "user" else "model") { text(msg.text) })
            }
        }

        val fullText = runWithFallback(primaryAdvisorModel, fallbackAdvisorModel) { model ->
            val chat = model.startChat(history = chatHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialText(accumulated.toString())
                }
            }
            accumulated.toString()
        }

        if (fullText.isBlank()) {
            throw IllegalStateException("Model returned an empty response.")
        }
        return fullText
    }

    private fun parseDraftJson(jsonString: String): ParsedExpenseDraft {
        // responseMimeType = "application/json" + responseSchema returns raw valid JSON directly.
        val json = JSONObject(jsonString)
        val title = json.optString("title", "").trim().ifEmpty { "Truck Expense" }.take(100)
        val amountDollars = if (!json.isNull("amountDollars")) {
            json.optDouble("amountDollars", Double.NaN).takeIf { !it.isNaN() && it > 0.0 }
        } else {
            null
        }
        val amountCents = amountDollars?.let { (it * 100.0).roundToLong() }
            ?.takeIf { it in 1L..1_000_000_000L }

        val category = ExpenseCategory.fromRaw(json.optString("category", ExpenseCategory.OTHER.name))
        val paymentMethod = PaymentMethod.fromRaw(
            json.optString("paymentMethod", PaymentMethod.CREDIT_CARD.name)
        )
        val vendor = json.optNullableString("vendor")?.take(80)
        val gallons = if (!json.isNull("gallons")) {
            json.optDouble("gallons", Double.NaN).takeIf { !it.isNaN() && it > 0.0 && it <= 10_000.0 }
        } else {
            null
        }
        val odometerMiles = if (!json.isNull("odometerMiles")) {
            json.optLong("odometerMiles", -1L).takeIf { it in 1L..5_000_000L }
        } else {
            null
        }
        val stateCode = json.optNullableString("stateCode")?.uppercase(Locale.US)?.take(10)
        val notes = json.optNullableString("notes")?.take(400)
        val taxDeductible = json.optBoolean("taxDeductible", true)
        val recurring = json.optBoolean("recurring", category.fixedByDefault)

        return ParsedExpenseDraft(
            title = title,
            amountCents = amountCents,
            category = category,
            vendor = vendor,
            gallons = gallons,
            odometerMiles = odometerMiles,
            stateCode = stateCode,
            paymentMethod = paymentMethod,
            notes = notes,
            taxDeductible = taxDeductible,
            recurring = recurring,
        )
    }

    private fun JSONObject.optNullableString(key: String): String? {
        if (isNull(key)) return null
        return optString(key, "").trim().takeIf { it.isNotEmpty() }
    }

    private fun scaleBitmapForAi(source: Bitmap): Bitmap {
        val largestEdge = max(source.width, source.height)
        if (largestEdge <= MAX_BITMAP_EDGE_PX) return source
        val scale = MAX_BITMAP_EDGE_PX.toFloat() / largestEdge.toFloat()
        val targetW = (source.width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (source.height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }
}

fun buildFleetContextSummary(data: FleetUiData): String {
    val period = data.selectedMonthKey?.let { formatMonthLabel(it) } ?: "All Time"
    return buildString {
        appendLine("Selected Period: $period")
        val avgSplitStr = data.periodAvgDriverPercent?.let { " (avg ${formatPercent(it)} driver take-home)" }.orEmpty()
        appendLine("Gross Load Earnings in Period: ${formatCurrency(data.periodEarningsCents)} across ${data.periodEarnings.size} loads$avgSplitStr")
        appendLine("Driver Take-Home Total: ${formatCurrency(data.periodDriverTakeHomeCents)} (Paid/Factored: ${formatCurrency(data.paidEarningsCents)}, Pending: ${formatCurrency(data.pendingEarningsCents)}; Carrier/Dispatch Share: ${formatCurrency(data.periodCarrierShareCents)})")
        appendLine("Total Expenses in Period: ${formatCurrency(data.periodTotalCents)} (${data.periodExpenses.size} expenses)")
        val marginStr = data.profitMarginPercent?.let { String.format(Locale.US, " (%.1f%% margin)", it) }.orEmpty()
        appendLine("Net Profit (Driver Take-Home minus Expenses): ${formatCurrency(data.periodNetProfitCents)}$marginStr")
        if (data.periodLoadedMiles > 0L) {
            val rpm = data.averageRatePerMile?.let { String.format(Locale.US, "$%.2f/mi gross", it) } ?: "N/A"
            val drpm = data.averageDriverRatePerMile?.let { String.format(Locale.US, ", $%.2f/mi driver", it) }.orEmpty()
            appendLine("Loaded Miles & Rate: ${formatNumber(data.periodLoadedMiles)} mi ($rpm$drpm)")
        }
        appendLine("Fixed / Recurring Spend: ${formatCurrency(data.fixedSpendCents)}")
        appendLine("Operating / Variable Spend: ${formatCurrency(data.operatingSpendCents)}")
        appendLine("Tax-Deductible Spend: ${formatCurrency(data.taxDeductibleCents)}")
        val fuelRate = data.averageFuelPricePerGallon?.let {
            String.format(Locale.US, "$%.2f/gal", it)
        } ?: "N/A"
        appendLine(
            "Fuel Summary: ${formatCurrency(data.fuelSpendCents)}, " +
                "${String.format(Locale.US, "%.1f", data.fuelTotalGallons)} gal, avg $fuelRate"
        )
        appendLine(
            "Scheduled Monthly Bills Commitment: ${formatCurrency(data.monthlyCommitmentCents)}/mo " +
                "(${data.unpaidBillsThisMonth.size} unpaid this month totaling ${formatCurrency(data.unpaidBillsTotalCents)})"
        )
        if (data.categoryBreakdown.isNotEmpty()) {
            appendLine("Top Categories:")
            data.categoryBreakdown.take(6).forEach { item ->
                val pct = (item.shareFraction * 100f).toInt()
                appendLine("- ${item.category.label}: ${formatCurrency(item.totalCents)} ($pct%, ${item.count} entries)")
            }
        }
        if (data.truckSummaries.isNotEmpty()) {
            appendLine("Trucks in Fleet (${data.truckSummaries.size}):")
            data.truckSummaries.take(8).forEach { s ->
                appendLine(
                    "- ${s.truck.name} (${formatNumber(s.truck.odometerMiles)} mi, " +
                        "note ${formatCurrency(s.truck.monthlyPaymentCents)}/mo): " +
                        "total ${formatCurrency(s.totalSpendCents)}, fuel ${formatCurrency(s.fuelSpendCents)}, " +
                        "repairs/PM ${formatCurrency(s.repairsSpendCents)}"
                )
            }
        }
        if (data.sixMonthTrend.isNotEmpty()) {
            val trendLine = data.sixMonthTrend.joinToString(", ") {
                "${it.monthKey}: ${formatCurrency(it.totalCents)}"
            }
            appendLine("6-Month Trend: $trendLine")
        }
    }
}
