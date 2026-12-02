package com.hydrotrack.app

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.hydrotrack.app.ui.navigation.HydroTrackAppRoot
import com.hydrotrack.app.ui.theme.HydroTrackTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        super.onCreate(savedInstanceState)

        val appContainer = (application as HydroTrackApp).container
        setContent {
            HydroTrackTheme {
                HydroTrackAppRoot(appContainer = appContainer)
            }
        }
    }
}
