import Foundation

enum FormsMapper {
    static func wire(_ filter: FormsFilter) -> String {
        switch filter {
        case .all: "all"
        case .pendingReview: "pending_review"
        case .reviewed: "reviewed"
        }
    }

    static func toDomain<Dto, Item>(
        _ dto: FormsPageDto<Dto>, _ transform: (Dto) throws -> Item
    ) rethrows -> FormsPage<Item> {
        FormsPage(
            items: try dto.items.map(transform),
            allTotal: dto.allTotal,
            page: dto.page,
            totalPages: dto.totalPages
        )
    }

    static func toDomain(_ dto: PreEvaluationDto) throws -> PreEvaluationForm {
        PreEvaluationForm(
            id: dto.id,
            patientId: dto.patientId,
            fullName: dto.fullName,
            birthDate: dto.birthDate,
            residenceCityCountry: dto.residenceCityCountry,
            phone: dto.phone,
            email: dto.email,
            complaintDescription: dto.complaintDescription,
            symptomDurationText: dto.symptomDurationText,
            medicalHistory: dto.medicalHistory,
            previousTreatmentsAndExams: dto.previousTreatmentsAndExams,
            attachmentKeys: dto.attachmentKeys ?? [],
            understandsVirtualConditions: dto.understandsVirtualConditions ?? true,
            age: dto.age,
            city: dto.city,
            mainReasons: dto.mainReasons ?? [],
            symptomDuration: dto.symptomDuration,
            symptomPattern: dto.symptomPattern,
            associatedSymptoms: dto.associatedSymptoms ?? [],
            aggravatingFactors: dto.aggravatingFactors ?? [],
            status: dto.status,
            createdAt: try instant(dto.createdAt)
        )
    }

    static func toDomain(_ dto: PreEvaluationCreatedPatientDto) throws -> PreEvaluationPatientCreation {
        PreEvaluationPatientCreation(form: try toDomain(dto.form), patientName: dto.patient.fullName)
    }

    static func toDomain(_ dto: AttachmentDto) -> FormAttachment {
        FormAttachment(data: dto.data, contentType: dto.contentType)
    }

    static func toDomain(_ dto: PresurgicalDto) throws -> PresurgicalForm {
        PresurgicalForm(
            id: dto.id,
            patientId: dto.patientId,
            fullName: dto.fullName,
            documentId: dto.documentId,
            birthDate: dto.birthDate,
            phone: dto.phone,
            email: dto.email,
            emergencyContact: dto.emergencyContact,
            emergencyRelation: dto.emergencyRelation,
            proposedProcedure: dto.proposedProcedure,
            scheduledDateAndFacility: dto.scheduledDateAndFacility,
            attendingDoctor: dto.attendingDoctor,
            weightKg: dto.weightKg,
            heightCm: dto.heightCm,
            occupation: dto.occupation,
            answers: toDomain(dto.answers),
            declarantName: dto.declarantName,
            declarantDocumentId: dto.declarantDocumentId,
            consentAcceptedAt: try dto.consentAcceptedAt.map(instant),
            consentTextVersion: dto.consentTextVersion,
            status: dto.status,
            createdAt: try instant(dto.createdAt)
        )
    }

    private static func toDomain(_ dto: PresurgicalAnswersDto?) -> PresurgicalAnswers {
        var answers = PresurgicalAnswers()
        guard let dto else { return answers }
        if let s = dto.symptoms {
            answers.symptoms = .init(
                feverOrInfection: s.feverOrInfection, newShortnessOfBreath: s.newShortnessOfBreath,
                chestPain: s.chestPain, faintingOrSwelling: s.faintingOrSwelling,
                severeReflux: s.severeReflux, details: s.details
            )
        }
        answers.conditions = dto.conditions ?? []
        answers.conditionsDetails = dto.conditionsDetails
        if let h = dto.history {
            answers.history = .init(
                hospitalized: h.hospitalized, previousSurgeries: h.previousSurgeries,
                surgeries: (h.surgeries ?? []).map {
                    .init(procedure: $0.procedure, anesthesiaType: $0.anesthesiaType, complications: $0.complications)
                },
                intubationDifficulty: h.intubationDifficulty,
                familyAnesthesiaReaction: h.familyAnesthesiaReaction,
                postoperativeNausea: h.postoperativeNausea, details: h.details
            )
        }
        if let a = dto.allergies {
            answers.allergies = .init(
                drugAllergy: a.drugAllergy, otherAllergy: a.otherAllergy,
                items: (a.items ?? []).map {
                    .init(substance: $0.substance, reaction: $0.reaction, notes: $0.notes)
                }
            )
        }
        if let r = dto.risks {
            answers.risks = .init(
                bleeding: r.bleeding, thrombosis: r.thrombosis, implantedDevice: r.implantedDevice,
                dentalOrMouth: r.dentalOrMouth, activeInfection: r.activeInfection, details: r.details
            )
        }
        if let m = dto.medications {
            answers.medications = .init(
                items: (m.items ?? []).map { .init(name: $0.name, dose: $0.dose, frequency: $0.frequency) },
                flags: m.flags ?? [], flagsDetails: m.flagsDetails
            )
        }
        if let s = dto.substances {
            answers.substances = .init(
                tobacco: s.tobacco, tobaccoDetails: s.tobaccoDetails, vaping: s.vaping,
                vapingDetails: s.vapingDetails, alcohol: s.alcohol, alcoholDetails: s.alcoholDetails,
                recreational: s.recreational, recreationalDetails: s.recreationalDetails
            )
        }
        if let r = dto.recovery {
            answers.recovery = .init(
                pregnancy: r.pregnancy, lastMenstrualPeriod: r.lastMenstrualPeriod,
                usesEquipment: r.usesEquipment, equipmentDetails: r.equipmentDetails,
                needsMobilityHelp: r.needsMobilityHelp, mobilityDetails: r.mobilityDetails,
                companion: r.companion, companionDetails: r.companionDetails,
                healthChangesSinceScheduling: r.healthChangesSinceScheduling,
                healthChangesDetails: r.healthChangesDetails
            )
        }
        return answers
    }

    private static func instant(_ value: String) throws -> Date {
        let formatter = ISO8601DateFormatter()
        formatter.formatOptions = [.withInternetDateTime, .withFractionalSeconds]
        if let date = formatter.date(from: value) {
            return date
        }
        formatter.formatOptions = [.withInternetDateTime]
        guard let date = formatter.date(from: value) else { throw AppError.server }
        return date
    }
}
