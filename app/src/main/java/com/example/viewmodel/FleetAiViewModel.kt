package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiChatMessage
import com.example.ai.AiChatRole
import com.example.ai.AnalyzedDocumentResult
import com.example.ai.AttachedDocument
import com.example.ai.DvirAiTipsResult
import com.example.ai.FleetAiService
import com.example.ai.ParsedEarningDraft
import com.example.ai.ParsedExpenseDraft
import com.example.ai.RoadModeAiAuditResult
import com.example.ai.SettlementAiAuditResult
import com.example.ai.SmartSearchResult
import com.example.ai.buildFleetContextSummary
import com.example.data.DriverSettlement
import com.example.data.DvirInspection
import com.example.data.MaintenanceItem
import com.example.data.RoadModeConfig
import com.example.data.Truck
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

private const val AI_VM_TAG = "FleetAiViewModel"

sealed interface ReceiptParseState {
    data object Idle : ReceiptParseState
    data object Parsing : ReceiptParseState
    data class Success(val draft: ParsedExpenseDraft) : ReceiptParseState
    data class Error(val message: String) : ReceiptParseState
}

sealed interface EarningParseState {
    data object Idle : EarningParseState
    data object Parsing : EarningParseState
    data class Success(val draft: ParsedEarningDraft) : EarningParseState
    data class Error(val message: String) : EarningParseState
}

data class AdvisorUiState(
    val selectedRole: AiChatRole = AiChatRole.FLEET_ADVISOR,
    val useWebSearch: Boolean = AiChatRole.FLEET_ADVISOR.defaultWebSearch,
    val useGoogleMaps: Boolean = AiChatRole.FLEET_ADVISOR.defaultGoogleMaps,
    val messages: List<AiChatMessage> = emptyList(),
    val isLoading: Boolean = false,
    val streamingReply: String = "",
    val errorMessage: String? = null,
)

data class DocumentAnalyzerUiState(
    val attachedDocument: AttachedDocument? = null,
    val isAnalyzing: Boolean = false,
    val result: AnalyzedDocumentResult? = null,
    val errorMessage: String? = null,
)

data class SmartSearchUiState(
    val query: String = "",
    val isSearching: Boolean = false,
    val result: SmartSearchResult? = null,
    val errorMessage: String? = null,
)

data class SettlementCoachUiState(
    val isLoading: Boolean = false,
    val result: SettlementAiAuditResult? = null,
    val errorMessage: String? = null,
    val auditedLabel: String? = null,
)

data class RoadAuditUiState(
    val isLoading: Boolean = false,
    val result: RoadModeAiAuditResult? = null,
    val errorMessage: String? = null,
)

data class DvirTipsUiState(
    val isLoading: Boolean = false,
    val result: DvirAiTipsResult? = null,
    val errorMessage: String? = null,
    val auditedLabel: String? = null,
)

class FleetAiViewModel(
    private val aiService: FleetAiService = FleetAiService(),
) : ViewModel() {

    private val _receiptParseState = MutableStateFlow<ReceiptParseState>(ReceiptParseState.Idle)
    val receiptParseState: StateFlow<ReceiptParseState> = _receiptParseState.asStateFlow()

    private val _earningParseState = MutableStateFlow<EarningParseState>(EarningParseState.Idle)
    val earningParseState: StateFlow<EarningParseState> = _earningParseState.asStateFlow()

    private val _earningPrefillDraft = MutableStateFlow<ParsedEarningDraft?>(null)
    val earningPrefillDraft: StateFlow<ParsedEarningDraft?> = _earningPrefillDraft.asStateFlow()

    private val _advisorState = MutableStateFlow(AdvisorUiState())
    val advisorState: StateFlow<AdvisorUiState> = _advisorState.asStateFlow()

    private val _documentState = MutableStateFlow(DocumentAnalyzerUiState())
    val documentState: StateFlow<DocumentAnalyzerUiState> = _documentState.asStateFlow()

    private val _smartSearchState = MutableStateFlow(SmartSearchUiState())
    val smartSearchState: StateFlow<SmartSearchUiState> = _smartSearchState.asStateFlow()

    private val _settlementCoachState = MutableStateFlow(SettlementCoachUiState())
    val settlementCoachState: StateFlow<SettlementCoachUiState> = _settlementCoachState.asStateFlow()

    private val _roadAuditState = MutableStateFlow(RoadAuditUiState())
    val roadAuditState: StateFlow<RoadAuditUiState> = _roadAuditState.asStateFlow()

    private val _dvirTipsState = MutableStateFlow(DvirTipsUiState())
    val dvirTipsState: StateFlow<DvirTipsUiState> = _dvirTipsState.asStateFlow()

    fun parseReceiptImage(bitmap: Bitmap) {
        viewModelScope.launch {
            _receiptParseState.value = ReceiptParseState.Parsing
            try {
                val draft = aiService.parseExpenseFromReceipt(bitmap)
                _receiptParseState.value = ReceiptParseState.Success(draft)
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_VM_TAG, "Receipt scan timed out after fallback attempt", e)
                _receiptParseState.value = ReceiptParseState.Error(
                    "Receipt analysis timed out. Please try again with a clearer photo."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_VM_TAG, "Receipt scan failed", e)
                _receiptParseState.value = ReceiptParseState.Error(
                    e.localizedMessage ?: "Failed to analyze receipt image."
                )
            }
        }
    }

    fun parseFuelStopReceipt(bitmap: Bitmap) {
        viewModelScope.launch {
            _receiptParseState.value = ReceiptParseState.Parsing
            try {
                val draft = aiService.parseFuelStopFromReceipt(bitmap)
                _receiptParseState.value = ReceiptParseState.Success(draft)
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_VM_TAG, "Fuel receipt scan timed out after fallback attempt", e)
                _receiptParseState.value = ReceiptParseState.Error(
                    "Fuel receipt scan timed out. Please try again with a clearer photo."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_VM_TAG, "Fuel receipt scan failed", e)
                _receiptParseState.value = ReceiptParseState.Error(
                    e.localizedMessage ?: "Failed to read fuel receipt image."
                )
            }
        }
    }

    fun parseExpenseNote(note: String) {
        val clean = note.trim()
        if (clean.isEmpty()) {
            _receiptParseState.value = ReceiptParseState.Error("Type a quick expense note first.")
            return
        }
        viewModelScope.launch {
            _receiptParseState.value = ReceiptParseState.Parsing
            try {
                val draft = aiService.parseExpenseFromText(clean)
                _receiptParseState.value = ReceiptParseState.Success(draft)
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_VM_TAG, "Expense note parsing timed out after fallback attempt", e)
                _receiptParseState.value = ReceiptParseState.Error("Parsing timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_VM_TAG, "Expense note parsing failed", e)
                _receiptParseState.value = ReceiptParseState.Error(
                    e.localizedMessage ?: "Failed to parse expense note."
                )
            }
        }
    }

    fun applyExpenseDraft(draft: ParsedExpenseDraft) {
        _receiptParseState.value = ReceiptParseState.Success(draft)
    }

    fun resetReceiptParseState() {
        _receiptParseState.value = ReceiptParseState.Idle
    }

    fun applyEarningDraft(draft: ParsedEarningDraft) {
        _earningPrefillDraft.value = draft
    }

    fun clearEarningDraft() {
        _earningPrefillDraft.value = null
    }

    fun parseEarningImage(bitmap: Bitmap) {
        if (_earningParseState.value is EarningParseState.Parsing) return
        viewModelScope.launch {
            _earningParseState.value = EarningParseState.Parsing
            try {
                val draft = aiService.parseEarningFromImage(bitmap)
                _earningParseState.value = EarningParseState.Success(draft)
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_VM_TAG, "Earning photo scan timed out after fallback attempt", e)
                _earningParseState.value = EarningParseState.Error(
                    "Scan timed out. Please try again with a clearer photo of the rate con or settlement."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_VM_TAG, "Earning photo scan failed", e)
                _earningParseState.value = EarningParseState.Error(
                    e.localizedMessage ?: "Failed to scan rate confirmation or settlement photo."
                )
            }
        }
    }

    fun parseEarningDocument(document: AttachedDocument) {
        if (_earningParseState.value is EarningParseState.Parsing) return
        viewModelScope.launch {
            _earningParseState.value = EarningParseState.Parsing
            try {
                val draft = aiService.parseEarningFromDocument(document)
                _earningParseState.value = EarningParseState.Success(draft)
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_VM_TAG, "Earning document scan timed out after fallback attempt", e)
                _earningParseState.value = EarningParseState.Error(
                    "File scan timed out. Try a smaller PDF or retry."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_VM_TAG, "Earning document scan failed", e)
                _earningParseState.value = EarningParseState.Error(
                    e.localizedMessage ?: "Failed to extract load details from this file."
                )
            }
        }
    }

    fun parseEarningNote(note: String) {
        val clean = note.trim()
        if (clean.isEmpty()) {
            _earningParseState.value = EarningParseState.Error("Type a quick load or settlement note first.")
            return
        }
        if (_earningParseState.value is EarningParseState.Parsing) return
        viewModelScope.launch {
            _earningParseState.value = EarningParseState.Parsing
            try {
                val draft = aiService.parseEarningFromText(clean)
                _earningParseState.value = EarningParseState.Success(draft)
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_VM_TAG, "Earning note parsing timed out after fallback attempt", e)
                _earningParseState.value = EarningParseState.Error("Parsing timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_VM_TAG, "Earning note parsing failed", e)
                _earningParseState.value = EarningParseState.Error(
                    e.localizedMessage ?: "Failed to parse load note."
                )
            }
        }
    }

    fun resetEarningParseState() {
        _earningParseState.value = EarningParseState.Idle
    }

    // --- Grounded Multi-Role Chatbot ---

    fun selectChatRole(role: AiChatRole) {
        _advisorState.update {
            it.copy(
                selectedRole = role,
                useWebSearch = role.defaultWebSearch,
                useGoogleMaps = role.defaultGoogleMaps,
                errorMessage = null,
            )
        }
    }

    fun toggleWebSearch() {
        _advisorState.update { it.copy(useWebSearch = !it.useWebSearch, errorMessage = null) }
    }

    fun toggleGoogleMaps() {
        _advisorState.update { it.copy(useGoogleMaps = !it.useGoogleMaps, errorMessage = null) }
    }

    fun sendAdvisorMessage(prompt: String, fleetData: FleetUiData) {
        val cleanPrompt = prompt.trim()
        val current = _advisorState.value
        if (cleanPrompt.isEmpty() || current.isLoading) return

        val priorHistory = current.messages
        val activeRole = current.selectedRole
        val useSearch = current.useWebSearch
        val useMaps = current.useGoogleMaps
        val attachedDoc = _documentState.value.attachedDocument

        val userMsg = AiChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = cleanPrompt,
        )

        _advisorState.update {
            it.copy(
                messages = it.messages + userMsg,
                isLoading = true,
                streamingReply = "",
                errorMessage = null,
            )
        }

        viewModelScope.launch {
            try {
                val contextSummary = buildFleetContextSummary(fleetData)
                val result = aiService.streamAdvisorTurn(
                    role = activeRole,
                    useSearch = useSearch,
                    useMaps = useMaps,
                    fleetContextSummary = contextSummary,
                    attachedDocument = attachedDoc,
                    history = priorHistory,
                    userMessage = cleanPrompt,
                    onPartialText = { partial ->
                        _advisorState.update { state -> state.copy(streamingReply = partial) }
                    },
                )
                val modelMsg = AiChatMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = result.text,
                    sources = result.sources,
                    roleLabel = activeRole.label,
                    usedSearch = useSearch,
                    usedMaps = useMaps,
                )
                _advisorState.update {
                    it.copy(
                        messages = it.messages + modelMsg,
                        isLoading = false,
                        streamingReply = "",
                        errorMessage = null,
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_VM_TAG, "Advisor response timed out after fallback attempt", e)
                _advisorState.update {
                    it.copy(
                        isLoading = false,
                        streamingReply = "",
                        errorMessage = "Response timed out. Please try again.",
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_VM_TAG, "Advisor generation failed", e)
                _advisorState.update {
                    it.copy(
                        isLoading = false,
                        streamingReply = "",
                        errorMessage = e.localizedMessage ?: "Unable to generate AI response.",
                    )
                }
            }
        }
    }

    fun clearAdvisorChat() {
        _advisorState.update {
            it.copy(
                messages = emptyList(),
                isLoading = false,
                streamingReply = "",
                errorMessage = null,
            )
        }
    }

    // --- Document & File Analyzer (PDF, DOCX, XLSX, PPTX) ---

    fun analyzeDocument(document: AttachedDocument) {
        if (_documentState.value.isAnalyzing) return
        _documentState.value = DocumentAnalyzerUiState(
            attachedDocument = document,
            isAnalyzing = true,
            result = null,
            errorMessage = null,
        )
        viewModelScope.launch {
            try {
                val result = aiService.analyzeDocument(document)
                _documentState.update {
                    it.copy(
                        isAnalyzing = false,
                        result = result,
                        errorMessage = null,
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_VM_TAG, "Document analysis timed out", e)
                _documentState.update {
                    it.copy(
                        isAnalyzing = false,
                        errorMessage = "Document analysis timed out. Try a smaller file or retry.",
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_VM_TAG, "Document analysis failed", e)
                _documentState.update {
                    it.copy(
                        isAnalyzing = false,
                        errorMessage = e.localizedMessage ?: "Unable to analyze this document.",
                    )
                }
            }
        }
    }

    fun clearAttachedDocument() {
        _documentState.value = DocumentAnalyzerUiState()
    }

    // --- Smart Semantic Search & Match ---

    fun updateSmartSearchQuery(query: String) {
        _smartSearchState.update { it.copy(query = query) }
    }

    fun runSmartSearch(query: String, fleetData: FleetUiData) {
        val clean = query.trim()
        if (clean.isEmpty() || _smartSearchState.value.isSearching) return
        _smartSearchState.update {
            it.copy(query = clean, isSearching = true, errorMessage = null)
        }
        viewModelScope.launch {
            try {
                val result = aiService.smartSearchFleet(clean, fleetData)
                _smartSearchState.update {
                    it.copy(
                        isSearching = false,
                        result = result,
                        errorMessage = null,
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_VM_TAG, "Smart search timed out", e)
                _smartSearchState.update {
                    it.copy(
                        isSearching = false,
                        errorMessage = "Smart search timed out. Please try again.",
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_VM_TAG, "Smart search failed", e)
                _smartSearchState.update {
                    it.copy(
                        isSearching = false,
                        errorMessage = e.localizedMessage ?: "Unable to run smart search.",
                    )
                }
            }
        }
    }

    fun clearSmartSearch() {
        _smartSearchState.value = SmartSearchUiState()
    }

    // --- Weekly Driver Settlement AI Coach & Audit ---

    fun auditDriverSettlement(
        settlement: DriverSettlement,
        truck: Truck?,
        fleetData: FleetUiData,
    ) {
        if (_settlementCoachState.value.isLoading) return
        val label = buildString {
            append(settlement.driverName.trim().ifBlank { "Driver Draft" })
            if (settlement.settlementNumber.isNotBlank()) {
                append(" · ${settlement.settlementNumber.trim()}")
            }
        }
        _settlementCoachState.update {
            it.copy(
                isLoading = true,
                errorMessage = null,
                auditedLabel = label,
            )
        }
        viewModelScope.launch {
            try {
                val contextSummary = buildFleetContextSummary(fleetData)
                val result = aiService.auditDriverSettlement(
                    settlement = settlement,
                    truck = truck,
                    fleetContextSummary = contextSummary,
                )
                _settlementCoachState.update {
                    it.copy(
                        isLoading = false,
                        result = result,
                        errorMessage = null,
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_VM_TAG, "Settlement AI audit timed out", e)
                _settlementCoachState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "AI settlement audit timed out. Please try again.",
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_VM_TAG, "Settlement AI audit failed", e)
                _settlementCoachState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Unable to run settlement AI audit.",
                    )
                }
            }
        }
    }

    fun clearSettlementAudit() {
        _settlementCoachState.value = SettlementCoachUiState()
    }

    // --- Road Mode & Operations AI Audit ---

    fun runRoadOperationsAudit(config: RoadModeConfig, fleetData: FleetUiData) {
        if (_roadAuditState.value.isLoading) return
        _roadAuditState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                val result = aiService.auditRoadOperations(config, fleetData)
                _roadAuditState.update {
                    it.copy(
                        isLoading = false,
                        result = result,
                        errorMessage = null,
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_VM_TAG, "Road operations AI audit timed out", e)
                _roadAuditState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "AI Road Audit timed out. Please try again.",
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_VM_TAG, "Road operations AI audit failed", e)
                _roadAuditState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Unable to run AI Road Audit.",
                    )
                }
            }
        }
    }

    fun clearRoadAudit() {
        _roadAuditState.value = RoadAuditUiState()
    }

    // --- DVIR DOT Inspection AI Tips ---

    fun runDvirAiTips(
        inspection: DvirInspection,
        truck: Truck?,
        openMaintenanceForTruck: List<MaintenanceItem>,
    ) {
        if (_dvirTipsState.value.isLoading) return
        val label = "${inspection.typeEnum.shortLabel} · ${inspection.truckName}"
        _dvirTipsState.update {
            it.copy(
                isLoading = true,
                errorMessage = null,
                auditedLabel = label,
            )
        }
        viewModelScope.launch {
            try {
                val result = aiService.analyzeDvirInspection(
                    inspection = inspection,
                    truck = truck,
                    openMaintenanceForTruck = openMaintenanceForTruck,
                )
                _dvirTipsState.update {
                    it.copy(
                        isLoading = false,
                        result = result,
                        errorMessage = null,
                        auditedLabel = label,
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_VM_TAG, "DVIR AI tips timed out", e)
                _dvirTipsState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "DOT AI tips timed out. Please try again.",
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_VM_TAG, "DVIR AI tips failed", e)
                _dvirTipsState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Unable to generate DOT inspection tips.",
                    )
                }
            }
        }
    }

    fun clearDvirAiTips() {
        _dvirTipsState.value = DvirTipsUiState()
    }
}
