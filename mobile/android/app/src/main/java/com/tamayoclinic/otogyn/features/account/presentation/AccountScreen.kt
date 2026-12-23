package com.tamayoclinic.otogyn.features.account.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.tamayoclinic.otogyn.core.designsystem.LoadingView
import com.tamayoclinic.otogyn.core.designsystem.PrimaryButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun AccountScreen(viewModel: AccountViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    AccountContent(state = state, onIntent = viewModel::onIntent)
}

/**
 * Must stay composed for as long as the user is signed in: a sign out started on the account tab
 * has to finish even if the user moves to another one.
 */
@Composable
fun AccountEffects(viewModel: AccountViewModel, onSignedOut: () -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnSignedOut by rememberUpdatedState(onSignedOut)

    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            // Immediate dispatch: an effect is never taken from the channel and then dropped.
            withContext(Dispatchers.Main.immediate) {
                viewModel.effects.collect { effect ->
                    when (effect) {
                        AccountEffect.SignedOut -> currentOnSignedOut()
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountContent(state: AccountState, onIntent: (AccountIntent) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "Cuenta",
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(text = state.name, style = MaterialTheme.typography.titleLarge)
        Text(text = state.email, style = MaterialTheme.typography.bodyLarge)
        Text(text = state.roleLabel, style = MaterialTheme.typography.bodyMedium)
        PrimaryButton(
            title = "Cerrar sesión",
            onClick = { onIntent(AccountIntent.SignOut) },
            modifier = Modifier.padding(top = 16.dp),
            isEnabled = !state.isSigningOut,
        )
        if (state.isSigningOut) LoadingView()
    }
}
