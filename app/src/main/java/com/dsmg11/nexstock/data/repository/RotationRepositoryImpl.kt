package com.dsmg11.nexstock.data.repository

import com.dsmg11.nexstock.domain.model.RotationLevel
import com.dsmg11.nexstock.domain.repository.RotationRepository
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

// MOV-81: actualiza solo "rotation" y "updatedAt" del producto en Firestore.
// No se reescribe el producto completo para no pisar el stock que cambió en otro celular.
// Room se actualiza solo, porque ProductRepositoryImpl escucha los cambios de Firestore.
class RotationRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : RotationRepository {

    override suspend fun updateRotation(code: String, rotation: RotationLevel): Result<Unit> = try {
        firestore.collection("products").document(code)
            .update(mapOf("rotation" to rotation.name, "updatedAt" to System.currentTimeMillis()))
            .await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(IllegalStateException("No se pudo actualizar la rotación. Revisa tu conexión", e))
    }
}
