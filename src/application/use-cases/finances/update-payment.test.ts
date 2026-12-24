import { describe, expect, it, vi } from 'vitest'
import { BusinessRuleError } from '../../../domain/errors/business-rule-error'
import type { Appointment } from '../../../domain/entities/appointment'
import type { Consultation } from '../../../domain/entities/consultation'
import type { Patient } from '../../../domain/entities/patient'
import type { Payment } from '../../../domain/entities/payment'
import type { AppointmentRepository } from '../../../domain/repositories/appointment-repository'
import type { ConsultationRepository } from '../../../domain/repositories/consultation-repository'
import type { PatientRepository } from '../../../domain/repositories/patient-repository'
import type { PaymentRepository } from '../../../domain/repositories/payment-repository'
import { UpdatePaymentUseCase } from './update-payment'

const existingPayment: Payment = {
  id: 'payment_1',
  organizationId: 'org_1',
  patientId: null,
  appointmentId: null,
  consultationId: null,
  amount: 350,
  method: 'efectivo',
  concept: 'Consulta general',
  paidAt: new Date('2026-07-05T15:00:00.000Z'),
  notes: null,
  createdBy: 'user_1',
  createdAt: new Date('2026-07-05T15:00:00.000Z'),
  updatedAt: new Date('2026-07-05T15:00:00.000Z'),
}

const makeRepository = (payment: Payment | null = existingPayment) => ({
  findById: vi.fn().mockResolvedValue(payment),
  findByAppointmentId: vi.fn(),
  update: vi.fn().mockImplementation(async (input) => ({ ...existingPayment, ...input })),
}) as unknown as PaymentRepository & {
  findById: ReturnType<typeof vi.fn>
  findByAppointmentId: ReturnType<typeof vi.fn>
  update: ReturnType<typeof vi.fn>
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
  useCase: new UpdatePaymentUseCase(
    repository,
    linked.appointmentRepository,
    linked.patientRepository,
    linked.consultationRepository,
  ),
})

describe('UpdatePaymentUseCase', () => {
  it('updates an existing payment of the same organization', async () => {
    const { repository, useCase } = makeUseCase()

    await useCase.execute({
      id: 'payment_1',
      organizationId: 'org_1',
      amount: 500,
      concept: ' Consulta de control ',
    })

    expect(repository.update).toHaveBeenCalledWith(
      expect.objectContaining({
        id: 'payment_1',
        amount: 500,
        concept: 'Consulta de control',
      }),
    )
  })

  it('rejects when the payment does not exist', async () => {
    const { repository, useCase } = makeUseCase(makeRepository(null))

    await expect(
      useCase.execute({ id: 'missing', organizationId: 'org_1', amount: 500 }),
    ).rejects.toThrow(BusinessRuleError)
    expect(repository.update).not.toHaveBeenCalled()
  })

  it('rejects when the payment belongs to another organization', async () => {
    const { repository, useCase } = makeUseCase(
      makeRepository({ ...existingPayment, organizationId: 'org_2' }),
    )

    await expect(
      useCase.execute({ id: 'payment_1', organizationId: 'org_1', amount: 500 }),
    ).rejects.toThrow(BusinessRuleError)
    expect(repository.update).not.toHaveBeenCalled()
  })

  it('rejects a non-positive amount', async () => {
    const { repository, useCase } = makeUseCase()

    await expect(
      useCase.execute({ id: 'payment_1', organizationId: 'org_1', amount: -10 }),
    ).rejects.toThrow(BusinessRuleError)
    expect(repository.update).not.toHaveBeenCalled()
  })

  it('rejects an empty concept', async () => {
    const { repository, useCase } = makeUseCase()

    await expect(
      useCase.execute({ id: 'payment_1', organizationId: 'org_1', concept: '   ' }),
    ).rejects.toThrow(BusinessRuleError)
    expect(repository.update).not.toHaveBeenCalled()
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
        useCase.execute({
          id: 'payment_1',
          organizationId: 'org_1',
          appointmentId: 'appointment_1',
          amount: 500,
        }),
      ).rejects.toThrow('Cita no encontrada.')

      expect(repository.update).not.toHaveBeenCalled()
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
      useCase.execute({
        id: 'payment_1',
        organizationId: 'org_1',
        patientId: 'patient_1',
        amount: 500,
      }),
    ).rejects.toThrow('Paciente no encontrado.')

    expect(repository.update).not.toHaveBeenCalled()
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
        useCase.execute({
          id: 'payment_1',
          organizationId: 'org_1',
          consultationId: 'consultation_1',
          amount: 500,
        }),
      ).rejects.toThrow('Consulta no encontrada.')

      expect(repository.update).not.toHaveBeenCalled()
    },
  )

  it('updates links that belong to the organization', async () => {
    const { repository, useCase } = makeUseCase()

    await useCase.execute({
      id: 'payment_1',
      organizationId: 'org_1',
      patientId: 'patient_1',
      appointmentId: 'appointment_1',
      consultationId: 'consultation_1',
    })

    expect(repository.update).toHaveBeenCalledWith(
      expect.objectContaining({
        id: 'payment_1',
        patientId: 'patient_1',
        appointmentId: 'appointment_1',
        consultationId: 'consultation_1',
      }),
    )
  })
})
