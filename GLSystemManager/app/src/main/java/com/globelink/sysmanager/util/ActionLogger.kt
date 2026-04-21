package com.globelink.sysmanager.util

import com.globelink.sysmanager.data.local.ActionLogDao
import com.globelink.sysmanager.data.local.ActionLogEntity
import com.globelink.sysmanager.data.local.ActionResult
import com.globelink.sysmanager.data.local.ActionType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber
import java.util.concurrent.TimeUnit

class ActionLogger(private val dao: ActionLogDao) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun log(
        actionType: ActionType,
        result: ActionResult,
        details: String = "",
        isRooted: Boolean = false
    ) {
        val entry = ActionLogEntity(
            actionType = actionType.name,
            result = result.name,
            details = details,
            isRooted = isRooted
        )
        Timber.d("ACTION [${actionType.displayName}] → ${result.displayName}: $details")
        scope.launch {
            try {
                dao.insert(entry)
                rotateLogs()
            } catch (e: Exception) {
                Timber.e(e, "ActionLogger insert failed")
            }
        }
    }

    fun logSuccess(actionType: ActionType, details: String = "", isRooted: Boolean = false) =
        log(actionType, ActionResult.SUCCESS, details, isRooted)

    fun logFailure(actionType: ActionType, details: String = "", isRooted: Boolean = false) =
        log(actionType, ActionResult.FAILURE, details, isRooted)

    private suspend fun rotateLogs() {
        val cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(7)
        val deleted = dao.deleteOlderThan(cutoff)
        if (deleted > 0) Timber.d("Log rotation: $deleted old entries removed")
    }

    suspend fun clearAll() = dao.clearAll()

    suspend fun getCount() = dao.count()
}
