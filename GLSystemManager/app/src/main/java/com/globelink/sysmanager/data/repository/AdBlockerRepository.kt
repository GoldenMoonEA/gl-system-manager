package com.globelink.sysmanager.data.repository

import android.content.Context
import com.globelink.sysmanager.data.root.RootExecutor
import com.globelink.sysmanager.data.root.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.net.URL

sealed class AdBlockResult {
    data class Success(val blockedCount: Int) : AdBlockResult()
    data class Failure(val error: String) : AdBlockResult()
}

class AdBlockerRepository(private val context: Context, private val rootExecutor: RootExecutor) {

    companion object {
        private const val HOSTS_URL =
            "https://raw.githubusercontent.com/StevenBlack/hosts/master/hosts"
    }

    suspend fun isEnabled(): Boolean = withContext(Dispatchers.IO) {
        try {
            File("/etc/hosts").readText().lines().count { it.startsWith("0.0.0.0") } > 100
        } catch (e: Exception) {
            false
        }
    }

    suspend fun enable(): AdBlockResult = withContext(Dispatchers.IO) {
        try {
            Timber.d("AdBlocker: indiriliyor")
            val content = URL(HOSTS_URL).readText()
            val blockedCount = content.lines().count { it.startsWith("0.0.0.0") }

            val tempFile = File(context.cacheDir, "hosts_block")
            tempFile.writeText(content)

            rootExecutor.execute(
                "[ -f /etc/hosts.bak ] || cp /etc/hosts /etc/hosts.bak 2>/dev/null || true",
                timeoutSec = 5
            )
            val result = rootExecutor.execute(
                "cp '${tempFile.absolutePath}' /etc/hosts && chmod 644 /etc/hosts",
                timeoutSec = 15
            )
            if (result.isSuccess) {
                Timber.d("AdBlocker: $blockedCount domain engellendi")
                AdBlockResult.Success(blockedCount)
            } else {
                AdBlockResult.Failure("Root erişimi gerekli")
            }
        } catch (e: Exception) {
            Timber.e(e, "AdBlocker enable hatası")
            AdBlockResult.Failure(e.message ?: "İndirme hatası")
        }
    }

    suspend fun disable(): AdBlockResult = withContext(Dispatchers.IO) {
        try {
            val result = rootExecutor.execute(
                "if [ -f /etc/hosts.bak ]; then cp /etc/hosts.bak /etc/hosts; else printf '127.0.0.1 localhost\n::1 ip6-localhost\n' > /etc/hosts; fi && chmod 644 /etc/hosts"
            )
            if (result.isSuccess) AdBlockResult.Success(0)
            else AdBlockResult.Failure("Root erişimi gerekli")
        } catch (e: Exception) {
            Timber.e(e, "AdBlocker disable hatası")
            AdBlockResult.Failure(e.message ?: "Hata")
        }
    }
}
