package com.io.aaos.vehicle.dashboard.data.car

import com.io.aaos.vehicle.dashboard.domain.model.DrivingRestriction
import com.io.aaos.vehicle.dashboard.domain.repository.DrivingRestrictionRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

// Car APIにつなぐまでの仮の実装。P4で置き換える
internal class StubRestrictionRepository @Inject constructor() : DrivingRestrictionRepository {
    override val restriction: StateFlow<DrivingRestriction> = MutableStateFlow(DrivingRestriction.Restricted)
}
