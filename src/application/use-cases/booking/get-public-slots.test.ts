import { describe, expect, it } from 'vitest'
import { GetPublicSlotsUseCase } from './get-public-slots'
import { MockAppointmentRepository } from '../../../infrastructure/mock/mock-appointment-repository'
import { MockAvailabilityRepository } from '../../../infrastructure/mock/mock-availability-repository'
import { MockServiceRepository } from '../../../infrastructure/mock/mock-service-repository'
import type { MedicalService } from '../../../domain/entities/medical-service'
import type { Appointment } from '../../../domain/entities/appointment'
import { createAppDateTime, getAppDateParts, getAppTimeInMinutes, parseLocalDate } from '../../utils/date/local-date'

const ORG = 'org_1'
const DEFAULT_NOW = new Date('2025-06-10T12:00:00Z') // 07:00 America/Lima, before the Tuesday window

function makeTuesdayAt(hour: number, minute = 0): Date {
  return createAppDateTime(2025, 6, 10, hour, minute)
}

const TUESDAY = makeTuesdayAt(0)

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

function makeUseCase(
  service: MedicalService,
  appointments: Appointment[] = [],
  now: Date = DEFAULT_NOW,
) {
  return new GetPublicSlotsUseCase(
    new MockAppointmentRepository(appointments),
    new MockAvailabilityRepository(
      [{ id: 'av1', organizationId: ORG, weekday: 2, startTime: '09:00', endTime: '17:00', isActive: true }],
      [],
    ),
    new MockServiceRepository([service]),
    () => now,
  )
}

describe('GetPublicSlotsUseCase', () => {
  it('returns 30-min slots across a 09:00-17:00 window', async () => {
    const useCase = makeUseCase(makeService())
    const slots = await useCase.execute({ organizationId: ORG, date: TUESDAY, serviceId: 'svc_1' })

    expect(slots.length).toBe(16) // 8h * 2 slots/h
    expect(getAppDateParts(new Date(slots[0]!.startsAt)).hour).toBe(9)
    expect(getAppDateParts(new Date(slots[0]!.endsAt)).hour).toBe(9)
    expect(getAppDateParts(new Date(slots[0]!.endsAt)).minute).toBe(30)
    expect(getAppDateParts(new Date(slots[slots.length - 1]!.endsAt)).hour).toBe(17)
    expect(slots.every((s) => s.durationMinutes === 30)).toBe(true)
    // each slot ends exactly where the next begins
    for (let i = 0; i < slots.length - 1; i++) {
      expect(slots[i]!.endsAt).toBe(slots[i + 1]!.startsAt)
    }
  })

  it('returns empty when service is inactive', async () => {
    const useCase = makeUseCase(makeService({ isActive: false }))
    const slots = await useCase.execute({ organizationId: ORG, date: TUESDAY, serviceId: 'svc_1' })
    expect(slots).toHaveLength(0)
  })

  it('returns empty when service belongs to another organization', async () => {
    const useCase = makeUseCase(makeService({ organizationId: 'org_other' }))
    const slots = await useCase.execute({ organizationId: ORG, date: TUESDAY, serviceId: 'svc_1' })
    expect(slots).toHaveLength(0)
  })

  it('returns empty when no availability exists for that weekday', async () => {
    const service = makeService()
    const useCase = new GetPublicSlotsUseCase(
      new MockAppointmentRepository([]),
      new MockAvailabilityRepository([], []),
      new MockServiceRepository([service]),
      () => DEFAULT_NOW,
    )
    const slots = await useCase.execute({ organizationId: ORG, date: TUESDAY, serviceId: 'svc_1' })
    expect(slots).toHaveLength(0)
  })

  it('excludes the time window occupied by an existing appointment', async () => {
    const appt: Appointment = {
      id: 'appt_1',
      organizationId: ORG,
      patientId: 'p1',
      serviceId: 'svc_1',
      professionalId: null,
      startAt: makeTuesdayAt(10),
      endAt: makeTuesdayAt(10, 30),
      status: 'scheduled',
      isUrgent: false,
      reason: null,
      notes: null,
      createdBy: 'user_1',
      updatedBy: null,
      createdAt: new Date(),
      updatedAt: new Date(),
      cancelledAt: null,
    }
    const useCase = makeUseCase(makeService(), [appt])
    const slots = await useCase.execute({ organizationId: ORG, date: TUESDAY, serviceId: 'svc_1' })

    const slotLocalHours = slots.map((s) => {
      const d = new Date(s.startsAt)
      return getAppTimeInMinutes(d)
    })
    // 10:00 slot (600 minutes) should not appear
    expect(slotLocalHours.includes(600)).toBe(false)
    // 09:30 (570) and 10:30 (630) should be present
    expect(slotLocalHours.includes(570)).toBe(true)
    expect(slotLocalHours.includes(630)).toBe(true)
  })

  it('returns no slots when service duration exceeds available window', async () => {
    const service = makeService({ defaultDurationMinutes: 120 })
    const useCase = new GetPublicSlotsUseCase(
      new MockAppointmentRepository([]),
      new MockAvailabilityRepository(
        [{ id: 'av1', organizationId: ORG, weekday: 2, startTime: '09:00', endTime: '10:00', isActive: true }],
        [],
      ),
      new MockServiceRepository([service]),
      () => DEFAULT_NOW,
    )
    const slots = await useCase.execute({ organizationId: ORG, date: TUESDAY, serviceId: 'svc_1' })
    expect(slots).toHaveLength(0)
  })

  it('drops slots whose start is at or before now', async () => {
    const now = new Date('2025-06-10T15:00:00Z') // 10:00 America/Lima
    const useCase = makeUseCase(makeService(), [], now)
    const slots = await useCase.execute({
      organizationId: ORG,
      date: parseLocalDate('2025-06-10'),
      serviceId: 'svc_1',
    })

    expect(slots).toHaveLength(13)
    expect(slots[0]!.startsAt).toBe('2025-06-10T15:30:00.000Z') // 10:30 Lima
    expect(slots.map((s) => s.startsAt)).not.toContain('2025-06-10T15:00:00.000Z') // 10:00 == now
    expect(slots.map((s) => s.startsAt)).not.toContain('2025-06-10T14:30:00.000Z') // 09:30
  })

  it('returns no slots for a past date', async () => {
    const useCase = makeUseCase(makeService(), [], new Date('2025-06-11T15:00:00Z'))
    const slots = await useCase.execute({
      organizationId: ORG,
      date: parseLocalDate('2025-06-10'),
      serviceId: 'svc_1',
    })

    expect(slots).toHaveLength(0)
  })

  it('returns all slots for a future date', async () => {
    const useCase = makeUseCase(makeService(), [], new Date('2025-06-10T12:00:00Z'))
    const slots = await useCase.execute({
      organizationId: ORG,
      date: parseLocalDate('2025-06-17'),
      serviceId: 'svc_1',
    })

    expect(slots).toHaveLength(16)
  })
})
