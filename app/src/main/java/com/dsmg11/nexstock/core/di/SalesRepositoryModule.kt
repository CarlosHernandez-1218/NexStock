package com.dsmg11.nexstock.core.di

import com.dsmg11.nexstock.data.repository.AssistantHistoryRepositoryImpl
import com.dsmg11.nexstock.data.repository.RotationRepositoryImpl
import com.dsmg11.nexstock.data.repository.SalesRepositoryImpl
import com.dsmg11.nexstock.domain.repository.AssistantHistoryRepository
import com.dsmg11.nexstock.domain.repository.RotationRepository
import com.dsmg11.nexstock.domain.repository.SalesRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

// Sprint 3: ventas (MOV-78), rotación (MOV-81) e historial del asistente (MOV-87)
@Module
@InstallIn(SingletonComponent::class)
abstract class SalesRepositoryModule {

    @Binds
    @Singleton
    abstract fun bindSalesRepository(impl: SalesRepositoryImpl): SalesRepository

    @Binds
    @Singleton
    abstract fun bindRotationRepository(impl: RotationRepositoryImpl): RotationRepository

    @Binds
    @Singleton
    abstract fun bindAssistantHistoryRepository(impl: AssistantHistoryRepositoryImpl): AssistantHistoryRepository
}
