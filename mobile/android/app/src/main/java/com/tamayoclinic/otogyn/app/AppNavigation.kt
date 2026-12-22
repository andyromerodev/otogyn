package com.tamayoclinic.otogyn.app

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import com.tamayoclinic.otogyn.R
import com.tamayoclinic.otogyn.core.designsystem.ErrorView
import com.tamayoclinic.otogyn.core.designsystem.LoadingView
import com.tamayoclinic.otogyn.features.account.presentation.AccountEffects
import com.tamayoclinic.otogyn.features.account.presentation.AccountScreen
import com.tamayoclinic.otogyn.features.auth.domain.model.UserSession
import com.tamayoclinic.otogyn.features.auth.presentation.login.LoginScreen
import com.tamayoclinic.otogyn.features.patients.presentation.list.PatientListIntent
import com.tamayoclinic.otogyn.features.patients.presentation.list.PatientListScreen

private const val SIGNED_OUT_SCOPE = "signedOut"
private const val SIGNED_IN_SCOPE = "signedIn"

private const val PATIENT_LIST_ROUTE = "patients/list"
private const val PATIENT_CREATE_ROUTE = "patients/new"
private const val PATIENT_DETAIL_ROUTE = "patients/detail/{id}"

private enum class Tab(val route: String, val title: String, val icon: Int) {
    Patients("patients", "Pacientes", R.drawable.ic_patients),
    Account("account", "Cuenta", R.drawable.ic_account),
}

@Composable
fun AppNavigation(container: AppContainer) {
    val rootViewModel = viewModel { container.appRootViewModel() }
    val stores = viewModel { SessionViewModelStores() }
    val state by rootViewModel.state.collectAsStateWithLifecycle()
    // Holds the saved navigation history of the signed in user, so that signing out can drop it.
    val saveableStates = rememberSaveableStateHolder()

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
            // Runs after the signed in content is gone, also when the history was only restored.
            LaunchedEffect(Unit) { saveableStates.removeState(SIGNED_IN_SCOPE) }
            LoginScreen(
                viewModel = viewModel { container.auth.loginViewModel() },
                notice = current.message,
                onSignedIn = { rootViewModel.onIntent(AppRootIntent.SignedIn(it)) },
            )
        }

        is AppRootState.SignedIn -> Scoped(stores, SIGNED_IN_SCOPE) {
            saveableStates.SaveableStateProvider(SIGNED_IN_SCOPE) {
                MainTabs(
                    container = container,
                    session = current.session,
                    onSignedOut = { rootViewModel.onIntent(AppRootIntent.SignedOut) },
                )
            }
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
    val navController = rememberNavController()
    val currentEntry by navController.currentBackStackEntryAsState()
    // Outside the NavHost: popping the account tab must not cancel a sign out half way.
    val accountViewModel = viewModel { container.account.accountViewModel(session) }

    AccountEffects(viewModel = accountViewModel, onSignedOut = onSignedOut)
    // Also outside the NavHost: search, filter and pages survive tab changes until sign out.
    val patientListViewModel = viewModel { container.patients.patientListViewModel() }
    // The list may be stale after visiting a screen that can change a patient.
    var refreshPatients by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentEntry?.destination?.hierarchy
                            ?.any { it.route == tab.route } == true,
                        onClick = {
                            navController.navigate(tab.route) {
                                // One copy of each tab, and each keeps its own history.
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        // The label already names the tab.
                        icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                        label = { Text(tab.title) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Tab.Patients.route,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        ) {
            navigation(startDestination = PATIENT_LIST_ROUTE, route = Tab.Patients.route) {
                composable(PATIENT_LIST_ROUTE) {
                    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                        if (refreshPatients) {
                            refreshPatients = false
                            patientListViewModel.onIntent(PatientListIntent.Refresh)
                        }
                    }
                    PatientListScreen(
                        viewModel = patientListViewModel,
                        onOpenDetail = { id ->
                            refreshPatients = true
                            navController.navigate("patients/detail/${Uri.encode(id)}") {
                                launchSingleTop = true
                            }
                        },
                        onOpenCreate = {
                            refreshPatients = true
                            navController.navigate(PATIENT_CREATE_ROUTE) { launchSingleTop = true }
                        },
                    )
                }
                composable(PATIENT_CREATE_ROUTE) { Placeholder("Registrar paciente") }
                composable(PATIENT_DETAIL_ROUTE) { Placeholder("Detalle del paciente") }
            }
            composable(Tab.Account.route) { AccountScreen(viewModel = accountViewModel) }
        }
    }
}

/** Stands in until the detail and form screens exist. */
@Composable
private fun Placeholder(title: String) {
    Centered {
        Text(
            text = title,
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
