package com.tamayoclinic.otogyn.features.forms.presentation

import com.tamayoclinic.otogyn.features.forms.domain.model.PresurgicalAnswers
import com.tamayoclinic.otogyn.features.forms.domain.model.PresurgicalSurgery
import com.tamayoclinic.otogyn.features.forms.preEvaluation
import com.tamayoclinic.otogyn.features.forms.presurgical
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormsFormattingTest {
    private val instant = Instant.parse("2026-09-05T20:45:00Z")

    @Test
    fun dates_readLikeTheWebInLimaTime() {
        assertEquals("5 set. 2026", formDate(instant))
        assertEquals("5 set. 2026, 3:45 p. m.", formDateTime(instant))
        assertEquals("5 de setiembre de 2026, 3:45 p. m.", formDateTimeLong(instant))
        assertEquals("26 dic. 2026, 12:07 a. m.", formDateTime(Instant.parse("2026-12-26T05:07:00Z")))
    }

    @Test
    fun emptyValues_readAsInTheWeb() {
        val form = preEvaluation()

        assertEquals("—", birthLabel(form))
        assertEquals("40 años", birthLabel(form.copy(age = 40)))
        assertEquals("—", cityLabel(form))
        assertEquals("—", durationLabel(form))
        assertEquals("1 a 3 meses", durationLabel(form.copy(symptomDuration = "1_3mo")))
        assertEquals("Ninguno", mainReasonLabels(emptyList()))
        assertEquals("Tos persistente, x", mainReasonLabels(listOf("tos_persistente", "x")))
    }

    @Test
    fun whatsapp_keepsOnlyTheNumber() {
        assertEquals("https://wa.me/51900000000", patientWhatsAppUrl("+51 900-000-000"))
        assertEquals(null, patientWhatsAppUrl("sin número"))
    }

    @Test
    fun shareUrl_carriesTheMessageAndThePublicLink() {
        assertEquals("https://tamayoclinic.com/formulario-prequirurgico", PRESURGICAL_FORM_PUBLIC_URL)
        val url = presurgicalShareUrl()

        assertTrue(url.startsWith("https://wa.me/?text=Hola%2C%20le%20comparto"))
        assertTrue(url.endsWith("https%3A%2F%2Ftamayoclinic.com%2Fformulario-prequirurgico"))
    }

    @Test
    fun alerts_countYesAnswers() {
        val answers = PresurgicalAnswers()
        val alerted = answers.copy(
            symptoms = answers.symptoms.copy(chestPain = "yes"),
            risks = answers.risks.copy(bleeding = "yes"),
            history = answers.history.copy(postoperativeNausea = "yes", hospitalized = "yes"),
        )

        assertEquals(0, presurgicalAlertCount(answers))
        assertEquals(3, presurgicalAlertCount(alerted))
        assertEquals("1 alerta", alertLabel(1))
        assertEquals("3 alertas", alertLabel(3))
    }

    @Test
    fun sections_listEveryBlockWithTheWebLabels() {
        val answers = PresurgicalAnswers()
        val form = presurgical().copy(
            weightKg = 70.0,
            heightCm = 171.5,
            answers = answers.copy(
                conditions = listOf("asthma"),
                history = answers.history.copy(surgeries = listOf(PresurgicalSurgery("Amigdalectomía"))),
                substances = answers.substances.copy(tobacco = "before"),
                recovery = answers.recovery.copy(companion = "unknown"),
            ),
        )

        val sections = presurgicalSections(form)

        assertEquals(10, sections.size)
        assertEquals("1. Datos del paciente y del procedimiento", sections.first().title)
        val rows = sections.flatMap { it.rows }.associateBy { it.label }
        assertEquals("70", rows.getValue("Peso (kg)").value)
        assertEquals("171.5", rows.getValue("Talla (cm)").value)
        assertEquals("—", rows.getValue("Contacto de emergencia").value)
        assertEquals("Asma", rows.getValue("Marcadas").value)
        assertEquals("Ninguno", rows.getValue("Medicamentos de riesgo marcados").value)
        assertEquals("Antes", rows.getValue("Tabaco").value)
        assertTrue(rows.getValue("Tabaco").isAlert)
        assertTrue(rows.getValue("Adulto que pueda acompañarle").isAlert)
        assertEquals("—", rows.getValue("Fiebre, resfrío, tos, dolor de garganta o infección").value)
        assertEquals(
            listOf("Anestesia: —", "Complicaciones: —"),
            sections[3].items.single().lines,
        )
    }
}
