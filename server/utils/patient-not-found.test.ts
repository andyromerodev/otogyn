import { afterAll, beforeAll, describe, expect, it, vi } from 'vitest'
import { GetPatientDetailUseCase } from '../../src/application/use-cases/get-patient-detail'
import { UpdatePatientUseCase } from '../../src/application/use-cases/update-patient'
import { BusinessRuleError } from '../../src/domain/errors/business-rule-error'
import { MockPatientRepository } from '../../src/infrastructure/mock/mock-patient-repository'
import { handleApiError } from './handle-api-error'

const otherOrganizationPatient = {
  id: 'patient_1',
  organizationId: 'org_other',
  fullName: 'Ana Torres',
  phone: '999888777',
  email: null,
  birthDate: null,
  documentId: null,
  administrativeNotes: null,
  isUrgent: false,
  createdAt: new Date(),
  updatedAt: new Date(),
  deletedAt: null,
}

const toHttpError = (error: unknown) => {
  try {
    handleApiError(error)
  } catch (httpError) {
    return httpError
  }
}

const repository = new MockPatientRepository([otherOrganizationPatient])
const base = { organizationId: 'org_otogyn_demo', fullName: 'Ana', phone: '999888777' }

const cases = [
  ['detail of a nonexistent patient', () => new GetPatientDetailUseCase(repository).execute({ ...base, patientId: 'missing' })],
  ['detail of another organization patient', () => new GetPatientDetailUseCase(repository).execute({ ...base, patientId: 'patient_1' })],
  ['update of a nonexistent patient', () => new UpdatePatientUseCase(repository).execute({ ...base, patientId: 'missing' })],
  ['update of another organization patient', () => new UpdatePatientUseCase(repository).execute({ ...base, patientId: 'patient_1' })],
] as const

describe('unknown patient HTTP status', () => {
  beforeAll(() => {
    vi.stubGlobal('createError', (input: { statusCode: number; statusMessage: string }) =>
      Object.assign(new Error(input.statusMessage), input))
    vi.spyOn(console, 'error').mockImplementation(() => {})
  })

  afterAll(() => {
    vi.unstubAllGlobals()
    vi.restoreAllMocks()
  })

  it.each(cases)('returns 404 for %s', async (_name, run) => {
    const error = await run().catch((reason: unknown) => reason)

    expect(toHttpError(error)).toMatchObject({ statusCode: 404, statusMessage: 'Paciente no encontrado.' })
  })

  it('keeps 400 for other business rules', () => {
    expect(toHttpError(new BusinessRuleError('Other rule.'))).toMatchObject({
      statusCode: 400,
      statusMessage: 'Other rule.',
    })
  })
})
