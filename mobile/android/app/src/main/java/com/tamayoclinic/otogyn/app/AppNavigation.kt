package com.tamayoclinic.otogyn.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tamayoclinic.otogyn.R
import com.tamayoclinic.otogyn.core.designsystem.ErrorView
import com.tamayoclinic.otogyn.core.designsystem.LoadingView
import com.tamayoclinic.otogyn.features.account.presentation.AccountScreen
import com.tamayoclinic.otogyn.features.auth.domain.model.UserSession
import com.tamayoclinic.otogyn.features.auth.presentation.login.LoginScreen

private const val SIGNED_OUT_SCOPE = "signedOut"
private const val SIGNED_IN_SCOPE = "signedIn"

private enum class Tab(val title: String, val icon: Int) {
    Patients("Pacientes", R.drawable.ic_patients),
    Account("Cuenta", R.drawable.ic_account),
}

@Composable
fun AppNavigation(container: AppContainer) {
    val rootViewModel = viewModel { container.appRootViewModel() }
    val stores = viewModel { SessionViewModelStores() }
    val state by rootViewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(rootViewModel) { rootViewModel.onIntent(AppRootIntent.Start) }

    when (val current = state) {
        AppRootState.Loading -> Centered { LoadingView() }

        is AppRootState.Failed -> Centered {
            ErrorView(
                message = current.message,
                onRetry = { rootViewModel.onIntent(AppRootIntent.Retry) },
            )
        }

        is AppRootState.SignedOut -> Scoped(stores, SIGNED_OUT_SCOPE) {
            LoginScreen(
                viewModel = viewModel { container.auth.loginViewModel() },
                notice = current.message,
                onSignedIn = { rootViewModel.onIntent(AppRootIntent.SignedIn(it)) },
            )
        }

        is AppRootState.SignedIn -> Scoped(stores, SIGNED_IN_SCOPE) {
            MainTabs(
                container = container,
                session = current.session,
                onSignedOut = { rootViewModel.onIntent(AppRootIntent.SignedOut) },
            )
        }
    }
}

@Composable
private fun Scoped(stores: SessionViewModelStores, scope: String, content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalViewModelStoreOwner provides stores.ownerFor(scope),
        content = content,
    )
}

@Composable
private fun MainTabs(container: AppContainer, session: UserSession, onSignedOut: () -> Unit) {
    var selected by rememberSaveable { mutableStateOf(Tab.Patients) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selected == tab,
                        onClick = { selected = tab },
                        // The label already names the tab.
                        icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                        label = { Text(tab.title) },
                    )
                }
            }
        },
    ) { padding ->
        Box(modifier = Modifier.padding(padding).consumeWindowInsets(padding)) {
            when (selected) {
                Tab.Patients -> PatientsPlaceholder()
                Tab.Account -> AccountScreen(
                    viewModel = viewModel { container.account.accountViewModel(session) },
                    onSignedOut = onSignedOut,
                )
            }
        }
    }
}

/** Stands in until the patients feature exists. */
@Composable
private fun PatientsPlaceholder() {
    Centered {
        Text(
            text = "Pacientes",
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(text = "Próximamente", style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun Centered(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        content()
    }
}
