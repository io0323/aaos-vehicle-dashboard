package com.io.aaos.vehicle.dashboard.domain.repository

import com.io.aaos.vehicle.dashboard.domain.model.AppSettings
import com.io.aaos.vehicle.dashboard.domain.model.UnitSystem
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val settings: Flow<AppSettings>

    suspend fun setUnitSystem(unit: UnitSystem)
}
