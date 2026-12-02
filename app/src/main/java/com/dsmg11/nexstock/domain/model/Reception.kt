package com.dsmg11.nexstock.domain.model

data class ReceptionItem(
    val code: String = "",
    val name: String = "",
    val unit: String = "",
    val line: String = "",
    val ordered: Int = 0,      // cantidad pedida en la orden
    val received: Int = 0      // cantidad que llegó en ESTA recepción
)

data class ReceptionLocation(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0
)

data class Reception(
    val id: String = "",                       // UUID generado en el celular
    val orderId: String = "",
    val supplierRuc: String = "",
    val supplierName: String = "",
    val items: List<ReceptionItem> = emptyList(),
    // HU08: incidencias detectadas durante la recepción
    val incidents: List<ReceptionIncident> = emptyList(),
    val receivedBy: String = "",               // uid del almacenero
    val receivedAt: Long = 0L,
    val location: ReceptionLocation? = null,   // la llena la HU08 (geolocalización)
    // MOV-74 y MOV-76: datos de la guía o factura del proveedor asociados a esta recepción
    val document: ReceptionDocument? = null,
    val pendingSync: Boolean = false           // solo local: aún no se sube a Firestore
)

// MOV-74: datos del documento del proveedor (leídos con IA y corregibles por el almacenero)
data class ReceptionDocument(
    val type: String = "",              // GUIA o FACTURA
    val number: String = "",            // ej. T001-00004587
    val supplierRuc: String = "",
    val supplierName: String = "",
    val issueDate: String = "",         // dd/MM/yyyy
    val totalAmount: String = ""        // importe total, ej. 1250.00 (vacío si es una guía sin importe)
) {
    val isEmpty: Boolean
        get() = listOf(type, number, supplierRuc, supplierName, issueDate, totalAmount).all { it.isBlank() }
}
