package com.tamayoclinic.otogyn.features.forms.data.mapper

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.features.forms.data.dto.CreatedPatientFormDto
import com.tamayoclinic.otogyn.features.forms.data.dto.FormAttachmentDto
import com.tamayoclinic.otogyn.features.forms.data.dto.PreEvaluationFormDto
import com.tamayoclinic.otogyn.features.forms.data.dto.PreEvaluationPageDto
import com.tamayoclinic.otogyn.features.forms.data.dto.PresurgicalAllergiesDto
import com.tamayoclinic.otogyn.features.forms.data.dto.PresurgicalAllergyDto
import com.tamayoclinic.otogyn.features.forms.data.dto.PresurgicalAnswersDto
import com.tamayoclinic.otogyn.features.forms.data.dto.PresurgicalFormDto
import com.tamayoclinic.otogyn.features.forms.data.dto.PresurgicalHistoryDto
import com.tamayoclinic.otogyn.features.forms.data.dto.PresurgicalMedicationDto
import com.tamayoclinic.otogyn.features.forms.data.dto.PresurgicalMedicationsDto
import com.tamayoclinic.otogyn.features.forms.data.dto.PresurgicalPageDto
import com.tamayoclinic.otogyn.features.forms.data.dto.PresurgicalRecoveryDto
import com.tamayoclinic.otogyn.features.forms.data.dto.PresurgicalRisksDto
import com.tamayoclinic.otogyn.features.forms.data.dto.PresurgicalSubstancesDto
import com.tamayoclinic.otogyn.features.forms.data.dto.PresurgicalSurgeryDto
import com.tamayoclinic.otogyn.features.forms.data.dto.PresurgicalSymptomsDto
import com.tamayoclinic.otogyn.features.forms.domain.model.CreatedPatientForm
import com.tamayoclinic.otogyn.features.forms.domain.model.FormAttachment
import com.tamayoclinic.otogyn.features.forms.domain.model.FormPage
import com.tamayoclinic.otogyn.features.forms.domain.model.PreEvaluationForm
import com.tamayoclinic.otogyn.features.forms.domain.model.PresurgicalAllergies
import com.tamayoclinic.otogyn.features.forms.domain.model.PresurgicalAllergy
import com.tamayoclinic.otogyn.features.forms.domain.model.PresurgicalAnswers
import com.tamayoclinic.otogyn.features.forms.domain.model.PresurgicalForm
import com.tamayoclinic.otogyn.features.forms.domain.model.PresurgicalHistory
import com.tamayoclinic.otogyn.features.forms.domain.model.PresurgicalMedication
import com.tamayoclinic.otogyn.features.forms.domain.model.PresurgicalMedications
import com.tamayoclinic.otogyn.features.forms.domain.model.PresurgicalRecovery
import com.tamayoclinic.otogyn.features.forms.domain.model.PresurgicalRisks
import com.tamayoclinic.otogyn.features.forms.domain.model.PresurgicalSubstances
import com.tamayoclinic.otogyn.features.forms.domain.model.PresurgicalSurgery
import com.tamayoclinic.otogyn.features.forms.domain.model.PresurgicalSymptoms
import java.time.Instant
import java.time.format.DateTimeParseException

fun PreEvaluationFormDto.toDomain(): PreEvaluationForm = PreEvaluationForm(
    id = id,
    patientId = patientId,
    fullName = fullName,
    birthDate = birthDate,
    age = age,
    residenceCityCountry = residenceCityCountry,
    city = city,
    phone = phone,
    email = email,
    complaintDescription = complaintDescription,
    symptomDurationText = symptomDurationText,
    symptomDuration = symptomDuration,
    medicalHistory = medicalHistory,
    previousTreatmentsAndExams = previousTreatmentsAndExams,
    attachmentKeys = attachmentKeys,
    understandsVirtualConditions = understandsVirtualConditions != false,
    mainReasons = mainReasons,
    symptomPattern = symptomPattern,
    associatedSymptoms = associatedSymptoms,
    aggravatingFactors = aggravatingFactors,
    status = status,
    createdAt = parseInstant(createdAt),
)

fun PresurgicalFormDto.toDomain(): PresurgicalForm = PresurgicalForm(
    id = id,
    patientId = patientId,
    fullName = fullName,
    documentId = documentId,
    birthDate = birthDate,
    phone = phone,
    email = email,
    emergencyContact = emergencyContact,
    emergencyRelation = emergencyRelation,
    proposedProcedure = proposedProcedure,
    scheduledDateAndFacility = scheduledDateAndFacility,
    attendingDoctor = attendingDoctor,
    weightKg = weightKg,
    heightCm = heightCm,
    occupation = occupation,
    answers = answers.toDomain(),
    declarantName = declarantName,
    declarantDocumentId = declarantDocumentId,
    consentAcceptedAt = parseInstant(consentAcceptedAt),
    consentTextVersion = consentTextVersion,
    status = status,
    createdAt = parseInstant(createdAt),
)

fun PreEvaluationPageDto.toDomain(): FormPage<PreEvaluationForm> =
    FormPage(items.map { it.toDomain() }, allTotal, page, totalPages)

fun PresurgicalPageDto.toDomain(): FormPage<PresurgicalForm> =
    FormPage(items.map { it.toDomain() }, allTotal, page, totalPages)

fun CreatedPatientFormDto.toDomain(): CreatedPatientForm =
    CreatedPatientForm(form.toDomain(), patient.id, patient.fullName)

fun FormAttachmentDto.toDomain(): FormAttachment = FormAttachment(contentType, bytes)

private fun PresurgicalAnswersDto.toDomain(): PresurgicalAnswers = PresurgicalAnswers(
    symptoms = symptoms.toDomain(),
    conditions = conditions,
    conditionsDetails = conditionsDetails,
    history = history.toDomain(),
    allergies = allergies.toDomain(),
    risks = risks.toDomain(),
    medications = medications.toDomain(),
    substances = substances.toDomain(),
    recovery = recovery.toDomain(),
)

private fun PresurgicalSymptomsDto.toDomain(): PresurgicalSymptoms = PresurgicalSymptoms(
    feverOrInfection = feverOrInfection,
    newShortnessOfBreath = newShortnessOfBreath,
    chestPain = chestPain,
    faintingOrSwelling = faintingOrSwelling,
    severeReflux = severeReflux,
    details = details,
)

private fun PresurgicalSurgeryDto.toDomain(): PresurgicalSurgery = PresurgicalSurgery(
    procedure = procedure,
    anesthesiaType = anesthesiaType,
    complications = complications,
)

private fun PresurgicalHistoryDto.toDomain(): PresurgicalHistory = PresurgicalHistory(
    hospitalized = hospitalized,
    previousSurgeries = previousSurgeries,
    surgeries = surgeries.map { it.toDomain() },
    intubationDifficulty = intubationDifficulty,
    familyAnesthesiaReaction = familyAnesthesiaReaction,
    postoperativeNausea = postoperativeNausea,
    details = details,
)

private fun PresurgicalAllergyDto.toDomain(): PresurgicalAllergy = PresurgicalAllergy(
    substance = substance,
    reaction = reaction,
    notes = notes,
)

private fun PresurgicalAllergiesDto.toDomain(): PresurgicalAllergies = PresurgicalAllergies(
    drugAllergy = drugAllergy,
    otherAllergy = otherAllergy,
    items = items.map { it.toDomain() },
)

private fun PresurgicalRisksDto.toDomain(): PresurgicalRisks = PresurgicalRisks(
    bleeding = bleeding,
    thrombosis = thrombosis,
    implantedDevice = implantedDevice,
    dentalOrMouth = dentalOrMouth,
    activeInfection = activeInfection,
    details = details,
)

private fun PresurgicalMedicationDto.toDomain(): PresurgicalMedication = PresurgicalMedication(
    name = name,
    dose = dose,
    frequency = frequency,
)

private fun PresurgicalMedicationsDto.toDomain(): PresurgicalMedications = PresurgicalMedications(
    items = items.map { it.toDomain() },
    flags = flags,
    flagsDetails = flagsDetails,
)

private fun PresurgicalSubstancesDto.toDomain(): PresurgicalSubstances = PresurgicalSubstances(
    tobacco = tobacco,
    tobaccoDetails = tobaccoDetails,
    vaping = vaping,
    vapingDetails = vapingDetails,
    alcohol = alcohol,
    alcoholDetails = alcoholDetails,
    recreational = recreational,
    recreationalDetails = recreationalDetails,
)

private fun PresurgicalRecoveryDto.toDomain(): PresurgicalRecovery = PresurgicalRecovery(
    pregnancy = pregnancy,
    lastMenstrualPeriod = lastMenstrualPeriod,
    usesEquipment = usesEquipment,
    equipmentDetails = equipmentDetails,
    needsMobilityHelp = needsMobilityHelp,
    mobilityDetails = mobilityDetails,
    companion = companion,
    companionDetails = companionDetails,
    healthChangesSinceScheduling = healthChangesSinceScheduling,
    healthChangesDetails = healthChangesDetails,
)

private fun parseInstant(value: String): Instant = try {
    Instant.parse(value)
} catch (_: DateTimeParseException) {
    throw AppError.Server
}
