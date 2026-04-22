package com.globelink.sysmanager.ui.screens

import android.app.Application
import android.content.Intent
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.globelink.sysmanager.data.repository.AppSettings
import com.globelink.sysmanager.data.repository.SettingsRepository
import com.globelink.sysmanager.util.GlStrings
import com.globelink.sysmanager.util.LocaleHelper
import com.globelink.sysmanager.workers.ScheduledOptimizeWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = SettingsRepository(app.applicationContext)

    val settings = repo.settings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        AppSettings()
    )

    private val _currentLang = MutableStateFlow(LocaleHelper.read(app.applicationContext))
    val currentLang: StateFlow<String> = _currentLang.asStateFlow()

    fun setRefreshInterval(sec: Int) = viewModelScope.launch { repo.setRefreshInterval(sec) }
    fun setLogEnabled(v: Boolean) = viewModelScope.launch { repo.setLogEnabled(v) }
    fun setNotifications(v: Boolean) = viewModelScope.launch { repo.setNotifications(v) }
    fun setStartOnBoot(v: Boolean) = viewModelScope.launch { repo.setStartOnBoot(v) }
    fun setSound(v: Boolean) = viewModelScope.launch { repo.setSound(v) }
    fun setAccentColor(v: String) = viewModelScope.launch { repo.setAccentColor(v) }

    fun setLanguage(lang: String) {
        val ctx = getApplication<Application>().applicationContext
        LocaleHelper.write(ctx, lang)
        GlStrings.setLang(lang)
        Handler(Looper.getMainLooper()).postDelayed({
            val intent = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName) ?: return@postDelayed
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(intent)
        }, 300)
    }

    fun setNightOptimize(v: Boolean) = viewModelScope.launch {
        repo.setNightOptimize(v)
        val ctx = getApplication<Application>().applicationContext
        if (v) ScheduledOptimizeWorker.schedule(ctx) else ScheduledOptimizeWorker.cancel(ctx)
    }

    fun setFloatWidget(v: Boolean) = viewModelScope.launch { repo.setFloatWidget(v) }
}
