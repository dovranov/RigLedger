package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiChatMessage
import com.example.ai.FleetAiService
import com.example.ai.ParsedExpenseDraft
import com.example.ai.buildFleetContextSummary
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

data class AdvisorUiState(
    val messages: List<AiChatMessage> = emptyList(),
    val isLoading: Boolean = false,
    val streamingReply: String = "",
    val errorMessage: String? = null,
)

class FleetAiViewModel(
    private val aiService: FleetAiService = FleetAiService(),
) : ViewModel() {

    private val _receiptParseState = MutableStateFlow<ReceiptParseState>(ReceiptParseState.Idle)
    val receiptParseState: StateFlow<ReceiptParseState> = _receiptParseState.asStateFlow()

    private val _advisorState = MutableStateFlow(AdvisorUiState())
    val advisorState: StateFlow<AdvisorUiState> = _advisorState.asStateFlow()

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
                _receiptParseState.value = ReceiptParseState.Error(
                    "Parsing timed out. Please try again."
                )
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

    fun resetReceiptParseState() {
        _receiptParseState.value = ReceiptParseState.Idle
    }

    fun sendAdvisorMessage(prompt: String, fleetData: FleetUiData) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty() || _advisorState.value.isLoading) return

        val priorHistory = _advisorState.value.messages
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
                val fullReply = aiService.streamAdvisorTurn(
                    fleetContextSummary = contextSummary,
                    history = priorHistory,
                    userMessage = cleanPrompt,
                    onPartialText = { partial ->
                        _advisorState.update { state ->
                            state.copy(streamingReply = partial)
                        }
                    },
                )
                val modelMsg = AiChatMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = fullReply,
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
                        errorMessage = e.localizedMessage ?: "Unable to generate fleet advice.",
                    )
                }
            }
        }
    }

    fun clearAdvisorChat() {
        _advisorState.value = AdvisorUiState()
    }
}
