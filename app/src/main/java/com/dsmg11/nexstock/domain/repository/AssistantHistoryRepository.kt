package com.dsmg11.nexstock.domain.repository

import com.dsmg11.nexstock.domain.model.AssistantMessage

// MOV-87: historial de consultas del asistente, guardado en el celular para cada usuario
interface AssistantHistoryRepository {
    suspend fun load(uid: String): List<AssistantMessage>
    suspend fun save(uid: String, messages: List<AssistantMessage>)
    suspend fun clear(uid: String)
}
