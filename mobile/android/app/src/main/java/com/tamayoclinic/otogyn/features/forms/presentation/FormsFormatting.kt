package com.tamayoclinic.otogyn.features.forms.presentation

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.features.forms.domain.model.FormFilter
import com.tamayoclinic.otogyn.features.forms.domain.model.PreEvaluationForm
import com.tamayoclinic.otogyn.features.forms.domain.model.PresurgicalAnswers
import com.tamayoclinic.otogyn.features.forms.domain.model.PresurgicalForm
import java.net.URLEncoder
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

internal const val FORMS_OFFLINE_ERROR = "Sin conexión. Revisa tu internet e inténtalo de nuevo."
private const val EMPTY = "—"
private val LIMA_ZONE: ZoneId = ZoneId.of("America/Lima")

// The web formats with the `es-PE` locale, whose month names differ between devices and the JVM.
private val MONTHS = listOf(
    "enero", "febrero", "marzo", "abril", "mayo", "junio",
    "julio", "agosto", "setiembre", "octubre", "noviembre", "diciembre",
)

/** The server message when it explains the failure, [fallback] otherwise. */
internal fun formsErrorMessage(error: Exception, fallback: String): String = when (error) {
    is AppError.Validation -> error.message
    AppError.Network -> FORMS_OFFLINE_ERROR
    else -> fallback
}

private fun Instant.inLima(): ZonedDateTime = atZone(LIMA_ZONE)

private fun ZonedDateTime.timeLabel(): String {
    val twelveHour = if (hour % 12 == 0) 12 else hour % 12
    val period = if (hour < 12) "a. m." else "p. m."
    return "$twelveHour:${minute.toString().padStart(2, '0')} $period"
}

private fun ZonedDateTime.shortDate(): String = "$dayOfMonth ${MONTHS[monthValue - 1].take(3)}. $year"

internal fun formDate(instant: Instant): String = instant.inLima().shortDate()

internal fun formDateTime(instant: Instant): String = instant.inLima().let { "${it.shortDate()}, ${it.timeLabel()}" }

internal fun formDateTimeLong(instant: Instant): String = instant.inLima().let {
    "${it.dayOfMonth} de ${MONTHS[it.monthValue - 1]} de ${it.year}, ${it.timeLabel()}"
}

internal fun filterLabel(filter: FormFilter): String = when (filter) {
    FormFilter.All -> "Todas"
    FormFilter.Pending -> "Pendientes"
    FormFilter.Reviewed -> "Revisadas"
}

// Pre-evaluations.

internal fun preEvaluationStatusLabel(status: String): String = when (status) {
    "pending_review" -> "Pendiente"
    "reviewed" -> "Revisado"
    "scheduled" -> "Agendado"
    "dismissed" -> "Descartado"
    else -> status
}

internal fun preEvaluationDetailStatusLabel(status: String): String =
    if (status == "pending_review") "Pendiente de revisión" else preEvaluationStatusLabel(status)

internal fun deletePreEvaluationMessage(fullName: String): String =
    "¿Estás seguro de que deseas eliminar la pre-evaluación de $fullName? Esta acción no se puede deshacer."

private val SYMPTOM_DURATIONS = mapOf(
    "lt_1mo" to "Menos de 1 mes",
    "1_3mo" to "1 a 3 meses",
    "3_12mo" to "3 a 12 meses",
    "gt_1yr" to "Más de 1 año",
)

private val SYMPTOM_PATTERNS = mapOf(
    "constant" to "Constantes",
    "intermittent" to "Intermitentes",
    "worsening" to "Han empeorado progresivamente",
)

private val MAIN_REASONS = mapOf(
    "carraspera_frecuente" to "Carraspera frecuente",
    "sensacion_flema_garganta" to "Sensación de flema en la garganta",
    "ronquera_cambios_voz" to "Ronquera o cambios en la voz",
    "sensacion_cuerpo_extrano" to "Sensación de cuerpo extraño en la garganta",
    "tos_persistente" to "Tos persistente",
    "ardor_irritacion_garganta" to "Ardor o irritación de garganta",
    "dificultad_tragar" to "Dificultad para tragar",
    "acidez_reflujo" to "Acidez o reflujo",
    "otro" to "Otro",
)

private val ASSOCIATED_SYMPTOMS = mapOf(
    "carraspera_frecuente" to "Carraspera frecuente",
    "aclarar_garganta_constante" to "Necesidad de aclarar la garganta constantemente",
    "exceso_flema" to "Exceso de flema",
    "moco_bajando_garganta" to "Sensación de moco bajando por la garganta",
    "tos_seca" to "Tos seca",
    "tos_nocturna" to "Tos nocturna",
    "ronquera" to "Ronquera",
    "perdida_fuerza_voz" to "Pérdida de fuerza en la voz",
    "dolor_garganta" to "Dolor de garganta",
    "sensacion_algo_atorado" to "Sensación de algo atorado",
    "dificultad_tragar" to "Dificultad para tragar",
    "episodios_atoramiento" to "Episodios de atoramiento",
    "acidez" to "Acidez",
    "regurgitacion" to "Regurgitación",
    "mal_sabor_boca_despertar" to "Mal sabor en la boca al despertar",
    "despertar_irritacion_garganta" to "Despertar con irritación de garganta",
    "ninguno" to "Ninguno de los anteriores",
)

private val AGGRAVATING_FACTORS = mapOf(
    "cafe" to "Café",
    "chocolate" to "Chocolate",
    "alcohol" to "Alcohol",
    "bebidas_energeticas" to "Bebidas energéticas",
    "gaseosas" to "Gaseosas",
    "comidas_picantes" to "Comidas picantes",
    "cenas_abundantes" to "Cenas abundantes",
    "ninguno" to "Ninguno",
)

private fun joined(values: List<String>, labels: Map<String, String>, empty: String): String =
    if (values.isEmpty()) empty else values.joinToString(", ") { labels[it] ?: it }

internal fun birthLabel(form: PreEvaluationForm): String =
    form.birthDate ?: form.age?.takeIf { it != 0 }?.let { "$it años" } ?: EMPTY

internal fun cityLabel(form: PreEvaluationForm): String = form.residenceCityCountry ?: form.city ?: EMPTY

internal fun durationLabel(form: PreEvaluationForm): String =
    form.symptomDurationText ?: form.symptomDuration?.let { SYMPTOM_DURATIONS[it] ?: it } ?: EMPTY

internal fun symptomPatternLabel(value: String): String = SYMPTOM_PATTERNS[value] ?: value

internal fun mainReasonLabels(values: List<String>): String = joined(values, MAIN_REASONS, "Ninguno")

internal fun associatedSymptomLabels(values: List<String>): String = joined(values, ASSOCIATED_SYMPTOMS, "Ninguno")

internal fun aggravatingFactorLabels(values: List<String>): String = joined(values, AGGRAVATING_FACTORS, "Ninguno")

/** A chat with the number the patient wrote, or null when it has no digits. */
internal fun patientWhatsAppUrl(phone: String): String? {
    val number = phone.filter { it in '0'..'9' || it == '+' }.removePrefix("+")
    return if (number.isEmpty()) null else "https://wa.me/$number"
}

// Presurgical forms.

/** The public form that is shared with the patient, on the clinic site. */
internal const val PRESURGICAL_FORM_PUBLIC_URL = "https://tamayoclinic.com/formulario-prequirurgico"

private const val PRESURGICAL_SHARE_MESSAGE =
    "Hola, le comparto el formulario de antecedentes prequirúrgicos de la Dra. Tamayo. " +
        "Por favor complételo antes de su procedimiento: $PRESURGICAL_FORM_PUBLIC_URL"

internal fun presurgicalShareUrl(): String {
    // URLEncoder writes form encoding; the web's `encodeURIComponent` writes spaces as %20.
    val text = URLEncoder.encode(PRESURGICAL_SHARE_MESSAGE, "UTF-8").replace("+", "%20")
    return "https://wa.me/?text=$text"
}

internal fun presurgicalStatusLabel(status: String): String =
    if (status == "reviewed") "Revisada" else "Pendiente de revisión"

internal fun presurgicalAlertCount(answers: PresurgicalAnswers): Int = with(answers) {
    listOf(
        symptoms.feverOrInfection,
        symptoms.newShortnessOfBreath,
        symptoms.chestPain,
        symptoms.faintingOrSwelling,
        symptoms.severeReflux,
        risks.bleeding,
        risks.thrombosis,
        risks.implantedDevice,
        risks.dentalOrMouth,
        risks.activeInfection,
        history.intubationDifficulty,
        history.familyAnesthesiaReaction,
        history.postoperativeNausea,
    ).count { it == "yes" }
}

internal fun alertLabel(count: Int): String = if (count == 1) "1 alerta" else "$count alertas"

internal fun presurgicalSubtitle(total: Int): String =
    if (total == 1) "1 ficha recibida" else "$total fichas recibidas"

data class FormRow(val label: String, val value: String, val isAlert: Boolean = false)

data class FormItem(val title: String, val lines: List<String>)

data class FormSection(val title: String, val rows: List<FormRow>, val items: List<FormItem> = emptyList())

private val CONDITIONS = mapOf(
    "none" to "Ninguna",
    "hypertension" to "Presión alta",
    "heart_disease" to "Enfermedad del corazón",
    "arrhythmia" to "Arritmia",
    "infarct_angina" to "Infarto / angina",
    "heart_failure" to "Insuficiencia cardiaca",
    "asthma" to "Asma",
    "copd" to "EPOC / bronquitis crónica",
    "sleep_apnea" to "Apnea del sueño",
    "cpap" to "Usa CPAP",
    "diabetes" to "Diabetes",
    "kidney_disease" to "Enfermedad renal",
    "liver_disease" to "Enfermedad hepática",
    "epilepsy" to "Convulsiones / epilepsia",
    "stroke_neurological" to "ACV / enfermedad neurológica",
    "thyroid" to "Tiroides",
    "reflux_ulcer" to "Reflujo / úlcera",
    "cancer" to "Cáncer",
    "anemia" to "Anemia",
    "bleeding_disorder" to "Problemas de coagulación o sangrado",
    "thrombosis" to "Trombosis / embolia",
    "autoimmune" to "Enfermedad autoinmune",
    "anxiety_depression" to "Ansiedad / depresión",
    "other" to "Otra enfermedad",
)

private val MEDICATION_FLAGS = mapOf(
    "anticoagulant" to "Anticoagulante",
    "aspirin_antiplatelet" to "Aspirina / antiagregante",
    "insulin_diabetes" to "Insulina / medicamento para diabetes",
    "corticosteroid" to "Corticoide",
    "glp1" to "Medicamento tipo GLP-1 (p. ej., semaglutida)",
    "anticonvulsant" to "Anticonvulsivo",
    "contraceptive_hormonal" to "Anticonceptivo / terapia hormonal",
    "supplements_herbs" to "Suplementos o hierbas",
)

private val ANSWERS = mapOf(
    "yes" to "Sí",
    "no" to "No",
    "unknown" to "No sabe",
    "before" to "Antes",
    "private" to "Prefiere conversarlo en privado",
    "not_applicable" to "No aplica",
)

private fun text(value: String?): String = if (value.isNullOrEmpty()) EMPTY else value

private fun number(value: Double?): String = value?.toBigDecimal()?.stripTrailingZeros()?.toPlainString() ?: EMPTY

private fun row(label: String, value: String?) = FormRow(label, text(value))

private fun answerRow(label: String, value: String?, alertOn: Set<String> = setOf("yes")) = FormRow(
    label = label,
    value = if (value.isNullOrEmpty()) EMPTY else ANSWERS[value] ?: value,
    isAlert = value in alertOn,
)

/** Every block of the web detail page, in its order and with its labels. */
internal fun presurgicalSections(form: PresurgicalForm): List<FormSection> {
    val a = form.answers
    return listOf(
        FormSection(
            "1. Datos del paciente y del procedimiento",
            listOf(
                row("Nombres y apellidos", form.fullName),
                row("DNI / CE", form.documentId),
                row("Fecha de nacimiento", form.birthDate),
                row("Teléfono", form.phone),
                row("Correo electrónico", form.email),
                row(
                    "Contacto de emergencia",
                    listOfNotNull(form.emergencyContact, form.emergencyRelation)
                        .filter { it.isNotEmpty() }
                        .joinToString(" · "),
                ),
                row("Procedimiento propuesto", form.proposedProcedure),
                row("Fecha programada / clínica", form.scheduledDateAndFacility),
                row("Médico tratante", form.attendingDoctor),
                FormRow("Peso (kg)", number(form.weightKg)),
                FormRow("Talla (cm)", number(form.heightCm)),
                row("Ocupación", form.occupation),
            ),
        ),
        FormSection(
            "2. Síntomas o cambios recientes",
            listOf(
                answerRow("Fiebre, resfrío, tos, dolor de garganta o infección", a.symptoms.feverOrInfection),
                answerRow("Falta de aire nueva o que empeoró", a.symptoms.newShortnessOfBreath),
                answerRow("Dolor u opresión en el pecho", a.symptoms.chestPain),
                answerRow("Desmayos, palpitaciones o hinchazón de piernas", a.symptoms.faintingOrSwelling),
                answerRow("Acidez intensa, reflujo o dificultad para tragar", a.symptoms.severeReflux),
                row("Detalles", a.symptoms.details),
            ),
        ),
        FormSection(
            "3. Enfermedades actuales o previas",
            listOf(
                FormRow(
                    "Marcadas",
                    joined(a.conditions, CONDITIONS, "Ninguna"),
                    isAlert = a.conditions.any { it != "none" },
                ),
                row("Diagnóstico, año, tratamiento y especialista", a.conditionsDetails),
            ),
        ),
        FormSection(
            "4. Cirugías, hospitalizaciones y anestesia",
            listOf(
                answerRow("Hospitalizado por una enfermedad importante", a.history.hospitalized),
                answerRow("Cirugías o procedimientos con anestesia", a.history.previousSurgeries),
                answerRow("Dificultad de intubación, despertar prolongado o reacción", a.history.intubationDifficulty),
                answerRow("Reacción grave a anestesia (usted o familiar)", a.history.familyAnesthesiaReaction),
                answerRow("Náuseas o vómitos intensos tras cirugía", a.history.postoperativeNausea),
                row("Explicación", a.history.details),
            ),
            a.history.surgeries.map {
                FormItem(
                    it.procedure,
                    listOf("Anestesia: ${text(it.anesthesiaType)}", "Complicaciones: ${text(it.complications)}"),
                )
            },
        ),
        FormSection(
            "5. Alergias y reacciones",
            listOf(
                answerRow("Alergia o reacción a medicamentos", a.allergies.drugAllergy),
                answerRow("Alergia a látex, adhesivos, antisépticos, alimentos u otra", a.allergies.otherAllergy),
            ),
            a.allergies.items.map {
                FormItem(
                    it.substance,
                    listOf("Reacción: ${text(it.reaction)}", "Año / observaciones: ${text(it.notes)}"),
                )
            },
        ),
        FormSection(
            "6. Sangrado, coágulos, infecciones y dispositivos",
            listOf(
                answerRow("Sangra con facilidad o trastorno de coagulación", a.risks.bleeding),
                answerRow("Trombosis en piernas o embolia pulmonar", a.risks.thrombosis),
                answerRow("Marcapasos, desfibrilador, prótesis, stent o implante", a.risks.implantedDevice),
                answerRow("Prótesis dental, dientes flojos o dificultad para abrir la boca", a.risks.dentalOrMouth),
                answerRow("Infección activa o antibióticos actuales", a.risks.activeInfection),
                row("Detalle", a.risks.details),
            ),
        ),
        FormSection(
            "7. Medicamentos, vitaminas y productos naturales",
            listOf(
                FormRow(
                    "Medicamentos de riesgo marcados",
                    joined(a.medications.flags, MEDICATION_FLAGS, "Ninguno"),
                    isAlert = a.medications.flags.isNotEmpty(),
                ),
                row("Nombres y última dosis", a.medications.flagsDetails),
            ),
            a.medications.items.map {
                FormItem(
                    it.name,
                    listOf("Dosis: ${text(it.dose)}", "Frecuencia / última toma: ${text(it.frequency)}"),
                )
            },
        ),
        FormSection(
            "8. Tabaco, alcohol y otras sustancias",
            listOf(
                answerRow("Tabaco", a.substances.tobacco, setOf("yes", "before")),
                row("Detalle tabaco", a.substances.tobaccoDetails),
                answerRow("Vapeador", a.substances.vaping, setOf("yes", "before")),
                row("Detalle vapeador", a.substances.vapingDetails),
                answerRow("Alcohol", a.substances.alcohol),
                row("Detalle alcohol", a.substances.alcoholDetails),
                answerRow("Cannabis, cocaína, estimulantes u otras", a.substances.recreational),
                row("Detalle sustancias", a.substances.recreationalDetails),
            ),
        ),
        FormSection(
            "9. Datos relevantes para la recuperación",
            listOf(
                answerRow("Embarazo o lactancia", a.recovery.pregnancy),
                row("Última menstruación", a.recovery.lastMenstrualPeriod),
                answerRow("CPAP, oxígeno, audífono u otro equipo", a.recovery.usesEquipment),
                row("Equipo y frecuencia", a.recovery.equipmentDetails),
                answerRow("Necesita ayuda para movilizarse", a.recovery.needsMobilityHelp),
                row("Detalle movilidad", a.recovery.mobilityDetails),
                answerRow("Adulto que pueda acompañarle", a.recovery.companion, setOf("no", "unknown")),
                row("Acompañante", a.recovery.companionDetails),
                answerRow(
                    "Cambios en su salud desde que se programó la cirugía",
                    a.recovery.healthChangesSinceScheduling,
                ),
                row("Detalle y fecha", a.recovery.healthChangesDetails),
            ),
        ),
        FormSection(
            "10. Confirmación del paciente",
            listOf(
                row("Nombre del paciente o representante", form.declarantName),
                row("DNI / CE", form.declarantDocumentId),
                FormRow("Declaración aceptada", formDateTimeLong(form.consentAcceptedAt)),
                row("Versión del texto", form.consentTextVersion),
            ),
        ),
    )
}
