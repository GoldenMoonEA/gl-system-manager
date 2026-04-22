package com.globelink.sysmanager

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.globelink.sysmanager.ui.theme.GlBlue
import com.globelink.sysmanager.ui.theme.InterFamily
import com.globelink.sysmanager.ui.theme.MontserratFamily
import com.globelink.sysmanager.util.GlStrings
import com.globelink.sysmanager.util.LocaleHelper
import kotlinx.coroutines.delay
import java.util.Locale

class SplashActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        val lang = newBase.getSharedPreferences("gl_prefs", Context.MODE_PRIVATE)
            .getString("language", "tr") ?: "tr"
        val locale = Locale(lang)
        Locale.setDefault(locale)
        val config = Configuration()
        config.setLocale(locale)
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val lang = LocaleHelper.read(this)
        GlStrings.setLang(lang)

        setContent {
            SplashScreen {
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            }
        }
    }
}

@Composable
private fun SplashScreen(onFinish: () -> Unit) {
    var dotIndex by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        delay(1500)
        onFinish()
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(300)
            dotIndex = (dotIndex + 1) % 3
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0A)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            GlLogoBox()

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = "GL System Manager",
                fontFamily = MontserratFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(32.dp))

            DotsIndicator(dotIndex = dotIndex)

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = GlStrings.loading,
                fontFamily = InterFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 13.sp,
                color = Color(0xFF9E9E9E)
            )
        }
    }
}

@Composable
private fun GlLogoBox() {
    Box(
        modifier = Modifier
            .size(120.dp)
            .background(GlBlue, RoundedCornerShape(24.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "GL",
            fontFamily = MontserratFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 52.sp,
            color = Color.White
        )
    }
}

@Composable
private fun DotsIndicator(dotIndex: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 8.dp)
    ) {
        repeat(3) { i ->
            Text(
                text = if (i == dotIndex) "●" else "○",
                fontSize = 16.sp,
                color = if (i == dotIndex) GlBlue else Color(0xFF555555)
            )
        }
    }
}
