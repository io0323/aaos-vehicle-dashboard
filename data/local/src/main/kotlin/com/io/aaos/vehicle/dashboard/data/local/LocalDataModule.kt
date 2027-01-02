package com.io.aaos.vehicle.dashboard.data.local

import com.io.aaos.vehicle.dashboard.domain.repository.SettingsRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class LocalDataModule {
    @Binds
    @Singleton
    internal abstract fun bindSettingsRepository(repository: StubSettingsRepository): SettingsRepository
}
