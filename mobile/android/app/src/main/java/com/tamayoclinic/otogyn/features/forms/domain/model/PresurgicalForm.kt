package com.tamayoclinic.otogyn.features.forms.domain.model

import java.time.Instant

data class PresurgicalSymptoms(
    val feverOrInfection: String? = null,
    val newShortnessOfBreath: String? = null,
    val chestPain: String? = null,
    val faintingOrSwelling: String? = null,
    val severeReflux: String? = null,
    val details: String? = null,
)

data class PresurgicalSurgery(
    val procedure: String,
    val anesthesiaType: String? = null,
    val complications: String? = null,
)

data class PresurgicalHistory(
    val hospitalized: String? = null,
    val previousSurgeries: String? = null,
    val surgeries: List<PresurgicalSurgery> = emptyList(),
    val intubationDifficulty: String? = null,
    val familyAnesthesiaReaction: String? = null,
    val postoperativeNausea: String? = null,
    val details: String? = null,
)

data class PresurgicalAllergy(val substance: String, val reaction: String? = null, val notes: String? = null)

data class PresurgicalAllergies(
    val drugAllergy: String? = null,
    val otherAllergy: String? = null,
    val items: List<PresurgicalAllergy> = emptyList(),
)

data class PresurgicalRisks(
    val bleeding: String? = null,
    val thrombosis: String? = null,
    val implantedDevice: String? = null,
    val dentalOrMouth: String? = null,
    val activeInfection: String? = null,
    val details: String? = null,
)

data class PresurgicalMedication(val name: String, val dose: String? = null, val frequency: String? = null)

data class PresurgicalMedications(
    val items: List<PresurgicalMedication> = emptyList(),
    val flags: List<String> = emptyList(),
    val flagsDetails: String? = null,
)

data class PresurgicalSubstances(
    val tobacco: String? = null,
    val tobaccoDetails: String? = null,
    val vaping: String? = null,
    val vapingDetails: String? = null,
    val alcohol: String? = null,
    val alcoholDetails: String? = null,
    val recreational: String? = null,
    val recreationalDetails: String? = null,
)

data class PresurgicalRecovery(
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

data class PresurgicalAnswers(
    val symptoms: PresurgicalSymptoms = PresurgicalSymptoms(),
    val conditions: List<String> = emptyList(),
    val conditionsDetails: String? = null,
    val history: PresurgicalHistory = PresurgicalHistory(),
    val allergies: PresurgicalAllergies = PresurgicalAllergies(),
    val risks: PresurgicalRisks = PresurgicalRisks(),
    val medications: PresurgicalMedications = PresurgicalMedications(),
    val substances: PresurgicalSubstances = PresurgicalSubstances(),
    val recovery: PresurgicalRecovery = PresurgicalRecovery(),
)

data class PresurgicalForm(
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
    val answers: PresurgicalAnswers,
    val declarantName: String,
    val declarantDocumentId: String,
    val consentAcceptedAt: Instant,
    val consentTextVersion: String,
    val status: String,
    val createdAt: Instant,
)
