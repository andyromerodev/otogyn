enum DashboardMapper {
    static func toDomain(_ dto: DashboardSummaryDto) -> DashboardSummary {
        DashboardSummary(
            totalToday: dto.totalToday,
            completedToday: dto.completedToday,
            pendingToday: dto.pendingToday,
            urgentToday: dto.urgentToday,
            activeConsultationLabel: dto.activeConsultationLabel
        )
    }

    static func toDomain(_ dto: TodayAppointmentDto) -> TodayAppointment {
        TodayAppointment(
            id: dto.id,
            patientName: dto.patientName,
            serviceName: dto.serviceName,
            timeLabel: dto.timeLabel,
            status: dto.status,
            statusLabel: dto.statusLabel,
            isUrgent: dto.isUrgent
        )
    }
}
