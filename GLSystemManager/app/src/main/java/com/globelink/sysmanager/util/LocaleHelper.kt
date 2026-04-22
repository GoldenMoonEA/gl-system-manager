package com.globelink.sysmanager.util

import android.content.Context

object LocaleHelper {
    const val PREFS = "gl_prefs"
    const val KEY = "language"
    const val DEFAULT = "tr"

    fun read(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, DEFAULT) ?: DEFAULT

    fun write(context: Context, lang: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, lang).commit()
    }
}
