import Foundation

struct FormsRow: Equatable {
    let label: String
    let value: String
    var alert = false
}

struct FormsListItem: Equatable {
    let title: String
    let lines: [String]
}

struct FormsSection: Equatable {
    let title: String
    var rows: [FormsRow]
    var items: [FormsListItem] = []
}

/// Labels and copy, verbatim from the web.
enum FormsFormatting {
    static let empty = "—"
    static let limaTimeZone = TimeZone(identifier: "America/Lima")!
    static let networkMessage = "Sin conexión. Revisa tu internet e inténtalo de nuevo."

    static func message(for error: Error, fallback: String) -> String {
        switch error as? AppError {
        case let .validation(message): message
        case .network: networkMessage
        default: fallback
        }
    }

    // MARK: - Dates

    static func longDateTime(_ date: Date, timeZone: TimeZone = limaTimeZone) -> String {
        formatter(timeZone: timeZone) { $0.dateStyle = .long; $0.timeStyle = .short }.string(from: date)
    }

    static func mediumDateTime(_ date: Date, timeZone: TimeZone = limaTimeZone) -> String {
        formatter(timeZone: timeZone) { $0.dateStyle = .medium; $0.timeStyle = .short }.string(from: date)
    }

    static func shortDay(_ date: Date, timeZone: TimeZone = limaTimeZone) -> String {
        formatter(timeZone: timeZone) { $0.setLocalizedDateFormatFromTemplate("dMMMy") }.string(from: date)
    }

    private static func formatter(timeZone: TimeZone, _ configure: (DateFormatter) -> Void) -> DateFormatter {
        let formatter = DateFormatter()
        formatter.locale = Locale(identifier: "es_PE")
        formatter.timeZone = timeZone
        configure(formatter)
        return formatter
    }

    // MARK: - Pre-evaluations

    static func preEvaluationSubtitle(_ total: Int) -> String {
        "\(total) formularios recibidos"
    }

    static func listStatus(_ status: String) -> String {
        switch status {
        case "pending_review": "Pendiente"
        case "reviewed": "Revisado"
        case "scheduled": "Agendado"
        case "dismissed": "Descartado"
        default: status
        }
    }

    static func detailStatus(_ status: String) -> String {
        status == "pending_review" ? "Pendiente de revisión" : listStatus(status)
    }

    /// Only digits, as `wa.me` takes them.
    static func whatsAppURL(phone: String) -> URL? {
        let digits = phone.filter { $0.isASCII && $0.isNumber }
        return digits.isEmpty ? nil : URL(string: "https://wa.me/\(digits)")
    }

    static func preEvaluationSections(_ form: PreEvaluationForm) -> [FormsSection] {
        let age = form.age.flatMap { $0 == 0 ? nil : "\($0) años" }
        var sections = [
            FormsSection(title: "1. Datos del paciente", rows: [
                FormsRow(label: "Nombres y apellidos", value: form.fullName),
                FormsRow(label: "Fecha de nacimiento", value: form.birthDate ?? age ?? empty),
                FormsRow(label: "Ciudad y país", value: form.residenceCityCountry ?? form.city ?? empty),
                FormsRow(label: "Número de WhatsApp", value: form.phone),
                FormsRow(label: "Correo electrónico", value: form.email ?? "No proporcionado"),
            ]),
            FormsSection(title: "2. Motivo de consulta", rows: [
                FormsRow(label: "¿Cuál es el motivo de su consulta?", value: form.complaintDescription ?? empty),
                FormsRow(
                    label: "¿Desde cuándo presenta estas molestias?",
                    value: form.symptomDurationText ?? option(durationLabels, form.symptomDuration)
                ),
                FormsRow(
                    label: "Antecedentes patológicos personales",
                    value: form.medicalHistory ?? "Ninguno reportado."
                ),
            ]),
            FormsSection(title: "3. Documentación médica y tratamientos previos", rows: [
                FormsRow(
                    label: "Tratamientos o exámenes previos indicados por el paciente",
                    value: form.previousTreatmentsAndExams ?? "Ninguno reportado."
                ),
            ]),
            FormsSection(title: "4. Condiciones de atención y consentimiento", rows: [
                FormsRow(
                    label: "Comprende las condiciones de atención virtual",
                    value: form.understandsVirtualConditions
                        ? "Sí, comprende" : "No comprende (Requiere orientación)",
                    alert: !form.understandsVirtualConditions
                ),
                FormsRow(label: "Tratamiento de datos personales de salud", value: "Autorizado"),
            ]),
        ]
        if !form.mainReasons.isEmpty {
            var rows = [FormsRow(label: "Motivos catalogados", value: options(mainReasonLabels, form.mainReasons))]
            if let pattern = form.symptomPattern, !pattern.isEmpty {
                rows.append(FormsRow(label: "Patrón de síntomas", value: option(patternLabels, pattern)))
            }
            if !form.associatedSymptoms.isEmpty {
                rows.append(FormsRow(
                    label: "Síntomas asociados", value: options(symptomLabels, form.associatedSymptoms)
                ))
            }
            if !form.aggravatingFactors.isEmpty {
                rows.append(FormsRow(
                    label: "Factores que empeoran", value: options(aggravatingLabels, form.aggravatingFactors)
                ))
            }
            sections.append(
                FormsSection(title: "Detalles adicionales del protocolo anterior (Reflujo)", rows: rows)
            )
        }
        return sections
    }

    private static func option(_ labels: [String: String], _ value: String?) -> String {
        guard let value else { return empty }
        return labels[value] ?? value
    }

    private static func options(_ labels: [String: String], _ values: [String]) -> String {
        values.isEmpty ? "Ninguno" : values.map { option(labels, $0) }.joined(separator: ", ")
    }

    // MARK: - Presurgical

    static let presurgicalPublicURL = "https://tamayoclinic.com/formulario-prequirurgico"

    static let presurgicalShareMessage =
        "Hola, le comparto el formulario de antecedentes prequirúrgicos de la Dra. Tamayo. Por favor complételo antes de su procedimiento: \(presurgicalPublicURL)"

    static var presurgicalWhatsAppShareURL: URL {
        // Same set of characters `encodeURIComponent` leaves as they are.
        let allowed = CharacterSet(
            charactersIn: "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_.!~*'()"
        )
        let text = presurgicalShareMessage.addingPercentEncoding(withAllowedCharacters: allowed) ?? ""
        return URL(string: "https://wa.me/?text=\(text)")!
    }

    static func presurgicalSubtitle(_ total: Int) -> String {
        total == 1 ? "1 ficha recibida" : "\(total) fichas recibidas"
    }

    static func presurgicalStatus(_ status: String) -> String {
        status == "reviewed" ? "Revisada" : "Pendiente de revisión"
    }

    static func alertCount(_ answers: PresurgicalAnswers) -> Int {
        [
            answers.symptoms.feverOrInfection, answers.symptoms.newShortnessOfBreath,
            answers.symptoms.chestPain, answers.symptoms.faintingOrSwelling,
            answers.symptoms.severeReflux, answers.risks.bleeding, answers.risks.thrombosis,
            answers.risks.implantedDevice, answers.risks.dentalOrMouth, answers.risks.activeInfection,
            answers.history.intubationDifficulty, answers.history.familyAnesthesiaReaction,
            answers.history.postoperativeNausea,
        ].filter { $0 == "yes" }.count
    }

    static func alertLabel(_ count: Int) -> String {
        "\(count) \(count == 1 ? "alerta" : "alertas")"
    }

    static func presurgicalSections(
        _ form: PresurgicalForm, timeZone: TimeZone = limaTimeZone
    ) -> [FormsSection] {
        let a = form.answers
        let contact = [form.emergencyContact, form.emergencyRelation]
            .compactMap { $0 }.filter { !$0.isEmpty }.joined(separator: " · ")
        return [
            FormsSection(title: "1. Datos del paciente y del procedimiento", rows: [
                row("Nombres y apellidos", form.fullName),
                row("DNI / CE", form.documentId),
                row("Fecha de nacimiento", form.birthDate),
                row("Teléfono", form.phone),
                row("Correo electrónico", form.email),
                row("Contacto de emergencia", contact),
                row("Procedimiento propuesto", form.proposedProcedure),
                row("Fecha programada / clínica", form.scheduledDateAndFacility),
                row("Médico tratante", form.attendingDoctor),
                row("Peso (kg)", form.weightKg.map(number)),
                row("Talla (cm)", form.heightCm.map(number)),
                row("Ocupación", form.occupation),
            ]),
            FormsSection(title: "2. Síntomas o cambios recientes", rows: [
                answerRow("Fiebre, resfrío, tos, dolor de garganta o infección", a.symptoms.feverOrInfection),
                answerRow("Falta de aire nueva o que empeoró", a.symptoms.newShortnessOfBreath),
                answerRow("Dolor u opresión en el pecho", a.symptoms.chestPain),
                answerRow("Desmayos, palpitaciones o hinchazón de piernas", a.symptoms.faintingOrSwelling),
                answerRow("Acidez intensa, reflujo o dificultad para tragar", a.symptoms.severeReflux),
                row("Detalles", a.symptoms.details),
            ]),
            FormsSection(title: "3. Enfermedades actuales o previas", rows: [
                FormsRow(
                    label: "Marcadas",
                    value: a.conditions.isEmpty
                        ? "Ninguna"
                        : a.conditions.map { conditionLabels[$0] ?? $0 }.joined(separator: ", "),
                    alert: a.conditions.contains { $0 != "none" }
                ),
                row("Diagnóstico, año, tratamiento y especialista", a.conditionsDetails),
            ]),
            FormsSection(
                title: "4. Cirugías, hospitalizaciones y anestesia",
                rows: [
                    answerRow("Hospitalizado por una enfermedad importante", a.history.hospitalized),
                    answerRow("Cirugías o procedimientos con anestesia", a.history.previousSurgeries),
                    answerRow(
                        "Dificultad de intubación, despertar prolongado o reacción",
                        a.history.intubationDifficulty
                    ),
                    answerRow(
                        "Reacción grave a anestesia (usted o familiar)", a.history.familyAnesthesiaReaction
                    ),
                    answerRow("Náuseas o vómitos intensos tras cirugía", a.history.postoperativeNausea),
                    row("Explicación", a.history.details),
                ],
                items: a.history.surgeries.map {
                    FormsListItem(title: $0.procedure, lines: [
                        "Anestesia: \(text($0.anesthesiaType))",
                        "Complicaciones: \(text($0.complications))",
                    ])
                }
            ),
            FormsSection(
                title: "5. Alergias y reacciones",
                rows: [
                    answerRow("Alergia o reacción a medicamentos", a.allergies.drugAllergy),
                    answerRow(
                        "Alergia a látex, adhesivos, antisépticos, alimentos u otra", a.allergies.otherAllergy
                    ),
                ],
                items: a.allergies.items.map {
                    FormsListItem(title: $0.substance, lines: [
                        "Reacción: \(text($0.reaction))",
                        "Año / observaciones: \(text($0.notes))",
                    ])
                }
            ),
            FormsSection(title: "6. Sangrado, coágulos, infecciones y dispositivos", rows: [
                answerRow("Sangra con facilidad o trastorno de coagulación", a.risks.bleeding),
                answerRow("Trombosis en piernas o embolia pulmonar", a.risks.thrombosis),
                answerRow("Marcapasos, desfibrilador, prótesis, stent o implante", a.risks.implantedDevice),
                answerRow(
                    "Prótesis dental, dientes flojos o dificultad para abrir la boca", a.risks.dentalOrMouth
                ),
                answerRow("Infección activa o antibióticos actuales", a.risks.activeInfection),
                row("Detalle", a.risks.details),
            ]),
            FormsSection(
                title: "7. Medicamentos, vitaminas y productos naturales",
                rows: [
                    FormsRow(
                        label: "Medicamentos de riesgo marcados",
                        value: a.medications.flags.isEmpty
                            ? "Ninguno"
                            : a.medications.flags.map { medicationFlagLabels[$0] ?? $0 }.joined(separator: ", "),
                        alert: !a.medications.flags.isEmpty
                    ),
                    row("Nombres y última dosis", a.medications.flagsDetails),
                ],
                items: a.medications.items.map {
                    FormsListItem(title: $0.name, lines: [
                        "Dosis: \(text($0.dose))",
                        "Frecuencia / última toma: \(text($0.frequency))",
                    ])
                }
            ),
            FormsSection(title: "8. Tabaco, alcohol y otras sustancias", rows: [
                answerRow("Tabaco", a.substances.tobacco, alertOn: ["yes", "before"]),
                row("Detalle tabaco", a.substances.tobaccoDetails),
                answerRow("Vapeador", a.substances.vaping, alertOn: ["yes", "before"]),
                row("Detalle vapeador", a.substances.vapingDetails),
                answerRow("Alcohol", a.substances.alcohol),
                row("Detalle alcohol", a.substances.alcoholDetails),
                answerRow("Cannabis, cocaína, estimulantes u otras", a.substances.recreational),
                row("Detalle sustancias", a.substances.recreationalDetails),
            ]),
            FormsSection(title: "9. Datos relevantes para la recuperación", rows: [
                answerRow("Embarazo o lactancia", a.recovery.pregnancy),
                row("Última menstruación", a.recovery.lastMenstrualPeriod),
                answerRow("CPAP, oxígeno, audífono u otro equipo", a.recovery.usesEquipment),
                row("Equipo y frecuencia", a.recovery.equipmentDetails),
                answerRow("Necesita ayuda para movilizarse", a.recovery.needsMobilityHelp),
                row("Detalle movilidad", a.recovery.mobilityDetails),
                answerRow("Adulto que pueda acompañarle", a.recovery.companion, alertOn: ["no", "unknown"]),
                row("Acompañante", a.recovery.companionDetails),
                answerRow(
                    "Cambios en su salud desde que se programó la cirugía",
                    a.recovery.healthChangesSinceScheduling
                ),
                row("Detalle y fecha", a.recovery.healthChangesDetails),
            ]),
            FormsSection(title: "10. Confirmación del paciente", rows: [
                row("Nombre del paciente o representante", form.declarantName),
                row("DNI / CE", form.declarantDocumentId),
                row("Declaración aceptada", form.consentAcceptedAt.map { longDateTime($0, timeZone: timeZone) }),
                row("Versión del texto", form.consentTextVersion),
            ]),
        ]
    }

    private static func text(_ value: String?) -> String {
        guard let value, !value.isEmpty else { return empty }
        return value
    }

    private static func number(_ value: Double) -> String {
        value.rounded() == value ? String(format: "%.0f", value) : String(value)
    }

    private static func row(_ label: String, _ value: String?) -> FormsRow {
        FormsRow(label: label, value: text(value))
    }

    private static func answerRow(_ label: String, _ value: String?, alertOn: [String] = ["yes"]) -> FormsRow {
        let answer = value.flatMap { $0.isEmpty ? nil : $0 }
        return FormsRow(
            label: label,
            value: answer.map { answerLabels[$0] ?? $0 } ?? empty,
            alert: answer.map(alertOn.contains) ?? false
        )
    }

    // MARK: - Catalogs

    private static let answerLabels = [
        "yes": "Sí",
        "no": "No",
        "unknown": "No sabe",
        "before": "Antes",
        "private": "Prefiere conversarlo en privado",
        "not_applicable": "No aplica",
    ]

    private static let conditionLabels = [
        "none": "Ninguna",
        "hypertension": "Presión alta",
        "heart_disease": "Enfermedad del corazón",
        "arrhythmia": "Arritmia",
        "infarct_angina": "Infarto / angina",
        "heart_failure": "Insuficiencia cardiaca",
        "asthma": "Asma",
        "copd": "EPOC / bronquitis crónica",
        "sleep_apnea": "Apnea del sueño",
        "cpap": "Usa CPAP",
        "diabetes": "Diabetes",
        "kidney_disease": "Enfermedad renal",
        "liver_disease": "Enfermedad hepática",
        "epilepsy": "Convulsiones / epilepsia",
        "stroke_neurological": "ACV / enfermedad neurológica",
        "thyroid": "Tiroides",
        "reflux_ulcer": "Reflujo / úlcera",
        "cancer": "Cáncer",
        "anemia": "Anemia",
        "bleeding_disorder": "Problemas de coagulación o sangrado",
        "thrombosis": "Trombosis / embolia",
        "autoimmune": "Enfermedad autoinmune",
        "anxiety_depression": "Ansiedad / depresión",
        "other": "Otra enfermedad",
    ]

    private static let medicationFlagLabels = [
        "anticoagulant": "Anticoagulante",
        "aspirin_antiplatelet": "Aspirina / antiagregante",
        "insulin_diabetes": "Insulina / medicamento para diabetes",
        "corticosteroid": "Corticoide",
        "glp1": "Medicamento tipo GLP-1 (p. ej., semaglutida)",
        "anticonvulsant": "Anticonvulsivo",
        "contraceptive_hormonal": "Anticonceptivo / terapia hormonal",
        "supplements_herbs": "Suplementos o hierbas",
    ]

    private static let mainReasonLabels = [
        "carraspera_frecuente": "Carraspera frecuente",
        "sensacion_flema_garganta": "Sensación de flema en la garganta",
        "ronquera_cambios_voz": "Ronquera o cambios en la voz",
        "sensacion_cuerpo_extrano": "Sensación de cuerpo extraño en la garganta",
        "tos_persistente": "Tos persistente",
        "ardor_irritacion_garganta": "Ardor o irritación de garganta",
        "dificultad_tragar": "Dificultad para tragar",
        "acidez_reflujo": "Acidez o reflujo",
        "otro": "Otro",
    ]

    private static let durationLabels = [
        "lt_1mo": "Menos de 1 mes",
        "1_3mo": "1 a 3 meses",
        "3_12mo": "3 a 12 meses",
        "gt_1yr": "Más de 1 año",
    ]

    private static let patternLabels = [
        "constant": "Constantes",
        "intermittent": "Intermitentes",
        "worsening": "Han empeorado progresivamente",
    ]

    private static let symptomLabels = [
        "carraspera_frecuente": "Carraspera frecuente",
        "aclarar_garganta_constante": "Necesidad de aclarar la garganta constantemente",
        "exceso_flema": "Exceso de flema",
        "moco_bajando_garganta": "Sensación de moco bajando por la garganta",
        "tos_seca": "Tos seca",
        "tos_nocturna": "Tos nocturna",
        "ronquera": "Ronquera",
        "perdida_fuerza_voz": "Pérdida de fuerza en la voz",
        "dolor_garganta": "Dolor de garganta",
        "sensacion_algo_atorado": "Sensación de algo atorado",
        "dificultad_tragar": "Dificultad para tragar",
        "episodios_atoramiento": "Episodios de atoramiento",
        "acidez": "Acidez",
        "regurgitacion": "Regurgitación",
        "mal_sabor_boca_despertar": "Mal sabor en la boca al despertar",
        "despertar_irritacion_garganta": "Despertar con irritación de garganta",
        "ninguno": "Ninguno de los anteriores",
    ]

    private static let aggravatingLabels = [
        "cafe": "Café",
        "chocolate": "Chocolate",
        "alcohol": "Alcohol",
        "bebidas_energeticas": "Bebidas energéticas",
        "gaseosas": "Gaseosas",
        "comidas_picantes": "Comidas picantes",
        "cenas_abundantes": "Cenas abundantes",
        "ninguno": "Ninguno",
    ]
}
