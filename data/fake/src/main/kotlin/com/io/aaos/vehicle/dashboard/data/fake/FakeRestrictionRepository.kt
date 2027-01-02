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
    // 画面に戻るたびに初期値の制限中へ戻り、詳細画面が閉じるのを防ぐ
    override val restriction: StateFlow<DrivingRestriction> =
        player.frames
            .map { it.restriction }
            .stateIn(scope, SharingStarted.Eagerly, DrivingRestriction.Restricted)
}
