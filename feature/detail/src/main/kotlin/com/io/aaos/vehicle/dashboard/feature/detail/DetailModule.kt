package com.io.aaos.vehicle.dashboard.feature.detail

import android.content.Context
import android.content.pm.PackageManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Qualifier

@Qualifier
@Retention(AnnotationRetention.BINARY)
internal annotation class AppVersion

@Module
@InstallIn(SingletonComponent::class)
internal object DetailModule {
    @Provides
    @AppVersion
    fun provideAppVersion(@ApplicationContext context: Context): String = context.packageManager
        .getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
        .versionName
        .orEmpty()

    @Provides
    fun providePermissionChecker(@ApplicationContext context: Context): PermissionChecker = PermissionChecker {
        context.checkSelfPermission(it.id) == PackageManager.PERMISSION_GRANTED
    }
}
