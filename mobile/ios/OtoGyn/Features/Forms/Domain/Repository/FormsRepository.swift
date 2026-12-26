import Foundation

enum FormsFilter: CaseIterable, Sendable {
    case all
    case pendingReview
    case reviewed
}

struct FormsPage<Item: Equatable & Sendable>: Equatable, Sendable {
    let items: [Item]
    let allTotal: Int
    let page: Int
    let totalPages: Int
}

enum FormsSearch {
    /// The server counts UTF-16 units and answers 400 to a longer search.
    private static let maxLength = 120

    static func normalized(_ search: String) -> String {
        var capped = String.UnicodeScalarView()
        var length = 0
        for scalar in search.trimmingCharacters(in: .whitespacesAndNewlines).unicodeScalars {
            length += scalar.utf16.count
            if length > maxLength { break }
            capped.append(scalar)
        }
        return String(capped)
    }
}

protocol FormsRepository: Sendable {
    func preEvaluations(search: String, filter: FormsFilter, page: Int) async throws -> FormsPage<PreEvaluationForm>
    func preEvaluation(id: String) async throws -> PreEvaluationForm
    func deletePreEvaluation(id: String) async throws
    func linkPreEvaluation(id: String, patientId: String) async throws -> PreEvaluationForm
    func createPatient(fromPreEvaluation id: String) async throws -> PreEvaluationPatientCreation
    func attachment(formId: String, key: String) async throws -> FormAttachment
    func presurgicalForms(search: String, filter: FormsFilter, page: Int) async throws -> FormsPage<PresurgicalForm>
    func presurgicalForm(id: String) async throws -> PresurgicalForm
    func reviewPresurgicalForm(id: String) async throws
}
