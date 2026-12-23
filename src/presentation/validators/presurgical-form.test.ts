import { describe, expect, it } from 'vitest'
import { presurgicalFormSchema } from './presurgical-form'

const validAnswers = {
  symptoms: {
    feverOrInfection: 'no',
    newShortnessOfBreath: 'no',
    chestPain: 'no',
    faintingOrSwelling: 'no',
    severeReflux: 'no',
  },
  conditions: ['none'],
  history: {
    hospitalized: 'no',
    previousSurgeries: 'no',
    surgeries: [],
    intubationDifficulty: 'unknown',
    familyAnesthesiaReaction: 'unknown',
    postoperativeNausea: 'no',
  },
  allergies: {
    drugAllergy: 'no',
    otherAllergy: 'no',
    items: [{ substance: 'No conocidas' }],
  },
  risks: {
    bleeding: 'no',
    thrombosis: 'no',
    implantedDevice: 'no',
    dentalOrMouth: 'no',
    activeInfection: 'no',
  },
  medications: { items: [], flags: [] },
  substances: { tobacco: 'no', vaping: 'no', alcohol: 'before', recreational: 'private' },
  recovery: {
    pregnancy: 'not_applicable',
    usesEquipment: 'no',
    needsMobilityHelp: 'no',
    companion: 'yes',
    healthChangesSinceScheduling: 'no',
  },
}

const validPayload = {
  fullName: 'Maria Torres',
  documentId: '12345678',
  phone: '987654321',
  proposedProcedure: 'Septoplastia',
  answers: validAnswers,
  declarantName: 'Maria Torres',
  declarantDocumentId: '12345678',
  consentAccepted: true,
  publicSecurityToken: 'token',
}

describe('presurgicalFormSchema', () => {
  it('accepts a complete payload and normalizes empty optionals to null', () => {
    const parsed = presurgicalFormSchema.parse({ ...validPayload, email: '', birthDate: null })

    expect(parsed.email).toBeNull()
    expect(parsed.birthDate).toBeNull()
    expect(parsed.answers.symptoms.details).toBeNull()
    expect(parsed.weightKg).toBeNull()
  })

  it('requires the consent declaration', () => {
    expect(() => presurgicalFormSchema.parse({ ...validPayload, consentAccepted: false })).toThrow()
  })

  it('requires at least one allergy entry (the form asks for "No conocidas")', () => {
    const payload = {
      ...validPayload,
      answers: { ...validAnswers, allergies: { ...validAnswers.allergies, items: [] } },
    }

    expect(() => presurgicalFormSchema.parse(payload)).toThrow()
  })

  it('rejects an unknown medication flag', () => {
    const payload = {
      ...validPayload,
      answers: { ...validAnswers, medications: { items: [], flags: ['unknown_flag'] } },
    }

    expect(() => presurgicalFormSchema.parse(payload)).toThrow()
  })
})
