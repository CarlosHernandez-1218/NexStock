package com.dsmg11.nexstock.domain.usecase.ai

import com.dsmg11.nexstock.domain.model.PurchaseOrder
import com.dsmg11.nexstock.domain.model.pendingOf
import com.dsmg11.nexstock.domain.repository.AiRepository
import javax.inject.Inject

// IA 2: lectura de la guía de remisión o factura del proveedor.
// Solo se aceptan productos de la orden que aún tienen algo pendiente, y ninguna cantidad
// puede pasar de lo que falta recibir. El almacenero revisa antes de guardar.
class ReadDeliveryGuideUseCase @Inject constructor(
    private val repository: AiRepository
) {
    suspend operator fun invoke(order: PurchaseOrder, photoUri: String): Result<Map<String, Int>> {
        val pendingItems = order.items.filter { order.pendingOf(it) > 0 }
        if (pendingItems.isEmpty()) return Result.success(emptyMap())
        return repository.readDeliveryGuide(photoUri, pendingItems).map { read ->
            pendingItems.mapNotNull { item ->
                val quantity = read[item.code] ?: return@mapNotNull null
                val clamped = quantity.coerceIn(0, order.pendingOf(item))
                if (clamped > 0) item.code to clamped else null
            }.toMap()
        }
    }
}
