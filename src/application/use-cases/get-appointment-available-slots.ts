import type { AppointmentRepository } from '../../domain/repositories/appointment-repository'
import type { AvailabilityRepository } from '../../domain/repositories/availability-repository'
import type { ServiceRepository } from '../../domain/repositories/service-repository'
import { activeAppointmentStatuses } from '../../domain/value-objects/appointment-status'
import type { PublicSlotDto } from '../dto/public-booking'
import { getAppDayBounds, getAppWeekday } from '../utils/date/local-date'
import { filterOfferableSlots } from '../utils/slots/offerable-slots'
import { computeFreeSlots } from './calendar/free-slots'

function generateSlotsInWindow(
  freeWindow: { startsAt: string; endsAt: string },
  durationMinutes: number,
  serviceId: string,
): PublicSlotDto[] {
  const slots: PublicSlotDto[] = []
  const windowEnd = new Date(freeWindow.endsAt).getTime()
  let cursor = new Date(freeWindow.startsAt).getTime()

  while (cursor + durationMinutes * 60000 <= windowEnd) {
    const slotEnd = cursor + durationMinutes * 60000
    slots.push({
      startsAt: new Date(cursor).toISOString(),
      endsAt: new Date(slotEnd).toISOString(),
      durationMinutes,
      serviceId,
    })
    cursor = slotEnd
  }

  return slots
}

export interface GetAppointmentAvailableSlotsInput {
  organizationId: string
  date: Date
  serviceId: string
  // Al reprogramar una cita existente, se excluye su propio intervalo de las
  // horas ocupadas: si no, su propio horario actual nunca aparece disponible.
  excludeAppointmentId?: string
}

// Version "admin" de GetPublicSlotsUseCase: misma logica de huecos libres,
// pero permite excluir la cita que se esta reprogramando de los intervalos
// ocupados, para que reprogramar no obligue a buscar a ciegas un horario.
export class GetAppointmentAvailableSlotsUseCase {
  constructor(
    private readonly appointmentRepository: AppointmentRepository,
    private readonly availabilityRepository: AvailabilityRepository,
    private readonly serviceRepository: ServiceRepository,
    private readonly now: () => Date = () => new Date(),
  ) {}

  async execute(input: GetAppointmentAvailableSlotsInput): Promise<PublicSlotDto[]> {
    const service = await this.serviceRepository.findById(input.serviceId)
    if (!service || service.organizationId !== input.organizationId || !service.isActive) {
      return []
    }

    const { start: dayStart } = getAppDayBounds(input.date)

    const [appointments, weeklyAvailability, blockedSlots] = await Promise.all([
      this.appointmentRepository.listByDay(input.organizationId, input.date),
      this.availabilityRepository.listWeeklyAvailability(input.organizationId),
      this.availabilityRepository.listBlockedSlots(input.organizationId, input.date),
    ])

    const weekday = getAppWeekday(input.date)
    const activeWindows = weeklyAvailability
      .filter((a) => a.weekday === weekday && a.isActive)
      .map((a) => ({ startTime: a.startTime, endTime: a.endTime }))

    const busyIntervals = [
      ...appointments
        .filter(
          (a) =>
            (activeAppointmentStatuses as string[]).includes(a.status) &&
            a.id !== input.excludeAppointmentId,
        )
        .map((a) => ({ startsAt: a.startAt, endsAt: a.endAt })),
      ...blockedSlots.map((b) => ({ startsAt: b.startsAt, endsAt: b.endsAt })),
    ]

    const freeWindows = computeFreeSlots(dayStart, activeWindows, busyIntervals, service.defaultDurationMinutes)

    const excludedAppointment = input.excludeAppointmentId
      ? appointments.find((appointment) => appointment.id === input.excludeAppointmentId)
      : undefined

    const slots = freeWindows.flatMap((window) =>
      generateSlotsInWindow(window, service.defaultDurationMinutes, service.id),
    )

    return filterOfferableSlots(slots, this.now(), excludedAppointment?.startAt)
  }
}
