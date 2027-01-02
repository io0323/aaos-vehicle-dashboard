package com.io.aaos.vehicle.dashboard.data.fake

import com.io.aaos.vehicle.dashboard.domain.model.Celsius
import com.io.aaos.vehicle.dashboard.domain.model.DemoScene
import com.io.aaos.vehicle.dashboard.domain.model.DrivingRestriction
import com.io.aaos.vehicle.dashboard.domain.model.DrivingRestriction.Restricted
import com.io.aaos.vehicle.dashboard.domain.model.DrivingRestriction.Unrestricted
import com.io.aaos.vehicle.dashboard.domain.model.Gear
import com.io.aaos.vehicle.dashboard.domain.model.Meters
import com.io.aaos.vehicle.dashboard.domain.model.MetersPerSecond
import com.io.aaos.vehicle.dashboard.domain.model.Milliwatts
import com.io.aaos.vehicle.dashboard.domain.model.VehicleSnapshot
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue.Available
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue.PermissionDenied
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue.Unavailable
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue.Unsupported
import com.io.aaos.vehicle.dashboard.domain.model.WattHours
import com.io.aaos.vehicle.dashboard.domain.model.mapValue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** 1周の中での、場面の始まり。 */
@Suppress("MagicNumber")
internal val DemoScene.start: Duration
    get() =
        when (this) {
            DemoScene.Launch -> 0.seconds
            DemoScene.Cruise -> 30.seconds
            DemoScene.Charge -> 120.seconds
            DemoScene.Fault -> 180.seconds
        }

internal data class DemoFrame(val snapshot: VehicleSnapshot, val restriction: DrivingRestriction)

/** 詳細設計書7章の表と、経過時間から状態を求める計算。 */
internal object DemoScenario {
    private const val KMH_PER_MPS = 3.6
    private const val CAPACITY_WH = 60_000f
    private const val WH_PER_PERCENT = 600.0
    private const val RANGE_METERS_PER_PERCENT = 4_000.0
    private const val CHARGE_RATE_MW = 50_000_000f
    private const val OUTSIDE_TEMPERATURE = 22f

    private val initialOthers =
        Others(
            parkingBrakeOn = Available(true),
            cableConnected = Available(false),
            chargeRate = Available(Milliwatts(0f)),
            capacity = Available(WattHours(CAPACITY_WH)),
            outsideTemperature = Available(Celsius(OUTSIDE_TEMPERATURE))
        )

    // 設計書の表と見比べられるよう、秒、車速（km/h）、残量（%）をそのまま書く
    @Suppress("MagicNumber")
    private val rows =
        listOf(
            Row(0, Gear.Park, 0.0, 23.0, Unrestricted),
            Row(5, Gear.Drive, 0.0, 23.0, Unrestricted) { copy(parkingBrakeOn = Available(false)) },
            Row(6, Gear.Drive, 0.0, 23.0, Restricted),
            Row(30, Gear.Drive, 40.0, 23.0, Restricted),
            Row(60, Gear.Drive, 80.0, 21.7, Restricted),
            Row(100, Gear.Drive, 60.0, 19.9, Restricted),
            Row(115, Gear.Drive, 0.0, 19.2, Restricted),
            Row(120, Gear.Park, 0.0, 19.0, Unrestricted) { copy(cableConnected = Available(true)) },
            Row(125, Gear.Park, 0.0, 19.0, Unrestricted) { copy(chargeRate = Available(Milliwatts(CHARGE_RATE_MW))) },
            Row(175, Gear.Park, 0.0, 24.0, Unrestricted) { copy(chargeRate = Available(Milliwatts(0f))) },
            Row(180.seconds, Available(Gear.Park), Unavailable, Available(24.0), Unrestricted) {
                copy(cableConnected = Available(false))
            },
            Row(195, Gear.Park, 0.0, 24.0, Unrestricted) { copy(outsideTemperature = Unsupported) },
            // 実車で電池の権限を拒否したときに取れなくなる項目と合わせる。容量は別の権限で読める
            Row(210.seconds, Available(Gear.Park), PermissionDenied, PermissionDenied, Unrestricted) {
                copy(chargeRate = PermissionDenied)
            },
            Row(225.seconds, Unavailable, Unavailable, Unavailable, Restricted) {
                Others(Unavailable, Unavailable, Unavailable, Unavailable, Unavailable)
            },
            Row(240, Gear.Park, 0.0, 23.0, Unrestricted) { initialOthers }
        )

    private val loop = rows.last().at

    private val othersByRow = rows.runningFold(initialOthers) { others, row -> row.change(others) }.drop(1)

    fun frameAt(elapsed: Duration): DemoFrame {
        val position = (elapsed.inWholeMilliseconds % loop.inWholeMilliseconds).milliseconds
        val index = rows.indexOfLast { it.at <= position }
        val current = rows[index]
        val next = rows[index + 1]
        val progress = (position - current.at) / (next.at - current.at)
        val percent = interpolate(current.batteryPercent, next.batteryPercent, progress)
        val others = othersByRow[index]
        return DemoFrame(
            snapshot =
                VehicleSnapshot(
                    speed =
                        interpolate(current.speedKmh, next.speedKmh, progress)
                            .mapValue { MetersPerSecond((it / KMH_PER_MPS).toFloat()) },
                    gear = current.gear,
                    parkingBrakeOn = others.parkingBrakeOn,
                    batteryLevel = percent.mapValue { WattHours((it * WH_PER_PERCENT).toFloat()) },
                    batteryCapacity = others.capacity,
                    range = percent.mapValue { Meters((it * RANGE_METERS_PER_PERCENT).toFloat()) },
                    chargeRate = others.chargeRate,
                    chargePortConnected = others.cableConnected,
                    outsideTemperature = others.outsideTemperature
                ),
            restriction = current.restriction
        )
    }

    /** 次の時点で値がなくなるときは、その時点まで今の値を保つ。 */
    private fun interpolate(
        current: VehicleValue<Double>,
        next: VehicleValue<Double>,
        progress: Double
    ): VehicleValue<Double> = if (current is Available && next is Available) {
        Available(current.value + (next.value - current.value) * progress)
    } else {
        current
    }

    private class Row(
        val at: Duration,
        val gear: VehicleValue<Gear>,
        val speedKmh: VehicleValue<Double>,
        val batteryPercent: VehicleValue<Double>,
        val restriction: DrivingRestriction,
        val change: Others.() -> Others = { this }
    ) {
        constructor(
            second: Int,
            gear: Gear,
            speedKmh: Double,
            batteryPercent: Double,
            restriction: DrivingRestriction,
            change: Others.() -> Others = { this }
        ) : this(second.seconds, Available(gear), Available(speedKmh), Available(batteryPercent), restriction, change)
    }

    /** 表の「そのほか」の列。次に変わる時点まで同じ値を保つ。 */
    private data class Others(
        val parkingBrakeOn: VehicleValue<Boolean>,
        val cableConnected: VehicleValue<Boolean>,
        val chargeRate: VehicleValue<Milliwatts>,
        val capacity: VehicleValue<WattHours>,
        val outsideTemperature: VehicleValue<Celsius>
    )
}
