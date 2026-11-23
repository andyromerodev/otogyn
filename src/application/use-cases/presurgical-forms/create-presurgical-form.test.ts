import { describe, expect, it } from 'vitest'
import { CreatePresurgicalFormUseCase, type CreatePresurgicalFormInput } from './create-presurgical-form'
import { MockPatientRepository } from '../../../infrastructure/mock/mock-patient-repository'
import type { Patient } from '../../../domain/entities/patient'
import type { PresurgicalForm } from '../../../domain/entities/presurgical-form'
import type { PresurgicalFormRepository } from '../../../domain/repositories/presurgical-form-repository'

const ORG = 'org_1'

class InMemoryPresurgicalFormRepository implements PresurgicalFormRepository {
  forms: PresurgicalForm[] = []
  async create(form: PresurgicalForm) {
    this.forms.push(form)
    return form
  }
  async listPage(): Promise<never> {
    throw new Error('not used')
  }
  async findById(): Promise<never> {
    throw new Error('not used')
  }
  async update(): Promise<never> {
    throw new Error('not used')
  }
}

function makeInput(overrides: Partial<CreatePresurgicalFormInput> = {}): CreatePresurgicalFormInput {
  return {
    fullName: ' Maria Torres ',
    documentId: '12345678',
    birthDate: null,
    phone: '987654321',
    email: 'maria@example.com',
    emergencyContact: null,
    emergencyRelation: null,
    proposedProcedure: 'Septoplastia',
    scheduledDateAndFacility: null,
    attendingDoctor: null,
    weightKg: null,
    heightCm: null,
    occupation: null,
    answers: {} as CreatePresurgicalFormInput['answers'],
    declarantName: 'Maria Torres',
    declarantDocumentId: '12345678',
    ...overrides,
  }
}

function makePatient(overrides: Partial<Patient> = {}): Patient {
  const now = new Date()
  return {
    id: 'patient_1',
    organizationId: ORG,
    fullName: 'Maria Torres',
    phone: '987654321',
    email: 'maria@example.com',
    birthDate: null,
    documentId: null,
    administrativeNotes: null,
    isUrgent: false,
    createdAt: now,
    updatedAt: now,
    deletedAt: null,
    ...overrides,
  }
}

describe('CreatePresurgicalFormUseCase', () => {
  it('links the form to a patient with the same phone and email and stores the consent version', async () => {
    const formRepo = new InMemoryPresurgicalFormRepository()
    const useCase = new CreatePresurgicalFormUseCase(
      new MockPatientRepository([makePatient()]),
      formRepo,
      'v-test',
    )

    const result = await useCase.execute({ organizationId: ORG, form: makeInput() })

    expect(result.id).toBeTruthy()
    expect(formRepo.forms[0]).toMatchObject({
      patientId: 'patient_1',
      fullName: 'Maria Torres',
      status: 'pending_review',
      consentTextVersion: 'v-test',
    })
    expect(formRepo.forms[0]?.consentAcceptedAt).toBeInstanceOf(Date)
  })

  it('does not link by document id alone', async () => {
    const formRepo = new InMemoryPresurgicalFormRepository()
    const useCase = new CreatePresurgicalFormUseCase(
      new MockPatientRepository([makePatient({ documentId: '12345678', phone: '999000111' })]),
      formRepo,
      'v-test',
    )

    await useCase.execute({ organizationId: ORG, form: makeInput() })

    expect(formRepo.forms[0]?.patientId).toBeNull()
  })
})
