package com.dsmg11.nexstock.domain.usecase.sales

import com.dsmg11.nexstock.domain.model.SALES_DAY_MS
import com.dsmg11.nexstock.domain.model.SaleRecord
import com.dsmg11.nexstock.domain.repository.SalesRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

// MOV-78: salidas de los últimos N días, en tiempo real
class ObserveSalesUseCase @Inject constructor(
    private val repository: SalesRepository
) {
    operator fun invoke(days: Int = 90): Flow<List<SaleRecord>> =
        repository.observeSalesSince(System.currentTimeMillis() - days * SALES_DAY_MS)
}
