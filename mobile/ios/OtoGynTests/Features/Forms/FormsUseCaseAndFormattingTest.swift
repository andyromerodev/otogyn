import Foundation
import Testing

@testable import OtoGyn

struct FormsUseCaseAndFormattingTest {
    private let repository = FakeFormsRepository()
    private let lima = TimeZone(identifier: "America/Lima")!

    @Test
    func lists_trimAndCapTheSearch() async throws {
        _ = try await ListPreEvaluationFormsUseCase(repository: repository)(search: "  ana  ", filter: .all, page: 1)
        _ = try await ListPresurgicalFormsUseCase(repository: repository)(
            search: String(repeating: "a", count: 130), filter: .reviewed, page: 2
        )

        #expect(repository.calls == [
            "listPre:ana:all:1",
            "listPresurgical:\(String(repeating: "a", count: 120)):reviewed:2",
        ])
    }

    @Test
    func review_marksAndReadsTheFormAgain() async throws {
        let form = try await ReviewPresurgicalFormUseCase(repository: repository)(id: "s1")

        #expect(repository.calls == ["review:s1", "getPresurgical:s1"])
        #expect(form.status == "reviewed")
    }

    @Test
    func attachmentKinds_followTheContentType() {
        #expect(FormAttachment(data: Data(), contentType: "image/jpeg").kind == .image)
        #expect(FormAttachment(data: Data(), contentType: "application/pdf; charset=binary").kind == .pdf)
        #expect(FormAttachment(data: Data(), contentType: "text/html").kind == .unsupported)
    }

    @Test
    func share_usesTheWebUrlAndMessage() {
        #expect(FormsFormatting.presurgicalPublicURL == "https://tamayoclinic.com/formulario-prequirurgico")
        #expect(FormsFormatting.presurgicalShareMessage ==
            "Hola, le comparto el formulario de antecedentes prequirúrgicos de la Dra. Tamayo. Por favor complételo antes de su procedimiento: https://tamayoclinic.com/formulario-prequirurgico")
        #expect(FormsFormatting.presurgicalWhatsAppShareURL.absoluteString.hasPrefix(
            "https://wa.me/?text=Hola%2C%20le%20comparto"
        ))
        #expect(FormsFormatting.presurgicalWhatsAppShareURL.absoluteString.hasSuffix(
            "https%3A%2F%2Ftamayoclinic.com%2Fformulario-prequirurgico"
        ))
    }

    @Test
    func dates_areShownInLimaTime() {
        // 2026-12-02 03:00 UTC is still December 1 in Lima.
        let date = Date(timeIntervalSince1970: 1_796_180_400)

        #expect(FormsFormatting.shortDay(date) == FormsFormatting.shortDay(date, timeZone: lima))
        #expect(FormsFormatting.shortDay(date).hasPrefix("1 "))
        #expect(FormsFormatting.longDateTime(date).contains("10:00"))
        #expect(FormsFormatting.mediumDateTime(date).contains("10:00"))
    }

    @Test
    func whatsAppLink_keepsOnlyDigits() {
        #expect(FormsFormatting.whatsAppURL(phone: "+51 999-000-111")?.absoluteString == "https://wa.me/51999000111")
        #expect(FormsFormatting.whatsAppURL(phone: "sin número") == nil)
    }

    @Test
    func preEvaluationSections_showEmptyValuesAsTheWeb() {
        let sections = FormsFormatting.preEvaluationSections(.fake(age: 30, symptomDuration: "1_3mo"))

        #expect(sections.map(\.title) == [
            "1. Datos del paciente",
            "2. Motivo de consulta",
            "3. Documentación médica y tratamientos previos",
            "4. Condiciones de atención y consentimiento",
        ])
        let values = Dictionary(uniqueKeysWithValues: sections.flatMap(\.rows).map { ($0.label, $0.value) })
        #expect(values["Fecha de nacimiento"] == "30 años")
        #expect(values["Ciudad y país"] == "—")
        #expect(values["Correo electrónico"] == "No proporcionado")
        #expect(values["¿Cuál es el motivo de su consulta?"] == "—")
        #expect(values["¿Desde cuándo presenta estas molestias?"] == "1 a 3 meses")
        #expect(values["Antecedentes patológicos personales"] == "Ninguno reportado.")
        #expect(values["Comprende las condiciones de atención virtual"] == "Sí, comprende")
        #expect(values["Tratamiento de datos personales de salud"] == "Autorizado")
    }

    @Test
    func preEvaluationSections_addTheLegacyBlockOnlyWithReasons() {
        let section = FormsFormatting.preEvaluationSections(.fake(mainReasons: ["tos_persistente"])).last

        #expect(section?.title == "Detalles adicionales del protocolo anterior (Reflujo)")
        #expect(section?.rows == [FormsRow(label: "Motivos catalogados", value: "Tos persistente")])
    }

    @Test
    func presurgicalAlerts_countTheWebSigns() {
        var answers = PresurgicalAnswers()
        answers.symptoms.chestPain = "yes"
        answers.risks.bleeding = "yes"
        answers.history.postoperativeNausea = "yes"
        answers.history.hospitalized = "yes"

        #expect(FormsFormatting.alertCount(answers) == 3)
        #expect(FormsFormatting.alertLabel(1) == "1 alerta")
        #expect(FormsFormatting.alertLabel(2) == "2 alertas")
    }

    @Test
    func presurgicalSections_haveTheTenTitlesAndAlerts() {
        var answers = PresurgicalAnswers()
        answers.substances.tobacco = "before"
        answers.recovery.companion = "unknown"
        answers.conditions = ["asthma", "diabetes"]
        answers.history.surgeries = [.init(procedure: "Amígdalas", anesthesiaType: nil, complications: nil)]

        let sections = FormsFormatting.presurgicalSections(.fake(answers: answers), timeZone: lima)

        #expect(sections.count == 10)
        #expect(sections.first?.title == "1. Datos del paciente y del procedimiento")
        #expect(sections.last?.title == "10. Confirmación del paciente")
        let rows = sections.flatMap(\.rows)
        #expect(rows.first { $0.label == "Peso (kg)" }?.value == "70")
        #expect(rows.first { $0.label == "Contacto de emergencia" }?.value == "—")
        #expect(rows.first { $0.label == "Marcadas" } == FormsRow(label: "Marcadas", value: "Asma, Diabetes", alert: true))
        #expect(rows.first { $0.label == "Tabaco" } == FormsRow(label: "Tabaco", value: "Antes", alert: true))
        #expect(rows.first { $0.label == "Adulto que pueda acompañarle" }?.alert == true)
        #expect(sections[3].items == [FormsListItem(title: "Amígdalas", lines: ["Anestesia: —", "Complicaciones: —"])])
    }

    @Test
    func subtitles_andStatusLabels() {
        #expect(FormsFormatting.preEvaluationSubtitle(3) == "3 formularios recibidos")
        #expect(FormsFormatting.presurgicalSubtitle(1) == "1 ficha recibida")
        #expect(FormsFormatting.presurgicalSubtitle(2) == "2 fichas recibidas")
        #expect(FormsFormatting.listStatus("pending_review") == "Pendiente")
        #expect(FormsFormatting.detailStatus("pending_review") == "Pendiente de revisión")
        #expect(FormsFormatting.presurgicalStatus("reviewed") == "Revisada")
    }

    @Test
    func errorMessages_preferTheServerOne() {
        #expect(FormsFormatting.message(for: AppError.validation("Del servidor"), fallback: "x") == "Del servidor")
        #expect(FormsFormatting.message(for: AppError.server, fallback: "x") == "x")
        #expect(FormsFormatting.message(for: AppError.network, fallback: "x")
            == "Sin conexión. Revisa tu internet e inténtalo de nuevo.")
    }
}
