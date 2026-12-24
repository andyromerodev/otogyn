import { describe, expect, it, vi } from 'vitest'
import { CreatePublicBookingUseCase } from './create-public-booking'
import { BusinessRuleError } from '../../../domain/errors/business-rule-error'
import { MockAppointmentRepository } from '../../../infrastructure/mock/mock-appointment-repository'
import { MockAvailabilityRepository } from '../../../infrastructure/mock/mock-availability-repository'
import { MockPatientRepository } from '../../../infrastructure/mock/mock-patient-repository'
import { MockServiceRepository } from '../../../infrastructure/mock/mock-service-repository'
import { ScheduleAppointmentUseCase } from '../schedule-appointment'
import type { MedicalService } from '../../../domain/entities/medical-service'

const ORG = 'org_1'
const SYSTEM_USER = 'user_system'
const logger = { log: vi.fn() }

function makeService(overrides: Partial<MedicalService> = {}): MedicalService {
  return {
    id: 'svc_1',
    organizationId: ORG,
    name: 'Consulta ORL',
    description: null,
    defaultDurationMinutes: 30,
    price: null,
    isActive: true,
    createdAt: new Date(),
    updatedAt: new Date(),
    ...overrides,
  }
}

function makeTuesdayAt(hour: number): Date {
  const d = new Date()
  d.setFullYear(2025, 5, 10) // June 10 = Tuesday
  d.setHours(hour, 0, 0, 0)
  return d
}

describe('CreatePublicBookingUseCase', () => {
  it('creates a patient and schedules an appointment on a valid slot', async () => {
    const service = makeService()
    const patientRepo = new MockPatientRepository([])
    const serviceRepo = new MockServiceRepository([service])
    const apptRepo = new MockAppointmentRepository([])
    const availRepo = new MockAvailabilityRepository(
      [{ id: 'av1', organizationId: ORG, weekday: 2, startTime: '08:00', endTime: '18:00', isActive: true }],
      [],
    )
    const scheduleUseCase = new ScheduleAppointmentUseCase(apptRepo, patientRepo, serviceRepo, availRepo, { isActiveMember: async () => true })
    const useCase = new CreatePublicBookingUseCase(
      patientRepo,
      serviceRepo,
      scheduleUseCase,
      logger,
      () => makeTuesdayAt(8),
    )

    const result = await useCase.execute({
      organizationId: ORG,
      systemUserId: SYSTEM_USER,
      booking: {
        serviceId: service.id,
        startAt: makeTuesdayAt(9).toISOString(),
        patientName: 'María García',
        patientPhone: '987654321',
        patientEmail: 'maria@example.com',
        reason: 'Dolor de oido',
      },
    })

    expect(result.serviceName).toBe('Consulta ORL')
    expect(result.durationMinutes).toBe(30)
    expect(result.appointmentId).toBeTruthy()
  })

  it('rejects booking for an inactive service', async () => {
    const service = makeService({ isActive: false })
    const patientRepo = new MockPatientRepository([])
    const serviceRepo = new MockServiceRepository([service])
    const apptRepo = new MockAppointmentRepository([])
    const availRepo = new MockAvailabilityRepository([], [])
    const scheduleUseCase = new ScheduleAppointmentUseCase(apptRepo, patientRepo, serviceRepo, availRepo, { isActiveMember: async () => true })
    const useCase = new CreatePublicBookingUseCase(
      patientRepo,
      serviceRepo,
      scheduleUseCase,
      logger,
      () => makeTuesdayAt(8),
    )

    await expect(
      useCase.execute({
        organizationId: ORG,
        systemUserId: SYSTEM_USER,
        booking: {
          serviceId: service.id,
          startAt: makeTuesdayAt(9).toISOString(),
          patientName: 'Test',
          patientPhone: '999999999',
        },
      }),
    ).rejects.toThrow('Servicio no disponible.')
  })

  it('rejects booking outside availability window', async () => {
    const service = makeService()
    const patientRepo = new MockPatientRepository([])
    const serviceRepo = new MockServiceRepository([service])
    const apptRepo = new MockAppointmentRepository([])
    const availRepo = new MockAvailabilityRepository(
      [{ id: 'av1', organizationId: ORG, weekday: 2, startTime: '09:00', endTime: '17:00', isActive: true }],
      [],
    )
    const scheduleUseCase = new ScheduleAppointmentUseCase(apptRepo, patientRepo, serviceRepo, availRepo, { isActiveMember: async () => true })
    const useCase = new CreatePublicBookingUseCase(
      patientRepo,
      serviceRepo,
      scheduleUseCase,
      logger,
      () => makeTuesdayAt(8),
    )

    await expect(
      useCase.execute({
        organizationId: ORG,
        systemUserId: SYSTEM_USER,
        booking: {
          serviceId: service.id,
          startAt: makeTuesdayAt(19).toISOString(), // outside 09:00-17:00
          patientName: 'Test',
          patientPhone: '999999999',
        },
      }),
    ).rejects.toThrow('No puede existir una cita fuera del horario disponible.')
  })

  it('rejects a service from another organization before creating the patient', async () => {
    const service = makeService({ organizationId: 'org_other' })
    const patientRepo = new MockPatientRepository([])
    const createPatientSpy = vi.spyOn(patientRepo, 'create')
    const serviceRepo = new MockServiceRepository([service])
    const apptRepo = new MockAppointmentRepository([])
    const availRepo = new MockAvailabilityRepository([], [])
    const scheduleUseCase = new ScheduleAppointmentUseCase(apptRepo, patientRepo, serviceRepo, availRepo, { isActiveMember: async () => true })
    const useCase = new CreatePublicBookingUseCase(
      patientRepo,
      serviceRepo,
      scheduleUseCase,
      logger,
      () => makeTuesdayAt(8),
    )

    await expect(
      useCase.execute({
        organizationId: ORG,
        systemUserId: SYSTEM_USER,
        booking: {
          serviceId: service.id,
          startAt: makeTuesdayAt(9).toISOString(),
          patientName: 'María García',
          patientPhone: '987654321',
        },
      }),
    ).rejects.toThrow('Servicio no disponible.')

    expect(createPatientSpy).not.toHaveBeenCalled()
  })

  it('rejects a booking whose start is in the past before writing anything', async () => {
    const service = makeService()
    const patientRepo = new MockPatientRepository([])
    const createPatientSpy = vi.spyOn(patientRepo, 'create')
    const serviceRepo = new MockServiceRepository([service])
    const apptRepo = new MockAppointmentRepository([])
    const saveAppointmentSpy = vi.spyOn(apptRepo, 'saveWithLock')
    const availRepo = new MockAvailabilityRepository(
      [{ id: 'av1', organizationId: ORG, weekday: 2, startTime: '08:00', endTime: '18:00', isActive: true }],
      [],
    )
    const scheduleUseCase = new ScheduleAppointmentUseCase(apptRepo, patientRepo, serviceRepo, availRepo, { isActiveMember: async () => true })
    const useCase = new CreatePublicBookingUseCase(
      patientRepo,
      serviceRepo,
      scheduleUseCase,
      logger,
      () => makeTuesdayAt(10),
    )

    const result = useCase.execute({
      organizationId: ORG,
      systemUserId: SYSTEM_USER,
      booking: {
        serviceId: service.id,
        startAt: makeTuesdayAt(9).toISOString(),
        patientName: 'Paciente Prueba',
        patientPhone: '999999999',
      },
    })

    await expect(result).rejects.toBeInstanceOf(BusinessRuleError)
    await expect(result).rejects.toThrow('No se puede reservar una cita en una fecha u hora pasada.')
    expect(createPatientSpy).not.toHaveBeenCalled()
    expect(saveAppointmentSpy).not.toHaveBeenCalled()
  })

  it('rejects a booking whose start is exactly now before writing anything', async () => {
    const service = makeService()
    const patientRepo = new MockPatientRepository([])
    const createPatientSpy = vi.spyOn(patientRepo, 'create')
    const serviceRepo = new MockServiceRepository([service])
    const apptRepo = new MockAppointmentRepository([])
    const availRepo = new MockAvailabilityRepository(
      [{ id: 'av1', organizationId: ORG, weekday: 2, startTime: '08:00', endTime: '18:00', isActive: true }],
      [],
    )
    const scheduleUseCase = new ScheduleAppointmentUseCase(apptRepo, patientRepo, serviceRepo, availRepo, { isActiveMember: async () => true })
    const useCase = new CreatePublicBookingUseCase(
      patientRepo,
      serviceRepo,
      scheduleUseCase,
      logger,
      () => makeTuesdayAt(9),
    )

    const result = useCase.execute({
      organizationId: ORG,
      systemUserId: SYSTEM_USER,
      booking: {
        serviceId: service.id,
        startAt: makeTuesdayAt(9).toISOString(),
        patientName: 'Paciente Prueba',
        patientPhone: '999999999',
      },
    })

    await expect(result).rejects.toBeInstanceOf(BusinessRuleError)
    await expect(result).rejects.toThrow('No se puede reservar una cita en una fecha u hora pasada.')
    expect(createPatientSpy).not.toHaveBeenCalled()
  })
})

describe('CreatePublicBookingUseCase orphan patients', () => {
  const run = async (scheduleError: Error, discardError?: Error) => {
    const service = makeService()
    const patientRepo = new MockPatientRepository([])
    const discardSpy = vi.spyOn(patientRepo, 'discard')
    if (discardError) discardSpy.mockRejectedValue(discardError)
    const scheduleUseCase = { execute: vi.fn().mockRejectedValue(scheduleError) }
    const useCase = new CreatePublicBookingUseCase(
      patientRepo,
      new MockServiceRepository([service]),
      scheduleUseCase as unknown as ScheduleAppointmentUseCase,
      logger,
      () => makeTuesdayAt(8),
    )
    const error = await useCase
      .execute({
        organizationId: ORG,
        systemUserId: SYSTEM_USER,
        booking: {
          serviceId: service.id,
          startAt: makeTuesdayAt(9).toISOString(),
          patientName: 'Paciente Prueba',
          patientPhone: '900000000',
          patientEmail: null,
          reason: null,
        },
      })
      .catch((caught: unknown) => caught)
    return { error, patientRepo, discardSpy }
  }

  it('removes the patient it created when the appointment cannot be scheduled', async () => {
    const failure = new BusinessRuleError('Horario ocupado.')
    const { error, patientRepo } = await run(failure)

    expect(error).toBe(failure)
    await expect(patientRepo.listByOrganization(ORG)).resolves.toHaveLength(0)
  })

  it('keeps the scheduling error when the cleanup also fails', async () => {
    const failure = new BusinessRuleError('Horario ocupado.')
    const { error, discardSpy } = await run(failure, new Error('cleanup failed'))

    expect(error).toBe(failure)
    expect(discardSpy).toHaveBeenCalledOnce()
    expect(logger.log).toHaveBeenCalledWith(expect.any(Error), {
      scope: 'createPublicBooking',
      event: 'orphan_patient_cleanup_failed',
    })
  })
})
