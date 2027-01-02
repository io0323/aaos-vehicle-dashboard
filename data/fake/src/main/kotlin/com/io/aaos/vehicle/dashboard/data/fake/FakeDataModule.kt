package com.io.aaos.vehicle.dashboard.data.fake

import com.io.aaos.vehicle.dashboard.domain.repository.DemoController
import com.io.aaos.vehicle.dashboard.domain.repository.DrivingRestrictionRepository
import com.io.aaos.vehicle.dashboard.domain.repository.VehicleRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Qualifier
import javax.inject.Singleton
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

@Qualifier
@Retention(AnnotationRetention.BINARY)
internal annotation class DemoScope

@Module
@InstallIn(SingletonComponent::class)
abstract class FakeDataModule {
    @Binds
    @Singleton
    internal abstract fun bindVehicleRepository(repository: FakeVehicleRepository): VehicleRepository

    @Binds
    @Singleton
    internal abstract fun bindRestrictionRepository(repository: FakeRestrictionRepository): DrivingRestrictionRepository

    @Binds
    internal abstract fun bindDemoController(player: DemoPlayer): DemoController

    internal companion object {
        // 車速と走行制限が同じ位置を指すよう、全体で1つにする
        @Provides
        @Singleton
        fun provideDemoPlayer(): DemoPlayer = DemoPlayer(TimeSource.Monotonic)

        @Provides
        @Singleton
        @DemoScope
        fun provideDemoScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }
}
