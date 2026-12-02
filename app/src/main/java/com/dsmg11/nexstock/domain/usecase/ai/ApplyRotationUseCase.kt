package com.dsmg11.nexstock.domain.usecase.ai

import com.dsmg11.nexstock.domain.model.Product
import com.dsmg11.nexstock.domain.model.RotationLevel
import com.dsmg11.nexstock.domain.model.UserProfile
import com.dsmg11.nexstock.domain.repository.RotationRepository
import com.dsmg11.nexstock.domain.usecase.catalog.CatalogPermissions
import javax.inject.Inject

// MOV-81 y MOV-82: el usuario acepta la reclasificación propuesta por la IA (o la rechaza no aplicándola)
class ApplyRotationUseCase @Inject constructor(
    private val repository: RotationRepository
) {
    suspend operator fun invoke(profile: UserProfile?, product: Product, rotation: RotationLevel): Result<Unit> {
        if (!CatalogPermissions.canEdit(profile, product)) {
            return Result.failure(IllegalStateException("No puedes cambiar productos de la línea ${product.line.displayName}"))
        }
        if (product.rotation == rotation) return Result.success(Unit)
        return repository.updateRotation(product.code, rotation)
    }
}
