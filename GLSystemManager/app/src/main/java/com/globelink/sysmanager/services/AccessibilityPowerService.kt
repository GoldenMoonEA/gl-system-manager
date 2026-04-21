package com.globelink.sysmanager.services

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import timber.log.Timber

class AccessibilityPowerService : AccessibilityService() {

    override fun onServiceConnected() {
        instance = this
        Timber.d("AccessibilityPowerService connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    fun showPowerMenu() {
        performGlobalAction(GLOBAL_ACTION_POWER_DIALOG)
    }

    companion object {
        var instance: AccessibilityPowerService? = null
            private set
    }
}
