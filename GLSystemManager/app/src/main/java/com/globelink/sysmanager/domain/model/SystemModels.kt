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

data class DeviceInfo(
    // [Cihaz]
    val manufacturer: String = "",
    val model: String = "",
    val androidVersion: String = "",
    val apiLevel: Int = 0,
    val buildNumber: String = "",
    val securityPatch: String = "",
    val bootloader: String = "",
    val fingerprint: String = "",
    // [İşlemci]
    val cpuAbi: String = "",
    val cpuCores: Int = 0,
    val cpuModel: String = "",
    val cpuMaxFreq: String = "",
    val supportedAbis: String = "",
    // [Bellek]
    val totalStorageGb: String = "",
    val freeStorageGb: String = "",
    val ramTotalMb: Long = 0L,
    val ramUsedMb: Long = 0L,
    val ramFreeMb: Long = 0L,
    // [Ekran]
    val resolutionWidth: Int = 0,
    val resolutionHeight: Int = 0,
    val displayDensityDpi: Int = 0,
    // [Sistem]
    val kernelVersion: String = "",
    val gpuRenderer: String = "",
    val gpuVendor: String = "",
    val selinuxStatus: String = "",
    val isRooted: Boolean = false,
    val uptimeFormatted: String = "",
    val totalAppCount: Int = 0,
    // [Ağ]
    val wifiIp: String = "",
    val ethernetIp: String = "",
    val macAddress: String = ""
)

fun ThermalInfo.tempLevel(): TempLevel = when {
    dominantTemp > 85f -> TempLevel.CRITICAL
    dominantTemp > 75f -> TempLevel.HOT
    dominantTemp > 60f -> TempLevel.WARM
    else -> TempLevel.NORMAL
}
