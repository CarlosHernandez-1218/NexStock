package com.dsmg11.nexstock.domain.usecase.sales

import com.dsmg11.nexstock.domain.model.Product
import com.dsmg11.nexstock.domain.model.ProductStatus
import com.dsmg11.nexstock.domain.model.SaleRecord
import com.dsmg11.nexstock.domain.model.UserProfile
import com.dsmg11.nexstock.domain.repository.SalesRepository
import javax.inject.Inject

// MOV-78: registra una salida de mercadería y descuenta el stock
class RegisterSaleUseCase @Inject constructor(
    private val repository: SalesRepository
) {
    suspend operator fun invoke(profile: UserProfile?, product: Product, quantity: Int): Result<Unit> {
        val error = when {
            profile == null -> "Inicia sesión para registrar salidas"
            !SalesPermissions.canRegister(profile) -> "Solo el Administrador y el Almacenero registran salidas"
            quantity <= 0 -> "Ingresa una cantidad mayor que 0"
            quantity > MAX_QUANTITY -> "La cantidad es demasiado grande"
            product.status != ProductStatus.ACTIVO -> "${product.name} no está activo"
            quantity > product.stock -> "Solo hay ${product.stock} ${product.unit} de ${product.name}"
            else -> null
        }
        if (error != null || profile == null) return Result.failure(IllegalArgumentException(error))

        return repository.registerSale(
            SaleRecord(
                productCode = product.code,
                productName = product.name,
                line = product.line.name,
                unit = product.unit,
                quantity = quantity,
                soldAt = System.currentTimeMillis(),
                registeredBy = profile.uid
            )
        )
    }

    private companion object {
        const val MAX_QUANTITY = 99_999
    }
}
