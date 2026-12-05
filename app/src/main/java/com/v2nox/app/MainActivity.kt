package com.v2nox.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2nox.app.ui.theme.SolaceExpressiveTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val appearanceRepository = remember { AppearanceRepository(applicationContext) }
            val appearance by appearanceRepository.settings.collectAsStateWithLifecycle(initialValue = AppearanceSettings())
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (appearance.themeMode) {
                SolaceThemeMode.SYSTEM -> systemDark
                SolaceThemeMode.LIGHT -> false
                SolaceThemeMode.DARK, SolaceThemeMode.OLED_BLACK -> true
            }
            SolaceExpressiveTheme(
                darkTheme = darkTheme,
                oledBlack = appearance.oledBlack,
                dynamicColor = appearance.dynamicColor,
                hasWallpaper = appearance.wallpaperPath != null,
            ) {
                MainScreen(viewModel, appearance, appearanceRepository)
            }
        }
    }
}
