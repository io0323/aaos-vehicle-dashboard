package com.io.aaos.vehicle.dashboard.domain.repository

import com.io.aaos.vehicle.dashboard.domain.model.DrivingRestriction
import kotlinx.coroutines.flow.StateFlow

interface DrivingRestrictionRepository {
    val restriction: StateFlow<DrivingRestriction>
}
