package com.io.aaos.vehicle.dashboard.domain.usecase

import com.io.aaos.vehicle.dashboard.domain.model.VehicleSnapshot
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** 「20%」の表示と警告が別々に届いてずれないよう、元の値と判定を1つにまとめる。 */
data class BatteryReading(val snapshot: VehicleSnapshot, val percent: VehicleValue<Int>, val warning: Boolean)

class EvaluateBatteryWarning @Inject constructor(private val calculateBatteryPercent: CalculateBatteryPercent) {
    operator fun invoke(snapshots: Flow<VehicleSnapshot>): Flow<BatteryReading> = flow {
        var warning = false
        snapshots.collect { snapshot ->
            val percent = calculateBatteryPercent(snapshot.batteryLevel, snapshot.batteryCapacity)
            warning = nextBatteryWarning(warning, (percent as? VehicleValue.Available)?.value)
            emit(BatteryReading(snapshot, percent, warning))
        }
    }
}
