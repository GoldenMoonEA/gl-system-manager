package com.globelink.sysmanager.domain.model

data class NetworkInfo(
    val isConnected: Boolean,
    val isWifi: Boolean,
    val isEthernet: Boolean,
    val ipAddresses: List<String>,
    val signalLevel: Int,
    val ssid: String,
    val dns1: String,
    val dns2: String,
    val totalRxBytes: Long,
    val totalTxBytes: Long
)

data class PingResult(
    val host: String,
    val avgMs: Float,
    val minMs: Float,
    val maxMs: Float,
    val packetLoss: Int,
    val reachable: Boolean,
    val rawOutput: String = ""
)

data class OptimizeReport(
    val ramFreedMb: Long = 0L,
    val cacheClearedBytes: Long = 0L,
    val appsKilled: Int = 0,
    val fstrimDone: Boolean = false,
    val durationMs: Long = 0L
)
