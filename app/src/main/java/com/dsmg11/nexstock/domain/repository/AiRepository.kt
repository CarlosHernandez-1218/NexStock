package com.dsmg11.nexstock.domain.repository

import com.dsmg11.nexstock.domain.model.AiQuantitySuggestion
import com.dsmg11.nexstock.domain.model.AssistantMessage
import com.dsmg11.nexstock.domain.model.GuideReading
import com.dsmg11.nexstock.domain.model.Product
import com.dsmg11.nexstock.domain.model.PurchaseOrder
import com.dsmg11.nexstock.domain.model.PurchaseOrderItem
import com.dsmg11.nexstock.domain.model.RotationAdvice
import com.dsmg11.nexstock.domain.model.SalesStats

// Funciones con IA generativa (Gemini mediante Firebase AI Logic).
// El dominio no sabe qué modelo se usa: solo pide resultados.
interface AiRepository {

    // HU12 (MOV-79 y MOV-80): propone cuánto pedir de cada candidato usando stock, mínimo, rotación y ventas
    suspend fun suggestReplenishment(
        candidates: List<Product>,
        sales: Map<String, SalesStats>
    ): Result<List<AiQuantitySuggestion>>

    // HU11 (MOV-73 y MOV-74): lee la foto de la guía o factura: cantidades por producto y datos del documento.
    // photoUri es una foto guardada por la app en su carpeta privada; se borra después de leerla.
    suspend fun readDeliveryGuide(photoUri: String, items: List<PurchaseOrderItem>): Result<GuideReading>

    // HU13 (MOV-84 y MOV-86): responde preguntas sobre stock, rotación, órdenes y reposición
    suspend fun askAssistant(
        question: String,
        products: List<Product>,
        orders: List<PurchaseOrder>,
        sales: Map<String, SalesStats>,
        history: List<AssistantMessage>
    ): Result<String>

    // HU12 (MOV-81): propone el nivel de rotación de cada producto y cuáles conviene devolver
    suspend fun analyzeRotation(
        products: List<Product>,
        sales: Map<String, SalesStats>
    ): Result<List<RotationAdvice>>
}
