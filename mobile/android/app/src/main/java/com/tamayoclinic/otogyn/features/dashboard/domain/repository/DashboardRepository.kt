package com.tamayoclinic.otogyn.features.dashboard.domain.repository

import com.tamayoclinic.otogyn.features.dashboard.domain.model.DashboardData

interface DashboardRepository {
    suspend fun load(): DashboardData
}
