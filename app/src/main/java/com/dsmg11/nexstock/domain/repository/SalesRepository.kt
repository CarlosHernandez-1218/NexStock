package com.dsmg11.nexstock.domain.repository

import com.dsmg11.nexstock.domain.model.SaleRecord
import kotlinx.coroutines.flow.Flow

// MOV-78: historial de salidas de mercadería (ventas)
interface SalesRepository {
    // Salidas desde una fecha, en tiempo real, las más recientes primero
    fun observeSalesSince(since: Long): Flow<List<SaleRecord>>

    // Lectura única (la usan las funciones de IA)
    suspend fun getSalesSince(since: Long): Result<List<SaleRecord>>

    // Registra la salida y descuenta el stock en una sola transacción (requiere internet)
    suspend fun registerSale(sale: SaleRecord): Result<Unit>

    // ¿Ya se cargaron los datos de demostración?
    suspend fun hasDemoSales(): Boolean

    // Guarda el historial de demostración (no cambia el stock). Devuelve cuántas salidas guardó.
    suspend fun saveDemoSales(sales: List<SaleRecord>): Result<Int>
}
