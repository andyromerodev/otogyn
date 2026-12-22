package com.tamayoclinic.otogyn.features.auth.di

import com.tamayoclinic.otogyn.core.network.ApiClient
import com.tamayoclinic.otogyn.core.session.TokenStorage
import com.tamayoclinic.otogyn.features.auth.data.remote.AuthRemoteDataSourceImpl
import com.tamayoclinic.otogyn.features.auth.data.repository.AuthRepositoryImpl
import com.tamayoclinic.otogyn.features.auth.domain.repository.AuthRepository
import com.tamayoclinic.otogyn.features.auth.domain.usecase.GetCurrentSessionUseCase
import com.tamayoclinic.otogyn.features.auth.domain.usecase.HasStoredSessionUseCase
import com.tamayoclinic.otogyn.features.auth.domain.usecase.SignInUseCase
import com.tamayoclinic.otogyn.features.auth.domain.usecase.SignOutUseCase
import com.tamayoclinic.otogyn.features.auth.presentation.login.LoginViewModel

class AuthContainer(apiClient: ApiClient, tokenStorage: TokenStorage) {
    private val repository: AuthRepository =
        AuthRepositoryImpl(AuthRemoteDataSourceImpl(apiClient), tokenStorage)

    val signIn = SignInUseCase(repository)
    val signOut = SignOutUseCase(repository)
    val getCurrentSession = GetCurrentSessionUseCase(repository)
    val hasStoredSession = HasStoredSessionUseCase(repository)

    fun loginViewModel(): LoginViewModel = LoginViewModel(signIn)
}
