import { describe, expect, it, vi } from 'vitest'
import { BusinessRuleError } from '../../domain/errors/business-rule-error'
import { CancelAppointmentUseCase } from './cancel-appointment'
import { MockAppointmentRepository } from '../../infrastructure/mock/mock-appointment-repository'
import { demoAppointments, demoOrganization } from '../../infrastructure/mock/demo-data'

describe('CancelAppointmentUseCase', () => {
  it('blocks assistants from cancelling completed appointments', async () => {
    const completedAppointment = {
      ...demoAppointments[0]!,
      id: 'appointment_completed_cancel',
      status: 'completed' as const,
    }
    const useCase = new CancelAppointmentUseCase(new MockAppointmentRepository([completedAppointment]))

    await expect(
      useCase.execute({
        appointmentId: completedAppointment.id,
        organizationId: demoOrganization.id,
        updatedBy: 'assistant-1',
        actorRole: 'assistant',
      }),
    ).rejects.toThrow('Solo admin_doctor puede cancelar una cita completada.')
  })

  it('marks a regular appointment as cancelled', async () => {
    const scheduledAppointment = {
      ...demoAppointments[0]!,
      id: 'appointment_scheduled_cancel',
      status: 'scheduled' as const,
      cancelledAt: null,
    }
    const useCase = new CancelAppointmentUseCase(new MockAppointmentRepository([scheduledAppointment]))

    const result = await useCase.execute({
      appointmentId: scheduledAppointment.id,
      organizationId: demoOrganization.id,
      updatedBy: 'assistant-1',
      actorRole: 'assistant',
    })

    expect(result.status).toBe('cancelled')
    expect(result.cancelledAt).not.toBeNull()
  })

  it('rejects an appointment from another organization without saving', async () => {
    const otherOrganizationAppointment = {
      ...demoAppointments[2]!,
      id: 'appointment_other_org_cancel',
      organizationId: 'org_other',
    }
    const repository = new MockAppointmentRepository([otherOrganizationAppointment])
    const saveSpy = vi.spyOn(repository, 'save')
    const useCase = new CancelAppointmentUseCase(repository)

    const error = await useCase
      .execute({
        appointmentId: otherOrganizationAppointment.id,
        organizationId: demoOrganization.id,
        updatedBy: 'assistant-1',
        actorRole: 'assistant',
      })
      .catch((caught: unknown) => caught)

    expect(error).toBeInstanceOf(BusinessRuleError)
    expect((error as Error).message).toBe('Cita no encontrada.')
    expect(saveSpy).not.toHaveBeenCalled()
    expect(await repository.findById(otherOrganizationAppointment.id)).toMatchObject({
      status: otherOrganizationAppointment.status,
      cancelledAt: null,
    })
  })
})
