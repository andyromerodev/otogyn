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

    static func toDomain(_ dto: PatientOptionDto) -> PatientOption {
        PatientOption(id: dto.id, fullName: dto.fullName)
    }

    static func toDomain(_ dto: ServiceDto) -> Service {
        Service(
            id: dto.id,
            name: dto.name,
            defaultDurationMinutes: dto.defaultDurationMinutes,
            price: dto.price,
            isActive: dto.isActive
        )
    }

    static func toDomain(_ dto: SlotDto) -> Slot {
        Slot(
            startsAt: dto.startsAt,
            endsAt: dto.endsAt,
            durationMinutes: dto.durationMinutes
        )
    }

    static func toRequest(_ draft: AppointmentDraft) -> AppointmentRequestDto {
        AppointmentRequestDto(
            patientId: draft.patientId,
            serviceId: draft.serviceId,
            agreedPrice: draft.agreedPrice,
            professionalId: draft.professionalId,
            startAt: draft.startAt,
            isUrgent: draft.isUrgent,
            reason: draft.reason,
            notes: draft.notes
        )
    }
}
