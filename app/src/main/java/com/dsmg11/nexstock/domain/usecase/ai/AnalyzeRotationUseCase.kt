package com.dsmg11.nexstock.domain.usecase.ai

import com.dsmg11.nexstock.domain.model.Product
import com.dsmg11.nexstock.domain.model.ProductStatus
import com.dsmg11.nexstock.domain.model.RotationAdvice
import com.dsmg11.nexstock.domain.model.SALES_DAY_MS
import com.dsmg11.nexstock.domain.model.UserProfile
import com.dsmg11.nexstock.domain.model.UserRole
import com.dsmg11.nexstock.domain.model.statsByProduct
import com.dsmg11.nexstock.domain.repository.AiRepository
import com.dsmg11.nexstock.domain.repository.SalesRepository
import com.dsmg11.nexstock.domain.usecase.catalog.CatalogPermissions
import javax.inject.Inject

// HU12 (MOV-81): la IA propone el nivel de rotación de cada producto según sus ventas de 90 días
// y señala los de baja rotación con stock de sobra, candidatos a devolución al proveedor.
class AnalyzeRotationUseCase @Inject constructor(
    private val repository: AiRepository,
    private val salesRepository: SalesRepository
) {
    suspend operator fun invoke(profile: UserProfile?, products: List<Product>): Result<List<RotationAdvice>> {
        if (profile?.role != UserRole.ADMINISTRADOR && profile?.role != UserRole.JEFE_LINEA) {
            return Result.failure(IllegalStateException("Solo el Administrador y el Jefe de Línea revisan la rotación"))
        }
        // El Jefe de Línea solo analiza sus líneas
        val candidates = CatalogPermissions.visibleProducts(profile, products)
            .filter { it.status == ProductStatus.ACTIVO }
            .take(MAX_PRODUCTS)
        if (candidates.isEmpty()) return Result.failure(IllegalStateException("No hay productos activos para analizar"))

        val now = System.currentTimeMillis()
        val sales = salesRepository.getSalesSince(now - 90 * SALES_DAY_MS)
            .getOrElse { return Result.failure(it) }
        val codes = candidates.map { it.code }.toSet()
        val stats = sales.statsByProduct(now).filterKeys { it in codes }
        if (stats.isEmpty()) {
            return Result.failure(
                IllegalStateException(
                    "No hay ventas en los últimos 90 días. Registra salidas o carga los datos de demostración en Salidas."
                )
            )
        }

        return repository.analyzeRotation(candidates, stats).map { advices ->
            advices
                .filter { it.code in codes }                       // solo productos que se enviaron
                .distinctBy { it.code }
                .map { it.copy(reason = it.reason.trim().take(MAX_REASON)) }
        }
    }

    private companion object {
        const val MAX_PRODUCTS = 80
        const val MAX_REASON = 140
    }
}
