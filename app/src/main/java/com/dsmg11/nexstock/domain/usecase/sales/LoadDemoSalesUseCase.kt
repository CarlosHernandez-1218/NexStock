package com.dsmg11.nexstock.domain.usecase.sales

import com.dsmg11.nexstock.domain.model.Product
import com.dsmg11.nexstock.domain.model.ProductStatus
import com.dsmg11.nexstock.domain.model.SALES_DAY_MS
import com.dsmg11.nexstock.domain.model.SaleRecord
import com.dsmg11.nexstock.domain.model.UserProfile
import com.dsmg11.nexstock.domain.repository.SalesRepository
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

// MOV-78: datos semilla para la demostración. Genera 90 días de salidas para cada producto activo.
// - Cada salida queda marcada con seed = true, para distinguirla de una venta real.
// - No cambia el stock: representa ventas pasadas.
// - Cada producto recibe un ritmo de venta propio (alto, medio o bajo) que NO depende de su rotación
//   registrada; así el análisis de rotación con IA (MOV-81) tiene casos que reclasificar.
// - Es reproducible: con los mismos productos siempre genera los mismos datos.
class LoadDemoSalesUseCase @Inject constructor(
    private val repository: SalesRepository
) {
    suspend operator fun invoke(profile: UserProfile?, products: List<Product>): Result<Int> {
        if (profile == null || !SalesPermissions.canLoadDemoData(profile)) {
            return Result.failure(IllegalStateException("Solo el Administrador carga los datos de demostración"))
        }
        if (repository.hasDemoSales()) {
            return Result.failure(IllegalStateException("Los datos de demostración ya están cargados"))
        }
        val active = products.filter { it.status == ProductStatus.ACTIVO }
        if (active.isEmpty()) return Result.failure(IllegalStateException("No hay productos activos"))

        val now = System.currentTimeMillis()
        val sales = active.flatMap { product -> generate(product, profile.uid, now) }
        if (sales.isEmpty()) return Result.failure(IllegalStateException("No se generaron salidas"))
        return repository.saveDemoSales(sales)
    }

    private fun generate(product: Product, uid: String, now: Long): List<SaleRecord> {
        val random = Random(product.code.hashCode())
        val base = product.minStock.coerceAtLeast(5).toDouble()
        // Unidades vendidas por día, según el ritmo asignado al producto
        val daily = when (abs(product.code.hashCode()) % 3) {
            0 -> base / 5        // ritmo alto
            1 -> base / 15       // ritmo medio
            else -> base / 60    // ritmo bajo
        }
        // Una salida cada 3 días durante 90 días
        return (0 until 30).mapNotNull { step ->
            val factor = 0.5 + random.nextDouble()              // entre 0.5 y 1.5
            val quantity = (daily * 3 * factor).roundToInt()
            if (quantity <= 0) return@mapNotNull null
            val hourOffset = random.nextInt(8, 19) * 60L * 60 * 1000
            SaleRecord(
                productCode = product.code,
                productName = product.name,
                line = product.line.name,
                unit = product.unit,
                quantity = quantity,
                soldAt = now - (step * 3 + 1) * SALES_DAY_MS + hourOffset,
                registeredBy = uid,
                seed = true
            )
        }
    }
}
