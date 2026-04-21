package com.globelink.sysmanager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.globelink.sysmanager.ui.screens.MainScreen
import com.globelink.sysmanager.ui.screens.MainViewModel
import com.globelink.sysmanager.ui.theme.GlTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GlTheme {
                MainScreen(viewModel = viewModel)
            }
        }
    }
}
