import type {
  PresurgicalCondition,
  PresurgicalMedicationFlag,
  PresurgicalStatus,
} from '../value-objects/presurgical-form-options'

export type PresurgicalYesNo = 'yes' | 'no'
export type PresurgicalYesNoUnknown = 'yes' | 'no' | 'unknown'
export type PresurgicalYesNoBefore = 'yes' | 'no' | 'before'

export interface PresurgicalSurgery {
  procedure: string
  anesthesiaType: string | null
  complications: string | null
}

export interface PresurgicalAllergy {
  substance: string
  reaction: string | null
  notes: string | null
}

export interface PresurgicalMedication {
  name: string
  dose: string | null
  frequency: string | null
}

export interface PresurgicalAnswers {
  symptoms: {
    feverOrInfection: PresurgicalYesNo
    newShortnessOfBreath: PresurgicalYesNo
    chestPain: PresurgicalYesNo
    faintingOrSwelling: PresurgicalYesNo
    severeReflux: PresurgicalYesNo
    details: string | null
  }
  conditions: PresurgicalCondition[]
  conditionsDetails: string | null
  history: {
    hospitalized: PresurgicalYesNo
    previousSurgeries: PresurgicalYesNo
    surgeries: PresurgicalSurgery[]
    intubationDifficulty: PresurgicalYesNoUnknown
    familyAnesthesiaReaction: PresurgicalYesNoUnknown
    postoperativeNausea: PresurgicalYesNo
    details: string | null
  }
  allergies: {
    drugAllergy: PresurgicalYesNo
    otherAllergy: PresurgicalYesNo
    items: PresurgicalAllergy[]
  }
  risks: {
    bleeding: PresurgicalYesNo
    thrombosis: PresurgicalYesNo
    implantedDevice: PresurgicalYesNo
    dentalOrMouth: PresurgicalYesNo
    activeInfection: PresurgicalYesNo
    details: string | null
  }
  medications: {
    items: PresurgicalMedication[]
    flags: PresurgicalMedicationFlag[]
    flagsDetails: string | null
  }
  substances: {
    tobacco: PresurgicalYesNoBefore
    tobaccoDetails: string | null
    vaping: PresurgicalYesNoBefore
    vapingDetails: string | null
    alcohol: PresurgicalYesNoBefore
    alcoholDetails: string | null
    recreational: 'yes' | 'no' | 'private'
    recreationalDetails: string | null
  }
  recovery: {
    pregnancy: 'yes' | 'no' | 'not_applicable'
    lastMenstrualPeriod: string | null
    usesEquipment: PresurgicalYesNo
    equipmentDetails: string | null
    needsMobilityHelp: PresurgicalYesNo
    mobilityDetails: string | null
    companion: PresurgicalYesNoUnknown
    companionDetails: string | null
    healthChangesSinceScheduling: PresurgicalYesNo
    healthChangesDetails: string | null
  }
}

export interface PresurgicalForm {
  id: string
  organizationId: string
  patientId: string | null

  fullName: string
  documentId: string
  birthDate: string | null
  phone: string
  email: string | null
  emergencyContact: string | null
  emergencyRelation: string | null

  proposedProcedure: string
  scheduledDateAndFacility: string | null
  attendingDoctor: string | null
  weightKg: number | null
  heightCm: number | null
  occupation: string | null

  answers: PresurgicalAnswers

  declarantName: string
  declarantDocumentId: string
  consentAcceptedAt: Date
  consentTextVersion: string

  status: PresurgicalStatus

  createdAt: Date
  updatedAt: Date
}
