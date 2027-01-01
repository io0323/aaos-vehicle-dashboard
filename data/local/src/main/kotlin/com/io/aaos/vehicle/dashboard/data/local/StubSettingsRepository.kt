package com.io.aaos.vehicle.dashboard.data.local

import com.io.aaos.vehicle.dashboard.domain.model.AppSettings
import com.io.aaos.vehicle.dashboard.domain.model.UnitSystem
import com.io.aaos.vehicle.dashboard.domain.repository.SettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

// DataStoreに保存するまでの仮の実装で、単位の変更は受け付けない。P6で置き換える
internal class StubSettingsRepository @Inject constructor() : SettingsRepository {
    override val settings: Flow<AppSettings> = MutableStateFlow(AppSettings(UnitSystem.Metric))

    override suspend fun setUnitSystem(unit: UnitSystem) = Unit
}
