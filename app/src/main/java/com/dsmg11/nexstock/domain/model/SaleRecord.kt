package com.dsmg11.nexstock.domain.model

// MOV-78: una salida de mercadería (venta). Documento salidas/{id} en Firestore.
// Sin propiedades calculadas: Firestore las guardaría como campos.
data class SaleRecord(
    val id: String = "",
    val productCode: String = "",
    val productName: String = "",
    val line: String = "",                 // código de la línea (ej. PISOS)
    val unit: String = "",
    val quantity: Int = 0,
    val soldAt: Long = 0L,
    val registeredBy: String = "",         // uid de quien registró la salida
    val seed: Boolean = false              // true = dato de demostración generado por la app
)

// MOV-79: ventas de un producto en los últimos 30 y 90 días
data class SalesStats(
    val code: String,
    val last30Days: Int,
    val last90Days: Int
) {
    // Unidades vendidas por día en promedio (últimos 90 días)
    val dailyAverage: Double get() = last90Days / 90.0
}

const val SALES_DAY_MS: Long = 24L * 60 * 60 * 1000

// Agrupa las salidas por producto
fun List<SaleRecord>.statsByProduct(now: Long = System.currentTimeMillis()): Map<String, SalesStats> {
    val from30 = now - 30 * SALES_DAY_MS
    val from90 = now - 90 * SALES_DAY_MS
    return filter { it.soldAt >= from90 }
        .groupBy { it.productCode }
        .mapValues { (code, sales) ->
            SalesStats(
                code = code,
                last30Days = sales.filter { it.soldAt >= from30 }.sumOf { it.quantity },
                last90Days = sales.sumOf { it.quantity }
            )
        }
}
