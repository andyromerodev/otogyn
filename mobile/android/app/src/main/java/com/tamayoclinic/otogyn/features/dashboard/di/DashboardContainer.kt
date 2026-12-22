package com.tamayoclinic.otogyn.features.dashboard.di

import com.tamayoclinic.otogyn.core.network.ApiClient
import com.tamayoclinic.otogyn.features.dashboard.data.remote.DashboardRemoteDataSourceImpl
import com.tamayoclinic.otogyn.features.dashboard.data.repository.DashboardRepositoryImpl
import com.tamayoclinic.otogyn.features.dashboard.domain.repository.DashboardRepository
import com.tamayoclinic.otogyn.features.dashboard.domain.usecase.GetDashboardUseCase
import com.tamayoclinic.otogyn.features.dashboard.presentation.DashboardViewModel

class DashboardContainer(apiClient: ApiClient) {
    private val repository: DashboardRepository =
        DashboardRepositoryImpl(DashboardRemoteDataSourceImpl(apiClient))

    val getDashboard = GetDashboardUseCase(repository)

    fun dashboardViewModel(): DashboardViewModel = DashboardViewModel(getDashboard)
}
