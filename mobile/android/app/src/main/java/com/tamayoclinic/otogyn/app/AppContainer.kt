package com.tamayoclinic.otogyn.app

import com.tamayoclinic.otogyn.core.network.ApiClient
import com.tamayoclinic.otogyn.core.session.SessionManager
import com.tamayoclinic.otogyn.core.session.TokenStorage
import com.tamayoclinic.otogyn.features.account.di.AccountContainer
import com.tamayoclinic.otogyn.features.appointments.di.AppointmentsContainer
import com.tamayoclinic.otogyn.features.auth.di.AuthContainer
import com.tamayoclinic.otogyn.features.calendar.di.CalendarContainer
import com.tamayoclinic.otogyn.features.dashboard.di.DashboardContainer
import com.tamayoclinic.otogyn.features.finances.di.FinancesContainer
import com.tamayoclinic.otogyn.features.forms.di.FormsContainer
import com.tamayoclinic.otogyn.features.patients.di.PatientsContainer

/** Lives as long as the process: one storage, one client and one expiry channel. */
class AppContainer(baseUrl: String, tokenStorage: TokenStorage) {
    private val sessionManager = SessionManager()
    private val apiClient = ApiClient(baseUrl, tokenStorage, sessionManager::notifyExpired)

    val auth = AuthContainer(apiClient, tokenStorage)
    val account = AccountContainer(auth.signOut)
    val dashboard = DashboardContainer(apiClient)
    val appointments = AppointmentsContainer(apiClient)
    val calendar = CalendarContainer(apiClient)
    val patients = PatientsContainer(apiClient)
    val finances = FinancesContainer(apiClient, appointments.listPatientOptions)
    val forms = FormsContainer(apiClient, appointments.listPatientOptions, patients.getPatientDetail)

    fun appRootViewModel(): AppRootViewModel = AppRootViewModel(
        auth.getCurrentSession,
        auth.hasStoredSession,
        auth.signOut,
        sessionManager.expired,
    )
}
