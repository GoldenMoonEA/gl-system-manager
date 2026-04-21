package com.globelink.sysmanager.domain.model

data class BatteryInfo(
    val hasBattery: Boolean,
    val level: Int,
    val status: Int,
    val currentNowMa: Int,
    val chargeCounterMah: Int,
    val temperatureCelsius: Float,
    val isPowerSaveMode: Boolean,
    val isDozing: Boolean,
    val voltage: Int
)
