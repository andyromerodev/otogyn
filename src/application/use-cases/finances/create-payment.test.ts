import { describe, expect, it, vi } from 'vitest'
import { BusinessRuleError } from '../../../domain/errors/business-rule-error'
import type { Appointment } from '../../../domain/entities/appointment'
import type { Consultation } from '../../../domain/entities/consultation'
import type { Patient } from '../../../domain/entities/patient'
import type { AppointmentRepository } from '../../../domain/repositories/appointment-repository'
import type { ConsultationRepository } from '../../../domain/repositories/consultation-repository'
import type { PatientRepository } from '../../../domain/repositories/patient-repository'
import type { PaymentRepository } from '../../../domain/repositories/payment-repository'
import { CreatePaymentUseCase } from './create-payment'

const makeRepository = () => ({
  findByAppointmentId: vi.fn().mockResolvedValue(null),
  create: vi.fn().mockImplementation(async (payment) => payment),
}) as unknown as PaymentRepository & {
  findByAppointmentId: ReturnType<typeof vi.fn>
  create: ReturnType<typeof vi.fn>
}

const validAppointment = {
  id: 'appointment_1',
  organizationId: 'org_1',
} as unknown as Appointment

const validPatient = {
  id: 'patient_1',
  organizationId: 'org_1',
} as unknown as Patient

const validConsultation = {
  id: 'consultation_1',
  organizationId: 'org_1',
} as unknown as Consultation

const makeLinkedRepositories = (overrides: {
  appointment?: Appointment | null
  patient?: Patient | null
  consultation?: Consultation | null
} = {}) => ({
  appointmentRepository: {
    findById: vi
      .fn()
      .mockResolvedValue(overrides.appointment === undefined ? validAppointment : overrides.appointment),
  } as unknown as AppointmentRepository,
  patientRepository: {
    findById: vi
      .fn()
      .mockResolvedValue(overrides.patient === undefined ? validPatient : overrides.patient),
  } as unknown as PatientRepository,
  consultationRepository: {
    findById: vi
      .fn()
      .mockResolvedValue(overrides.consultation === undefined ? validConsultation : overrides.consultation),
  } as unknown as ConsultationRepository,
})

const makeUseCase = (
  repository = makeRepository(),
  linked = makeLinkedRepositories(),
) => ({
  repository,
  useCase: new CreatePaymentUseCase(
    repository,
    linked.appointmentRepository,
    linked.patientRepository,
    linked.consultationRepository,
  ),
})

const baseInput = {
  organizationId: 'org_1',
  createdBy: 'user_1',
  amount: 350,
  method: 'efectivo' as const,
  concept: 'Consulta general',
  paidAt: new Date('2026-07-05T15:00:00.000Z'),
}

describe('CreatePaymentUseCase', () => {
  it('creates a payment with defaults for optional links', async () => {
    const { repository, useCase } = makeUseCase()

    const payment = await useCase.execute(baseInput)

    expect(repository.create).toHaveBeenCalledTimes(1)
    expect(payment.organizationId).toBe('org_1')
    expect(payment.patientId).toBeNull()
    expect(payment.appointmentId).toBeNull()
    expect(payment.consultationId).toBeNull()
    expect(payment.notes).toBeNull()
    expect(payment.amount).toBe(350)
    expect(payment.method).toBe('efectivo')
    expect(payment.id).toMatch(/[0-9a-f-]{36}/)
  })

  it('trims the concept before saving', async () => {
    const { useCase } = makeUseCase()

    const payment = await useCase.execute({ ...baseInput, concept: '  Consulta  ' })

    expect(payment.concept).toBe('Consulta')
  })

  it('rejects a non-positive amount', async () => {
    const { repository, useCase } = makeUseCase()

    await expect(useCase.execute({ ...baseInput, amount: 0 })).rejects.toThrow(BusinessRuleError)
    expect(repository.create).not.toHaveBeenCalled()
  })

  it('rejects an empty concept', async () => {
    const { repository, useCase } = makeUseCase()

    await expect(useCase.execute({ ...baseInput, concept: '   ' })).rejects.toThrow(
      BusinessRuleError,
    )
    expect(repository.create).not.toHaveBeenCalled()
  })

  it('rejects a second payment for the same appointment', async () => {
    const repository = makeRepository()
    repository.findByAppointmentId.mockResolvedValueOnce({
      id: 'payment_existing',
      organizationId: 'org_1',
      patientId: 'patient_1',
      appointmentId: 'appointment_1',
      consultationId: null,
      amount: 350,
      method: 'efectivo',
      concept: 'Consulta general',
      paidAt: new Date('2026-07-05T15:00:00.000Z'),
      notes: null,
      createdBy: 'user_1',
      createdAt: new Date('2026-07-05T15:00:00.000Z'),
      updatedAt: new Date('2026-07-05T15:00:00.000Z'),
    })
    const { useCase } = makeUseCase(repository)

    await expect(
      useCase.execute({
        ...baseInput,
        patientId: 'patient_1',
        appointmentId: 'appointment_1',
      }),
    ).rejects.toThrow(BusinessRuleError)

    expect(repository.create).not.toHaveBeenCalled()
  })

  const appointmentCases: Array<[string, Appointment | null]> = [
    ['missing', null],
    ['from another organization', { ...validAppointment, organizationId: 'org_2' }],
  ]

  it.each(appointmentCases)(
    'rejects an appointment that is %s',
    async (_label, appointment) => {
      const linked = makeLinkedRepositories({ appointment })
      const { repository, useCase } = makeUseCase(makeRepository(), linked)

      await expect(
        useCase.execute({ ...baseInput, appointmentId: 'appointment_1' }),
      ).rejects.toThrow('Cita no encontrada.')

      expect(repository.create).not.toHaveBeenCalled()
    },
  )

  const patientCases: Array<[string, Patient | null]> = [
    ['missing', null],
    ['from another organization', { ...validPatient, organizationId: 'org_2' }],
  ]

  it.each(patientCases)('rejects a patient that is %s', async (_label, patient) => {
    const linked = makeLinkedRepositories({ patient })
    const { repository, useCase } = makeUseCase(makeRepository(), linked)

    await expect(
      useCase.execute({ ...baseInput, patientId: 'patient_1' }),
    ).rejects.toThrow('Paciente no encontrado.')

    expect(repository.create).not.toHaveBeenCalled()
  })

  const consultationCases: Array<[string, Consultation | null]> = [
    ['missing', null],
    ['from another organization', { ...validConsultation, organizationId: 'org_2' }],
  ]

  it.each(consultationCases)(
    'rejects a consultation that is %s',
    async (_label, consultation) => {
      const linked = makeLinkedRepositories({ consultation })
      const { repository, useCase } = makeUseCase(makeRepository(), linked)

      await expect(
        useCase.execute({ ...baseInput, consultationId: 'consultation_1' }),
      ).rejects.toThrow('Consulta no encontrada.')

      expect(repository.create).not.toHaveBeenCalled()
    },
  )

  it('creates a payment when every linked record belongs to the organization', async () => {
    const { repository, useCase } = makeUseCase()

    const payment = await useCase.execute({
      ...baseInput,
      patientId: 'patient_1',
      appointmentId: 'appointment_1',
      consultationId: 'consultation_1',
    })

    expect(payment.patientId).toBe('patient_1')
    expect(payment.appointmentId).toBe('appointment_1')
    expect(payment.consultationId).toBe('consultation_1')
    expect(repository.findByAppointmentId).toHaveBeenCalledWith({
      organizationId: 'org_1',
      appointmentId: 'appointment_1',
    })
  })
})
