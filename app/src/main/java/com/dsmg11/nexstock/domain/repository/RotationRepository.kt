package com.dsmg11.nexstock.domain.repository

import com.dsmg11.nexstock.domain.model.RotationLevel

// MOV-81: cambia solo el nivel de rotación de un producto (no toca el stock ni otros campos)
interface RotationRepository {
    suspend fun updateRotation(code: String, rotation: RotationLevel): Result<Unit>
}
