package com.mov3lix.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.mov3lix.app.ui.navigation.Mov3LixNavHost
import com.mov3lix.app.ui.theme.Mov3LixTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as Mov3LixApp).container
        setContent {
            val settings by container.settingsRepository.settings.collectAsState()
            Mov3LixTheme(
                themeStyle = settings.themeStyle,
                themeMode = settings.themeMode,
                glassEffectsEnabled = settings.glassEffectsEnabled
            ) {
                Mov3LixNavHost(container = container)
            }
        }
    }
}
