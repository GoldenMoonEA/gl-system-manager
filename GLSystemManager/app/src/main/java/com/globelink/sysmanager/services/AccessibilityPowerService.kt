package com.globelink.sysmanager.services

import android.accessibilityservice.AccessibilityService
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import timber.log.Timber

class AccessibilityPowerService : AccessibilityService() {

    private var lastChannelUp = 0L
    private var volUpCount = 0
    private var lastVolUp = 0L

    override fun onServiceConnected() {
        instance = this
        Timber.d("AccessibilityPowerService connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_CHANNEL_UP -> {
                    lastChannelUp = System.currentTimeMillis()
                }
                KeyEvent.KEYCODE_CHANNEL_DOWN -> {
                    val now = System.currentTimeMillis()
                    if (now - lastChannelUp < 600) {
                        Timber.d("KeyCombo: CH+/CH- → screenshot")
                        takeScreenshotAction()
                        lastChannelUp = 0L
                    }
                }
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    val now = System.currentTimeMillis()
                    if (now - lastVolUp > 2000) volUpCount = 0
                    lastVolUp = now
                    volUpCount++
                    if (volUpCount >= 3) {
                        volUpCount = 0
                        Timber.d("KeyCombo: Vol+ ×3 → RAM clean")
                        onRamCleanRequest?.invoke()
                    }
                }
            }
        }
        return false
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    fun showPowerMenu() {
        performGlobalAction(GLOBAL_ACTION_POWER_DIALOG)
    }

    private fun takeScreenshotAction() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)
        }
    }

    companion object {
        var instance: AccessibilityPowerService? = null
            private set

        var onRamCleanRequest: (() -> Unit)? = null
    }
}
