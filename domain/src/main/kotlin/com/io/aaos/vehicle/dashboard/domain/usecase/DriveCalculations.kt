package com.io.aaos.vehicle.dashboard.domain.usecase

import com.io.aaos.vehicle.dashboard.domain.model.ChargingState
import com.io.aaos.vehicle.dashboard.domain.model.Meters
import com.io.aaos.vehicle.dashboard.domain.model.MetersPerSecond
import com.io.aaos.vehicle.dashboard.domain.model.Milliwatts
import com.io.aaos.vehicle.dashboard.domain.model.UnitSystem
import com.io.aaos.vehicle.dashboard.domain.model.WattHours
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.roundToInt

private const val KMH_PER_MPS = 3.6
private const val MPH_PER_MPS = 2.2369363
private const val METERS_PER_KILOMETER = 1_000.0
private const val METERS_PER_MILE = 1_609.344
private const val MILLIWATTS_PER_KILOWATT = 1_000_000f
private const val WATT_HOURS_PER_KILOWATT_HOUR = 1_000.0
private const val TENTHS = 10.0
private const val MAX_PERCENT = 100
private const val WARNING_ON_PERCENT = 20
private const val WARNING_OFF_PERCENT = 22

/** 有限の値だけを渡す。`NaN` は整数に丸められない。 */
fun displaySpeed(speed: MetersPerSecond, unit: UnitSystem): Int {
    val factor =
        when (unit) {
            UnitSystem.Metric -> KMH_PER_MPS
            UnitSystem.Imperial -> MPH_PER_MPS
        }
    return (abs(speed.value.toDouble()) * factor).roundToInt()
}

fun displayRange(range: Meters, unit: UnitSystem): Int {
    val metersPerUnit =
        when (unit) {
            UnitSystem.Metric -> METERS_PER_KILOMETER
            UnitSystem.Imperial -> METERS_PER_MILE
        }
    return (range.value / metersPerUnit).toInt()
}

/** 端数を切り捨てた0〜100の整数。残量か容量が使えなければnull。 */
fun batteryPercent(level: WattHours, capacity: WattHours): Int? {
    val isUsable = level.value.isFinite() && capacity.value.isFinite() && capacity.value > 0f
    if (!isUsable) return null
    // Floatで割り算を先に行うと、53%と59%で1小さくなる
    return (level.value.toDouble() * MAX_PERCENT / capacity.value).toInt().coerceIn(0, MAX_PERCENT)
}

fun nextBatteryWarning(previous: Boolean, percent: Int?): Boolean = when {
    percent == null -> false
    percent <= WARNING_ON_PERCENT -> true
    percent >= WARNING_OFF_PERCENT -> false
    else -> previous
}

/** 走行中の回生を充電と示さないよう、ケーブルの接続を先に見る。 */
fun chargingState(connected: Boolean, rate: Milliwatts?): ChargingState = when {
    !connected -> ChargingState.Disconnected
    rate == null -> ChargingState.Connected
    rate.value > 0f -> ChargingState.Charging(rate.value / MILLIWATTS_PER_KILOWATT)
    else -> ChargingState.Connected
}

/** 小数第1位に丸めたkWh。有限の値でなければnull。 */
fun displayKilowattHours(energy: WattHours): Double? =
    if (energy.value.isFinite()) roundToTenths(energy.value / WATT_HOURS_PER_KILOWATT_HOUR) else null

/** 小数第1位に丸めたkW。放電や回生を充電と見せないよう、充電中でなければ0とする。 */
fun displayChargingKilowatts(connected: Boolean, rate: Milliwatts): Double? {
    if (!rate.value.isFinite()) return null
    val state = chargingState(connected, rate)
    return if (state is ChargingState.Charging) roundToTenths(state.kilowatts.toDouble()) else 0.0
}

private fun roundToTenths(value: Double): Double = round(value * TENTHS) / TENTHS
