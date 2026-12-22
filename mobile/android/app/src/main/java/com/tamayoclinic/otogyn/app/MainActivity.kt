package com.tamayoclinic.otogyn.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.tamayoclinic.otogyn.core.designsystem.OtoGynTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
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
