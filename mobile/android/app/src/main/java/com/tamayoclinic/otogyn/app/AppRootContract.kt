package com.tamayoclinic.otogyn.app

import com.tamayoclinic.otogyn.features.auth.domain.model.UserSession

sealed interface AppRootState {
    data object Loading : AppRootState
    data class SignedOut(val message: String? = null) : AppRootState
    data class SignedIn(val session: UserSession) : AppRootState
    data class Failed(val message: String) : AppRootState
}

sealed interface AppRootIntent {
    data object Start : AppRootIntent
    data object Retry : AppRootIntent
    data class SignedIn(val session: UserSession) : AppRootIntent
    data object SignedOut : AppRootIntent
}
