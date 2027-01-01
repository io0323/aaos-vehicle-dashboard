package com.io.aaos.vehicle.dashboard.data.car

import com.io.aaos.vehicle.dashboard.domain.repository.DrivingRestrictionRepository
import com.io.aaos.vehicle.dashboard.domain.repository.VehicleRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class CarDataModule {
    @Binds
    @Singleton
    internal abstract fun bindVehicleRepository(repository: StubVehicleRepository): VehicleRepository

    @Binds
    @Singleton
    internal abstract fun bindRestrictionRepository(
        repository: StubRestrictionRepository,
    ): DrivingRestrictionRepository
}
