package com.dsmg11.nexstock.presentation.assistant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dsmg11.nexstock.domain.model.AssistantMessage
import com.dsmg11.nexstock.domain.model.Product
import com.dsmg11.nexstock.domain.model.PurchaseOrder
import com.dsmg11.nexstock.domain.model.SaleRecord
import com.dsmg11.nexstock.domain.model.UserProfile
import com.dsmg11.nexstock.domain.usecase.GetCurrentUserUseCase
import com.dsmg11.nexstock.domain.usecase.ai.AskAssistantUseCase
import com.dsmg11.nexstock.domain.usecase.ai.AssistantHistoryUseCase
import com.dsmg11.nexstock.domain.usecase.catalog.ObserveProductsUseCase
import com.dsmg11.nexstock.domain.usecase.profile.ObserveUserProfileUseCase
import com.dsmg11.nexstock.domain.usecase.replenishment.ObserveOrdersUseCase
import com.dsmg11.nexstock.domain.usecase.sales.ObserveSalesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AssistantUiState(
    val messages: List<AssistantMessage> = listOf(WELCOME),
    val input: String = "",
    val isThinking: Boolean = false,
    val speakAnswers: Boolean = true,      // leer las respuestas en voz alta (TextToSpeech)
    val toSpeak: String? = null,           // respuesta pendiente de leer en voz alta (se usa una vez)
    val message: String? = null            // aviso para mostrar una vez
) {
    val canSend: Boolean get() = input.isNotBlank() && !isThinking
    val showSuggestions: Boolean get() = !isThinking && messages.none { it.fromUser }
    val hasHistory: Boolean get() = messages.size > 1
}

private val WELCOME = AssistantMessage(
    text = "Hola, soy el asistente de NexStock. Pregúntame por el stock, la rotación, las órdenes de compra " +
        "o qué conviene reponer. Puedes escribir o tocar el micrófono para hablar.",
    fromUser = false
)

// HU13: asistente de inventario por texto y voz
@HiltViewModel
class AssistantViewModel @Inject constructor(
    getCurrentUser: GetCurrentUserUseCase,
    observeUserProfile: ObserveUserProfileUseCase,
    observeProducts: ObserveProductsUseCase,
    observeOrders: ObserveOrdersUseCase,
    observeSales: ObserveSalesUseCase,
    private val askAssistant: AskAssistantUseCase,
    private val history: AssistantHistoryUseCase
) : ViewModel() {

    private val uid: String? = getCurrentUser()?.uid

    private val _uiState = MutableStateFlow(AssistantUiState())
    val uiState: StateFlow<AssistantUiState> = _uiState.asStateFlow()

    // Los productos se leen de Room, igual que en Stock
    private val products: StateFlow<List<Product>> = observeProducts()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // MOV-86: órdenes de compra (si no hay internet o permiso, el asistente responde sin ellas)
    private val orders: StateFlow<List<PurchaseOrder>> = observeOrders()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // MOV-86: ventas de los últimos 90 días, para responder sobre rotación y reposición
    private val sales: StateFlow<List<SaleRecord>> = observeSales(90)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val profile: StateFlow<UserProfile?> =
        (uid?.let { observeUserProfile(it) } ?: flowOf(null))
            .catch { emit(null) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        // MOV-87: al abrir, se carga el historial de consultas de este usuario
        uid?.let { id ->
            viewModelScope.launch {
                val saved = history.load(id)
                if (saved.isNotEmpty()) {
                    // Solo si el usuario todavía no empezó a preguntar en esta pantalla
                    _uiState.update { if (it.messages.size == 1) it.copy(messages = listOf(WELCOME) + saved) else it }
                }
            }
        }
    }

    fun onInputChange(text: String) = _uiState.update {
        it.copy(input = text.take(AskAssistantUseCase.MAX_QUESTION))
    }

    // Llega el texto reconocido por el micrófono: se envía directamente
    fun onVoiceResult(text: String) = send(text)

    fun onSend() = send(_uiState.value.input)

    fun onSuggestion(text: String) = send(text)

    private fun send(text: String) {
        val question = text.trim()
        val state = _uiState.value
        if (question.isBlank() || state.isThinking) return
        // El historial que se envía no incluye el saludo inicial
        val previous = state.messages.drop(1)
        _uiState.update {
            it.copy(
                messages = it.messages + AssistantMessage(question, fromUser = true),
                input = "",
                isThinking = true,
                toSpeak = null
            )
        }
        viewModelScope.launch {
            askAssistant(question, profile.value, products.value, orders.value, sales.value, previous)
                .onSuccess { answer ->
                    _uiState.update {
                        it.copy(
                            messages = it.messages + AssistantMessage(answer, fromUser = false),
                            isThinking = false,
                            toSpeak = if (it.speakAnswers) answer else null
                        )
                    }
                    saveHistory()
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(isThinking = false, message = e.message ?: "No se pudo obtener la respuesta")
                    }
                    saveHistory()
                }
        }
    }

    // MOV-87: se guarda la conversación (sin el saludo) en el celular, para este usuario
    private suspend fun saveHistory() {
        val id = uid ?: return
        history.save(id, _uiState.value.messages.drop(1))
    }

    fun onClearHistory() {
        val id = uid
        _uiState.update { it.copy(messages = listOf(WELCOME), toSpeak = null, message = "Historial borrado") }
        if (id != null) viewModelScope.launch { history.clear(id) }
    }

    fun onToggleSpeak() = _uiState.update { it.copy(speakAnswers = !it.speakAnswers, toSpeak = null) }

    fun onSpoken() = _uiState.update { it.copy(toSpeak = null) }

    fun onMessageShown() = _uiState.update { it.copy(message = null) }
}
