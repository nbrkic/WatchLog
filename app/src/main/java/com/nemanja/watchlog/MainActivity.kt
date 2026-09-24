package com.nemanja.watchlog

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.nemanja.watchlog.domain.model.ThemeMode
import com.nemanja.watchlog.domain.repository.SettingsRepository
import com.nemanja.watchlog.ui.navigation.WatchLogNavHost
import com.nemanja.watchlog.ui.theme.WatchLogTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // One tiny local read up front so a user who picked Dark never sees a light first frame
        // while the preference loads asynchronously.
        val initialTheme = runBlocking { settingsRepository.currentThemeMode() }

        setContent {
            val themeMode by settingsRepository.themeMode.collectAsState(initial = initialTheme)
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> systemDark
            }

            // The system decides status/navigation bar icon colors from the *system* dark mode unless
            // told otherwise, which would leave dark icons on a dark app (or the reverse) when the user
            // overrides the theme.
            DisposableEffect(darkTheme) {
                // The window behind the first frame matches the theme instead of flashing the system default.
                window.setBackgroundDrawable(ColorDrawable(if (darkTheme) DARK_WINDOW else LIGHT_WINDOW))
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(LIGHT_SCRIM, DARK_SCRIM) { darkTheme }
                )
                onDispose { }
            }

            WatchLogTheme(darkTheme = darkTheme) {
                WatchLogNavHost()
            }
        }
    }

    private companion object {
        val LIGHT_SCRIM = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
        val DARK_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
        val DARK_WINDOW = Color.rgb(0x08, 0x0D, 0x14)
        val LIGHT_WINDOW = Color.rgb(0xF4, 0xF7, 0xFA)
    }
}
