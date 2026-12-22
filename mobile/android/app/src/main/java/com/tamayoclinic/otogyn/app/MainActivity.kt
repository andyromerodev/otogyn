package com.tamayoclinic.otogyn.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.tamayoclinic.otogyn.core.designsystem.OtoGynTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // The app only has a light theme: dark system bar icons, whatever the system mode is.
        val lightBars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = lightBars, navigationBarStyle = lightBars)
        super.onCreate(savedInstanceState)
        val container = (application as OtoGynApplication).container
        setContent {
            OtoGynTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppNavigation(container)
                }
            }
        }
    }
}
