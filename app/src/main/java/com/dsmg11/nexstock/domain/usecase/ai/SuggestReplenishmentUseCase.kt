package com.dsmg11.nexstock.domain.usecase.ai

import com.dsmg11.nexstock.domain.model.Product
import com.dsmg11.nexstock.domain.model.ReplenishmentAdvice
import com.dsmg11.nexstock.domain.model.SALES_DAY_MS
import com.dsmg11.nexstock.domain.model.statsByProduct
import com.dsmg11.nexstock.domain.repository.AiRepository
import com.dsmg11.nexstock.domain.repository.SalesRepository
import javax.inject.Inject

// HU12 (MOV-79, MOV-80 y MOV-82): sugerencia de cantidades de reposición.
// Analiza stock actual, stock mínimo, rotación y ventas de los últimos 90 días.
// La respuesta de la IA nunca se usa sin revisar: solo se aceptan productos que estaban
// entre los candidatos y cantidades dentro de un rango válido. El jefe de línea decide al final.
class SuggestReplenishmentUseCase @Inject constructor(
    private val repository: AiRepository,
    private val salesRepository: SalesRepository
) {
    suspend operator fun invoke(candidates: List<Product>): Result<ReplenishmentAdvice> {
        if (candidates.isEmpty()) return Result.success(ReplenishmentAdvice(emptyMap(), usedSalesHistory = false))
        val batch = candidates.take(MAX_PRODUCTS)
        val codes = batch.map { it.code }.toSet()

        // MOV-79: si no se puede leer el historial (sin internet o sin datos), se sugiere solo con la rotación
        val now = System.currentTimeMillis()
        val stats = salesRepository.getSalesSince(now - 90 * SALES_DAY_MS)
            .getOrNull()
            ?.statsByProduct(now)
            ?.filterKeys { it in codes }
            .orEmpty()

        return repository.suggestReplenishment(batch, stats).map { suggestions ->
            val valid = suggestions
                .filter { it.code in codes }   // la IA no puede agregar productos que no eran candidatos
                .map {
                    it.copy(
                        quantity = it.quantity.coerceIn(1, MAX_QUANTITY),
                        reason = it.reason.trim().take(MAX_REASON)
                    )
                }
                .associateBy { it.code }
            ReplenishmentAdvice(valid, usedSalesHistory = stats.isNotEmpty())
        }
    }

    companion object {
        const val MAX_PRODUCTS = 60      // se envían como máximo 60 candidatos por consulta
        const val MAX_QUANTITY = 99_999  // mismo límite que el campo de cantidad (5 dígitos)
        private const val MAX_REASON = 120
    }
}
