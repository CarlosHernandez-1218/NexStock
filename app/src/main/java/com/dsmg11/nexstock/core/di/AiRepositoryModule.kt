package com.dsmg11.nexstock.core.di

import com.dsmg11.nexstock.data.ai.GeminiAiRepository
import com.dsmg11.nexstock.domain.repository.AiRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AiRepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAiRepository(impl: GeminiAiRepository): AiRepository
}
