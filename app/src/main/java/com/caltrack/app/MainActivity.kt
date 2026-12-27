package com.caltrack.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.caltrack.app.ui.CalTrackViewModel
import com.caltrack.app.ui.CalTrackViewModelFactory
import com.caltrack.app.ui.navigation.CalTrackRoot
import com.caltrack.app.ui.theme.CalTrackTheme

class MainActivity : ComponentActivity() {
    private val viewModel: CalTrackViewModel by viewModels {
        CalTrackViewModelFactory((application as CalTrackApplication).repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                Color.TRANSPARENT,
                Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                Color.WHITE,
                Color.WHITE
            )
        )
        setContent {
            CalTrackTheme {
                CalTrackRoot(viewModel)
            }
        }
    }
}
