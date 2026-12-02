package com.dsmg11.nexstock.presentation.rotation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dsmg11.nexstock.domain.model.Product
import com.dsmg11.nexstock.domain.model.RotationAdvice
import com.dsmg11.nexstock.domain.model.UserProfile
import com.dsmg11.nexstock.domain.usecase.GetCurrentUserUseCase
import com.dsmg11.nexstock.domain.usecase.ai.AnalyzeRotationUseCase
import com.dsmg11.nexstock.domain.usecase.ai.ApplyRotationUseCase
import com.dsmg11.nexstock.domain.usecase.catalog.ObserveProductsUseCase
import com.dsmg11.nexstock.domain.usecase.profile.ObserveUserProfileUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// Un resultado del análisis listo para mostrar
data class RotationRow(
    val product: Product,
    val advice: RotationAdvice
) {
    val changesRotation: Boolean get() = product.rotation != advice.suggestedRotation
}

data class RotationUiState(
    val products: List<Product> = emptyList(),
    val profile: UserProfile? = null,
    val advices: List<RotationAdvice> = emptyList(),
    val isAnalyzing: Boolean = false,
    val applying: Set<String> = emptySet(),      // códigos que se están actualizando
    val dismissed: Set<String> = emptySet(),     // MOV-82: sugerencias rechazadas por el usuario
    val analyzed: Boolean = false,
    val message: String? = null
) {
    // Primero los cambios de rotación, luego las devoluciones sugeridas, al final lo que se mantiene
    val rows: List<RotationRow>
        get() = advices.mapNotNull { advice ->
            products.firstOrNull { it.code == advice.code }?.let { RotationRow(it, advice) }
        }
            .filter { it.product.code !in dismissed }
            .sortedWith(
                compareByDescending<RotationRow> { it.changesRotation }
                    .thenByDescending { it.advice.suggestReturn }
                    .thenBy { it.product.name }
            )
    val pendingChanges: List<RotationRow> get() = rows.filter { it.changesRotation }
    val returnSuggestions: Int get() = rows.count { it.advice.suggestReturn }
}

// HU12 (MOV-81): reclasificación de rotación y sugerencia de devoluciones con IA
@HiltViewModel
class RotationAnalysisViewModel @Inject constructor(
    getCurrentUser: GetCurrentUserUseCase,
    observeUserProfile: ObserveUserProfileUseCase,
    observeProducts: ObserveProductsUseCase,
    private val analyzeRotation: AnalyzeRotationUseCase,
    private val applyRotation: ApplyRotationUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(RotationUiState())
    val uiState: StateFlow<RotationUiState> = _uiState.asStateFlow()

    init {
        val profile = (getCurrentUser()?.let { observeUserProfile(it.uid) } ?: flowOf(null))
            .catch { emit(null) }
        viewModelScope.launch {
            combine(observeProducts().catch { emit(emptyList()) }, profile) { products, p -> products to p }
                .collect { (products, p) -> _uiState.update { it.copy(products = products, profile = p) } }
        }
    }

    fun onAnalyze() {
        val state = _uiState.value
        if (state.isAnalyzing) return
        _uiState.update { it.copy(isAnalyzing = true) }
        viewModelScope.launch {
            analyzeRotation(state.profile, state.products)
                .onSuccess { advices ->
                    _uiState.update {
                        it.copy(
                            isAnalyzing = false,
                            analyzed = true,
                            advices = advices,
                            dismissed = emptySet(),
                            message = if (advices.isEmpty()) "La IA no devolvió resultados" else null
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isAnalyzing = false, message = e.message ?: "No se pudo analizar la rotación") }
                }
        }
    }

    // MOV-82: aceptar la nueva rotación
    fun onApply(row: RotationRow) {
        val code = row.product.code
        if (code in _uiState.value.applying) return
        _uiState.update { it.copy(applying = it.applying + code) }
        viewModelScope.launch {
            applyRotation(_uiState.value.profile, row.product, row.advice.suggestedRotation)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            applying = it.applying - code,
                            message = "${row.product.name}: rotación ${row.advice.suggestedRotation.shortName}"
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(applying = it.applying - code, message = e.message) }
                }
        }
    }

    fun onApplyAll() = _uiState.value.pendingChanges.forEach { onApply(it) }

    // MOV-82: rechazar la sugerencia (se quita de la lista)
    fun onDismiss(row: RotationRow) = _uiState.update { it.copy(dismissed = it.dismissed + row.product.code) }

    fun onMessageShown() = _uiState.update { it.copy(message = null) }
}
