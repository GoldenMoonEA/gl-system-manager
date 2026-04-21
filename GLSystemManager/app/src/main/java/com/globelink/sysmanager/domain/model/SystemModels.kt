package com.globelink.sysmanager.domain.model

data class RamInfo(
    val totalMb: Long,
    val availMb: Long,
    val isLowMemory: Boolean
) {
    val usedMb: Long get() = totalMb - availMb
    val usedPercent: Float get() = if (totalMb > 0) usedMb.toFloat() / totalMb else 0f
}

data class ThermalInfo(
    val zones: Map<String, Float>,
    val maxTemp: Float,
    val batteryTemp: Float
) {
    val dominantTemp: Float get() = if (zones.isNotEmpty()) maxTemp else batteryTemp
}

data class AppProcessInfo(
    val packageName: String,
    val pid: Int,
    val importance: Int,
    val memoryKb: Long
)

enum class RootStatus { CHECKING, ROOTED, NOT_ROOTED }

enum class TempLevel { NORMAL, WARM, HOT, CRITICAL }

fun ThermalInfo.tempLevel(): TempLevel = when {
    dominantTemp > 85f -> TempLevel.CRITICAL
    dominantTemp > 75f -> TempLevel.HOT
    dominantTemp > 60f -> TempLevel.WARM
    else -> TempLevel.NORMAL
}
