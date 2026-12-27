package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.DriverPayStructure
import com.example.data.DriverSettlement
import com.example.data.DvirChecklistCatalog
import com.example.data.DvirInspection
import com.example.data.EarningCategory
import com.example.data.ExpenseCategory
import com.example.data.MaintenanceItem
import com.example.data.PaymentMethod
import com.example.data.RoadModeConfig
import com.example.data.RoadModePreset
import com.example.data.SettlementStatus
import com.example.data.Truck
import com.example.data.computeDriverSettlementMath
import com.example.data.formatCurrency
import com.example.data.formatDateShort
import com.example.data.formatMonthLabel
import com.example.data.formatNumber
import com.example.data.formatPercent
import com.example.viewmodel.FleetUiData
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerateContentResponse
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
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
const val MAX_UPLOAD_DOCUMENT_BYTES = 15L * 1024L * 1024L // 15 MB safety ceiling (< 20 MB inline limit)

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

class FleetAiService {

    private val expenseExtractSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string(
                    description = "Short, clear expense title (e.g., 'Pilot Diesel Fill-up', 'Alternator Replacement')."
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
                "pricePerGallon" to Schema.double(
                    description = "Diesel pump price per gallon in US dollars (e.g., 3.899) if shown on a fuel receipt.",
                    nullable = true,
                ),
                "stateTaxRatePerGallon" to Schema.double(
                    description = "State diesel / IFTA motor fuel excise tax rate per gallon in dollars (e.g., 0.20, 0.741) if printed on the receipt.",
                    nullable = true,
                ),
                "stateFuelTaxDollars" to Schema.double(
                    description = "Total state motor fuel / IFTA tax amount in US dollars if itemized on the fuel receipt.",
                    nullable = true,
                ),
                "defGallons" to Schema.double(
                    description = "DEF (Diesel Exhaust Fluid) gallons purchased if itemized alongside diesel.",
                    nullable = true,
                ),
                "fuelCardProgram" to Schema.string(
                    description = "Fuel card or truck stop loyalty network detected on the receipt (e.g., 'Pilot Flying J', 'Love\\'s', 'TA / Petro', 'RTS Fuel Card', 'Mudflap', 'EFS / Comdata', 'WEX').",
                    nullable = true,
                ),
                "odometerMiles" to Schema.integer(
                    description = "Truck odometer reading in miles if shown.",
                    nullable = true,
                ),
                "stateCode" to Schema.string(
                    description = "Two-letter US state or Canadian province abbreviation for IFTA fuel tracking (read from station city/state header).",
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
                "amountDollars", "vendor", "gallons", "pricePerGallon",
                "stateTaxRatePerGallon", "stateFuelTaxDollars", "defGallons",
                "fuelCardProgram", "odometerMiles", "stateCode", "notes",
            ),
        )
    }

    private val earningExtractSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string(
                    description = "Short, clear load or earning title (e.g., 'Dallas TX → Atlanta GA Load', 'Detention Pay - TQL #4491')."
                ),
                "amountDollars" to Schema.double(
                    description = "Gross linehaul or total earning amount in US dollars as a positive number (e.g., 2450.00).",
                    nullable = true,
                ),
                "category" to Schema.enumeration(
                    values = EarningCategory.entries.map { it.name },
                    description = "Best matching trucking earning category (FREIGHT_LOAD, FUEL_SURCHARGE, DETENTION, LAYOVER, LUMPER_REIMBURSEMENT, BONUS_INCENTIVE, OTHER).",
                ),
                "brokerOrClient" to Schema.string(
                    description = "Freight broker, shipper, carrier, or factoring company name if shown (e.g., 'TQL', 'C.H. Robinson').",
                    nullable = true,
                ),
                "loadNumber" to Schema.string(
                    description = "Load #, PRO #, Confirmation #, or Reference # if present.",
                    nullable = true,
                ),
                "originState" to Schema.string(
                    description = "Two-letter US state or Canadian province abbreviation for pickup/origin (e.g., 'TX').",
                    nullable = true,
                ),
                "destinationState" to Schema.string(
                    description = "Two-letter US state or Canadian province abbreviation for delivery/destination (e.g., 'GA').",
                    nullable = true,
                ),
                "loadedMiles" to Schema.integer(
                    description = "Total loaded miles if shown or clearly stated.",
                    nullable = true,
                ),
                "driverSharePercent" to Schema.double(
                    description = "Driver or owner-operator take-home percentage (0-100) if stated (e.g., 80, 88, 100).",
                    nullable = true,
                ),
                "status" to Schema.enumeration(
                    values = SettlementStatus.entries.map { it.name },
                    description = "Settlement status: PENDING for rate confirmations/unpaid loads, PAID for paid settlements/remittances, FACTORED for factored loads.",
                    nullable = true,
                ),
                "notes" to Schema.string(
                    description = "Brief extra details such as pickup/delivery cities, fuel surcharge breakdown, detention terms, or commodity.",
                    nullable = true,
                ),
            ),
            optionalProperties = listOf(
                "amountDollars", "brokerOrClient", "loadNumber", "originState",
                "destinationState", "loadedMiles", "driverSharePercent", "status", "notes",
            ),
        )
    }

    private val documentAnalyzeSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "documentType" to Schema.enumeration(
                    values = AnalyzedDocumentType.entries.map { it.name },
                    description = "Type of trucking document uploaded.",
                ),
                "title" to Schema.string(
                    description = "Short descriptive title for the document or transaction (max 80 chars).",
                ),
                "summary" to Schema.string(
                    description = "Concise 2-3 sentence summary of the document's key figures, parties, and terms.",
                ),
                "keyPoints" to Schema.array(
                    items = Schema.string(description = "A concise takeaway or line item from the document."),
                    description = "3 to 6 concrete bullet takeaways with exact dollar figures, dates, or clauses.",
                ),
                "suggestedRecordType" to Schema.enumeration(
                    values = SuggestedRecordType.entries.map { it.name },
                    description = "EXPENSE for receipts/invoices/bills, EARNING for rate confirmations/settlements, NONE otherwise.",
                ),
                "totalAmountDollars" to Schema.double(
                    description = "Primary total dollar amount (gross rate for load/settlement, or total paid for expense).",
                    nullable = true,
                ),
                "vendorOrBroker" to Schema.string(
                    description = "Vendor/shop name (for expenses) or broker/shipper name (for loads/settlements).",
                    nullable = true,
                ),
                "expenseCategory" to Schema.enumeration(
                    values = ExpenseCategory.entries.map { it.name },
                    description = "Best matching expense category if this is an expense document.",
                    nullable = true,
                ),
                "earningCategory" to Schema.enumeration(
                    values = EarningCategory.entries.map { it.name },
                    description = "Best matching earning category if this is a load or settlement document.",
                    nullable = true,
                ),
                "gallons" to Schema.double(
                    description = "Total diesel gallons if shown on a fuel invoice or IFTA sheet.",
                    nullable = true,
                ),
                "loadedMiles" to Schema.integer(
                    description = "Total loaded miles if shown on a rate confirmation or settlement.",
                    nullable = true,
                ),
                "originState" to Schema.string(
                    description = "2-letter US state abbreviation for pickup/origin if shown.",
                    nullable = true,
                ),
                "destinationState" to Schema.string(
                    description = "2-letter US state abbreviation for delivery/destination if shown.",
                    nullable = true,
                ),
                "loadNumber" to Schema.string(
                    description = "Load #, PRO #, or Reference # if shown.",
                    nullable = true,
                ),
                "driverSharePercent" to Schema.double(
                    description = "Driver take-home percentage (0-100) if stated on a settlement sheet.",
                    nullable = true,
                ),
                "notes" to Schema.string(
                    description = "Important notes such as invoice number, detention terms, or fuel surcharge details.",
                    nullable = true,
                ),
            ),
            optionalProperties = listOf(
                "totalAmountDollars", "vendorOrBroker", "expenseCategory", "earningCategory",
                "gallons", "loadedMiles", "originState", "destinationState", "loadNumber",
                "driverSharePercent", "notes",
            ),
        )
    }

    private val smartSearchSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "summaryInsight" to Schema.string(
                    description = "One concise sentence summarizing what was found and total dollar impact if applicable."
                ),
                "matches" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "recordType" to Schema.enumeration(
                                values = SmartMatchRecordType.entries.map { it.name },
                                description = "The type of matched record from the catalog.",
                            ),
                            "recordId" to Schema.string(
                                description = "Exact recordId copied verbatim from the provided catalog."
                            ),
                            "relevanceScore" to Schema.integer(
                                description = "Semantic relevance score from 1 to 100."
                            ),
                            "matchReason" to Schema.string(
                                description = "Short explanation (max 90 chars) of why this entry matches the user's query."
                            ),
                        )
                    ),
                    description = "Up to 12 most semantically relevant records ranked highest score first.",
                ),
            )
        )
    }

    private val extractorSystemInstruction: Content by lazy {
        content {
            text(
                "You are a precision trucking bookkeeping parser for Truck Ledger. " +
                    "Extract commercial truck expense details accurately from receipt photos or short driver notes. " +
                    "Never invent numbers not present in the input. Leave optional numeric fields null if absent."
            )
        }
    }

    private val earningExtractorSystemInstruction: Content by lazy {
        content {
            text(
                "You are a precision commercial trucking load & settlement parser for Truck Ledger. " +
                    "Extract freight load earnings, broker rate confirmations, carrier settlement sheets, BOLs, " +
                    "detention/layover pay, and quick dispatch text notes into the structured JSON schema. " +
                    "Never invent dollar amounts, miles, or percentages not present in the input; leave optional fields null if absent. " +
                    "For settlement status: use PENDING for rate confirmations or open invoices, PAID for completed settlement payouts/direct deposits, " +
                    "and FACTORED when a factoring company advance or purchase notice is indicated."
            )
        }
    }

    private val documentAnalyzerSystemInstruction: Content by lazy {
        content {
            text(
                "You are an expert commercial trucking document analyst for Truck Ledger. " +
                    "Analyze PDF, Word (.docx), Excel (.xlsx), PowerPoint (.pptx), CSV, and image files such as broker rate confirmations, " +
                    "carrier settlement sheets, diesel/shop invoices, and IFTA spreadsheets. " +
                    "Extract exact numbers and never fabricate dollar amounts, miles, or percentages not present in the file."
            )
        }
    }

    private val settlementAuditSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "verdictLabel" to Schema.string(
                    description = "Short 2-4 word status badge (e.g., 'Balanced Payout', 'High Deduction Load', 'Strong Driver Rate', 'Needs Audit Review')."
                ),
                "healthScore" to Schema.integer(
                    description = "Overall settlement fairness & sustainability score from 1 to 100."
                ),
                "headlineSummary" to Schema.string(
                    description = "Concise 2-sentence numbers-first assessment covering net pay, effective rate per mile, and carrier margin."
                ),
                "rateCoachingTips" to Schema.array(
                    items = Schema.string(description = "Actionable, specific rate or pay-structure coaching tip."),
                    description = "2 to 4 concrete coaching tips referencing the actual gross, split/CPM, truck fixed cost, or market benchmarks."
                ),
                "auditRedFlags" to Schema.array(
                    items = Schema.string(description = "Specific payroll, 1099/W-2, deduction, or FMCSA 49 CFR 376.12 Truth-in-Leasing audit check."),
                    description = "1 to 4 practical audit checks or red flags (e.g., deduction documentation, escrow transparency, fuel advance ratio, negative net pay)."
                ),
                "suggestedAction" to Schema.string(
                    description = "Single highest-impact next step the owner-operator or fleet manager should take before issuing this settlement."
                ),
            ),
        )
    }

    private val roadAuditSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "readinessBadge" to Schema.string(
                    description = "Short 2-3 word status badge (e.g., 'Road Ready', 'Cash Flow Alert', 'DOT Check Due', 'Strong Week')."
                ),
                "readinessScore" to Schema.integer(
                    description = "Overall road readiness & operational efficiency score from 1 to 100."
                ),
                "headlineSummary" to Schema.string(
                    description = "Concise 2-sentence numbers-first assessment of profit pace, break-even CPM, cash flow, and cab readiness."
                ),
                "workflowTips" to Schema.array(
                    items = Schema.string(description = "Actionable cab workflow, fuel, rate, or logging optimization tip."),
                    description = "2 to 4 specific tips tailored to the driver's live numbers and active Road Mode setup."
                ),
                "priorityAlerts" to Schema.array(
                    items = Schema.string(description = "Urgent alert covering unpaid broker loads, expiring cab-card docs, due bills, or missing receipts."),
                    description = "1 to 3 concise priority audit checks for the week ahead."
                ),
                "recommendedPresetName" to Schema.enumeration(
                    values = RoadModePreset.entries.map { it.name },
                    description = "Best Road Mode preset for this driver's current workload (SOLO_OTR, REGIONAL_LOCAL, SMALL_FLEET, DOT_ROADSIDE)."
                ),
                "nextBestAction" to Schema.string(
                    description = "Single highest-value 60-second action the driver should take right now from the Tools Hub."
                ),
            ),
        )
    }

    private val dvirTipsSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "readinessBadge" to Schema.string(
                    description = "Short 2-3 word DOT status badge (e.g., 'DOT Road Ready', 'OOS Hold Alert', 'Shop Check Advised', 'Fix Before Dispatch')."
                ),
                "safetyScore" to Schema.integer(
                    description = "DOT roadside readiness & mechanical safety score from 1 to 100."
                ),
                "headlineSummary" to Schema.string(
                    description = "Concise 2-sentence assessment of this DVIR under FMCSA 49 CFR 396.11 and CVSA Out-of-Service criteria."
                ),
                "oosRiskAlerts" to Schema.array(
                    items = Schema.string(description = "Specific CVSA Out-of-Service risk or critical FMCSA violation alert to watch for."),
                    description = "1 to 3 concrete OOS risk alerts (or 'No Out-of-Service defects flagged' with top roadside focus)."
                ),
                "roadsideTips" to Schema.array(
                    items = Schema.string(description = "Practical 30-second walk-around or DOT inspection tip tailored to this truck, mileage, and trailer type."),
                    description = "2 to 4 road-ready inspection tips from a veteran trucker / DOT inspector perspective."
                ),
                "recommendedShopAction" to Schema.string(
                    description = "Single clearest next step for repairs, PM scheduling, or roadside documentation."
                ),
            ),
        )
    }

    private val smartSearchSystemInstruction: Content by lazy {
        content {
            text(
                "You are a semantic search and similarity matching engine for a commercial trucking ledger (Truck Ledger). " +
                    "Match records by meaning, trucking synonyms, equipment/maintenance concepts, lanes/states, broker names, and financial intent — not just exact keywords. " +
                    "ONLY return recordId values that appear verbatim in the user's catalog. Rank highest relevance first."
            )
        }
    }

    private val settlementAuditSystemInstruction: Content by lazy {
        content {
            text(
                "You are a veteran commercial trucking payroll advisor, fleet profitability coach, and FMCSA Truth-in-Leasing (49 CFR 376.12) settlement auditor for Truck Ledger. " +
                    "Evaluate weekly driver settlements with exact numbers: check whether the driver's effective $/mile, percentage split, or flat pay is competitive and sustainable against truck fixed costs and carrier margin. " +
                    "Flag high deduction ratios, missing deduction notes, fuel advances, escrow transparency, and 1099 vs W-2 documentation best practices. " +
                    "Be concise, practical, road-ready, and never fabricate figures not provided."
            )
        }
    }

    private val roadAuditSystemInstruction: Content by lazy {
        content {
            text(
                "You are an expert owner-operator dispatch coach and road-readiness auditor for Truck Ledger. " +
                    "Review the driver's live fleet snapshot, active Road Mode preset, pinned quick actions, break-even CPM, " +
                    "unpaid broker invoices, upcoming bills, and DOT cab-card compliance status. " +
                    "Deliver concise, practical, cab-ready audit tips that save time each week and protect net profit. " +
                    "Never invent numbers not present in the provided snapshot."
            )
        }
    }

    private val dvirTipsSystemInstruction: Content by lazy {
        content {
            text(
                "You are a veteran commercial truck mechanic, owner-operator mentor, and FMCSA/CVSA Level I DOT inspection specialist for Truck Ledger. " +
                    "Evaluate the driver's Pre-Trip, Post-Trip, or En-Route DVIR (49 CFR 396.11) using their actual truck mileage, trailer configuration, checked items, noted defects, and open PM items. " +
                    "Clearly distinguish CVSA Out-of-Service (OOS) defects that must be repaired before moving the truck from minor items that should be scheduled for shop service. " +
                    "Keep every tip short, practical, and cab-ready. Never fabricate defects or mileage numbers."
            )
        }
    }

    private fun createJsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        instruction: Content,
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        },
        systemInstruction = instruction,
    )

    private fun createGroundedChatModel(
        modelName: String,
        level: ThinkingLevel,
        role: AiChatRole,
        useSearch: Boolean,
        useMaps: Boolean,
    ): GenerativeModel {
        val tools = buildList {
            if (useSearch) add(Tool.googleSearch())
            if (useMaps) add(Tool.googleMaps())
        }
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            tools = tools.ifEmpty { null },
            systemInstruction = content { text(role.systemPrompt) },
        )
    }

    private val primaryExtractorModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW minimizes latency safely.
        createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, expenseExtractSchema, extractorSystemInstruction)
    }

    private val fallbackExtractorModel by lazy {
        createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, expenseExtractSchema, extractorSystemInstruction)
    }

    private val primaryEarningExtractorModel by lazy {
        createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, earningExtractSchema, earningExtractorSystemInstruction)
    }

    private val fallbackEarningExtractorModel by lazy {
        createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, earningExtractSchema, earningExtractorSystemInstruction)
    }

    private val primaryDocumentModel by lazy {
        createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, documentAnalyzeSchema, documentAnalyzerSystemInstruction)
    }

    private val fallbackDocumentModel by lazy {
        createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, documentAnalyzeSchema, documentAnalyzerSystemInstruction)
    }

    private val primarySmartSearchModel by lazy {
        createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, smartSearchSchema, smartSearchSystemInstruction)
    }

    private val fallbackSmartSearchModel by lazy {
        createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, smartSearchSchema, smartSearchSystemInstruction)
    }

    private val primarySettlementAuditModel by lazy {
        createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, settlementAuditSchema, settlementAuditSystemInstruction)
    }

    private val fallbackSettlementAuditModel by lazy {
        createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, settlementAuditSchema, settlementAuditSystemInstruction)
    }

    private val primaryRoadAuditModel by lazy {
        createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, roadAuditSchema, roadAuditSystemInstruction)
    }

    private val fallbackRoadAuditModel by lazy {
        createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, roadAuditSchema, roadAuditSystemInstruction)
    }

    private val primaryDvirTipsModel by lazy {
        createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, dvirTipsSchema, dvirTipsSystemInstruction)
    }

    private val fallbackDvirTipsModel by lazy {
        createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, dvirTipsSchema, dvirTipsSystemInstruction)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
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
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun parseExpenseFromReceipt(bitmap: Bitmap): ParsedExpenseDraft {
        val scaledBitmap = scaleBitmapForAi(bitmap)
        val prompt = content {
            image(scaledBitmap)
            text("Extract the truck expense details from this receipt or invoice into the required JSON schema.")
        }
        val jsonString = streamStructuredJson(primaryExtractorModel, fallbackExtractorModel, prompt)
        return parseDraftJson(jsonString)
    }

    suspend fun parseFuelStopFromReceipt(bitmap: Bitmap): ParsedExpenseDraft {
        val scaledBitmap = scaleBitmapForAi(bitmap)
        val prompt = content {
            image(scaledBitmap)
            text(
                "Analyze this commercial diesel fuel receipt for an owner-operator IFTA log. " +
                    "Extract exact diesel gallons, pump pricePerGallon, total amountDollars, " +
                    "2-letter US state or Canadian province stateCode from the truck stop address, " +
                    "any printed stateTaxRatePerGallon or stateFuelTaxDollars, defGallons if present, " +
                    "odometerMiles/hub reading, truck stop vendor name, and fuelCardProgram (Pilot Flying J, Love's, TA / Petro, RTS, Mudflap, EFS/Comdata, WEX). " +
                    "Set category to FUEL and return strict JSON."
            )
        }
        val jsonString = streamStructuredJson(primaryExtractorModel, fallbackExtractorModel, prompt)
        return parseDraftJson(jsonString).copy(category = ExpenseCategory.FUEL)
    }

    suspend fun parseExpenseFromText(rawNote: String): ParsedExpenseDraft {
        val cleanNote = rawNote.trim()
        require(cleanNote.isNotEmpty()) { "Enter a brief note or receipt line to parse." }
        val prompt = content {
            text("Extract the truck expense details from this driver note:\n$cleanNote")
        }
        val jsonString = streamStructuredJson(primaryExtractorModel, fallbackExtractorModel, prompt)
        return parseDraftJson(jsonString)
    }

    suspend fun parseEarningFromImage(bitmap: Bitmap): ParsedEarningDraft {
        val scaledBitmap = scaleBitmapForAi(bitmap)
        val prompt = content {
            image(scaledBitmap)
            text(
                "Extract the freight load, broker rate confirmation, BOL, or settlement earning details " +
                    "from this photo into the required JSON schema."
            )
        }
        val jsonString = streamStructuredJson(primaryEarningExtractorModel, fallbackEarningExtractorModel, prompt)
        return parseEarningDraftJson(jsonString)
    }

    suspend fun parseEarningFromDocument(document: AttachedDocument): ParsedEarningDraft {
        require(document.bytes.isNotEmpty()) { "Selected file is empty." }
        require(document.sizeBytes <= MAX_UPLOAD_DOCUMENT_BYTES) {
            "File exceeds 15 MB limit. Please select a smaller document."
        }
        val prompt = content {
            inlineData(document.bytes, document.mimeType)
            text(
                "Extract the freight load, broker rate confirmation, or carrier settlement earning details " +
                    "from this file ('${document.fileName}', MIME '${document.mimeType}') into the required JSON schema."
            )
        }
        val jsonString = streamStructuredJson(primaryEarningExtractorModel, fallbackEarningExtractorModel, prompt)
        return parseEarningDraftJson(
            jsonString = jsonString,
            fallbackTitle = document.fileName.substringBeforeLast('.').ifBlank { "Freight Load" },
            sourceFileName = document.fileName,
        )
    }

    suspend fun parseEarningFromText(rawNote: String): ParsedEarningDraft {
        val cleanNote = rawNote.trim()
        require(cleanNote.isNotEmpty()) { "Enter a quick load or settlement note to parse." }
        val prompt = content {
            text("Extract the freight load or trucking earning details from this driver note:\n$cleanNote")
        }
        val jsonString = streamStructuredJson(primaryEarningExtractorModel, fallbackEarningExtractorModel, prompt)
        return parseEarningDraftJson(jsonString)
    }

    /**
     * Analyzes PDF, Word (.docx), Excel (.xlsx), PowerPoint (.pptx), CSV, or image files via inline binary data.
     */
    suspend fun analyzeDocument(document: AttachedDocument): AnalyzedDocumentResult {
        require(document.bytes.isNotEmpty()) { "Selected file is empty." }
        require(document.sizeBytes <= MAX_UPLOAD_DOCUMENT_BYTES) {
            "File exceeds 15 MB limit. Please select a smaller document."
        }
        val prompt = content {
            inlineData(document.bytes, document.mimeType)
            text(
                "Analyze this trucking document ('${document.fileName}', MIME '${document.mimeType}'). " +
                    "Summarize key points, identify whether it is an expense or load/settlement earning, " +
                    "and extract all exact dollar figures, broker/vendor details, miles, gallons, and split percentages into the required JSON schema."
            )
        }
        val jsonString = streamStructuredJson(primaryDocumentModel, fallbackDocumentModel, prompt)
        return parseAnalyzedDocumentJson(jsonString, document.fileName)
    }

    /**
     * Performs AI semantic search & similarity matching across expenses, load earnings, bills, and trucks.
     */
    suspend fun smartSearchFleet(query: String, fleetData: FleetUiData): SmartSearchResult {
        val cleanQuery = query.trim()
        require(cleanQuery.isNotEmpty()) { "Enter a search query." }

        val catalog = buildFleetSearchCatalog(fleetData)
        if (catalog.isBlank()) {
            return SmartSearchResult(
                query = cleanQuery,
                summaryInsight = "Your fleet ledger is empty — log expenses, load earnings, bills, or trucks first.",
                matches = emptyList(),
            )
        }

        val prompt = content {
            text(
                "User semantic search query: \"$cleanQuery\"\n\n" +
                    "Fleet Ledger Catalog:\n$catalog\n\n" +
                    "Return the most semantically relevant matches with accurate relevance scores (1-100) and concise match reasons."
            )
        }
        val jsonString = streamStructuredJson(primarySmartSearchModel, fallbackSmartSearchModel, prompt)
        return parseSmartSearchJson(cleanQuery, jsonString, fleetData)
    }

    /**
     * Audits a weekly driver settlement with Gemini AI Logic, returning structured rate coaching
     * and payroll / Truth-in-Leasing audit tips grounded in the selected truck and fleet context.
     */
    suspend fun auditDriverSettlement(
        settlement: DriverSettlement,
        truck: Truck?,
        fleetContextSummary: String,
    ): SettlementAiAuditResult {
        val math = computeDriverSettlementMath(
            payStructure = settlement.payStructureEnum,
            grossRevenueCents = settlement.grossRevenueCents,
            driverPercent = settlement.driverPercent,
            loadedMiles = settlement.loadedMiles,
            ratePerMileCents = settlement.ratePerMileCents,
            flatPayCents = settlement.flatPayCents,
            bonusAccessorialCents = settlement.bonusAccessorialCents,
            reimbursementCents = settlement.reimbursementCents,
            fuelAdvanceCents = settlement.fuelAdvanceCents,
            escrowDeductionCents = settlement.escrowDeductionCents,
            insuranceDeductionCents = settlement.insuranceDeductionCents,
            otherDeductionCents = settlement.otherDeductionCents,
        )

        val payTerms = when (settlement.payStructureEnum) {
            DriverPayStructure.PERCENT_OF_GROSS ->
                "${formatPercent(settlement.driverPercent)} of ${formatCurrency(settlement.grossRevenueCents)} gross"
            DriverPayStructure.CENTS_PER_MILE ->
                "${formatCurrency(settlement.ratePerMileCents)}/mi x ${formatNumber(settlement.loadedMiles)} loaded miles"
            DriverPayStructure.FLAT_WEEKLY ->
                "Flat weekly base ${formatCurrency(settlement.flatPayCents)}"
        }

        val truckLine = if (truck != null) {
            val weeklyFixed = (truck.monthlyPaymentCents + truck.monthlyInsuranceCents) / 4L
            "Linked Truck: ${truck.name} (${truck.specLine}) | Odometer ${formatNumber(truck.odometerMiles)} mi | " +
                "Monthly note ${formatCurrency(truck.monthlyPaymentCents)} + ins ${formatCurrency(truck.monthlyInsuranceCents)} (~${formatCurrency(weeklyFixed)}/wk fixed)"
        } else {
            "Linked Truck: ${settlement.truckName}"
        }

        val promptText = buildString {
            appendLine("Audit this weekly driver settlement and provide rate coaching + compliance/payroll audit tips:")
            appendLine("Driver: ${settlement.driverName.ifBlank { "Driver" }} | Settlement #: ${settlement.settlementNumber.ifBlank { "Draft" }} | Period: ${settlement.periodRangeLabel}")
            appendLine(truckLine)
            appendLine("Pay Structure: ${settlement.payStructureEnum.label} ($payTerms)")
            appendLine("Truck Gross Revenue: ${formatCurrency(settlement.grossRevenueCents)} | Loaded Miles: ${formatNumber(settlement.loadedMiles)}")
            appendLine("Base Pay: ${formatCurrency(math.basePayCents)} | Bonus/Detention: ${formatCurrency(settlement.bonusAccessorialCents)} | Reimbursements: ${formatCurrency(settlement.reimbursementCents)}")
            appendLine("Gross Driver Pay: ${formatCurrency(math.grossPayBeforeDeductionsCents)}")
            appendLine(
                "Deductions Total: ${formatCurrency(math.totalDeductionsCents)} (" +
                    "Fuel/Cash Advances: ${formatCurrency(settlement.fuelAdvanceCents)}, " +
                    "Escrow: ${formatCurrency(settlement.escrowDeductionCents)}, " +
                    "Insurance/Occ-Acc: ${formatCurrency(settlement.insuranceDeductionCents)}, " +
                    "Other: ${formatCurrency(settlement.otherDeductionCents)}" +
                    (settlement.otherDeductionNote?.takeIf { it.isNotBlank() }?.let { " [$it]" }.orEmpty()) +
                    ")"
            )
            appendLine("NET DRIVER PAYOUT: ${formatCurrency(math.netPayCents)} | Method: ${settlement.paymentMethodEnum.label} | Status: ${settlement.statusEnum.label}")
            math.effectiveNetPerMile?.let { appendLine("Driver Effective Net $/mi: ${String.format(Locale.US, "$%.2f/mi", it)}") }
            math.effectiveGrossPerMile?.let { appendLine("Truck Gross $/mi: ${String.format(Locale.US, "$%.2f/mi", it)}") }
            math.deductionPercentOfPay?.let { appendLine("Deductions % of Gross Pay: ${String.format(Locale.US, "%.1f%%", it)}") }
            math.carrierRetainedCents?.let { retained ->
                val marginPct = math.carrierMarginPercent?.let { String.format(Locale.US, " (%.1f%% of gross)", it) }.orEmpty()
                appendLine("Carrier Retained Before Truck Expenses: ${formatCurrency(retained)}$marginPct")
            }
            settlement.notes?.takeIf { it.isNotBlank() }?.let { appendLine("Settlement Notes: $it") }
            if (fleetContextSummary.isNotBlank()) {
                appendLine()
                appendLine("Fleet Ledger Context:")
                appendLine(fleetContextSummary)
            }
        }

        val prompt = content { text(promptText) }
        val jsonString = streamStructuredJson(primarySettlementAuditModel, fallbackSettlementAuditModel, prompt)
        return parseSettlementAuditJson(jsonString)
    }

    /**
     * Runs a Gemini AI Road Mode & weekly operations audit grounded in the driver's live fleet snapshot
     * and standalone Road Mode setup.
     */
    suspend fun auditRoadOperations(
        config: RoadModeConfig,
        fleetData: FleetUiData,
    ): RoadModeAiAuditResult {
        val fleetSummary = buildFleetContextSummary(fleetData)
        val cpm = fleetData.costPerMileProfile
        val brokerSummary = fleetData.brokerLaneSummary
        val vaultSummary = fleetData.complianceVaultSummary

        val promptText = buildString {
            appendLine("Run a quick Road Mode & Weekly Operations Audit for this Truck Ledger user:")
            appendLine("Active Road Mode Preset: ${config.preset.label} (${config.preset.name})")
            appendLine("Pinned Quick-Launch Dock: ${config.effectiveQuickActions.joinToString(", ") { it.label }}")
            appendLine("Visible Road Widgets: ${config.effectiveWidgets.joinToString(", ") { it.label }}")
            appendLine("Big-Button Cab Mode: ${if (config.bigButtonCabMode) "ON" else "OFF"}")
            if (config.cabFocusNote.isNotBlank()) {
                appendLine("Driver Cab Focus Note: ${config.cabFocusNote}")
            }
            val takeHomeRpmStr = cpm.liveAvgTakeHomeRpm?.let {
                String.format(Locale.US, "$%.2f/mi", it)
            } ?: "N/A"
            appendLine(
                "Break-Even CPM: ${String.format(Locale.US, "$%.2f/mi", cpm.breakEvenCpm)} | " +
                    "Live Take-Home Rate: $takeHomeRpmStr"
            )
            appendLine(
                "Broker Receivables: ${formatCurrency(brokerSummary.totalPendingReceivablesCents)} pending across ${brokerSummary.pendingInvoiceCount} loads " +
                    "(${brokerSummary.overdueInvoiceCount} overdue: ${formatCurrency(brokerSummary.overdueReceivablesCents)})"
            )
            appendLine(
                "DOT Cab-Card Vault: ${vaultSummary.totalCount} docs (${vaultSummary.expiredCount} expired, ${vaultSummary.expiringSoonCount} expiring soon, ${vaultSummary.missingPhotoCount} missing photo)"
            )
            appendLine(
                "PM & DOT Maintenance: ${fleetData.overdueMaintenanceCount} overdue, ${fleetData.dueSoonMaintenanceCount} due soon"
            )
            appendLine(
                "Unpaid Recurring Bills This Month: ${fleetData.unpaidBillsThisMonth.size} (${formatCurrency(fleetData.unpaidBillsTotalCents)})"
            )
            appendLine()
            appendLine("Live Fleet Ledger Snapshot:")
            appendLine(fleetSummary)
        }

        val prompt = content { text(promptText) }
        val jsonString = streamStructuredJson(primaryRoadAuditModel, fallbackRoadAuditModel, prompt)
        return parseRoadAuditJson(jsonString, config.preset)
    }

    /**
     * Runs a structured Gemini FMCSA/CVSA DOT inspection audit on the current DVIR draft or saved log.
     */
    suspend fun analyzeDvirInspection(
        inspection: DvirInspection,
        truck: Truck?,
        openMaintenanceForTruck: List<MaintenanceItem>,
    ): DvirAiTipsResult {
        val presetItems = DvirChecklistCatalog.itemsForPreset(inspection.presetEnum)
        val uncheckedLabels = presetItems
            .filter { it.id !in inspection.checkedItemIds && it.id !in inspection.defectItemIds }
            .map { it.label }
        val promptText = buildString {
            appendLine("Review this commercial truck DVIR inspection and provide FMCSA 49 CFR 396.11 & CVSA Out-of-Service safety coaching:")
            appendLine("- Inspection Type: ${inspection.typeEnum.label}")
            appendLine("- Equipment Preset: ${inspection.presetEnum.label} (${inspection.presetEnum.subtitle})")
            appendLine("- Truck: ${inspection.truckName} (${truck?.specLine ?: "Class 8 Commercial Truck"})")
            appendLine("- Odometer: ${formatNumber(inspection.odometerMiles)} miles")
            inspection.trailerNumber?.takeIf { it.isNotBlank() }?.let { appendLine("- Trailer #: $it") }
            inspection.locationLabel?.takeIf { it.isNotBlank() }?.let { appendLine("- Location: $it") }
            appendLine("- Status: ${inspection.statusEnum.label}")
            appendLine("- Items Passed (${inspection.checkedItemIds.size}/${presetItems.size}): ${inspection.checkedItemIds.size}")
            if (inspection.defectLabels.isNotEmpty()) {
                appendLine("- DEFECTS FLAGGED (${inspection.defectLabels.size}): ${inspection.defectLabels.joinToString("; ")}")
                appendLine("- OOS Risk Triggered: ${if (inspection.outOfServiceDefect) "YES — critical OOS item flagged" else "No OOS item flagged"}")
            } else {
                appendLine("- DEFECTS FLAGGED: None")
            }
            if (uncheckedLabels.isNotEmpty()) {
                appendLine("- Not Yet Checked (${uncheckedLabels.size}): ${uncheckedLabels.take(8).joinToString(", ")}")
            }
            inspection.defectNotes?.takeIf { it.isNotBlank() }?.let { appendLine("- Driver Defect Notes: $it") }
            inspection.correctiveActionNotes?.takeIf { it.isNotBlank() }?.let {
                appendLine("- Corrective Action: $it (Mechanic: ${inspection.mechanicSignOff.orEmpty()})")
            }
            if (openMaintenanceForTruck.isNotEmpty()) {
                appendLine("- Existing Open PM / Repair Alerts on This Truck:")
                openMaintenanceForTruck.take(5).forEach { pm ->
                    appendLine("  * ${pm.title} (${pm.kindEnum.label} · ${pm.expenseCategoryEnum.label})")
                }
            }
        }

        val prompt = content { text(promptText) }
        val jsonString = streamStructuredJson(primaryDvirTipsModel, fallbackDvirTipsModel, prompt)
        return parseDvirTipsJson(jsonString, inspection)
    }

    /**
     * Streams a multi-turn Gemini chatbot turn with selectable persona role, Google Search grounding,
     * Google Maps grounding, and optional attached document context.
     */
    suspend fun streamAdvisorTurn(
        role: AiChatRole,
        useSearch: Boolean,
        useMaps: Boolean,
        fleetContextSummary: String,
        attachedDocument: AttachedDocument?,
        history: List<AiChatMessage>,
        userMessage: String,
        onPartialText: (String) -> Unit,
    ): StreamedAdvisorResult {
        val primaryModel = createGroundedChatModel(PRIMARY_MODEL, ThinkingLevel.LOW, role, useSearch, useMaps)
        val fallbackModel = createGroundedChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, role, useSearch, useMaps)

        val chatHistory = buildList {
            add(
                content("user") {
                    if (attachedDocument != null && attachedDocument.bytes.size <= MAX_UPLOAD_DOCUMENT_BYTES) {
                        inlineData(attachedDocument.bytes, attachedDocument.mimeType)
                    }
                    text(
                        buildString {
                            appendLine("Here is my live Truck Ledger fleet snapshot:")
                            appendLine(fleetContextSummary)
                            if (attachedDocument != null) {
                                appendLine("Attached document in context: ${attachedDocument.fileName} (${attachedDocument.fileExtensionLabel})")
                            }
                        }
                    )
                }
            )
            add(
                content("model") {
                    text("Ready — I have your live Truck Ledger fleet data${if (attachedDocument != null) " and attached document" else ""}. How can I help?")
                }
            )
            history.takeLast(14).forEach { msg ->
                add(content(if (msg.isUser) "user" else "model") { text(msg.text) })
            }
        }

        val result = runWithFallback(primaryModel, fallbackModel) { model ->
            val chat = model.startChat(history = chatHistory)
            val accumulated = StringBuilder()
            val sourcesByUri = LinkedHashMap<String, GroundingSource>()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialText(accumulated.toString())
                }
                extractGroundingSources(chunk).forEach { source ->
                    sourcesByUri.putIfAbsent(source.uri, source)
                }
            }
            StreamedAdvisorResult(
                text = accumulated.toString(),
                sources = sourcesByUri.values.toList(),
            )
        }

        if (result.text.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response.")
        }
        return result
    }

    private suspend fun streamStructuredJson(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: Content,
    ): String {
        val jsonString = runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
            }
            buffer.toString()
        }
        if (jsonString.isBlank()) {
            throw IllegalStateException("Gemini returned an empty structured response.")
        }
        return jsonString
    }

    private fun extractGroundingSources(response: GenerateContentResponse): List<GroundingSource> {
        val chunks = response.candidates.firstOrNull()?.groundingMetadata?.groundingChunks.orEmpty()
        return buildList {
            chunks.forEach { chunk ->
                chunk.maps?.let { mapsChunk ->
                    val uri = mapsChunk.uri?.trim().orEmpty()
                    if (uri.startsWith("http://") || uri.startsWith("https://")) {
                        val title = mapsChunk.title?.trim().takeIf { !it.isNullOrEmpty() } ?: "View on Google Maps"
                        add(GroundingSource(title = title, uri = uri, isMaps = true, domain = "Google Maps"))
                    }
                }
                chunk.web?.let { webChunk ->
                    val uri = webChunk.uri?.trim().orEmpty()
                    if (uri.startsWith("http://") || uri.startsWith("https://")) {
                        val title = webChunk.title?.trim().takeIf { !it.isNullOrEmpty() }
                            ?: webChunk.domain?.trim().takeIf { !it.isNullOrEmpty() }
                            ?: "Web Source"
                        add(GroundingSource(title = title, uri = uri, isMaps = false, domain = webChunk.domain))
                    }
                }
            }
        }
    }

    private fun parseDraftJson(jsonString: String): ParsedExpenseDraft {
        val json = JSONObject(jsonString)
        val title = json.optString("title", "").trim().ifEmpty { "Truck Expense" }.take(100)
        val rawAmountCents = json.optPositiveDouble("amountDollars")
            ?.let { (it * 100.0).roundToLong() }
            ?.takeIf { it in 1L..1_000_000_000L }
        val category = ExpenseCategory.fromRaw(json.optString("category", ExpenseCategory.OTHER.name))
        val paymentMethod = PaymentMethod.fromRaw(json.optString("paymentMethod", PaymentMethod.CREDIT_CARD.name))
        val vendor = json.optNullableString("vendor")?.take(80)
        val rawGallons = json.optPositiveDouble("gallons")?.takeIf { it <= 10_000.0 }
        val rawPricePerGallon = json.optPositiveDouble("pricePerGallon")?.takeIf { it in 0.50..25.0 }
        val stateTaxRatePerGallon = json.optPositiveDouble("stateTaxRatePerGallon")?.takeIf { it <= 5.0 }
        val stateFuelTaxCents = json.optPositiveDouble("stateFuelTaxDollars")
            ?.let { (it * 100.0).roundToLong() }
            ?.takeIf { it in 1L..100_000_000L }
        val defGallons = json.optPositiveDouble("defGallons")?.takeIf { it <= 500.0 }
        val fuelCardProgram = json.optNullableString("fuelCardProgram")?.take(40)
        val odometerMiles = json.optPositiveLong("odometerMiles")?.takeIf { it <= 5_000_000L }
        val stateCode = json.optNullableString("stateCode")?.uppercase(Locale.US)?.take(10)
        val notes = json.optNullableString("notes")?.take(400)
        val taxDeductible = json.optBoolean("taxDeductible", true)
        val recurring = json.optBoolean("recurring", category.fixedByDefault)

        // 3-way reconciliation between Total ($), Gallons, and Price/Gal
        val reconciledAmountCents = rawAmountCents ?: if (rawGallons != null && rawPricePerGallon != null) {
            (rawGallons * rawPricePerGallon * 100.0).roundToLong().takeIf { it in 1L..1_000_000_000L }
        } else {
            null
        }
        val reconciledGallons = rawGallons ?: if (reconciledAmountCents != null && rawPricePerGallon != null) {
            ((reconciledAmountCents / 100.0) / rawPricePerGallon).takeIf { it in 0.01..10_000.0 }
        } else {
            null
        }
        val reconciledPricePerGallon = rawPricePerGallon ?: if (reconciledAmountCents != null && reconciledGallons != null && reconciledGallons > 0.0) {
            ((reconciledAmountCents / 100.0) / reconciledGallons).takeIf { it in 0.50..25.0 }
        } else {
            null
        }

        return ParsedExpenseDraft(
            title = title,
            amountCents = reconciledAmountCents,
            category = category,
            vendor = vendor,
            gallons = reconciledGallons,
            odometerMiles = odometerMiles,
            stateCode = stateCode,
            paymentMethod = paymentMethod,
            notes = notes,
            taxDeductible = taxDeductible,
            recurring = recurring,
            pricePerGallon = reconciledPricePerGallon,
            stateTaxRatePerGallon = stateTaxRatePerGallon,
            stateFuelTaxCents = stateFuelTaxCents,
            defGallons = defGallons,
            fuelCardProgram = fuelCardProgram,
        )
    }

    private fun parseEarningDraftJson(
        jsonString: String,
        fallbackTitle: String = "Freight Load",
        sourceFileName: String? = null,
    ): ParsedEarningDraft {
        val json = JSONObject(jsonString)
        val originState = json.optNullableString("originState")?.uppercase(Locale.US)?.take(4)
        val destinationState = json.optNullableString("destinationState")?.uppercase(Locale.US)?.take(4)
        val defaultTitle = when {
            originState != null && destinationState != null -> "$originState → $destinationState Load"
            else -> fallbackTitle
        }
        val title = json.optString("title", "").trim().ifEmpty { defaultTitle }.take(100)
        val amountCents = json.optPositiveDouble("amountDollars")
            ?.let { (it * 100.0).roundToLong() }
            ?.takeIf { it in 1L..1_000_000_000L }
        val category = EarningCategory.fromRaw(json.optString("category", EarningCategory.FREIGHT_LOAD.name))
        val brokerOrClient = json.optNullableString("brokerOrClient")?.take(80)
        val loadNumber = json.optNullableString("loadNumber")?.take(40)
        val loadedMiles = json.optPositiveLong("loadedMiles")?.takeIf { it <= 50_000L }
        val driverSharePercent = json.optPositiveDouble("driverSharePercent")?.coerceIn(0.0, 100.0)
        val status = json.optNullableString("status")?.let { raw ->
            SettlementStatus.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
        }
        val extractedNotes = json.optNullableString("notes")?.take(400)
        val notes = extractedNotes ?: sourceFileName?.let { "Scanned from $it" }

        return ParsedEarningDraft(
            title = title,
            amountCents = amountCents,
            category = category,
            brokerOrClient = brokerOrClient,
            loadNumber = loadNumber,
            originState = originState,
            destinationState = destinationState,
            loadedMiles = loadedMiles,
            driverSharePercent = driverSharePercent,
            status = status,
            notes = notes,
        )
    }

    private fun parseAnalyzedDocumentJson(jsonString: String, fallbackName: String): AnalyzedDocumentResult {
        val json = JSONObject(jsonString)
        val docType = AnalyzedDocumentType.fromRaw(json.optString("documentType"))
        val title = json.optString("title", "").trim().ifEmpty { fallbackName.substringBeforeLast('.') }.take(100)
        val summary = json.optString("summary", "").trim().ifEmpty { "Document analyzed successfully." }
        val keyPointsArray = json.optJSONArray("keyPoints")
        val keyPoints = buildList {
            if (keyPointsArray != null) {
                for (i in 0 until keyPointsArray.length()) {
                    val point = keyPointsArray.optString(i, "").trim()
                    if (point.isNotEmpty()) add(point)
                }
            }
        }.take(6)

        val suggestedType = SuggestedRecordType.fromRaw(json.optString("suggestedRecordType"))
        val totalCents = json.optPositiveDouble("totalAmountDollars")
            ?.let { (it * 100.0).roundToLong() }
            ?.takeIf { it in 1L..1_000_000_000L }
        val vendorOrBroker = json.optNullableString("vendorOrBroker")?.take(80)
        val gallons = json.optPositiveDouble("gallons")?.takeIf { it <= 10_000.0 }
        val loadedMiles = json.optPositiveLong("loadedMiles")?.takeIf { it <= 50_000L }
        val originState = json.optNullableString("originState")?.uppercase(Locale.US)?.take(4)
        val destinationState = json.optNullableString("destinationState")?.uppercase(Locale.US)?.take(4)
        val loadNumber = json.optNullableString("loadNumber")?.take(40)
        val driverPct = json.optPositiveDouble("driverSharePercent")?.coerceIn(0.0, 100.0)
        val notes = json.optNullableString("notes")?.take(400)

        val expCategory = ExpenseCategory.fromRaw(json.optNullableString("expenseCategory"))
        val earnCategory = EarningCategory.fromRaw(json.optNullableString("earningCategory"))

        val expenseDraft = ParsedExpenseDraft(
            title = title,
            amountCents = totalCents,
            category = expCategory,
            vendor = vendorOrBroker,
            gallons = gallons,
            odometerMiles = null,
            stateCode = originState,
            paymentMethod = if (expCategory == ExpenseCategory.FUEL) PaymentMethod.FUEL_CARD else PaymentMethod.CREDIT_CARD,
            notes = notes ?: "Extracted from $fallbackName",
            taxDeductible = true,
            recurring = expCategory.fixedByDefault,
        )

        val earningDraft = ParsedEarningDraft(
            title = title,
            amountCents = totalCents,
            category = earnCategory,
            brokerOrClient = vendorOrBroker,
            loadNumber = loadNumber,
            originState = originState,
            destinationState = destinationState,
            loadedMiles = loadedMiles,
            driverSharePercent = driverPct,
            notes = notes ?: "Extracted from $fallbackName",
        )

        val laneLabel = when {
            originState != null && destinationState != null -> "$originState → $destinationState"
            originState != null -> originState
            destinationState != null -> destinationState
            else -> null
        }

        return AnalyzedDocumentResult(
            documentType = docType,
            title = title,
            summary = summary,
            keyPoints = keyPoints,
            suggestedRecordType = suggestedType,
            expenseDraft = expenseDraft,
            earningDraft = earningDraft,
            totalAmountCents = totalCents,
            vendorOrBroker = vendorOrBroker,
            loadNumber = loadNumber,
            laneLabel = laneLabel,
        )
    }

    private fun parseSmartSearchJson(
        query: String,
        jsonString: String,
        fleetData: FleetUiData,
    ): SmartSearchResult {
        val json = JSONObject(jsonString)
        val summary = json.optString("summaryInsight", "").trim().ifEmpty {
            "Semantic matches ranked for \"$query\"."
        }
        val validExpenseIds = fleetData.expenses.map { it.id }.toSet()
        val validEarningIds = fleetData.earnings.map { it.id }.toSet()
        val validBillIds = fleetData.recurringBills.map { it.id }.toSet()
        val validTruckIds = fleetData.trucks.map { it.id }.toSet()

        val matchesArr = json.optJSONArray("matches")
        val seenKeys = HashSet<String>()
        val matches = buildList {
            if (matchesArr != null) {
                for (i in 0 until matchesArr.length()) {
                    val obj = matchesArr.optJSONObject(i) ?: continue
                    val type = SmartMatchRecordType.fromRaw(obj.optString("recordType"))
                    val id = obj.optString("recordId", "").trim()
                    if (id.isEmpty()) continue
                    val exists = when (type) {
                        SmartMatchRecordType.EXPENSE -> id in validExpenseIds
                        SmartMatchRecordType.EARNING -> id in validEarningIds
                        SmartMatchRecordType.BILL -> id in validBillIds
                        SmartMatchRecordType.TRUCK -> id in validTruckIds
                    }
                    if (!exists) continue
                    val dedupeKey = "${type.name}:$id"
                    if (!seenKeys.add(dedupeKey)) continue
                    val score = obj.optInt("relevanceScore", 70).coerceIn(1, 100)
                    val reason = obj.optString("matchReason", "").trim().ifEmpty { "Matched query context" }.take(120)
                    add(SmartSearchMatch(type, id, score, reason))
                }
            }
        }.sortedByDescending { it.relevanceScore }.take(12)

        return SmartSearchResult(query = query, summaryInsight = summary, matches = matches)
    }

    private fun parseSettlementAuditJson(jsonString: String): SettlementAiAuditResult {
        val json = JSONObject(jsonString)
        val verdict = json.optString("verdictLabel", "").trim().ifEmpty { "Settlement Reviewed" }.take(40)
        val score = json.optInt("healthScore", 75).coerceIn(1, 100)
        val headline = json.optString("headlineSummary", "").trim().ifEmpty {
            "Review effective rate per mile, carrier retained margin, and itemized deductions before finalizing payout."
        }
        val tipsArr = json.optJSONArray("rateCoachingTips")
        val tips = buildList {
            if (tipsArr != null) {
                for (i in 0 until tipsArr.length()) {
                    val item = tipsArr.optString(i, "").trim()
                    if (item.isNotEmpty()) add(item)
                }
            }
        }.take(4)
        val flagsArr = json.optJSONArray("auditRedFlags")
        val flags = buildList {
            if (flagsArr != null) {
                for (i in 0 until flagsArr.length()) {
                    val item = flagsArr.optString(i, "").trim()
                    if (item.isNotEmpty()) add(item)
                }
            }
        }.take(4)
        val action = json.optString("suggestedAction", "").trim().ifEmpty {
            "Verify every deduction matches your written driver agreement and share the itemized PDF pay stub."
        }
        return SettlementAiAuditResult(
            verdictLabel = verdict,
            healthScore = score,
            headlineSummary = headline,
            rateCoachingTips = tips,
            auditRedFlags = flags,
            suggestedAction = action,
        )
    }

    private fun parseRoadAuditJson(
        jsonString: String,
        fallbackPreset: RoadModePreset,
    ): RoadModeAiAuditResult {
        val json = JSONObject(jsonString)
        val badge = json.optString("readinessBadge", "").trim().ifEmpty { "Road Ready" }.take(36)
        val score = json.optInt("readinessScore", 80).coerceIn(1, 100)
        val headline = json.optString("headlineSummary", "").trim().ifEmpty {
            "Your Road Command dock and live fleet numbers are ready for the week."
        }
        val tipsArr = json.optJSONArray("workflowTips")
        val tips = buildList {
            if (tipsArr != null) {
                for (i in 0 until tipsArr.length()) {
                    val item = tipsArr.optString(i, "").trim()
                    if (item.isNotEmpty()) add(item)
                }
            }
        }.take(4)
        val alertsArr = json.optJSONArray("priorityAlerts")
        val alerts = buildList {
            if (alertsArr != null) {
                for (i in 0 until alertsArr.length()) {
                    val item = alertsArr.optString(i, "").trim()
                    if (item.isNotEmpty()) add(item)
                }
            }
        }.take(3)
        val recPreset = RoadModePreset.fromRaw(json.optString("recommendedPresetName", fallbackPreset.name)).name
        val nextAction = json.optString("nextBestAction", "").trim().ifEmpty {
            "Review your pending broker invoices and keep receipts logged after every fuel stop."
        }
        return RoadModeAiAuditResult(
            readinessBadge = badge,
            readinessScore = score,
            headlineSummary = headline,
            workflowTips = tips,
            priorityAlerts = alerts,
            recommendedPresetName = recPreset,
            nextBestAction = nextAction,
        )
    }

    private fun parseDvirTipsJson(
        jsonString: String,
        inspection: DvirInspection,
    ): DvirAiTipsResult {
        val json = JSONObject(jsonString)
        val defaultBadge = when {
            inspection.outOfServiceDefect -> "OOS Hold Alert"
            inspection.hasOpenDefects -> "Repair Needed"
            else -> "DOT Road Ready"
        }
        val badge = json.optString("readinessBadge", "").trim().ifEmpty { defaultBadge }.take(36)
        val defaultScore = when {
            inspection.outOfServiceDefect -> 35
            inspection.hasOpenDefects -> 65
            else -> 94
        }
        val score = json.optInt("safetyScore", defaultScore).coerceIn(1, 100)
        val headline = json.optString("headlineSummary", "").trim().ifEmpty {
            "Inspection reviewed against FMCSA 49 CFR 396.11 and CVSA roadside safety criteria."
        }
        val oosArr = json.optJSONArray("oosRiskAlerts")
        val oosAlerts = buildList {
            if (oosArr != null) {
                for (i in 0 until oosArr.length()) {
                    val item = oosArr.optString(i, "").trim()
                    if (item.isNotEmpty()) add(item)
                }
            }
        }.take(3)
        val tipsArr = json.optJSONArray("roadsideTips")
        val tips = buildList {
            if (tipsArr != null) {
                for (i in 0 until tipsArr.length()) {
                    val item = tipsArr.optString(i, "").trim()
                    if (item.isNotEmpty()) add(item)
                }
            }
        }.take(4)
        val shopAction = json.optString("recommendedShopAction", "").trim().ifEmpty {
            if (inspection.hasOpenDefects) {
                "Log a PM repair task and obtain mechanic sign-off before next dispatch."
            } else {
                "Keep your certified DVIR PDF handy in cab for DOT roadside inspection."
            }
        }
        return DvirAiTipsResult(
            readinessBadge = badge,
            safetyScore = score,
            headlineSummary = headline,
            oosRiskAlerts = oosAlerts,
            roadsideTips = tips,
            recommendedShopAction = shopAction,
        )
    }

    private fun JSONObject.optNullableString(key: String): String? {
        if (isNull(key)) return null
        return optString(key, "").trim().takeIf { it.isNotEmpty() }
    }

    private fun JSONObject.optPositiveDouble(key: String): Double? {
        if (isNull(key)) return null
        return optDouble(key, Double.NaN).takeIf { !it.isNaN() && !it.isInfinite() && it > 0.0 }
    }

    private fun JSONObject.optPositiveLong(key: String): Long? {
        if (isNull(key)) return null
        return optLong(key, -1L).takeIf { it > 0L }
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

fun buildFleetSearchCatalog(data: FleetUiData): String = buildString {
    if (data.expenses.isNotEmpty()) {
        appendLine("EXPENSES:")
        data.expenses.take(80).forEach { e ->
            val extra = listOfNotNull(
                e.vendor?.let { "vendor=$it" },
                e.stateCode?.let { "state=$it" },
                e.gallons?.let { String.format(Locale.US, "%.1fgal", it) },
                e.notes?.take(70)?.let { "notes=$it" },
            ).joinToString(", ")
            appendLine(
                "[EXPENSE|id=${e.id}] ${e.title} | cat=${e.categoryEnum.label} | ${formatCurrency(e.amountCents)} | " +
                    "date=${formatDateShort(e.expenseDateMillis)} | truck=${e.truckName}" +
                    if (extra.isNotEmpty()) " | $extra" else ""
            )
        }
    }
    if (data.earnings.isNotEmpty()) {
        appendLine("EARNINGS:")
        data.earnings.take(80).forEach { er ->
            val extra = listOfNotNull(
                er.brokerOrClient?.let { "broker=$it" },
                er.loadNumber?.let { "load#=$it" },
                er.laneLabel?.let { "lane=$it" },
                er.loadedMiles?.let { "${it}mi" },
                er.notes?.take(70)?.let { "notes=$it" },
            ).joinToString(", ")
            appendLine(
                "[EARNING|id=${er.id}] ${er.title} | cat=${er.categoryEnum.label} | gross=${formatCurrency(er.amountCents)} | " +
                    "driver=${formatPercent(er.clampedDriverPercent)} (${formatCurrency(er.driverTakeHomeCents)}) | " +
                    "status=${er.statusEnum.label} | date=${formatDateShort(er.earningDateMillis)} | truck=${er.truckName}" +
                    if (extra.isNotEmpty()) " | $extra" else ""
            )
        }
    }
    if (data.recurringBills.isNotEmpty()) {
        appendLine("BILLS:")
        data.recurringBills.take(40).forEach { b ->
            appendLine(
                "[BILL|id=${b.id}] ${b.title} | cat=${b.categoryEnum.label} | ${formatCurrency(b.amountCents)} ${b.frequencyEnum.label} | " +
                    "dueDay=${b.dueDayOfMonth} | truck=${b.truckName}" +
                    (b.vendor?.let { " | vendor=$it" }.orEmpty())
            )
        }
    }
    if (data.trucks.isNotEmpty()) {
        appendLine("TRUCKS:")
        data.trucks.take(25).forEach { t ->
            appendLine(
                "[TRUCK|id=${t.id}] ${t.name} | ${t.specLine} | odo=${t.odometerMiles}mi | note=${formatCurrency(t.monthlyPaymentCents)}/mo"
            )
        }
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
        val fuelRate = data.averageFuelPricePerGallon?.let { String.format(Locale.US, "$%.2f/gal", it) } ?: "N/A"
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
            val trendLine = data.sixMonthTrend.joinToString(", ") { "${it.monthKey}: ${formatCurrency(it.totalCents)}" }
            appendLine("6-Month Trend: $trendLine")
        }
    }
}
