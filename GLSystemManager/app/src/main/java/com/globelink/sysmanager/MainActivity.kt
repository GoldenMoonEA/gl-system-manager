package com.globelink.sysmanager

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.globelink.sysmanager.data.repository.AppSettings
import com.globelink.sysmanager.data.repository.SettingsRepository
import com.globelink.sysmanager.services.AccessibilityPowerService
import com.globelink.sysmanager.ui.screens.MainScreen
import com.globelink.sysmanager.ui.screens.MainViewModel
import com.globelink.sysmanager.ui.theme.GlBlue
import com.globelink.sysmanager.ui.theme.GlOrange
import com.globelink.sysmanager.ui.theme.GlPurple
import com.globelink.sysmanager.ui.theme.GlSuccess
import com.globelink.sysmanager.ui.theme.GlTheme
import com.globelink.sysmanager.ui.theme.LocalAccentColor
import com.globelink.sysmanager.util.GlStrings
import com.globelink.sysmanager.util.LocaleHelper
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()
    private val settingsRepository by lazy { SettingsRepository(this) }

    override fun attachBaseContext(newBase: Context) {
        val lang = newBase.getSharedPreferences("gl_prefs", Context.MODE_PRIVATE)
            .getString("language", "tr") ?: "tr"
        android.util.Log.e("GL_LOCALE", "Activity attachBaseContext lang=$lang")
        val locale = Locale(lang)
        Locale.setDefault(locale)
        val config = Configuration()
        config.setLocale(locale)
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val currentLang = LocaleHelper.read(this)
        GlStrings.setLang(currentLang)
        val locale = Locale(currentLang)

        // Force Activity resources to use the correct locale so stringResource() works
        @Suppress("DEPRECATION")
        resources.updateConfiguration(
            Configuration(resources.configuration).also { it.setLocale(locale) },
            resources.displayMetrics
        )

        AccessibilityPowerService.onRamCleanRequest = { viewModel.onKeyComboRamClean() }

        setContent {
            val settings by settingsRepository.settings.collectAsState(initial = AppSettings())
            val accentColor = when (settings.accentColor) {
                "green" -> GlSuccess
                "orange" -> GlOrange
                "purple" -> GlPurple
                else -> GlBlue
            }
            // LocalContext is NOT overridden — Activity reference stays intact
            // so context.finish(), activity casts, BackHandler all keep working
            CompositionLocalProvider(LocalAccentColor provides accentColor) {
                GlTheme {
                    MainScreen(viewModel = viewModel)
                }
            }
        }
    }

    fun restartApp() {
        val intent = packageManager.getLaunchIntentForPackage(packageName) ?: return
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
    }

    override fun onDestroy() {
        AccessibilityPowerService.onRamCleanRequest = null
        super.onDestroy()
    }
}
