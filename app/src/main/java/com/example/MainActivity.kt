package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.CloudApiApp
import com.example.ui.CloudApiViewModel
import com.example.ui.theme.CloudApiTheme

class MainActivity : ComponentActivity() {

    private val viewModel: CloudApiViewModel by viewModels {
        ViewModelProvider.AndroidViewModelFactory.getInstance(application)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val view = LocalView.current

            if (!view.isInEditMode) {
                SideEffect {
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !uiState.isDarkTheme
                    controller.isAppearanceLightNavigationBars = !uiState.isDarkTheme
                }
            }

            CloudApiTheme(darkTheme = uiState.isDarkTheme) {
                CloudApiApp(viewModel = viewModel)
            }
        }
    }
}
