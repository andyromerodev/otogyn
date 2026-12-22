package com.tamayoclinic.otogyn.features.account.di

import com.tamayoclinic.otogyn.features.account.presentation.AccountViewModel
import com.tamayoclinic.otogyn.features.auth.domain.model.UserSession
import com.tamayoclinic.otogyn.features.auth.domain.usecase.SignOutUseCase

class AccountContainer(private val signOut: SignOutUseCase) {
    fun accountViewModel(session: UserSession): AccountViewModel = AccountViewModel(session, signOut)
}
