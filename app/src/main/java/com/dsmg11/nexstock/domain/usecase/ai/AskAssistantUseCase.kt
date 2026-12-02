package com.dsmg11.nexstock.domain.usecase.ai

import com.dsmg11.nexstock.domain.model.AssistantMessage
import com.dsmg11.nexstock.domain.model.Product
import com.dsmg11.nexstock.domain.model.UserProfile
import com.dsmg11.nexstock.domain.model.stockLevel
import com.dsmg11.nexstock.domain.repository.AiRepository
import com.dsmg11.nexstock.domain.usecase.catalog.CatalogPermissions
import javax.inject.Inject

// IA 3: asistente que responde preguntas sobre el inventario, escritas o dictadas por voz.
// Solo recibe los productos que el usuario puede ver (el Jefe de Línea, solo sus líneas).
class AskAssistantUseCase @Inject constructor(
    private val repository: AiRepository
) {
    suspend operator fun invoke(
        question: String,
        profile: UserProfile?,
        products: List<Product>,
        history: List<AssistantMessage>
    ): Result<String> {
        val clean = question.trim().take(MAX_QUESTION)
        if (clean.isBlank()) return Result.failure(IllegalArgumentException("Escribe o dicta una pregunta"))

        val visible = CatalogPermissions.visibleProducts(profile, products)
            .sortedWith(compareByDescending<Product> { it.stockLevel }.thenBy { it.name })   // alertas primero
            .take(MAX_PRODUCTS)

        return repository.askAssistant(clean, visible, alternating(history.takeLast(MAX_HISTORY)))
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
        private const val MAX_HISTORY = 6
    }
}
