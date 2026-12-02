package com.dsmg11.nexstock.domain.usecase.ai

import com.dsmg11.nexstock.domain.model.AssistantMessage
import com.dsmg11.nexstock.domain.model.Product
import com.dsmg11.nexstock.domain.model.PurchaseOrder
import com.dsmg11.nexstock.domain.model.SaleRecord
import com.dsmg11.nexstock.domain.model.UserProfile
import com.dsmg11.nexstock.domain.model.UserRole
import com.dsmg11.nexstock.domain.model.isPendingReception
import com.dsmg11.nexstock.domain.model.statsByProduct
import com.dsmg11.nexstock.domain.model.stockLevel
import com.dsmg11.nexstock.domain.repository.AiRepository
import com.dsmg11.nexstock.domain.usecase.catalog.CatalogPermissions
import com.dsmg11.nexstock.domain.usecase.replenishment.OrderPermissions
import javax.inject.Inject

// HU13 (MOV-84 a MOV-86): asistente que responde preguntas sobre stock, rotación, órdenes y reposición.
// Solo recibe los datos que el usuario puede ver en la app (datos controlados):
// - Productos: el Jefe de Línea, solo los de sus líneas.
// - Órdenes: Administrador todas; Jefe de Línea las de sus líneas; Almacenero las pendientes de recepción.
class AskAssistantUseCase @Inject constructor(
    private val repository: AiRepository
) {
    suspend operator fun invoke(
        question: String,
        profile: UserProfile?,
        products: List<Product>,
        orders: List<PurchaseOrder>,
        sales: List<SaleRecord>,
        history: List<AssistantMessage>
    ): Result<String> {
        val clean = question.trim().take(MAX_QUESTION)
        if (clean.isBlank()) return Result.failure(IllegalArgumentException("Escribe o dicta una pregunta"))

        val visibleProducts = CatalogPermissions.visibleProducts(profile, products)
            .sortedWith(compareByDescending<Product> { it.stockLevel }.thenBy { it.name })   // alertas primero
            .take(MAX_PRODUCTS)

        val visibleOrders = when (profile?.role) {
            UserRole.ALMACENERO -> orders.filter { it.isPendingReception }
            else -> OrderPermissions.visibleOrders(profile, orders)
        }
            .filter { it.consolidatedInto.isBlank() }      // las órdenes ya juntadas en otra no cuentan
            .sortedByDescending { it.createdAt }
            .take(MAX_ORDERS)

        val codes = visibleProducts.map { it.code }.toSet()
        val stats = sales.statsByProduct().filterKeys { it in codes }

        return repository.askAssistant(
            question = clean,
            products = visibleProducts,
            orders = visibleOrders,
            sales = stats,
            history = alternating(history.takeLast(MAX_HISTORY))
        )
    }

    // Gemini espera turnos alternados (usuario, modelo, usuario…). Si una pregunta anterior falló,
    // quedan dos mensajes seguidos del usuario: se conserva solo el último de cada racha.
    private fun alternating(history: List<AssistantMessage>): List<AssistantMessage> {
        val result = mutableListOf<AssistantMessage>()
        for (message in history) {
            if (result.isEmpty() && !message.fromUser) continue          // debe empezar el usuario
            if (result.lastOrNull()?.fromUser == message.fromUser) result[result.lastIndex] = message
            else result += message
        }
        if (result.lastOrNull()?.fromUser == true) result.removeAt(result.lastIndex)   // la nueva pregunta va después
        return result
    }

    companion object {
        const val MAX_QUESTION = 300
        private const val MAX_PRODUCTS = 300
        private const val MAX_ORDERS = 40
        private const val MAX_HISTORY = 6
    }
}
