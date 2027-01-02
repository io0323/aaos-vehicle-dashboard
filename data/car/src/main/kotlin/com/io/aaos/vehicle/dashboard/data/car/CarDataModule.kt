package com.io.aaos.vehicle.dashboard.data.car

import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import com.io.aaos.vehicle.dashboard.domain.repository.DrivingRestrictionRepository
import com.io.aaos.vehicle.dashboard.domain.repository.VehicleRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import java.util.concurrent.Executor
import javax.inject.Named
import javax.inject.Qualifier
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher

@Qualifier
@Retention(AnnotationRetention.BINARY)
internal annotation class CarEventHandler

@Qualifier
@Retention(AnnotationRetention.BINARY)
internal annotation class CarEventDispatcher

@Qualifier
@Retention(AnnotationRetention.BINARY)
internal annotation class CarIoDispatcher

@Qualifier
@Retention(AnnotationRetention.BINARY)
internal annotation class CarScope

@Qualifier
@Retention(AnnotationRetention.BINARY)
internal annotation class SdkInt

/** 車両の値の取得時刻と同じ、起動からの経過時間。 */
internal fun interface ElapsedClock {
    fun elapsedNanos(): Long
}

@Module
@InstallIn(SingletonComponent::class)
abstract class CarDataModule {
    @Binds
    @Singleton
    internal abstract fun bindVehicleRepository(repository: CarVehicleRepository): VehicleRepository

    @Binds
    @Singleton
    internal abstract fun bindRestrictionRepository(repository: CarRestrictionRepository): DrivingRestrictionRepository

    internal companion object {
        /** `:app` がアプリの起動時に1回だけ実行する。 */
        @Provides
        @IntoSet
        @Named("startup")
        fun provideConnectionStart(connection: CarConnection): Runnable = Runnable(connection::start)

        @Provides
        @Singleton
        @CarEventHandler
        fun provideEventHandler(): Handler = Handler(HandlerThread("CarEvents").apply { start() }.looper)

        @Provides
        @Singleton
        @CarEventDispatcher
        fun provideEventDispatcher(@CarEventHandler handler: Handler): CoroutineDispatcher =
            Executor { handler.post(it) }.asCoroutineDispatcher()

        @Provides
        @CarIoDispatcher
        fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO

        @Provides
        @Singleton
        @CarScope
        fun provideScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

        @Provides
        @SdkInt
        fun provideSdkInt(): Int = Build.VERSION.SDK_INT

        @Provides
        fun provideClock(): ElapsedClock = ElapsedClock(SystemClock::elapsedRealtimeNanos)

        @Provides
        fun providePropertySubscriber(@SdkInt sdkInt: Int): PropertySubscriber {
            val legacy = LegacyPropertySubscriber()
            return if (sdkInt >= Build.VERSION_CODES.VANILLA_ICE_CREAM) ModernPropertySubscriber(legacy) else legacy
        }
    }
}
