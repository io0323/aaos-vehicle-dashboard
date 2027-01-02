package com.io.aaos.vehicle.dashboard.app

import com.io.aaos.vehicle.dashboard.domain.repository.DemoController
import com.io.aaos.vehicle.dashboard.feature.drive.DetailNavigator
import dagger.Binds
import dagger.BindsOptionalOf
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityComponent
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds
import javax.inject.Named

@Module
@InstallIn(ActivityComponent::class)
internal abstract class NavigationModule {
    @Binds
    abstract fun bindDetailNavigator(navigator: AppDetailNavigator): DetailNavigator
}

@Module
@InstallIn(SingletonComponent::class)
internal abstract class DemoModule {
    /** `car` には実装がないため、あるかどうかをデモの判定に使う。 */
    @BindsOptionalOf
    abstract fun demoController(): DemoController
}

@Module
@InstallIn(SingletonComponent::class)
internal abstract class StartupModule {
    @Multibinds
    @Named("startup")
    abstract fun startupTasks(): Set<Runnable>
}
