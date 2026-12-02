package com.dsmg11.nexstock.data.repository

import android.content.Context
import com.dsmg11.nexstock.domain.model.AssistantMessage
import com.dsmg11.nexstock.domain.repository.AssistantHistoryRepository
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

// MOV-87: el historial se guarda en el almacenamiento privado de la app, separado por usuario.
// Solo contiene preguntas y respuestas sobre el inventario (ningún dato personal).
@Singleton
class AssistantHistoryRepositoryImpl @Inject constructor(
    @ApplicationContext context: Context
) : AssistantHistoryRepository {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val gson = Gson()
    private val type = object : TypeToken<List<AssistantMessage>>() {}.type

    override suspend fun load(uid: String): List<AssistantMessage> = withContext(Dispatchers.IO) {
        val json = prefs.getString(key(uid), null) ?: return@withContext emptyList()
        runCatching { gson.fromJson<List<AssistantMessage>>(json, type) }.getOrNull().orEmpty()
    }

    override suspend fun save(uid: String, messages: List<AssistantMessage>) = withContext(Dispatchers.IO) {
        prefs.edit().putString(key(uid), gson.toJson(messages.takeLast(MAX_MESSAGES))).apply()
    }

    override suspend fun clear(uid: String) = withContext(Dispatchers.IO) {
        prefs.edit().remove(key(uid)).apply()
    }

    private fun key(uid: String) = "history_$uid"

    private companion object {
        const val PREFS = "assistant_history"
        const val MAX_MESSAGES = 40      // 20 preguntas con sus respuestas
    }
}
