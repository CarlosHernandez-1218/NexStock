package com.dsmg11.nexstock.domain.usecase.ai

import com.dsmg11.nexstock.domain.model.AssistantMessage
import com.dsmg11.nexstock.domain.repository.AssistantHistoryRepository
import javax.inject.Inject

// MOV-87: historial básico de consultas del asistente (por usuario, en el celular)
class AssistantHistoryUseCase @Inject constructor(
    private val repository: AssistantHistoryRepository
) {
    suspend fun load(uid: String): List<AssistantMessage> = repository.load(uid)

    suspend fun save(uid: String, messages: List<AssistantMessage>) = repository.save(uid, messages)

    suspend fun clear(uid: String) = repository.clear(uid)
}
