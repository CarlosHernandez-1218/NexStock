package com.dsmg11.nexstock.domain.model

// IA 1 (reposición): cantidad que la IA propone pedir de un candidato y el motivo en pocas palabras
data class AiQuantitySuggestion(
    val code: String,
    val quantity: Int,
    val reason: String
)

// MOV-79: resultado de la sugerencia de reposición e indicación de si usó el historial de ventas
data class ReplenishmentAdvice(
    val suggestions: Map<String, AiQuantitySuggestion>,
    val usedSalesHistory: Boolean
)

// IA 3 (asistente): un mensaje de la conversación
data class AssistantMessage(
    val text: String = "",
    val fromUser: Boolean = false
)

// MOV-81: propuesta de la IA para un producto: nuevo nivel de rotación y si conviene devolverlo
data class RotationAdvice(
    val code: String,
    val suggestedRotation: RotationLevel,
    val suggestReturn: Boolean,
    val reason: String
)

// MOV-74: lo que la IA leyó de la foto de la guía o factura
data class GuideReading(
    val quantities: Map<String, Int>,          // código de producto -> cantidad entregada
    val document: ReceptionDocument?           // datos del documento, si se pudieron leer
)
