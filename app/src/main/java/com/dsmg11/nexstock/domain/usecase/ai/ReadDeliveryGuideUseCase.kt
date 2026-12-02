package com.dsmg11.nexstock.domain.usecase.ai

import com.dsmg11.nexstock.domain.model.GuideReading
import com.dsmg11.nexstock.domain.model.PurchaseOrder
import com.dsmg11.nexstock.domain.model.ReceptionDocument
import com.dsmg11.nexstock.domain.model.pendingOf
import com.dsmg11.nexstock.domain.repository.AiRepository
import javax.inject.Inject

// HU11 (MOV-73 a MOV-76): lectura de la guía de remisión o factura del proveedor.
// Solo se aceptan productos de la orden que aún tienen algo pendiente, y ninguna cantidad
// puede pasar de lo que falta recibir. Los datos del documento se limpian y el almacenero
// los puede corregir antes de guardar.
class ReadDeliveryGuideUseCase @Inject constructor(
    private val repository: AiRepository
) {
    suspend operator fun invoke(order: PurchaseOrder, photoUri: String): Result<GuideReading> {
        val pendingItems = order.items.filter { order.pendingOf(it) > 0 }
        if (pendingItems.isEmpty()) return Result.success(GuideReading(emptyMap(), null))
        return repository.readDeliveryGuide(photoUri, pendingItems).map { reading ->
            val quantities = pendingItems.mapNotNull { item ->
                val quantity = reading.quantities[item.code] ?: return@mapNotNull null
                val clamped = quantity.coerceIn(0, order.pendingOf(item))
                if (clamped > 0) item.code to clamped else null
            }.toMap()
            GuideReading(quantities = quantities, document = reading.document?.let { clean(it) })
        }
    }

    companion object {
        private val ISO_DATE = Regex("""^(\d{4})-(\d{2})-(\d{2})$""")
        private val PE_DATE = Regex("""^\d{2}/\d{2}/\d{4}$""")

        // MOV-74: valida cada dato; lo que no tiene un formato válido queda vacío para que se corrija a mano
        fun clean(document: ReceptionDocument): ReceptionDocument? {
            val type = document.type.trim().uppercase().let { if (it == "GUIA" || it == "FACTURA") it else "" }
            val ruc = document.supplierRuc.filter { it.isDigit() }.takeIf { it.length == 11 }.orEmpty()
            val date = document.issueDate.trim().let { raw ->
                ISO_DATE.matchEntire(raw)?.destructured?.let { (y, m, d) -> "$d/$m/$y" }
                    ?: raw.takeIf { PE_DATE.matches(it) }
                    ?: ""
            }
            val total = document.totalAmount.replace(",", "").trim().toDoubleOrNull()
                ?.takeIf { it >= 0 }
                ?.let { String.format(java.util.Locale.US, "%.2f", it) }
                .orEmpty()
            val cleaned = ReceptionDocument(
                type = type,
                number = document.number.trim().take(30),
                supplierRuc = ruc,
                supplierName = document.supplierName.trim().take(80),
                issueDate = date,
                totalAmount = total
            )
            return cleaned.takeUnless { it.isEmpty }
        }
    }
}
