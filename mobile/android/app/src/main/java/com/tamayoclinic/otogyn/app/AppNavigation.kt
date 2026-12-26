package com.tamayoclinic.otogyn.app

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.tamayoclinic.otogyn.R
import com.tamayoclinic.otogyn.core.designsystem.ErrorView
import com.tamayoclinic.otogyn.core.designsystem.LoadingView
import com.tamayoclinic.otogyn.core.designsystem.OtoGynColors
import com.tamayoclinic.otogyn.features.account.presentation.AccountEffects
import com.tamayoclinic.otogyn.features.account.presentation.AccountScreen
import com.tamayoclinic.otogyn.features.appointments.presentation.detail.AppointmentDetailScreen
import com.tamayoclinic.otogyn.features.appointments.presentation.form.AppointmentFormScreen
import com.tamayoclinic.otogyn.features.appointments.presentation.list.AppointmentListIntent
import com.tamayoclinic.otogyn.features.appointments.presentation.list.AppointmentListScreen
import com.tamayoclinic.otogyn.features.auth.domain.model.UserSession
import com.tamayoclinic.otogyn.features.auth.presentation.login.LoginScreen
import com.tamayoclinic.otogyn.features.calendar.presentation.CalendarIntent
import com.tamayoclinic.otogyn.features.calendar.presentation.CalendarScreen
import com.tamayoclinic.otogyn.features.dashboard.presentation.DashboardIntent
import com.tamayoclinic.otogyn.features.dashboard.presentation.DashboardScreen
import com.tamayoclinic.otogyn.features.finances.domain.model.Movement
import com.tamayoclinic.otogyn.features.finances.presentation.expense.ExpenseFormScreen
import com.tamayoclinic.otogyn.features.finances.presentation.movements.MovementListScreen
import com.tamayoclinic.otogyn.features.finances.presentation.overview.FinanceOverviewIntent
import com.tamayoclinic.otogyn.features.finances.presentation.overview.FinanceOverviewScreen
import com.tamayoclinic.otogyn.features.finances.presentation.overview.FinanceOverviewViewModel
import com.tamayoclinic.otogyn.features.finances.presentation.payment.PaymentFormScreen
import com.tamayoclinic.otogyn.features.forms.presentation.FormsScreen
import com.tamayoclinic.otogyn.features.forms.presentation.preevaluation.PreEvaluationDetailScreen
import com.tamayoclinic.otogyn.features.forms.presentation.preevaluation.PreEvaluationListIntent
import com.tamayoclinic.otogyn.features.forms.presentation.preevaluation.PreEvaluationListViewModel
import com.tamayoclinic.otogyn.features.forms.presentation.presurgical.PresurgicalDetailScreen
import com.tamayoclinic.otogyn.features.forms.presentation.presurgical.PresurgicalListIntent
import com.tamayoclinic.otogyn.features.forms.presentation.presurgical.PresurgicalListViewModel
import com.tamayoclinic.otogyn.features.patients.presentation.detail.PatientDetailScreen
import com.tamayoclinic.otogyn.features.patients.presentation.form.PatientFormScreen
import com.tamayoclinic.otogyn.features.patients.presentation.list.PatientListIntent
import com.tamayoclinic.otogyn.features.patients.presentation.list.PatientListScreen

private const val SIGNED_OUT_SCOPE = "signedOut"
private const val SIGNED_IN_SCOPE = "signedIn"

private const val DASHBOARD_HOME_ROUTE = "dashboard/home"
private const val DASHBOARD_APPOINTMENT_ROUTE = "dashboard/appointment/{id}"
private const val APPOINTMENT_LIST_ROUTE = "appointments/list"
private const val APPOINTMENT_DETAIL_ROUTE = "appointments/detail/{id}"
private const val APPOINTMENT_CREATE_ROUTE = "appointments/new"
private const val APPOINTMENT_EDIT_ROUTE = "appointments/edit/{id}"
private const val CALENDAR_HOME_ROUTE = "calendar/home"
private const val CALENDAR_APPOINTMENT_ROUTE = "calendar/appointment/{id}"
private const val PATIENT_LIST_ROUTE = "patients/list"
private const val PATIENT_CREATE_ROUTE = "patients/new"
private const val PATIENT_DETAIL_ROUTE = "patients/detail/{id}?urgent={urgent}"
private const val PATIENT_EDIT_ROUTE = "patients/edit/{id}"
private const val ACCOUNT_HOME_ROUTE = "account/home"
private const val FORMS_ROUTE = "account/forms"
private const val PRE_EVALUATION_ROUTE = "account/forms/pre-evaluation/{id}"
private const val PRESURGICAL_ROUTE = "account/forms/presurgical/{id}"
private const val FORMS_PATIENT_ROUTE = "account/forms/patient/{id}"
private const val FINANCES_ROUTE = "account/finances"
private const val FINANCE_MOVEMENTS_ROUTE = "account/finances/movements"
private const val PAYMENT_CREATE_ROUTE = "account/finances/payment"
private const val PAYMENT_EDIT_ROUTE = "account/finances/payment/{id}"
private const val EXPENSE_CREATE_ROUTE = "account/finances/expense"
private const val EXPENSE_EDIT_ROUTE = "account/finances/expense/{id}"

private enum class Tab(val route: String, val title: String, val icon: Int) {
    Dashboard("dashboard", "Inicio", R.drawable.ic_home),
    Appointments("appointments", "Citas", R.drawable.ic_appointments),
    Calendar("calendar", "Calendario", R.drawable.ic_calendar),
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

    AccountEffects(
        viewModel = accountViewModel,
        onSignedOut = onSignedOut,
        onOpenFinances = { navController.navigate(FINANCES_ROUTE) { launchSingleTop = true } },
        onOpenForms = { navController.navigate(FORMS_ROUTE) { launchSingleTop = true } },
    )
    // Also outside the NavHost: the dashboard keeps its content across tab changes.
    val dashboardViewModel = viewModel { container.dashboard.dashboardViewModel() }
    // Also outside the NavHost: search, filter and pages survive tab changes until sign out.
    val appointmentListViewModel = viewModel { container.appointments.appointmentListViewModel() }
    // Also outside the NavHost: the selected day and month survive tab changes.
    val calendarViewModel = viewModel { container.calendar.calendarViewModel() }
    val patientListViewModel = viewModel { container.patients.patientListViewModel() }

    // The activity lifecycle, not the destination: only leaving the app counts as background.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, dashboardViewModel, calendarViewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) {
                dashboardViewModel.onIntent(DashboardIntent.Foregrounded)
                calendarViewModel.onIntent(CalendarIntent.Foregrounded)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // One signal feeds every screen that shows appointments, without any feature importing another.
    val onAppointmentChanged: () -> Unit = {
        dashboardViewModel.onIntent(DashboardIntent.AppointmentChanged)
        appointmentListViewModel.onIntent(AppointmentListIntent.AppointmentChanged)
        calendarViewModel.onIntent(CalendarIntent.AppointmentChanged)
    }

    val openTab: (Tab) -> Unit = { tab ->
        navController.navigate(tab.route) {
            // One copy of each tab, and each keeps its own history.
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        bottomBar = {
            // The forms take the whole screen: they are left only by saving or cancelling.
            val route = currentEntry?.destination?.route
            if (
                route == PATIENT_CREATE_ROUTE ||
                route == PATIENT_EDIT_ROUTE ||
                route == APPOINTMENT_CREATE_ROUTE ||
                route == APPOINTMENT_EDIT_ROUTE ||
                route == PAYMENT_CREATE_ROUTE ||
                route == PAYMENT_EDIT_ROUTE ||
                route == EXPENSE_CREATE_ROUTE ||
                route == EXPENSE_EDIT_ROUTE
            ) {
                return@Scaffold
            }
            NavigationBar(
                containerColor = OtoGynColors.TonalSurface,
                tonalElevation = 0.dp,
            ) {
                Tab.entries.forEach { tab ->
                    val selected = currentEntry?.destination?.hierarchy
                        ?.any { it.route == tab.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = { openTab(tab) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.White,
                            selectedTextColor = OtoGynColors.Primary,
                            indicatorColor = OtoGynColors.Primary,
                            unselectedIconColor = OtoGynColors.TextSecondary,
                            unselectedTextColor = OtoGynColors.TextSecondary,
                        ),
                        // The label already names the tab.
                        icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                        label = {
                            // Like the iOS tab bar, labels keep their design size so all five stay
                            // whole on one line; TalkBack still reads the full title.
                            val density = LocalDensity.current
                            CompositionLocalProvider(
                                LocalDensity provides Density(
                                    density = density.density,
                                    fontScale = tabLabelFontScale(density.fontScale),
                                ),
                            ) {
                                Text(
                                    text = tab.title,
                                    maxLines = 1,
                                    softWrap = false,
                                    textAlign = TextAlign.Center,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                        },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Tab.Dashboard.route,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        ) {
            navigation(startDestination = DASHBOARD_HOME_ROUTE, route = Tab.Dashboard.route) {
                composable(DASHBOARD_HOME_ROUTE) {
                    DashboardScreen(
                        viewModel = dashboardViewModel,
                        onOpenDetail = { id ->
                            navController.navigate("dashboard/appointment/${Uri.encode(id)}") {
                                launchSingleTop = true
                            }
                        },
                        onOpenAll = { openTab(Tab.Appointments) },
                        onOpenCreate = {
                            navController.navigate(APPOINTMENT_CREATE_ROUTE) { launchSingleTop = true }
                        },
                    )
                }
                composable(DASHBOARD_APPOINTMENT_ROUTE) { entry ->
                    val id = requireNotNull(entry.arguments?.getString("id"))
                    AppointmentDetailScreen(
                        viewModel = viewModel { container.appointments.appointmentDetailViewModel(id) },
                        onChanged = onAppointmentChanged,
                        onOpenEdit = { appointmentId ->
                            navController.navigate("appointments/edit/${Uri.encode(appointmentId)}") {
                                launchSingleTop = true
                            }
                        },
                        onBack = dropUnlessResumed { navController.popBackStack() },
                    )
                }
            }
            navigation(startDestination = APPOINTMENT_LIST_ROUTE, route = Tab.Appointments.route) {
                composable(APPOINTMENT_LIST_ROUTE) {
                    AppointmentListScreen(
                        viewModel = appointmentListViewModel,
                        onOpenDetail = { id ->
                            navController.navigate("appointments/detail/${Uri.encode(id)}") {
                                launchSingleTop = true
                            }
                        },
                        onOpenCreate = {
                            navController.navigate(APPOINTMENT_CREATE_ROUTE) { launchSingleTop = true }
                        },
                    )
                }
                composable(APPOINTMENT_DETAIL_ROUTE) { entry ->
                    val id = requireNotNull(entry.arguments?.getString("id"))
                    AppointmentDetailScreen(
                        viewModel = viewModel { container.appointments.appointmentDetailViewModel(id) },
                        onChanged = onAppointmentChanged,
                        onOpenEdit = { appointmentId ->
                            navController.navigate("appointments/edit/${Uri.encode(appointmentId)}") {
                                launchSingleTop = true
                            }
                        },
                        onBack = dropUnlessResumed { navController.popBackStack() },
                    )
                }
            }
            navigation(startDestination = CALENDAR_HOME_ROUTE, route = Tab.Calendar.route) {
                composable(CALENDAR_HOME_ROUTE) {
                    CalendarScreen(
                        viewModel = calendarViewModel,
                        onOpenDetail = { id ->
                            navController.navigate("calendar/appointment/${Uri.encode(id)}") {
                                launchSingleTop = true
                            }
                        },
                    )
                }
                composable(CALENDAR_APPOINTMENT_ROUTE) { entry ->
                    val id = requireNotNull(entry.arguments?.getString("id"))
                    AppointmentDetailScreen(
                        viewModel = viewModel { container.appointments.appointmentDetailViewModel(id) },
                        onChanged = onAppointmentChanged,
                        onOpenEdit = { appointmentId ->
                            navController.navigate("appointments/edit/${Uri.encode(appointmentId)}") {
                                launchSingleTop = true
                            }
                        },
                        onBack = dropUnlessResumed { navController.popBackStack() },
                    )
                }
            }
            navigation(startDestination = PATIENT_LIST_ROUTE, route = Tab.Patients.route) {
                composable(PATIENT_LIST_ROUTE) {
                    PatientListScreen(
                        viewModel = patientListViewModel,
                        onOpenDetail = { id ->
                            val urgent = patientListViewModel.state.value.patients
                                .any { it.id == id && it.hasUrgentAppointment }
                            navController.navigate("patients/detail/${Uri.encode(id)}?urgent=$urgent") {
                                launchSingleTop = true
                            }
                        },
                        onOpenCreate = {
                            navController.navigate(PATIENT_CREATE_ROUTE) { launchSingleTop = true }
                        },
                    )
                }
                // Only a successful save refreshes the list; its rows come from the list endpoint.
                val onSaved: () -> Unit = {
                    patientListViewModel.onIntent(PatientListIntent.Refresh)
                    navController.popBackStack()
                }
                composable(PATIENT_CREATE_ROUTE) {
                    PatientFormScreen(
                        viewModel = viewModel { container.patients.patientFormViewModel(null) },
                        onSaved = onSaved,
                        onBack = dropUnlessResumed { navController.popBackStack() },
                    )
                }
                composable(
                    PATIENT_DETAIL_ROUTE,
                    arguments = listOf(navArgument("urgent") { type = NavType.BoolType }),
                ) { entry ->
                    val id = requireNotNull(entry.arguments?.getString("id"))
                    PatientDetailScreen(
                        viewModel = viewModel {
                            val urgent = entry.arguments?.getBoolean("urgent") == true
                            container.patients.patientDetailViewModel(id, urgent)
                        },
                        onOpenEdit = { patientId ->
                            navController.navigate("patients/edit/${Uri.encode(patientId)}") {
                                launchSingleTop = true
                            }
                        },
                        onBack = dropUnlessResumed { navController.popBackStack() },
                    )
                }
                composable(PATIENT_EDIT_ROUTE) { entry ->
                    val id = requireNotNull(entry.arguments?.getString("id"))
                    PatientFormScreen(
                        viewModel = viewModel { container.patients.patientFormViewModel(id) },
                        onSaved = onSaved,
                        onBack = dropUnlessResumed { navController.popBackStack() },
                    )
                }
            }
            navigation(startDestination = ACCOUNT_HOME_ROUTE, route = Tab.Account.route) {
                composable(ACCOUNT_HOME_ROUTE) { AccountScreen(viewModel = accountViewModel) }
                composable(FORMS_ROUTE) {
                    FormsScreen(
                        preEvaluationViewModel = viewModel { container.forms.preEvaluationListViewModel() },
                        presurgicalViewModel = viewModel { container.forms.presurgicalListViewModel() },
                        onOpenPreEvaluation = { id ->
                            navController.navigate("account/forms/pre-evaluation/${Uri.encode(id)}") {
                                launchSingleTop = true
                            }
                        },
                        onOpenPresurgical = { id ->
                            navController.navigate("account/forms/presurgical/${Uri.encode(id)}") {
                                launchSingleTop = true
                            }
                        },
                        onBack = dropUnlessResumed { navController.popBackStack() },
                    )
                }
                composable(PRE_EVALUATION_ROUTE) { entry ->
                    val id = requireNotNull(entry.arguments?.getString("id"))
                    // The list's own ViewModel, to reload it after a change.
                    val forms = remember(entry) { navController.getBackStackEntry(FORMS_ROUTE) }
                    val list: PreEvaluationListViewModel =
                        viewModel(forms) { container.forms.preEvaluationListViewModel() }
                    PreEvaluationDetailScreen(
                        viewModel = viewModel { container.forms.preEvaluationDetailViewModel(id) },
                        onChanged = { patientCreated ->
                            list.onIntent(PreEvaluationListIntent.FormsChanged)
                            if (patientCreated) patientListViewModel.onIntent(PatientListIntent.Refresh)
                        },
                        onOpenPatient = { patientId ->
                            navController.navigate("account/forms/patient/${Uri.encode(patientId)}") {
                                launchSingleTop = true
                            }
                        },
                        onDeleted = {
                            list.onIntent(PreEvaluationListIntent.FormsChanged)
                            navController.popBackStack()
                        },
                        onBack = dropUnlessResumed { navController.popBackStack() },
                    )
                }
                composable(PRESURGICAL_ROUTE) { entry ->
                    val id = requireNotNull(entry.arguments?.getString("id"))
                    val forms = remember(entry) { navController.getBackStackEntry(FORMS_ROUTE) }
                    val list: PresurgicalListViewModel =
                        viewModel(forms) { container.forms.presurgicalListViewModel() }
                    PresurgicalDetailScreen(
                        viewModel = viewModel { container.forms.presurgicalDetailViewModel(id) },
                        onChanged = { list.onIntent(PresurgicalListIntent.FormsChanged) },
                        onOpenPatient = { patientId ->
                            navController.navigate("account/forms/patient/${Uri.encode(patientId)}") {
                                launchSingleTop = true
                            }
                        },
                        onBack = dropUnlessResumed { navController.popBackStack() },
                    )
                }
                composable(FORMS_PATIENT_ROUTE) { entry ->
                    val id = requireNotNull(entry.arguments?.getString("id"))
                    PatientDetailScreen(
                        viewModel = viewModel { container.patients.patientDetailViewModel(id, false) },
                        onOpenEdit = { patientId ->
                            navController.navigate("patients/edit/${Uri.encode(patientId)}") {
                                launchSingleTop = true
                            }
                        },
                        onBack = dropUnlessResumed { navController.popBackStack() },
                    )
                }
                val openMovement: (Movement) -> Unit = { movement ->
                    val form = when (movement) {
                        is Movement.Payment -> PAYMENT_CREATE_ROUTE
                        is Movement.Expense -> EXPENSE_CREATE_ROUTE
                    }
                    navController.navigate("$form/${Uri.encode(movement.id)}") { launchSingleTop = true }
                }
                composable(FINANCES_ROUTE) {
                    FinanceOverviewScreen(
                        onOpenMovement = openMovement,
                        viewModel = viewModel { container.finances.financeOverviewViewModel() },
                        onOpenMovements = {
                            navController.navigate(FINANCE_MOVEMENTS_ROUTE) { launchSingleTop = true }
                        },
                        onOpenPaymentForm = {
                            navController.navigate(PAYMENT_CREATE_ROUTE) { launchSingleTop = true }
                        },
                        onOpenExpenseForm = {
                            navController.navigate(EXPENSE_CREATE_ROUTE) { launchSingleTop = true }
                        },
                        onBack = dropUnlessResumed { navController.popBackStack() },
                    )
                }
                composable(FINANCE_MOVEMENTS_ROUTE) { entry ->
                    // The overview's own ViewModel: the movements are already loaded there.
                    val overview = remember(entry) { navController.getBackStackEntry(FINANCES_ROUTE) }
                    MovementListScreen(
                        viewModel = viewModel(overview) { container.finances.financeOverviewViewModel() },
                        onOpenMovement = openMovement,
                        onBack = dropUnlessResumed { navController.popBackStack() },
                    )
                }
                composable(PAYMENT_EDIT_ROUTE) { entry ->
                    val overview = remember(entry) { navController.getBackStackEntry(FINANCES_ROUTE) }
                    val overviewViewModel: FinanceOverviewViewModel =
                        viewModel(overview) { container.finances.financeOverviewViewModel() }
                    EditedMovement<Movement.Payment>(
                        viewModel = overviewViewModel,
                        entry = entry,
                        onMissing = { navController.popBackStack() },
                    ) { payment ->
                        PaymentFormScreen(
                            viewModel = viewModel { container.finances.paymentFormViewModel(payment) },
                            onSaved = {
                                overviewViewModel.onIntent(FinanceOverviewIntent.MovementsChanged)
                                navController.popBackStack()
                            },
                            onBack = dropUnlessResumed { navController.popBackStack() },
                        )
                    }
                }
                composable(EXPENSE_EDIT_ROUTE) { entry ->
                    val overview = remember(entry) { navController.getBackStackEntry(FINANCES_ROUTE) }
                    val overviewViewModel: FinanceOverviewViewModel =
                        viewModel(overview) { container.finances.financeOverviewViewModel() }
                    EditedMovement<Movement.Expense>(
                        viewModel = overviewViewModel,
                        entry = entry,
                        onMissing = { navController.popBackStack() },
                    ) { expense ->
                        ExpenseFormScreen(
                            viewModel = viewModel { container.finances.expenseFormViewModel(expense) },
                            onSaved = {
                                overviewViewModel.onIntent(FinanceOverviewIntent.MovementsChanged)
                                navController.popBackStack()
                            },
                            onBack = dropUnlessResumed { navController.popBackStack() },
                        )
                    }
                }
                composable(EXPENSE_CREATE_ROUTE) { entry ->
                    val overview = remember(entry) { navController.getBackStackEntry(FINANCES_ROUTE) }
                    val overviewViewModel: FinanceOverviewViewModel =
                        viewModel(overview) { container.finances.financeOverviewViewModel() }
                    ExpenseFormScreen(
                        viewModel = viewModel { container.finances.expenseFormViewModel() },
                        onSaved = {
                            overviewViewModel.onIntent(FinanceOverviewIntent.MovementsChanged)
                            navController.popBackStack()
                        },
                        onBack = dropUnlessResumed { navController.popBackStack() },
                    )
                }
                composable(PAYMENT_CREATE_ROUTE) { entry ->
                    val overview = remember(entry) { navController.getBackStackEntry(FINANCES_ROUTE) }
                    val overviewViewModel: FinanceOverviewViewModel =
                        viewModel(overview) { container.finances.financeOverviewViewModel() }
                    PaymentFormScreen(
                        viewModel = viewModel { container.finances.paymentFormViewModel() },
                        onSaved = {
                            overviewViewModel.onIntent(FinanceOverviewIntent.MovementsChanged)
                            navController.popBackStack()
                        },
                        onBack = dropUnlessResumed { navController.popBackStack() },
                    )
                }
            }
            // Outside the tabs: the appointment form covers whichever detail opened it.
            composable(APPOINTMENT_CREATE_ROUTE) {
                AppointmentFormScreen(
                    viewModel = viewModel { container.appointments.appointmentFormViewModel(null) },
                    onSaved = {
                        onAppointmentChanged()
                        navController.popBackStack()
                    },
                    onBack = dropUnlessResumed { navController.popBackStack() },
                )
            }
            composable(APPOINTMENT_EDIT_ROUTE) { entry ->
                val id = requireNotNull(entry.arguments?.getString("id"))
                AppointmentFormScreen(
                    viewModel = viewModel { container.appointments.appointmentFormViewModel(id) },
                    onSaved = {
                        onAppointmentChanged()
                        navController.popBackStack()
                    },
                    onBack = dropUnlessResumed { navController.popBackStack() },
                )
            }
        }
    }
}

/**
 * The form of the movement the route names, as the overview held it when it was opened. It is gone
 * only after the process was restored, which also lost what was typed: then the form closes.
 */
@Composable
private inline fun <reified T : Movement> EditedMovement(
    viewModel: FinanceOverviewViewModel,
    entry: NavBackStackEntry,
    crossinline onMissing: () -> Unit,
    content: @Composable (T) -> Unit,
) {
    val movement = remember(entry) {
        val id = entry.arguments?.getString("id")
        viewModel.state.value.movements.filterIsInstance<T>().firstOrNull { it.id == id }
    }
    if (movement == null) LaunchedEffect(entry) { onMissing() } else content(movement)
}

/** Caps the system font scale so bottom bar labels stay whole on one line, as on iOS. */
internal fun tabLabelFontScale(fontScale: Float): Float = fontScale.coerceAtMost(1f)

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
