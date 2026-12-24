import { describe, expect, it, vi } from 'vitest'
import { BusinessRuleError } from '../../domain/errors/business-rule-error'
import type { Appointment } from '../../domain/entities/appointment'
import { UpdateAppointmentUseCase } from './update-appointment'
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

const OTHER_ORGANIZATION = 'org_other'

describe('UpdateAppointmentUseCase', () => {
  const buildDependencies = (
    appointments = [...demoAppointments],
    patients = [...demoPatients],
    services = [...demoServices],
  ) => {
    const appointmentRepository = new MockAppointmentRepository(appointments)
    const serviceRepository = new MockServiceRepository(services)
    const scheduleAppointmentUseCase = new ScheduleAppointmentUseCase(
      appointmentRepository,
      new MockPatientRepository(patients),
      serviceRepository,
      new MockAvailabilityRepository([...demoAvailability], [...demoBlockedSlots]),
      { isActiveMember: async () => true },
    )

    return {
      appointmentRepository,
      serviceRepository,
      scheduleAppointmentUseCase,
    }
  }

  const buildInput = (appointment: Appointment, overrides: Record<string, unknown> = {}) => ({
    appointmentId: appointment.id,
    organizationId: appointment.organizationId,
    patientId: appointment.patientId,
    serviceId: appointment.serviceId,
    professionalId: appointment.professionalId,
    startAt: appointment.startAt,
    isUrgent: appointment.isUrgent,
    reason: appointment.reason,
    notes: appointment.notes,
    updatedBy: 'assistant-1',
    actorRole: 'assistant' as const,
    ...overrides,
  })

  it('blocks assistants from editing completed appointments', async () => {
    const completedAppointment = {
      ...demoAppointments[0]!,
      id: 'appointment_completed_1',
      status: 'completed' as const,
    }
    const dependencies = buildDependencies([completedAppointment])
    const useCase = new UpdateAppointmentUseCase(
      dependencies.appointmentRepository,
      dependencies.serviceRepository,
      dependencies.scheduleAppointmentUseCase,
    )

    await expect(
      useCase.execute(buildInput(completedAppointment)),
    ).rejects.toThrow('Solo admin_doctor puede editar una cita completada.')
  })

  it('rejects an appointment from another organization without saving', async () => {
    const appointment = {
      ...demoAppointments[2]!,
      id: 'appointment_other_org',
      organizationId: OTHER_ORGANIZATION,
    }
    const dependencies = buildDependencies([appointment])
    const saveSpy = vi.spyOn(dependencies.appointmentRepository, 'saveWithLock')
    const useCase = new UpdateAppointmentUseCase(
      dependencies.appointmentRepository,
      dependencies.serviceRepository,
      dependencies.scheduleAppointmentUseCase,
    )

    const error = await useCase
      .execute(buildInput(appointment, { organizationId: demoOrganization.id }))
      .catch((caught: unknown) => caught)

    expect(error).toBeInstanceOf(BusinessRuleError)
    expect((error as Error).message).toBe('Cita no encontrada.')
    expect(saveSpy).not.toHaveBeenCalled()
  })

  it('rejects a patient from another organization on update without saving', async () => {
    const appointment = { ...demoAppointments[2]!, id: 'appointment_other_patient' }
    const otherOrganizationPatient = {
      ...demoPatients[0]!,
      id: 'patient_other_org',
      organizationId: OTHER_ORGANIZATION,
    }
    const dependencies = buildDependencies(
      [appointment],
      [...demoPatients, otherOrganizationPatient],
    )
    const saveSpy = vi.spyOn(dependencies.appointmentRepository, 'saveWithLock')
    const useCase = new UpdateAppointmentUseCase(
      dependencies.appointmentRepository,
      dependencies.serviceRepository,
      dependencies.scheduleAppointmentUseCase,
    )

    const error = await useCase
      .execute(buildInput(appointment, { patientId: otherOrganizationPatient.id }))
      .catch((caught: unknown) => caught)

    expect(error).toBeInstanceOf(BusinessRuleError)
    expect((error as Error).message).toBe('No puede existir una cita sin paciente.')
    expect(saveSpy).not.toHaveBeenCalled()
  })

  it('rejects a service from another organization on update without saving', async () => {
    const appointment = { ...demoAppointments[2]!, id: 'appointment_other_service' }
    const otherOrganizationService = {
      ...demoServices[0]!,
      id: 'service_other_org',
      organizationId: OTHER_ORGANIZATION,
    }
    const dependencies = buildDependencies(
      [appointment],
      [...demoPatients],
      [...demoServices, otherOrganizationService],
    )
    const saveSpy = vi.spyOn(dependencies.appointmentRepository, 'saveWithLock')
    const useCase = new UpdateAppointmentUseCase(
      dependencies.appointmentRepository,
      dependencies.serviceRepository,
      dependencies.scheduleAppointmentUseCase,
    )

    const error = await useCase
      .execute(buildInput(appointment, { serviceId: otherOrganizationService.id }))
      .catch((caught: unknown) => caught)

    expect(error).toBeInstanceOf(BusinessRuleError)
    expect((error as Error).message).toBe('No puede existir una cita sin servicio.')
    expect(saveSpy).not.toHaveBeenCalled()
  })

  it.each([
    ['keeps the current professional when the request omits it', undefined, 'user_doctor_ana'],
    ['clears the professional when the request sends null', null, null],
  ])('%s', async (_name, professionalId, expected) => {
    const appointment = { ...demoAppointments[2]!, id: 'appointment_professional', professionalId: 'user_doctor_ana' }
    const dependencies = buildDependencies([appointment])
    const useCase = new UpdateAppointmentUseCase(
      dependencies.appointmentRepository,
      dependencies.serviceRepository,
      dependencies.scheduleAppointmentUseCase,
    )

    const updated = await useCase.execute(buildInput(appointment, { professionalId }))

    expect(updated.professionalId).toBe(expected)
  })
})
