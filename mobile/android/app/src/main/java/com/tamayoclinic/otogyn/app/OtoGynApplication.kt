package com.tamayoclinic.otogyn.app

import android.app.Application
import com.tamayoclinic.otogyn.BuildConfig
import com.tamayoclinic.otogyn.core.session.KeystoreTokenStorage

/** An Activity is recreated on configuration changes; the container must outlive it. */
class OtoGynApplication : Application() {
    val container by lazy {
        AppContainer(BuildConfig.API_BASE_URL, KeystoreTokenStorage(this))
    }
}
