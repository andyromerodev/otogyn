package com.tamayoclinic.otogyn.features.account.presentation

data class AccountState(
    val name: String,
    val email: String,
    val roleLabel: String,
    val isSigningOut: Boolean = false,
)

sealed interface AccountIntent {
    data object SignOut : AccountIntent
}

sealed interface AccountEffect {
    data object SignedOut : AccountEffect
}
