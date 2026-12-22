package com.tamayoclinic.otogyn.features.dashboard.domain.usecase

import com.tamayoclinic.otogyn.features.dashboard.domain.model.DashboardData
import com.tamayoclinic.otogyn.features.dashboard.domain.repository.DashboardRepository

class GetDashboardUseCase(private val repository: DashboardRepository) {
    suspend operator fun invoke(): DashboardData = repository.load()
}
