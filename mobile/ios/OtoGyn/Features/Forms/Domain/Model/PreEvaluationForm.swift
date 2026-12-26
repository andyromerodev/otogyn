import Foundation

struct PreEvaluationForm: Equatable, Identifiable, Sendable {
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
    let attachmentKeys: [String]
    let understandsVirtualConditions: Bool
    let age: Int?
    let city: String?
    let mainReasons: [String]
    let symptomDuration: String?
    let symptomPattern: String?
    let associatedSymptoms: [String]
    let aggravatingFactors: [String]
    let status: String
    let createdAt: Date
}

/// Result of creating a patient from a form.
struct PreEvaluationPatientCreation: Equatable, Sendable {
    let form: PreEvaluationForm
    let patientName: String
}
