package com.io.aaos.vehicle.dashboard.data.fake

import com.io.aaos.vehicle.dashboard.domain.model.DrivingRestriction
import com.io.aaos.vehicle.dashboard.domain.repository.DrivingRestrictionRepository
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

internal class FakeRestrictionRepository @Inject constructor(player: DemoPlayer, @DemoScope scope: CoroutineScope) :
    DrivingRestrictionRepository {
    // 受け取りを止めた後に古い「制限なし」が残らないよう、初期値の制限中へ戻す
    override val restriction: StateFlow<DrivingRestriction> =
        player.frames
            .map { it.restriction }
            .stateIn(
                scope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS, replayExpirationMillis = 0),
                DrivingRestriction.Restricted
            )

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
