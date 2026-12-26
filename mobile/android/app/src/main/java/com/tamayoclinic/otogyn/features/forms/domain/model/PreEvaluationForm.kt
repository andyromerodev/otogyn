package com.tamayoclinic.otogyn.features.forms.domain.model

import java.time.Instant

/** The review filter both form lists offer. */
enum class FormFilter { All, Pending, Reviewed }

data class FormPage<T>(val items: List<T>, val allTotal: Int, val page: Int, val totalPages: Int)

data class PreEvaluationForm(
    val id: String,
    val patientId: String? = null,
    val fullName: String,
    val birthDate: String? = null,
    val age: Int? = null,
    val residenceCityCountry: String? = null,
    val city: String? = null,
    val phone: String,
    val email: String? = null,
    val complaintDescription: String? = null,
    val symptomDurationText: String? = null,
    val symptomDuration: String? = null,
    val medicalHistory: String? = null,
    val previousTreatmentsAndExams: String? = null,
    val attachmentKeys: List<String> = emptyList(),
    val understandsVirtualConditions: Boolean = true,
    val mainReasons: List<String> = emptyList(),
    val symptomPattern: String? = null,
    val associatedSymptoms: List<String> = emptyList(),
    val aggravatingFactors: List<String> = emptyList(),
    val status: String,
    val createdAt: Instant,
)

/** A form and the patient that was just created from it. */
data class CreatedPatientForm(val form: PreEvaluationForm, val patientId: String, val patientName: String)
