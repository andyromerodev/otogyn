package com.tamayoclinic.otogyn.features.forms.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class PreEvaluationFormDto(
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
    val understandsVirtualConditions: Boolean? = null,
    val mainReasons: List<String> = emptyList(),
    val symptomPattern: String? = null,
    val associatedSymptoms: List<String> = emptyList(),
    val aggravatingFactors: List<String> = emptyList(),
    val status: String,
    val createdAt: String,
)

@Serializable
data class PreEvaluationPageDto(
    val items: List<PreEvaluationFormDto>,
    val allTotal: Int,
    val page: Int,
    val totalPages: Int,
)

@Serializable
data class LinkPatientRequestDto(val patientId: String)

@Serializable
data class CreatedPatientDto(val id: String, val fullName: String)

@Serializable
data class CreatedPatientFormDto(val patient: CreatedPatientDto, val form: PreEvaluationFormDto)

/** The raw answer of the attachment route. */
class FormAttachmentDto(val contentType: String, val bytes: ByteArray)

@Serializable
data class PresurgicalSymptomsDto(
    val feverOrInfection: String? = null,
    val newShortnessOfBreath: String? = null,
    val chestPain: String? = null,
    val faintingOrSwelling: String? = null,
    val severeReflux: String? = null,
    val details: String? = null,
)

@Serializable
data class PresurgicalSurgeryDto(
    val procedure: String,
    val anesthesiaType: String? = null,
    val complications: String? = null,
)

@Serializable
data class PresurgicalHistoryDto(
    val hospitalized: String? = null,
    val previousSurgeries: String? = null,
    val surgeries: List<PresurgicalSurgeryDto> = emptyList(),
    val intubationDifficulty: String? = null,
    val familyAnesthesiaReaction: String? = null,
    val postoperativeNausea: String? = null,
    val details: String? = null,
)

@Serializable
data class PresurgicalAllergyDto(val substance: String, val reaction: String? = null, val notes: String? = null)

@Serializable
data class PresurgicalAllergiesDto(
    val drugAllergy: String? = null,
    val otherAllergy: String? = null,
    val items: List<PresurgicalAllergyDto> = emptyList(),
)

@Serializable
data class PresurgicalRisksDto(
    val bleeding: String? = null,
    val thrombosis: String? = null,
    val implantedDevice: String? = null,
    val dentalOrMouth: String? = null,
    val activeInfection: String? = null,
    val details: String? = null,
)

@Serializable
data class PresurgicalMedicationDto(val name: String, val dose: String? = null, val frequency: String? = null)

@Serializable
data class PresurgicalMedicationsDto(
    val items: List<PresurgicalMedicationDto> = emptyList(),
    val flags: List<String> = emptyList(),
    val flagsDetails: String? = null,
)

@Serializable
data class PresurgicalSubstancesDto(
    val tobacco: String? = null,
    val tobaccoDetails: String? = null,
    val vaping: String? = null,
    val vapingDetails: String? = null,
    val alcohol: String? = null,
    val alcoholDetails: String? = null,
    val recreational: String? = null,
    val recreationalDetails: String? = null,
)

@Serializable
data class PresurgicalRecoveryDto(
    val pregnancy: String? = null,
    val lastMenstrualPeriod: String? = null,
    val usesEquipment: String? = null,
    val equipmentDetails: String? = null,
    val needsMobilityHelp: String? = null,
    val mobilityDetails: String? = null,
    val companion: String? = null,
    val companionDetails: String? = null,
    val healthChangesSinceScheduling: String? = null,
    val healthChangesDetails: String? = null,
)

@Serializable
data class PresurgicalAnswersDto(
    val symptoms: PresurgicalSymptomsDto = PresurgicalSymptomsDto(),
    val conditions: List<String> = emptyList(),
    val conditionsDetails: String? = null,
    val history: PresurgicalHistoryDto = PresurgicalHistoryDto(),
    val allergies: PresurgicalAllergiesDto = PresurgicalAllergiesDto(),
    val risks: PresurgicalRisksDto = PresurgicalRisksDto(),
    val medications: PresurgicalMedicationsDto = PresurgicalMedicationsDto(),
    val substances: PresurgicalSubstancesDto = PresurgicalSubstancesDto(),
    val recovery: PresurgicalRecoveryDto = PresurgicalRecoveryDto(),
)

@Serializable
data class PresurgicalFormDto(
    val id: String,
    val patientId: String? = null,
    val fullName: String,
    val documentId: String,
    val birthDate: String? = null,
    val phone: String,
    val email: String? = null,
    val emergencyContact: String? = null,
    val emergencyRelation: String? = null,
    val proposedProcedure: String,
    val scheduledDateAndFacility: String? = null,
    val attendingDoctor: String? = null,
    val weightKg: Double? = null,
    val heightCm: Double? = null,
    val occupation: String? = null,
    val answers: PresurgicalAnswersDto = PresurgicalAnswersDto(),
    val declarantName: String,
    val declarantDocumentId: String,
    val consentAcceptedAt: String,
    val consentTextVersion: String,
    val status: String,
    val createdAt: String,
)

@Serializable
data class PresurgicalPageDto(
    val items: List<PresurgicalFormDto>,
    val allTotal: Int,
    val page: Int,
    val totalPages: Int,
)
