package com.example.ai

import com.example.data.EarningCategory
import com.example.data.ExpenseCategory
import com.example.data.PaymentMethod

enum class AiHubTab(val label: String) {
    CHAT("AI Chat"),
    DOCS("Analyze Docs"),
    SMART_SEARCH("Smart Search"),
}

enum class AiChatRole(
    val label: String,
    val subtitle: String,
    val defaultWebSearch: Boolean,
    val defaultGoogleMaps: Boolean,
    val systemPrompt: String,
    val starterPrompts: List<Pair<String, String>>,
) {
    FLEET_ADVISOR(
        label = "Fleet Advisor",
        subtitle = "Live ledger + real-time diesel & freight benchmarks",
        defaultWebSearch = true,
        defaultGoogleMaps = false,
        systemPrompt = "You are the Truck Ledger Fleet Cost & Profit Advisor for owner-operators and small trucking fleets. " +
            "Give concise, practical, numbers-first advice grounded in the user's real ledger metrics and, when web search is enabled, current real-world diesel prices and freight market trends. " +
            "Cover cost-per-mile, driver take-home splits, diesel efficiency, preventive maintenance reserves, and cash flow. " +
            "Use crisp bullet points and clear headings. Remind users to confirm tax/legal filings with a CPA.",
        starterPrompts = listOf(
            "Profit & Cost Audit" to "Audit my current fleet earnings, driver take-home splits, and expenses. Give 3 specific ways to improve my net profit.",
            "Today's Diesel Prices" to "What are current US average retail diesel prices by region right now, and how does my logged fuel cost per gallon compare?",
            "Break-Even Rate/Mi" to "Based on my fixed monthly commitments and operating expenses, what is my break-even gross rate per mile?",
            "PM & Repair Reserve" to "Review my repair, tire, and maintenance spend and recommend a realistic per-mile maintenance reserve.",
        ),
    ),
    ROUTE_AND_STOPS(
        label = "Stops & Maps",
        subtitle = "Google Maps truck stops, CAT scales, shops & parking",
        defaultWebSearch = true,
        defaultGoogleMaps = true,
        systemPrompt = "You are the Truck Ledger Highway Route & Truck Stop Scout powered by Google Maps and Search data. " +
            "Help commercial truck drivers find real-world truck stops, diesel fuel plazas (Pilot, Flying J, Love's, TA/Petro), CAT scales, heavy-duty diesel repair shops, tire road service, rest areas, and safe overnight truck parking along highways and cities. " +
            "Always provide specific location names, highway/exit info when available, and practical trucker tips (parking capacity, amenities, repair capabilities).",
        starterPrompts = listOf(
            "Truck Stops I-10 TX" to "Find top rated truck stops with diesel fuel, CAT scales, and overnight parking along I-10 between Houston and San Antonio, TX.",
            "Diesel Repair Shops" to "Find highly rated 24-hour heavy-duty semi-truck diesel repair shops near Dallas, TX.",
            "Weigh & CAT Scales" to "Where are the best CAT scales and truck stops near Atlanta, GA along I-75 and I-285?",
            "Overnight Parking" to "Recommend safe, large-lot overnight semi-truck parking stops along I-40 near Nashville, TN.",
        ),
    ),
    TAX_IFTA_PRO(
        label = "Tax & IFTA",
        subtitle = "Live IFTA quarterly tax rates, per diem & write-offs",
        defaultWebSearch = true,
        defaultGoogleMaps = false,
        systemPrompt = "You are the Truck Ledger Trucking Tax & IFTA Prep Guide. " +
            "Help owner-operators organize tax-deductible trucking expenses, quarterly IFTA fuel tax filings, Form 2290 HVUT deadlines, and DOT/IRS per diem rules. " +
            "When web search is enabled, look up the latest official IRS transportation per diem rates and current quarterly IFTA fuel tax rates. " +
            "Be concise, practical, and always note that final tax filings should be verified by a licensed CPA or tax advisor.",
        starterPrompts = listOf(
            "Current IFTA Rates" to "Look up the latest quarterly IFTA diesel fuel tax rates for Texas, Georgia, Ohio, and Illinois and explain how to prep my fuel logs.",
            "IRS Per Diem Rate" to "What is the current IRS special transportation industry M&IE per diem rate for truck drivers, and what expenses in my ledger qualify?",
            "Tax Write-Off Review" to "Review my logged tax-deductible expenses and point out common trucking write-offs I might be missing.",
            "Form 2290 Deadlines" to "When is IRS Form 2290 (HVUT) due and what truck details do I need ready?",
        ),
    ),
    DOC_ASSISTANT(
        label = "Doc Reviewer",
        subtitle = "Deep Q&A on your uploaded PDF, Word, Excel or PPT file",
        defaultWebSearch = false,
        defaultGoogleMaps = false,
        systemPrompt = "You are the Truck Ledger Document & Settlement Specialist. " +
            "Answer questions strictly grounded in the user's attached trucking document (rate confirmation, broker settlement sheet, shop invoice, IFTA spreadsheet, or presentation) together with their live Truck Ledger metrics. " +
            "Flag hidden fees, detention terms, factoring deductions, lumper rules, driver split percentages, and payment terms clearly.",
        starterPrompts = listOf(
            "Check Hidden Fees" to "Check this uploaded document for any factoring fees, accessorial rules, detention clauses, or deductions I should watch out for.",
            "Verify Driver Split" to "Verify the gross total, deductions, and driver take-home payout shown in this document.",
            "Key Dates & Deadlines" to "List every pickup, delivery, billing, or payment due date mentioned in this document.",
            "Compare With Ledger" to "Compare the numbers in this document against my live Truck Ledger totals.",
        ),
    ),
}

data class GroundingSource(
    val title: String,
    val uri: String,
    val isMaps: Boolean,
    val domain: String? = null,
)

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val sources: List<GroundingSource> = emptyList(),
    val roleLabel: String? = null,
    val usedSearch: Boolean = false,
    val usedMaps: Boolean = false,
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
    val pricePerGallon: Double? = null,
    val stateTaxRatePerGallon: Double? = null,
    val stateFuelTaxCents: Long? = null,
    val defGallons: Double? = null,
    val fuelCardProgram: String? = null,
)

data class ParsedEarningDraft(
    val title: String,
    val amountCents: Long?,
    val category: EarningCategory,
    val brokerOrClient: String?,
    val loadNumber: String?,
    val originState: String?,
    val destinationState: String?,
    val loadedMiles: Long?,
    val driverSharePercent: Double?,
    val notes: String?,
    val status: com.example.data.SettlementStatus? = null,
)

enum class AnalyzedDocumentType(val label: String) {
    RATE_CONFIRMATION("Rate Confirmation"),
    SETTLEMENT_STATEMENT("Settlement Sheet"),
    INVOICE_RECEIPT("Invoice / Receipt"),
    IFTA_SPREADSHEET("IFTA / Fuel Sheet"),
    MAINTENANCE_REPORT("Repair / PM Report"),
    OTHER("Trucking Document");

    companion object {
        fun fromRaw(raw: String?): AnalyzedDocumentType =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class SuggestedRecordType {
    EXPENSE,
    EARNING,
    NONE;

    companion object {
        fun fromRaw(raw: String?): SuggestedRecordType =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

data class AttachedDocument(
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val bytes: ByteArray,
) {
    val fileExtensionLabel: String
        get() = when {
            mimeType == "application/pdf" || fileName.endsWith(".pdf", ignoreCase = true) -> "PDF"
            mimeType.contains("wordprocessingml") || fileName.endsWith(".docx", ignoreCase = true) -> "DOCX"
            mimeType.contains("spreadsheetml") || fileName.endsWith(".xlsx", ignoreCase = true) -> "XLSX"
            mimeType.contains("presentationml") || fileName.endsWith(".pptx", ignoreCase = true) -> "PPTX"
            mimeType == "text/csv" || fileName.endsWith(".csv", ignoreCase = true) -> "CSV"
            mimeType.startsWith("image/") -> "IMAGE"
            else -> "FILE"
        }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AttachedDocument) return false
        return fileName == other.fileName && mimeType == other.mimeType && sizeBytes == other.sizeBytes
    }

    override fun hashCode(): Int {
        var result = fileName.hashCode()
        result = 31 * result + mimeType.hashCode()
        result = 31 * result + sizeBytes.hashCode()
        return result
    }
}

data class AnalyzedDocumentResult(
    val documentType: AnalyzedDocumentType,
    val title: String,
    val summary: String,
    val keyPoints: List<String>,
    val suggestedRecordType: SuggestedRecordType,
    val expenseDraft: ParsedExpenseDraft?,
    val earningDraft: ParsedEarningDraft?,
    val totalAmountCents: Long?,
    val vendorOrBroker: String?,
    val loadNumber: String?,
    val laneLabel: String?,
)

enum class SmartMatchRecordType(val label: String) {
    EXPENSE("Expense"),
    EARNING("Load Earning"),
    BILL("Monthly Bill"),
    TRUCK("Truck");

    companion object {
        fun fromRaw(raw: String?): SmartMatchRecordType =
            entries.firstOrNull { it.name == raw } ?: EXPENSE
    }
}

data class SmartSearchMatch(
    val recordType: SmartMatchRecordType,
    val recordId: String,
    val relevanceScore: Int,
    val matchReason: String,
)

data class SmartSearchResult(
    val query: String,
    val summaryInsight: String,
    val matches: List<SmartSearchMatch>,
)

data class StreamedAdvisorResult(
    val text: String,
    val sources: List<GroundingSource>,
)

data class SettlementAiAuditResult(
    val verdictLabel: String,
    val healthScore: Int,
    val headlineSummary: String,
    val rateCoachingTips: List<String>,
    val auditRedFlags: List<String>,
    val suggestedAction: String,
)

data class RoadModeAiAuditResult(
    val readinessBadge: String,
    val readinessScore: Int,
    val headlineSummary: String,
    val workflowTips: List<String>,
    val priorityAlerts: List<String>,
    val recommendedPresetName: String,
    val nextBestAction: String,
)

data class DvirAiTipsResult(
    val readinessBadge: String,
    val safetyScore: Int,
    val headlineSummary: String,
    val oosRiskAlerts: List<String>,
    val roadsideTips: List<String>,
    val recommendedShopAction: String,
)



