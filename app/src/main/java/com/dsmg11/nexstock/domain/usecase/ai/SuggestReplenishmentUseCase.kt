package com.dsmg11.nexstock.domain.usecase.ai

import com.dsmg11.nexstock.domain.model.AiQuantitySuggestion
import com.dsmg11.nexstock.domain.model.Product
import com.dsmg11.nexstock.domain.repository.AiRepository
import javax.inject.Inject

// IA 1: sugerencia de cantidades de reposición.
// La respuesta de la IA nunca se usa sin revisar: solo se aceptan productos que estaban
// entre los candidatos y cantidades dentro de un rango válido. El jefe de línea decide al final.
class SuggestReplenishmentUseCase @Inject constructor(
    private val repository: AiRepository
) {
    suspend operator fun invoke(candidates: List<Product>): Result<Map<String, AiQuantitySuggestion>> {
        if (candidates.isEmpty()) return Result.success(emptyMap())
        val batch = candidates.take(MAX_PRODUCTS)
        val codes = batch.map { it.code }.toSet()
        return repository.suggestReplenishment(batch).map { suggestions ->
            suggestions
                .filter { it.code in codes }   // la IA no puede agregar productos que no eran candidatos
                .map {
                    it.copy(
                        quantity = it.quantity.coerceIn(1, MAX_QUANTITY),
                        reason = it.reason.trim().take(MAX_REASON)
                    )
                }
                .associateBy { it.code }
        }
    }

    companion object {
        const val MAX_PRODUCTS = 60      // se envían como máximo 60 candidatos por consulta
        const val MAX_QUANTITY = 99_999  // mismo límite que el campo de cantidad (5 dígitos)
        private const val MAX_REASON = 120
    }
}
