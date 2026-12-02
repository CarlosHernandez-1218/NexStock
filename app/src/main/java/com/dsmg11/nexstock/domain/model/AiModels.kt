package com.dsmg11.nexstock.domain.model

// IA 1 (reposición): cantidad que la IA propone pedir de un candidato y el motivo en pocas palabras
data class AiQuantitySuggestion(
    val code: String,
    val quantity: Int,
    val reason: String
)

// IA 3 (asistente): un mensaje de la conversación
data class AssistantMessage(
    val text: String,
    val fromUser: Boolean
)
