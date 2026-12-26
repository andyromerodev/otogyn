import Foundation

@testable import OtoGyn

/// Scripted repository. Only fake data.
final class FakeFormsRepository: FormsRepository, @unchecked Sendable {
    private(set) var calls: [String] = []
    var preEvaluationPages: [FormsPage<PreEvaluationForm>] = []
    var presurgicalPages: [FormsPage<PresurgicalForm>] = []
    var preEvaluationForm = PreEvaluationForm.fake()
    var presurgicalForm = PresurgicalForm.fake()
    var attachmentResult = FormAttachment(data: Data([1]), contentType: "application/pdf")
    var listError: Error?
    var actionError: Error?
    /// Makes every read after the first one fail.
    var rereadError: Error?
    private var reads = 0

    func preEvaluations(search: String, filter: FormsFilter, page: Int) async throws -> FormsPage<PreEvaluationForm> {
        calls.append("listPre:\(search):\(filter):\(page)")
        if let listError { throw listError }
        return preEvaluationPages.isEmpty
            ? FormsPage(items: [], allTotal: 0, page: 1, totalPages: 1)
            : preEvaluationPages.removeFirst()
    }

    func preEvaluation(id: String) async throws -> PreEvaluationForm {
        calls.append("getPre:\(id)")
        if let listError { throw listError }
        reads += 1
        if reads > 1, let rereadError { throw rereadError }
        return preEvaluationForm
    }

    func deletePreEvaluation(id: String) async throws {
        calls.append("delete:\(id)")
        if let actionError { throw actionError }
    }

    func linkPreEvaluation(id: String, patientId: String) async throws -> PreEvaluationForm {
        calls.append("link:\(id):\(patientId)")
        if let actionError { throw actionError }
        return .fake(patientId: patientId)
    }

    func createPatient(fromPreEvaluation id: String) async throws -> PreEvaluationPatientCreation {
        calls.append("createPatient:\(id)")
        if let actionError { throw actionError }
        return PreEvaluationPatientCreation(form: .fake(patientId: "p9"), patientName: "Paciente Nueva")
    }

    func attachment(formId: String, key: String) async throws -> FormAttachment {
        calls.append("attachment:\(formId):\(key)")
        if let actionError { throw actionError }
        return attachmentResult
    }

    func presurgicalForms(search: String, filter: FormsFilter, page: Int) async throws -> FormsPage<PresurgicalForm> {
        calls.append("listPresurgical:\(search):\(filter):\(page)")
        if let listError { throw listError }
        return presurgicalPages.isEmpty
            ? FormsPage(items: [], allTotal: 0, page: 1, totalPages: 1)
            : presurgicalPages.removeFirst()
    }

    func presurgicalForm(id: String) async throws -> PresurgicalForm {
        calls.append("getPresurgical:\(id)")
        if let listError { throw listError }
        return presurgicalForm
    }

    func reviewPresurgicalForm(id: String) async throws {
        calls.append("review:\(id)")
        if let actionError { throw actionError }
        presurgicalForm = .fake(status: "reviewed")
    }
}

extension PreEvaluationForm {
    static func fake(
        id: String = "f1",
        patientId: String? = nil,
        fullName: String = "Ana Prueba",
        birthDate: String? = nil,
        age: Int? = nil,
        email: String? = nil,
        phone: String = "+51 999 000 111",
        understandsVirtualConditions: Bool = true,
        mainReasons: [String] = [],
        attachmentKeys: [String] = ["a.pdf"],
        symptomDuration: String? = nil,
        status: String = "pending_review"
    ) -> PreEvaluationForm {
        PreEvaluationForm(
            id: id, patientId: patientId, fullName: fullName, birthDate: birthDate,
            residenceCityCountry: nil, phone: phone, email: email, complaintDescription: nil,
            symptomDurationText: nil, medicalHistory: nil, previousTreatmentsAndExams: nil,
            attachmentKeys: attachmentKeys, understandsVirtualConditions: understandsVirtualConditions,
            age: age, city: nil, mainReasons: mainReasons, symptomDuration: symptomDuration,
            symptomPattern: nil, associatedSymptoms: [], aggravatingFactors: [], status: status,
            createdAt: Date(timeIntervalSince1970: 1_790_000_000)
        )
    }
}

extension PresurgicalForm {
    static func fake(
        id: String = "s1",
        patientId: String? = nil,
        status: String = "pending_review",
        answers: PresurgicalAnswers = PresurgicalAnswers()
    ) -> PresurgicalForm {
        PresurgicalForm(
            id: id, patientId: patientId, fullName: "Luis Prueba", documentId: "00000000", birthDate: nil,
            phone: "999000222", email: nil, emergencyContact: nil, emergencyRelation: nil,
            proposedProcedure: "Septoplastia", scheduledDateAndFacility: nil, attendingDoctor: nil,
            weightKg: 70, heightCm: nil, occupation: nil, answers: answers, declarantName: "Luis Prueba",
            declarantDocumentId: "00000000", consentAcceptedAt: Date(timeIntervalSince1970: 1_790_000_000),
            consentTextVersion: "v1", status: status,
            createdAt: Date(timeIntervalSince1970: 1_790_000_000)
        )
    }
}
