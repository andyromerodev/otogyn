import Foundation

struct PresurgicalForm: Equatable, Identifiable, Sendable {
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
    let answers: PresurgicalAnswers
    let declarantName: String
    let declarantDocumentId: String
    let consentAcceptedAt: Date?
    let consentTextVersion: String?
    let status: String
    let createdAt: Date
}

/// Answer codes as the server sends them ("yes", "no", "unknown", ...).
struct PresurgicalAnswers: Equatable, Sendable {
    struct Symptoms: Equatable, Sendable {
        var feverOrInfection: String?
        var newShortnessOfBreath: String?
        var chestPain: String?
        var faintingOrSwelling: String?
        var severeReflux: String?
        var details: String?
    }

    struct Surgery: Equatable, Sendable {
        var procedure: String
        var anesthesiaType: String?
        var complications: String?
    }

    struct History: Equatable, Sendable {
        var hospitalized: String?
        var previousSurgeries: String?
        var surgeries: [Surgery] = []
        var intubationDifficulty: String?
        var familyAnesthesiaReaction: String?
        var postoperativeNausea: String?
        var details: String?
    }

    struct Allergy: Equatable, Sendable {
        var substance: String
        var reaction: String?
        var notes: String?
    }

    struct Allergies: Equatable, Sendable {
        var drugAllergy: String?
        var otherAllergy: String?
        var items: [Allergy] = []
    }

    struct Risks: Equatable, Sendable {
        var bleeding: String?
        var thrombosis: String?
        var implantedDevice: String?
        var dentalOrMouth: String?
        var activeInfection: String?
        var details: String?
    }

    struct Medication: Equatable, Sendable {
        var name: String
        var dose: String?
        var frequency: String?
    }

    struct Medications: Equatable, Sendable {
        var items: [Medication] = []
        var flags: [String] = []
        var flagsDetails: String?
    }

    struct Substances: Equatable, Sendable {
        var tobacco: String?
        var tobaccoDetails: String?
        var vaping: String?
        var vapingDetails: String?
        var alcohol: String?
        var alcoholDetails: String?
        var recreational: String?
        var recreationalDetails: String?
    }

    struct Recovery: Equatable, Sendable {
        var pregnancy: String?
        var lastMenstrualPeriod: String?
        var usesEquipment: String?
        var equipmentDetails: String?
        var needsMobilityHelp: String?
        var mobilityDetails: String?
        var companion: String?
        var companionDetails: String?
        var healthChangesSinceScheduling: String?
        var healthChangesDetails: String?
    }

    var symptoms = Symptoms()
    var conditions: [String] = []
    var conditionsDetails: String?
    var history = History()
    var allergies = Allergies()
    var risks = Risks()
    var medications = Medications()
    var substances = Substances()
    var recovery = Recovery()
}
