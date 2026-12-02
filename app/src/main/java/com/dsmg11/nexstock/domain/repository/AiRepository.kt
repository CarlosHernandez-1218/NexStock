package com.dsmg11.nexstock.domain.repository

import com.dsmg11.nexstock.domain.model.AiQuantitySuggestion
import com.dsmg11.nexstock.domain.model.AssistantMessage
import com.dsmg11.nexstock.domain.model.Product
import com.dsmg11.nexstock.domain.model.PurchaseOrderItem

// Funciones con IA generativa (Gemini mediante Firebase AI Logic).
// El dominio no sabe qué modelo se usa: solo pide resultados.
interface AiRepository {

    // IA 1: propone cuánto pedir de cada candidato de reposición
    suspend fun suggestReplenishment(candidates: List<Product>): Result<List<AiQuantitySuggestion>>

    // IA 2: lee la foto de la guía o factura y devuelve código de producto -> cantidad leída.
    // photoUri es una foto guardada por la app en su carpeta privada; se borra después de leerla.
    suspend fun readDeliveryGuide(photoUri: String, items: List<PurchaseOrderItem>): Result<Map<String, Int>>

    // IA 3: responde una pregunta sobre el inventario
    suspend fun askAssistant(
        question: String,
        products: List<Product>,
        history: List<AssistantMessage>
    ): Result<String>
}
