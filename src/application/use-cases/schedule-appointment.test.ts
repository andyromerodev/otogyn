import { describe, expect, it, vi } from 'vitest'
import { BusinessRuleError } from '../../domain/errors/business-rule-error'
import { ScheduleAppointmentUseCase } from './schedule-appointment'
import { MockAppointmentRepository } from '../../infrastructure/mock/mock-appointment-repository'
import { MockAvailabilityRepository } from '../../infrastructure/mock/mock-availability-repository'
import { MockPatientRepository } from '../../infrastructure/mock/mock-patient-repository'
import { MockServiceRepository } from '../../infrastructure/mock/mock-service-repository'
import {
  demoAppointments,
  demoAvailability,
  demoBlockedSlots,
  demoOrganization,
  demoPatients,
  demoServices,
} from '../../infrastructure/mock/demo-data'

describe('ScheduleAppointmentUseCase', () => {
  const buildUseCase = () =>
    new ScheduleAppointmentUseCase(
      new MockAppointmentRepository([...demoAppointments]),
      new MockPatientRepository([...demoPatients]),
      new MockServiceRepository([...demoServices]),
      new MockAvailabilityRepository([...demoAvailability], [...demoBlockedSlots]),
      { isActiveMember: async () => true },
    )

  it('rejects collisions against active appointments', async () => {
    const useCase = buildUseCase()

    await expect(
      useCase.execute({
        id: 'appointment_test_collision',
        organizationId: demoOrganization.id,
        patientId: 'patient_1',
        serviceId: 'service_1',
        professionalId: 'user_doctor_ana',
        startAt: new Date(demoAppointments[2].startAt),
        endAt: new Date(demoAppointments[2].endAt),
        status: 'scheduled',
        isUrgent: false,
        reason: null,
        notes: null,
        createdBy: 'user_assistant_lucia',
        updatedBy: null,
        createdAt: new Date(),
        updatedAt: new Date(),
        cancelledAt: null,
      }),
    ).rejects.toThrow('No puede existir una cita que choque con otra cita activa.')
  })

  it('rejects an appointment outside the availability window', async () => {
    const useCase = buildUseCase()

    const startAt = new Date(demoAppointments[0]!.startAt)
    startAt.setHours(19, 0, 0, 0) // after 18:00 close
    const endAt = new Date(startAt)
    endAt.setMinutes(endAt.getMinutes() + 30)

    await expect(
      useCase.execute({
        id: 'appointment_outside_hours',
        organizationId: demoOrganization.id,
        patientId: 'patient_1',
        serviceId: 'service_1',
        professionalId: null,
        startAt,
        endAt,
        status: 'scheduled',
        isUrgent: false,
        reason: null,
        notes: null,
        createdBy: 'user_assistant_lucia',
        updatedBy: null,
        createdAt: new Date(),
        updatedAt: new Date(),
        cancelledAt: null,
      }),
    ).rejects.toThrow('No puede existir una cita fuera del horario disponible.')
  })

  it('accepts an appointment that ends exactly at the availability window boundary', async () => {
    const useCase = new ScheduleAppointmentUseCase(
      new MockAppointmentRepository([]),
      new MockPatientRepository([...demoPatients]),
      new MockServiceRepository([...demoServices]),
      new MockAvailabilityRepository(
        [{ id: 'av_tue', organizationId: demoOrganization.id, weekday: 2, startTime: '09:00', endTime: '17:00', isActive: true }],
        [],
      ),
      { isActiveMember: async () => true },
    )

    const startAt = new Date()
    startAt.setFullYear(2025, 5, 10) // Tuesday
    startAt.setHours(16, 30, 0, 0)
    const endAt = new Date(startAt)
    endAt.setMinutes(endAt.getMinutes() + 30) // ends at exactly 17:00

    const appointment = await useCase.execute({
      id: 'appointment_boundary_ok',
      organizationId: demoOrganization.id,
      patientId: 'patient_1',
      serviceId: 'service_1',
      professionalId: null,
      startAt,
      endAt,
      status: 'scheduled',
      isUrgent: false,
      reason: null,
      notes: null,
      createdBy: 'user_assistant_lucia',
      updatedBy: null,
      createdAt: new Date(),
      updatedAt: new Date(),
      cancelledAt: null,
    })

    expect(appointment.id).toBe('appointment_boundary_ok')
  })

  it('allows a non-overlapping appointment inside availability', async () => {
    const useCase = buildUseCase()
    const startAt = new Date(demoAppointments[4].endAt)
    startAt.setMinutes(startAt.getMinutes() + 30)
    const endAt = new Date(startAt)
    endAt.setMinutes(endAt.getMinutes() + 30)

    const appointment = await useCase.execute({
      id: 'appointment_test_ok',
      organizationId: demoOrganization.id,
      patientId: 'patient_1',
      serviceId: 'service_1',
      professionalId: 'user_doctor_ana',
      startAt,
      endAt,
      status: 'scheduled',
      isUrgent: false,
      reason: null,
      notes: null,
      createdBy: 'user_assistant_lucia',
      updatedBy: null,
      createdAt: new Date(),
      updatedAt: new Date(),
      cancelledAt: null,
    })

    expect(appointment.id).toBe('appointment_test_ok')
  })

  it('rejects a patient from another organization without saving', async () => {
    const startAt = new Date(demoAppointments[2].startAt)
    const endAt = new Date(startAt.getTime() + 30 * 60000)
    const otherOrganizationPatient = {
      ...demoPatients[0]!,
      id: 'patient_other_org_create',
      organizationId: 'org_other',
    }
    const appointmentRepository = new MockAppointmentRepository([])
    const saveSpy = vi.spyOn(appointmentRepository, 'saveWithLock')
    const useCase = new ScheduleAppointmentUseCase(
      appointmentRepository,
      new MockPatientRepository([otherOrganizationPatient]),
      new MockServiceRepository([...demoServices]),
      new MockAvailabilityRepository([...demoAvailability], [...demoBlockedSlots]),
      { isActiveMember: async () => true },
    )

    const error = await useCase
      .execute({
        id: 'appointment_create_other_patient',
        organizationId: demoOrganization.id,
        patientId: otherOrganizationPatient.id,
        serviceId: 'service_1',
        professionalId: null,
        startAt,
        endAt,
        status: 'scheduled',
        isUrgent: false,
        reason: null,
        notes: null,
        createdBy: 'user_assistant_lucia',
        updatedBy: null,
        createdAt: new Date(),
        updatedAt: new Date(),
        cancelledAt: null,
      })
      .catch((caught: unknown) => caught)

    expect(error).toBeInstanceOf(BusinessRuleError)
    expect((error as Error).message).toBe('No puede existir una cita sin paciente.')
    expect(saveSpy).not.toHaveBeenCalled()
  })

  it('rejects a service from another organization without saving', async () => {
    const startAt = new Date(demoAppointments[2].startAt)
    const endAt = new Date(startAt.getTime() + 30 * 60000)
    const otherOrganizationService = {
      ...demoServices[0]!,
      id: 'service_other_org_create',
      organizationId: 'org_other',
    }
    const appointmentRepository = new MockAppointmentRepository([])
    const saveSpy = vi.spyOn(appointmentRepository, 'saveWithLock')
    const useCase = new ScheduleAppointmentUseCase(
      appointmentRepository,
      new MockPatientRepository([...demoPatients]),
      new MockServiceRepository([otherOrganizationService]),
      new MockAvailabilityRepository([...demoAvailability], [...demoBlockedSlots]),
      { isActiveMember: async () => true },
    )

    const error = await useCase
      .execute({
        id: 'appointment_create_other_service',
        organizationId: demoOrganization.id,
        patientId: 'patient_1',
        serviceId: otherOrganizationService.id,
        professionalId: null,
        startAt,
        endAt,
        status: 'scheduled',
        isUrgent: false,
        reason: null,
        notes: null,
        createdBy: 'user_assistant_lucia',
        updatedBy: null,
        createdAt: new Date(),
        updatedAt: new Date(),
        cancelledAt: null,
      })
      .catch((caught: unknown) => caught)

    expect(error).toBeInstanceOf(BusinessRuleError)
    expect((error as Error).message).toBe('No puede existir una cita sin servicio.')
    expect(saveSpy).not.toHaveBeenCalled()
  })
})

describe('ScheduleAppointmentUseCase professional ownership', () => {
  const build = () => {
    const appointmentRepository = new MockAppointmentRepository([])
    const useCase = new ScheduleAppointmentUseCase(
      appointmentRepository,
      new MockPatientRepository([...demoPatients]),
      new MockServiceRepository([...demoServices]),
      new MockAvailabilityRepository(
        [{ id: 'av_tue', organizationId: demoOrganization.id, weekday: 2, startTime: '09:00', endTime: '17:00', isActive: true }],
        [],
      ),
      { isActiveMember: async (_organizationId, userId) => userId === 'user_member' },
    )
    return { useCase, saveSpy: vi.spyOn(appointmentRepository, 'saveWithLock') }
  }

  const appointment = (professionalId: string | null) => {
    const startAt = new Date()
    startAt.setFullYear(2025, 5, 10)
    startAt.setHours(10, 0, 0, 0)
    return {
      id: 'appointment_professional',
      organizationId: demoOrganization.id,
      patientId: 'patient_1',
      serviceId: 'service_1',
      professionalId,
      startAt,
      endAt: new Date(startAt.getTime() + 30 * 60000),
      status: 'scheduled' as const,
      isUrgent: false,
      reason: null,
      notes: null,
      createdBy: 'user_member',
      updatedBy: null,
      createdAt: new Date(),
      updatedAt: new Date(),
      cancelledAt: null,
    }
  }

  it('rejects a professional who is not a member of the organization', async () => {
    const { useCase, saveSpy } = build()

    await expect(useCase.execute(appointment('user_outsider'))).rejects.toThrow('El profesional no pertenece a la organizacion.')
    expect(saveSpy).not.toHaveBeenCalled()
  })

  it('accepts a member of the organization', async () => {
    const { useCase } = build()

    await expect(useCase.execute(appointment('user_member'))).resolves.toMatchObject({ professionalId: 'user_member' })
  })

  it('accepts a former professional that the appointment already had', async () => {
    const { useCase } = build()

    await expect(
      useCase.execute(appointment('user_former'), { previousProfessionalId: 'user_former' }),
    ).resolves.toMatchObject({ professionalId: 'user_former' })
  })
})
