package com.globelink.sysmanager.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.net.wifi.WifiManager
import com.globelink.sysmanager.domain.model.NetworkInfo
import com.globelink.sysmanager.domain.model.PingResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber

class NetworkRepository(private val context: Context) {

    fun getNetworkInfo(): NetworkInfo {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val activeNetwork = cm.activeNetwork
            val capabilities = cm.getNetworkCapabilities(activeNetwork)
            val isWifi = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
            val isEthernet = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
            val isConnected = capabilities != null

            val linkProperties = cm.getLinkProperties(activeNetwork)
            val ipAddresses = linkProperties?.linkAddresses?.map { it.address.hostAddress ?: "" }
                ?.filter { it.isNotEmpty() } ?: emptyList()

            var ssid = ""
            var signalLevel = 0
            if (isWifi) {
                try {
                    @Suppress("DEPRECATION")
                    val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
                    @Suppress("DEPRECATION")
                    val wifiInfo = wm.connectionInfo
                    @Suppress("DEPRECATION")
                    ssid = wifiInfo.ssid.removePrefix("\"").removeSuffix("\"")
                    @Suppress("DEPRECATION")
                    signalLevel = WifiManager.calculateSignalLevel(wifiInfo.rssi, 5)
                } catch (e: Exception) {
                    Timber.d("WiFi info unavailable: ${e.message}")
                }
            }

            val dns1 = runCatching {
                linkProperties?.dnsServers?.firstOrNull()?.hostAddress ?: ""
            }.getOrDefault("")
            val dns2 = runCatching {
                linkProperties?.dnsServers?.getOrNull(1)?.hostAddress ?: ""
            }.getOrDefault("")

            NetworkInfo(
                isConnected = isConnected,
                isWifi = isWifi,
                isEthernet = isEthernet,
                ipAddresses = ipAddresses,
                signalLevel = signalLevel,
                ssid = ssid,
                dns1 = dns1,
                dns2 = dns2,
                totalRxBytes = TrafficStats.getTotalRxBytes(),
                totalTxBytes = TrafficStats.getTotalTxBytes()
            )
        } catch (e: Exception) {
            Timber.e(e, "Failed to get network info")
            NetworkInfo(false, false, false, emptyList(), 0, "", "", "", 0L, 0L)
        }
    }

    suspend fun ping(host: String = "8.8.8.8", count: Int = 4): PingResult = withContext(Dispatchers.IO) {
        try {
            val process = Runtime.getRuntime().exec("ping -c $count -W 2 $host")
            val output = process.inputStream.bufferedReader().readText()
            val exitCode = process.waitFor()
            parsePingOutput(host, output, exitCode == 0)
        } catch (e: Exception) {
            Timber.e(e, "Ping failed")
            PingResult(host, 0f, 0f, 0f, 100, false, e.message ?: "")
        }
    }

    private fun parsePingOutput(host: String, output: String, processSuccess: Boolean): PingResult {
        // rtt min/avg/max/mdev = 1.234/5.678/12.345/3.456 ms
        val statsRegex = Regex("""rtt min/avg/max/mdev = ([\d.]+)/([\d.]+)/([\d.]+)""")
        val statsMatch = statsRegex.find(output)
        val lossRegex = Regex("""(\d+)% packet loss""")
        val lossMatch = lossRegex.find(output)

        val minMs = statsMatch?.groupValues?.get(1)?.toFloatOrNull() ?: 0f
        val avgMs = statsMatch?.groupValues?.get(2)?.toFloatOrNull() ?: 0f
        val maxMs = statsMatch?.groupValues?.get(3)?.toFloatOrNull() ?: 0f
        val loss = lossMatch?.groupValues?.get(1)?.toIntOrNull() ?: 100

        return PingResult(
            host = host,
            avgMs = avgMs,
            minMs = minMs,
            maxMs = maxMs,
            packetLoss = loss,
            reachable = processSuccess && loss < 100,
            rawOutput = output.take(500)
        )
    }
}
