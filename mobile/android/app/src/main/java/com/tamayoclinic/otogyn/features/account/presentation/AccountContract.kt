package com.tamayoclinic.otogyn.features.account.presentation

data class AccountState(
    val name: String,
    val email: String,
    val roleLabel: String,
    val isSigningOut: Boolean = false,
    /** Only the admin doctor may see finances; the server enforces it too. */
    val showsFinances: Boolean = false,
)

sealed interface AccountIntent {
    data object SignOut : AccountIntent

    data object OpenFinances : AccountIntent

    /** Every role reads the patient forms; the server enforces it too. */
    data object OpenForms : AccountIntent
}

sealed interface AccountEffect {
    data object SignedOut : AccountEffect

    data object OpenFinances : AccountEffect

    data object OpenForms : AccountEffect
}
