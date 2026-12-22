import { describe, expect, it, vi } from 'vitest'
import { BusinessRuleError } from '../../domain/errors/business-rule-error'
import { ChangeAppointmentStatusUseCase } from './change-appointment-status'
import { MockAppointmentRepository } from '../../infrastructure/mock/mock-appointment-repository'
import { demoAppointments, demoOrganization } from '../../infrastructure/mock/demo-data'

describe('ChangeAppointmentStatusUseCase', () => {
  it('rejects changes on cancelled appointments', async () => {
    const cancelledAppointment = {
      ...demoAppointments[0]!,
      id: 'appointment_cancelled_1',
      status: 'cancelled' as const,
      cancelledAt: new Date(),
    }
    const useCase = new ChangeAppointmentStatusUseCase(new MockAppointmentRepository([cancelledAppointment]))

    await expect(
      useCase.execute({
        appointmentId: cancelledAppointment.id,
        organizationId: demoOrganization.id,
        status: 'confirmed',
        updatedBy: 'assistant-1',
        actorRole: 'assistant',
      }),
    ).rejects.toThrow('No se puede cambiar el estado de una cita cancelada.')
  })

  it('blocks assistants from changing completed appointments', async () => {
    const completedAppointment = {
      ...demoAppointments[0]!,
      id: 'appointment_completed_status',
      status: 'completed' as const,
    }
    const useCase = new ChangeAppointmentStatusUseCase(new MockAppointmentRepository([completedAppointment]))

    await expect(
      useCase.execute({
        appointmentId: completedAppointment.id,
        organizationId: demoOrganization.id,
        status: 'confirmed',
        updatedBy: 'assistant-1',
        actorRole: 'assistant',
      }),
    ).rejects.toThrow('Solo admin_doctor puede cambiar el estado de una cita completada.')
  })

  it('rejects an appointment from another organization without saving', async () => {
    const otherOrganizationAppointment = {
      ...demoAppointments[2]!,
      id: 'appointment_other_org_status',
      organizationId: 'org_other',
    }
    const repository = new MockAppointmentRepository([otherOrganizationAppointment])
    const saveSpy = vi.spyOn(repository, 'save')
    const useCase = new ChangeAppointmentStatusUseCase(repository)

    const error = await useCase
      .execute({
        appointmentId: otherOrganizationAppointment.id,
        organizationId: demoOrganization.id,
        status: 'confirmed',
        updatedBy: 'assistant-1',
        actorRole: 'assistant',
      })
      .catch((caught: unknown) => caught)

    expect(error).toBeInstanceOf(BusinessRuleError)
    expect((error as Error).message).toBe('Cita no encontrada.')
    expect(saveSpy).not.toHaveBeenCalled()
    expect((await repository.findById(otherOrganizationAppointment.id))?.status).toBe(
      otherOrganizationAppointment.status,
    )
  })
})
