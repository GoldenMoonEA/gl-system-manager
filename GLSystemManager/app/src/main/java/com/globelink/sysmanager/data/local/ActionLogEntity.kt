package com.globelink.sysmanager.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "action_log",
    indices = [Index("timestamp"), Index("actionType")]
)
data class ActionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val actionType: String,
    val result: String,
    val details: String = "",
    val isRooted: Boolean = false
)

enum class ActionType(val displayName: String) {
    RAM_CLEAN("RAM Temizle"),
    CACHE_CLEAN("Cache Temizle"),
    REBOOT("Yeniden Başlat"),
    ONE_CLICK("Tek Tuş Optimize"),
    APP_KILL("Uygulama Kapat"),
    APP_UNINSTALL("Uygulama Kaldır"),
    POWER_SAVE("Güç Tasarrufu"),
    CPU_GOVERNOR("CPU Governor"),
    BUILD_PROP("Build.prop"),
    MONITOR_START("İzleme Başlat"),
    MONITOR_STOP("İzleme Durdur"),
    SYSTEM_INFO("Sistem Bilgisi"),
    GAME_MODE("Oyun Modu"),
    MOVIE_MODE("Film Modu"),
    ADBLOCK("AdBlocker"),
    KEY_COMBO("Tuş Kombinasyonu")
}

enum class ActionResult(val displayName: String) {
    SUCCESS("Başarılı"),
    FAILURE("Başarısız"),
    PARTIAL("Kısmi")
}
