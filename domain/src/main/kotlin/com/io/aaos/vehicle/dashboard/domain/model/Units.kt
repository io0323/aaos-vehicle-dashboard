package com.io.aaos.vehicle.dashboard.domain.model

@JvmInline
value class MetersPerSecond(val value: Float)

@JvmInline
value class WattHours(val value: Float)

@JvmInline
value class Meters(val value: Float)

/** 正が充電、負が放電。 */
@JvmInline
value class Milliwatts(val value: Float)

@JvmInline
value class Celsius(val value: Float)
