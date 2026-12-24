import type { ErrorLogger } from '../../ports/error-logger'
import { BusinessRuleError } from '../../../domain/errors/business-rule-error'
import type { PatientRepository } from '../../../domain/repositories/patient-repository'
import type { ServiceRepository } from '../../../domain/repositories/service-repository'
import type { PublicBookingInput, PublicBookingResult } from '../../dto/public-booking'
import { isOfferableStart } from '../../utils/slots/offerable-slots'
import type { ScheduleAppointmentUseCase } from '../schedule-appointment'

export class CreatePublicBookingUseCase {
  constructor(
    private readonly patientRepository: PatientRepository,
    private readonly serviceRepository: ServiceRepository,
    private readonly scheduleAppointmentUseCase: ScheduleAppointmentUseCase,
    private readonly errorLogger: ErrorLogger,
    private readonly now: () => Date = () => new Date(),
  ) {}

  async execute(input: {
    organizationId: string
    systemUserId: string
    booking: PublicBookingInput
  }): Promise<PublicBookingResult> {
    const service = await this.serviceRepository.findById(input.booking.serviceId)
    if (!service || service.organizationId !== input.organizationId || !service.isActive) {
      throw new BusinessRuleError('Servicio no disponible.')
    }

    const startAt = new Date(input.booking.startAt)
    if (Number.isNaN(startAt.getTime())) {
      throw new BusinessRuleError('Fecha y hora invalida.')
    }

    const now = this.now()
    if (!isOfferableStart(startAt.getTime(), now.getTime())) {
      throw new BusinessRuleError('No se puede reservar una cita en una fecha u hora pasada.')
    }

    const endAt = new Date(startAt.getTime() + service.defaultDurationMinutes * 60000)

    const patient = await this.patientRepository.create({
      id: crypto.randomUUID(),
      organizationId: input.organizationId,
      fullName: input.booking.patientName.trim(),
      phone: input.booking.patientPhone.trim(),
      email: input.booking.patientEmail ?? null,
      birthDate: null,
      documentId: null,
      administrativeNotes: null,
      isUrgent: false,
      createdAt: now,
      updatedAt: now,
      deletedAt: null,
    })

    let appointment
    try {
      appointment = await this.scheduleAppointmentUseCase.execute({
        id: crypto.randomUUID(),
        organizationId: input.organizationId,
        patientId: patient.id,
        serviceId: service.id,
        agreedPrice: service.price ?? null,
        professionalId: null,
        startAt,
        endAt,
        status: 'scheduled',
        isUrgent: false,
        reason: input.booking.reason ?? null,
        notes: null,
        createdBy: input.systemUserId,
        updatedBy: null,
        createdAt: now,
        updatedAt: now,
        cancelledAt: null,
      })
    } catch (error) {
      // The booking failed, so the patient it just created must not stay behind.
      // A failed cleanup must not hide why the booking was rejected.
      await this.patientRepository.discard(input.organizationId, patient.id).catch((cleanupError: unknown) => {
        this.errorLogger.log(cleanupError, {
          scope: 'createPublicBooking',
          event: 'orphan_patient_cleanup_failed',
        })
      })
      throw error
    }

    return {
      appointmentId: appointment.id,
      date: appointment.startAt.toISOString().slice(0, 10),
      startAt: appointment.startAt.toISOString(),
      endAt: appointment.endAt.toISOString(),
      serviceName: service.name,
      durationMinutes: service.defaultDurationMinutes,
    }
  }
}
