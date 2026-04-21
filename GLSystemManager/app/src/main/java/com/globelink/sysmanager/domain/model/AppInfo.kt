package com.globelink.sysmanager.domain.model

import android.graphics.drawable.Drawable

data class AppInfo(
    val packageName: String,
    val label: String,
    val sizeBytes: Long,
    val icon: Drawable?,
    val isSystem: Boolean,
    val isEnabled: Boolean,
    val sourceDir: String = ""
)

enum class AppFilter { ALL, USER, SYSTEM, DISABLED }
