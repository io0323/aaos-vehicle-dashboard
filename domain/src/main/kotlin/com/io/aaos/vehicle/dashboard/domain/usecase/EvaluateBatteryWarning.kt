package com.io.aaos.vehicle.dashboard.domain.usecase

import com.io.aaos.vehicle.dashboard.domain.model.VehicleSnapshot
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.updateAndGet

/** 「20%」の表示と警告が別々に届いてずれないよう、元の値と判定を1つにまとめる。 */
data class BatteryReading(val snapshot: VehicleSnapshot, val percent: VehicleValue<Int>, val warning: Boolean)

/** 画面を閉じても警告の状態を保つため、アプリ全体で1つにする。 */
@Singleton
class EvaluateBatteryWarning @Inject constructor(private val calculateBatteryPercent: CalculateBatteryPercent) {
    private val lastWarning = MutableStateFlow(false)

    operator fun invoke(snapshots: Flow<VehicleSnapshot>): Flow<BatteryReading> = flow {
        // 受け取り始めは、値が届く前のUnavailableが流れる。残量が取れなくなったのと同じに扱うと、画面に戻るたびに警告を忘れる
        var hasArrived = false
        snapshots.collect { snapshot ->
            val percent = calculateBatteryPercent(snapshot.batteryLevel, snapshot.batteryCapacity)
            hasArrived = hasArrived || percent != VehicleValue.Unavailable
            val warning =
                hasArrived &&
                    lastWarning.updateAndGet { nextBatteryWarning(it, (percent as? VehicleValue.Available)?.value) }
            emit(BatteryReading(snapshot, percent, warning))
        }
    }
}
