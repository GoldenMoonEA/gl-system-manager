package com.globelink.sysmanager.util

object FormatUtil {

    fun formatBytes(bytes: Long): String {
        return when {
            bytes >= 1_073_741_824L -> String.format("%.1f GB", bytes / 1_073_741_824.0)
            bytes >= 1_048_576L -> String.format("%.0f MB", bytes / 1_048_576.0)
            bytes >= 1024L -> String.format("%.0f KB", bytes / 1024.0)
            else -> "$bytes B"
        }
    }

    fun formatMb(mb: Long): String = when {
        mb >= 1024L -> String.format("%.1f GB", mb / 1024.0)
        else -> "$mb MB"
    }

    fun formatUptime(uptimeMs: Long): String {
        val seconds = uptimeMs / 1000
        val minutes = seconds / 60
        val hours = minutes / 60
        val days = hours / 24
        return when {
            days > 0 -> "${days}g ${hours % 24}s ${minutes % 60}dk"
            hours > 0 -> "${hours}s ${minutes % 60}dk"
            else -> "${minutes}dk ${seconds % 60}sn"
        }
    }

    fun formatTemp(celsius: Float): String = String.format("%.0f°C", celsius)
}
