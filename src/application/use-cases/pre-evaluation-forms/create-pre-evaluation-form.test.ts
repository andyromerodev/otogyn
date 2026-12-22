import { inspect } from 'node:util'
import { describe, expect, it, vi } from 'vitest'
import { CreatePreEvaluationFormUseCase } from './create-pre-evaluation-form'
import { SafeErrorLogger } from '../../../infrastructure/logging/safe-error-logger'
import { MockNotificationService } from '../../../infrastructure/mock/mock-notification-service'
import { MockPatientRepository } from '../../../infrastructure/mock/mock-patient-repository'
import { MockPreEvaluationFormRepository } from '../../../infrastructure/mock/mock-pre-evaluation-form-repository'
import type { CreatePreEvaluationFormInput } from '../../dto/pre-evaluation-form'
import type { NotificationService } from '../../ports/notification-service'
import type { Patient } from '../../../domain/entities/patient'

const ORG = 'org_1'

function makeInput(overrides: Partial<CreatePreEvaluationFormInput> = {}): CreatePreEvaluationFormInput {
  return {
    fullName: 'Maria Torres',
    phone: '987654321',
    email: 'maria@example.com',
    mainReasons: ['acidez_reflujo'],
    associatedSymptoms: [],
    aggravatingFactors: [],
    priorExams: [],
    alertSigns: [],
    consultationExpectations: [],
    consentInfoTruthful: true,
    consentUnderstandsNotConsultation: true,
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

describe('CreatePreEvaluationFormUseCase', () => {
  it('links the form to an existing patient when phone and email match exactly', async () => {
    const patientRepo = new MockPatientRepository([makePatient()])
    const formRepo = new MockPreEvaluationFormRepository()
    const notificationService = new MockNotificationService()
    const useCase = new CreatePreEvaluationFormUseCase(patientRepo, formRepo, notificationService)

    const result = await useCase.execute({ organizationId: ORG, form: makeInput() })

    expect(formRepo.forms[0]?.patientId).toBe('patient_1')
    expect(result.id).toBeTruthy()
    expect(notificationService.calls[0]?.matchedPatient).toBe(true)
  })

  it('saves the form unlinked when no patient matches', async () => {
    const patientRepo = new MockPatientRepository([])
    const formRepo = new MockPreEvaluationFormRepository()
    const notificationService = new MockNotificationService()
    const useCase = new CreatePreEvaluationFormUseCase(patientRepo, formRepo, notificationService)

    await useCase.execute({ organizationId: ORG, form: makeInput({ phone: '111111111', email: null }) })

    expect(formRepo.forms[0]?.patientId).toBeNull()
  })

  it('does not throw when the notification email fails to send', async () => {
    const patientRepo = new MockPatientRepository([])
    const formRepo = new MockPreEvaluationFormRepository()
    const notificationService = new MockNotificationService()
    notificationService.shouldFail = true
    const useCase = new CreatePreEvaluationFormUseCase(patientRepo, formRepo, notificationService)

    const result = await useCase.execute({ organizationId: ORG, form: makeInput() })

    expect(result.id).toBeTruthy()
  })

  it('hands the notification work to the background tracker', async () => {
    const patientRepo = new MockPatientRepository([])
    const formRepo = new MockPreEvaluationFormRepository()
    const notificationService = new MockNotificationService()
    const tracked: Promise<unknown>[] = []
    const useCase = new CreatePreEvaluationFormUseCase(
      patientRepo,
      formRepo,
      notificationService,
      (work) => tracked.push(work),
    )

    await useCase.execute({ organizationId: ORG, form: makeInput() })

    expect(tracked).toHaveLength(1)
    await expect(tracked[0]).resolves.toBeUndefined()
    expect(notificationService.calls).toHaveLength(1)
  })

  it('never returns the matched patient id in the result', async () => {
    const patientRepo = new MockPatientRepository([makePatient()])
    const formRepo = new MockPreEvaluationFormRepository()
    const notificationService = new MockNotificationService()
    const useCase = new CreatePreEvaluationFormUseCase(patientRepo, formRepo, notificationService)

    const result = await useCase.execute({ organizationId: ORG, form: makeInput() })

    expect(result).toEqual({ id: expect.any(String) })
  })

  it('logs notification failures safely without patient data or tokens', async () => {
    const fakeName = 'Paciente Falsa Prueba'
    const fakePhone = '555-0199-0000'
    const fakeToken = 'fake-token-123456'

    class NotificationDeliveryError extends Error {
      code = 'EMAIL_DELIVERY_FAILED'
      params = [fakeName, fakePhone, fakeToken]
      cause = Object.assign(
        new Error(`delivery failed for ${fakeName} ${fakePhone} ${fakeToken}`),
        { constraint_name: 'notification_queue_key' },
      )

      constructor() {
        super(`notification failed for ${fakeName} ${fakePhone} ${fakeToken}`)
      }
    }

    const notificationService: NotificationService = {
      notifyPreEvaluationFormSubmission: vi.fn(async () => {
        throw new NotificationDeliveryError()
      }),
    }
    const patientRepo = new MockPatientRepository([])
    const formRepo = new MockPreEvaluationFormRepository()
    const tracked: Promise<unknown>[] = []
    const errorSpy = vi.spyOn(console, 'error').mockImplementation(() => {})

    try {
      const useCase = new CreatePreEvaluationFormUseCase(
        patientRepo,
        formRepo,
        notificationService,
        (work) => tracked.push(work),
        new SafeErrorLogger(),
      )

      const result = await useCase.execute({ organizationId: ORG, form: makeInput() })
      expect(result.id).toBeTruthy()
      expect(tracked).toHaveLength(1)
      await expect(tracked[0]).resolves.toBeUndefined()

      const logged = errorSpy.mock.calls
        .map((args) =>
          args
            .map((arg) =>
              typeof arg === 'string' ? arg : inspect(arg, { depth: null, getters: true }),
            )
            .join(' '),
        )
        .join('\n')

      expect(logged).not.toContain(fakeName)
      expect(logged).not.toContain(fakePhone)
      expect(logged).not.toContain(fakeToken)
      expect(logged).toContain('NotificationDeliveryError')
      expect(logged).toContain('EMAIL_DELIVERY_FAILED')
      expect(logged).toContain('notification_queue_key')
    } finally {
      errorSpy.mockRestore()
    }
  })
})
