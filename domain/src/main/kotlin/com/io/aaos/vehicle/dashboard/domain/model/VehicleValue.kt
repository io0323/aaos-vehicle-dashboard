package com.io.aaos.vehicle.dashboard.domain.model

/** 0やnullを本物の値と取り違えないよう、値がない理由を型で分ける。 */
sealed interface VehicleValue<out T> {
    data class Available<T>(val value: T) : VehicleValue<T>

    data object Unsupported : VehicleValue<Nothing>

    data object Unavailable : VehicleValue<Nothing>

    data object PermissionDenied : VehicleValue<Nothing>
}

/** [transform] がnullを返したときは [VehicleValue.Unavailable] になる。 */
inline fun <T, R : Any> VehicleValue<T>.mapValue(transform: (T) -> R?): VehicleValue<R> = when (this) {
    is VehicleValue.Available -> transform(value).orUnavailable()
    VehicleValue.PermissionDenied -> VehicleValue.PermissionDenied
    VehicleValue.Unsupported -> VehicleValue.Unsupported
    VehicleValue.Unavailable -> VehicleValue.Unavailable
}

/** 両方とも取得できたときだけ計算する。利用者が対処できる理由から順に残す。 */
inline fun <A, B, R : Any> combineValues(
    first: VehicleValue<A>,
    second: VehicleValue<B>,
    transform: (A, B) -> R?
): VehicleValue<R> = when {
    first is VehicleValue.Available && second is VehicleValue.Available ->
        transform(first.value, second.value).orUnavailable()

    first == VehicleValue.PermissionDenied || second == VehicleValue.PermissionDenied ->
        VehicleValue.PermissionDenied

    first == VehicleValue.Unsupported || second == VehicleValue.Unsupported -> VehicleValue.Unsupported

    else -> VehicleValue.Unavailable
}

@PublishedApi
internal fun <R : Any> R?.orUnavailable(): VehicleValue<R> =
    if (this == null) VehicleValue.Unavailable else VehicleValue.Available(this)
