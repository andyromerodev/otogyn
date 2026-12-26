import Foundation

struct FormsPageDto<Item: Decodable & Sendable>: Decodable, Sendable {
    let items: [Item]
    let allTotal: Int
    let page: Int
    let totalPages: Int
}

struct PreEvaluationDto: Decodable, Sendable {
    let id: String
    let patientId: String?
    let fullName: String
    let birthDate: String?
    let residenceCityCountry: String?
    let phone: String
    let email: String?
    let complaintDescription: String?
    let symptomDurationText: String?
    let medicalHistory: String?
    let previousTreatmentsAndExams: String?
    let attachmentKeys: [String]?
    let understandsVirtualConditions: Bool?
    let age: Int?
    let city: String?
    let mainReasons: [String]?
    let symptomDuration: String?
    let symptomPattern: String?
    let associatedSymptoms: [String]?
    let aggravatingFactors: [String]?
    let status: String
    let createdAt: String
}

struct PreEvaluationCreatedPatientDto: Decodable, Sendable {
    struct Patient: Decodable, Sendable {
        let fullName: String
    }

    let patient: Patient
    let form: PreEvaluationDto
}

struct LinkPreEvaluationRequestDto: Encodable, Sendable {
    let patientId: String
}

struct AttachmentDto: Sendable {
    let data: Data
    let contentType: String
}

struct PresurgicalDto: Decodable, Sendable {
    let id: String
    let patientId: String?
    let fullName: String
    let documentId: String
    let birthDate: String?
    let phone: String
    let email: String?
    let emergencyContact: String?
    let emergencyRelation: String?
    let proposedProcedure: String
    let scheduledDateAndFacility: String?
    let attendingDoctor: String?
    let weightKg: Double?
    let heightCm: Double?
    let occupation: String?
    let answers: PresurgicalAnswersDto?
    let declarantName: String
    let declarantDocumentId: String
    let consentAcceptedAt: String?
    let consentTextVersion: String?
    let status: String
    let createdAt: String
}

/// Everything is optional: older or partial answers must not break the whole screen.
struct PresurgicalAnswersDto: Decodable, Sendable {
    struct Symptoms: Decodable, Sendable {
        let feverOrInfection: String?
        let newShortnessOfBreath: String?
        let chestPain: String?
        let faintingOrSwelling: String?
        let severeReflux: String?
        let details: String?
    }

    struct Surgery: Decodable, Sendable {
        let procedure: String
        let anesthesiaType: String?
        let complications: String?
    }

    struct History: Decodable, Sendable {
        let hospitalized: String?
        let previousSurgeries: String?
        let surgeries: [Surgery]?
        let intubationDifficulty: String?
        let familyAnesthesiaReaction: String?
        let postoperativeNausea: String?
        let details: String?
    }

    struct Allergy: Decodable, Sendable {
        let substance: String
        let reaction: String?
        let notes: String?
    }

    struct Allergies: Decodable, Sendable {
        let drugAllergy: String?
        let otherAllergy: String?
        let items: [Allergy]?
    }

    struct Risks: Decodable, Sendable {
        let bleeding: String?
        let thrombosis: String?
        let implantedDevice: String?
        let dentalOrMouth: String?
        let activeInfection: String?
        let details: String?
    }

    struct Medication: Decodable, Sendable {
        let name: String
        let dose: String?
        let frequency: String?
    }

    struct Medications: Decodable, Sendable {
        let items: [Medication]?
        let flags: [String]?
        let flagsDetails: String?
    }

    struct Substances: Decodable, Sendable {
        let tobacco: String?
        let tobaccoDetails: String?
        let vaping: String?
        let vapingDetails: String?
        let alcohol: String?
        let alcoholDetails: String?
        let recreational: String?
        let recreationalDetails: String?
    }

    struct Recovery: Decodable, Sendable {
        let pregnancy: String?
        let lastMenstrualPeriod: String?
        let usesEquipment: String?
        let equipmentDetails: String?
        let needsMobilityHelp: String?
        let mobilityDetails: String?
        let companion: String?
        let companionDetails: String?
        let healthChangesSinceScheduling: String?
        let healthChangesDetails: String?
    }

    let symptoms: Symptoms?
    let conditions: [String]?
    let conditionsDetails: String?
    let history: History?
    let allergies: Allergies?
    let risks: Risks?
    let medications: Medications?
    let substances: Substances?
    let recovery: Recovery?
}
