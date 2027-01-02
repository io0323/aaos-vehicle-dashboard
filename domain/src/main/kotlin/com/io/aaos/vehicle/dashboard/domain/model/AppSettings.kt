package com.io.aaos.vehicle.dashboard.domain.model

enum class UnitSystem { Metric, Imperial }

data class AppSettings(val unitSystem: UnitSystem)
