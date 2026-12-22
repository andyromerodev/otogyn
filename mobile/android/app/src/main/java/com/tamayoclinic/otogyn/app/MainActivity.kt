package com.tamayoclinic.otogyn.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tamayoclinic.otogyn.BuildConfig
import com.tamayoclinic.otogyn.core.designsystem.OtoGynTheme
import com.tamayoclinic.otogyn.core.network.ApiClient
import com.tamayoclinic.otogyn.core.session.KeystoreTokenStorage
import com.tamayoclinic.otogyn.features.auth.di.AuthContainer
import com.tamayoclinic.otogyn.features.auth.presentation.login.LoginScreen

class MainActivity : ComponentActivity() {
    // Minimal wiring until AppContainer and the navigation take over.
    private val authContainer by lazy {
        val tokenStorage = KeystoreTokenStorage(applicationContext)
        AuthContainer(ApiClient(BuildConfig.API_BASE_URL, tokenStorage) {}, tokenStorage)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            OtoGynTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    var signedInName by rememberSaveable { mutableStateOf<String?>(null) }
                    val name = signedInName
                    if (name == null) {
                        LoginScreen(
                            viewModel = viewModel { authContainer.loginViewModel() },
                            onSignedIn = { signedInName = it.name },
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(text = name)
                        }
                    }
                }
            }
        }
    }
}
