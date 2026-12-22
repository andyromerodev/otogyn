enum AppointmentMapper {
    static func toDomain(_ dto: AppointmentDto) -> Appointment {
        Appointment(
            id: dto.id,
            patientId: dto.patientId,
            serviceId: dto.serviceId,
            professionalId: dto.professionalId,
            patientName: dto.patientName,
            serviceName: dto.serviceName,
            startAt: dto.startAt,
            endAt: dto.endAt,
            timeLabel: dto.timeLabel,
            status: AppointmentStatus(wire: dto.status),
            statusLabel: dto.statusLabel,
            isUrgent: dto.isUrgent,
            reason: dto.reason,
            notes: dto.notes
        )
    }

    static func toDomain(_ dto: AppointmentDetailDto) -> AppointmentDetail {
        AppointmentDetail(
            id: dto.id,
            patientId: dto.patientId,
            serviceId: dto.serviceId,
            professionalId: dto.professionalId,
            patientName: dto.patientName,
            serviceName: dto.serviceName,
            startAt: dto.startAt,
            endAt: dto.endAt,
            timeLabel: dto.timeLabel,
            status: AppointmentStatus(wire: dto.status),
            statusLabel: dto.statusLabel,
            isUrgent: dto.isUrgent,
            reason: dto.reason,
            notes: dto.notes,
            agreedPrice: dto.agreedPrice
        )
    }

    static func toDomain(_ dto: AppointmentPageDto) -> AppointmentPage {
        AppointmentPage(
            items: dto.items.map(toDomain),
            total: dto.total,
            allTotal: dto.allTotal,
            page: dto.page,
            totalPages: dto.totalPages
        )
    }
}
