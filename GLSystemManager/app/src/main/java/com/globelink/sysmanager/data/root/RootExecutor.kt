package com.globelink.sysmanager.data.root

import com.topjohnwu.superuser.Shell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import timber.log.Timber

sealed class RootResult {
    data class Success(val output: String) : RootResult()
    data class Failure(val error: String) : RootResult()
}

val RootResult.isSuccess: Boolean get() = this is RootResult.Success
val RootResult.output: String get() = (this as? RootResult.Success)?.output ?: ""
val RootResult.error: String get() = (this as? RootResult.Failure)?.error ?: ""

class RootExecutor {

    fun execute(command: String, timeoutSec: Long = 5): RootResult {
        return try {
            val result = Shell.cmd(command).exec()
            Timber.d("ROOT CMD: $command | success=${result.isSuccess}")
            if (result.isSuccess) {
                RootResult.Success(result.out.joinToString("\n"))
            } else {
                val errMsg = result.err.joinToString("\n")
                Timber.e("ROOT ERR: $errMsg")
                RootResult.Failure(errMsg)
            }
        } catch (e: Exception) {
            Timber.e(e, "ROOT EXCEPTION: $command")
            RootResult.Failure(e.message ?: "Unknown error")
        }
    }

    suspend fun executeAsync(command: String, timeoutMs: Long = 5000L): RootResult =
        withContext(Dispatchers.IO) {
            try {
                withTimeout(timeoutMs) { execute(command) }
            } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
                RootResult.Failure("timeout")
            }
        }
}
