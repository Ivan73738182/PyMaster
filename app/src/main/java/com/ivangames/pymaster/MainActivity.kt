package com.ivangames.pymaster

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ivangames.pymaster.data.settings.AppSettings
import com.ivangames.pymaster.ui.common.LocalAppContainer
import com.ivangames.pymaster.ui.navigation.PyMasterRoot
import com.ivangames.pymaster.ui.theme.PyMasterTheme

/**
 * Единственная Activity приложения. Экраны и навигация находятся внутри Compose.
 */
class MainActivity : ComponentActivity() {

    private val container: AppContainer
        get() = (application as PyMasterApp).container

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val settings by container.settings.settings.collectAsStateWithLifecycle(
                initialValue = AppSettings(),
            )
            val darkTheme = settings.darkTheme

            // Цвет иконок в системных панелях (часы, батарея, кнопки) должен читаться на фоне приложения.
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }

            PyMasterTheme(darkTheme = darkTheme) {
                CompositionLocalProvider(LocalAppContainer provides container) {
                    PyMasterRoot()
                }
            }
        }
    }
}
