import { BusinessRuleError } from '../../domain/errors/business-rule-error'
import type { BlockedTimeSlot } from '../../domain/entities/blocked-time-slot'
import type { DoctorAvailability } from '../../domain/entities/doctor-availability'
import type {
  AvailabilityRepository,
  CreateBlockedSlotInput,
  SaveAvailabilityInput,
  UpdateAvailabilityInput,
} from '../../domain/repositories/availability-repository'

export class MockAvailabilityRepository implements AvailabilityRepository {
  constructor(
    private readonly availabilities: DoctorAvailability[],
    private readonly blockedSlots: BlockedTimeSlot[],
  ) {}

  async listWeeklyAvailability(organizationId: string): Promise<DoctorAvailability[]> {
    return this.availabilities.filter((a) => a.organizationId === organizationId)
  }

  async listBlockedSlots(organizationId: string, day: Date): Promise<BlockedTimeSlot[]> {
    const start = new Date(day)
    start.setHours(0, 0, 0, 0)

    const end = new Date(day)
    end.setHours(23, 59, 59, 999)

    return this.blockedSlots.filter(
      (slot) =>
        slot.organizationId === organizationId &&
        slot.startsAt < end &&
        slot.endsAt > start,
    )
  }

  async listUpcomingBlockedSlots(organizationId: string, limit = 20): Promise<BlockedTimeSlot[]> {
    const now = new Date()

    return this.blockedSlots
      .filter((slot) => slot.organizationId === organizationId && slot.endsAt >= now)
      .sort((left, right) => left.startsAt.getTime() - right.startsAt.getTime())
      .slice(0, limit)
  }

  async saveBulkAvailability(inputs: SaveAvailabilityInput[]): Promise<DoctorAvailability[]> {
    return Promise.all(inputs.map((input) => this.saveAvailability(input)))
  }

  async createBulkBlockedSlots(inputs: CreateBlockedSlotInput[]): Promise<BlockedTimeSlot[]> {
    return Promise.all(inputs.map((input) => this.createBlockedSlot(input)))
  }

  async saveAvailability(input: SaveAvailabilityInput): Promise<DoctorAvailability> {
    const existingIndex = this.availabilities.findIndex(
      (a) => a.organizationId === input.organizationId && a.weekday === input.weekday,
    )

    if (existingIndex >= 0) {
      this.availabilities[existingIndex] = {
        ...this.availabilities[existingIndex]!,
        startTime: input.startTime,
        endTime: input.endTime,
        isActive: input.isActive,
      }

      return this.availabilities[existingIndex]!
    }

    const newAvailability: DoctorAvailability = {
      id: crypto.randomUUID(),
      organizationId: input.organizationId,
      weekday: input.weekday,
      startTime: input.startTime,
      endTime: input.endTime,
      isActive: input.isActive,
    }

    this.availabilities.push(newAvailability)

    return newAvailability
  }

  async updateAvailability(
    id: string,
    organizationId: string,
    input: UpdateAvailabilityInput,
  ): Promise<DoctorAvailability> {
    const index = this.availabilities.findIndex(
      (a) => a.id === id && a.organizationId === organizationId,
    )

    if (index === -1) {
      throw new BusinessRuleError('Horario no encontrado.')
    }

    const existing = this.availabilities[index]!

    this.availabilities[index] = {
      ...existing,
      weekday: input.weekday ?? existing.weekday,
      startTime: input.startTime ?? existing.startTime,
      endTime: input.endTime ?? existing.endTime,
      isActive: input.isActive ?? existing.isActive,
    }

    return this.availabilities[index]!
  }

  async toggleAvailabilityActive(
    id: string,
    organizationId: string,
    isActive: boolean,
  ): Promise<DoctorAvailability> {
    return this.updateAvailability(id, organizationId, { isActive })
  }

  async createBlockedSlot(input: CreateBlockedSlotInput): Promise<BlockedTimeSlot> {
    if (input.startsAt.getTime() >= input.endsAt.getTime()) {
      throw new BusinessRuleError('El inicio del bloqueo debe ser anterior al fin.')
    }

    const slot: BlockedTimeSlot = {
      id: crypto.randomUUID(),
      organizationId: input.organizationId,
      startsAt: input.startsAt,
      endsAt: input.endsAt,
      reason: input.reason ?? null,
    }

    this.blockedSlots.push(slot)

    return slot
  }

  async listBlockedSlotsRange(organizationId: string, start: Date, end: Date): Promise<BlockedTimeSlot[]> {
    return this.blockedSlots.filter(
      (slot) =>
        slot.organizationId === organizationId &&
        slot.startsAt < end &&
        slot.endsAt > start,
    )
  }

  async deleteBlockedSlot(id: string, organizationId: string): Promise<void> {
    const index = this.blockedSlots.findIndex(
      (slot) => slot.id === id && slot.organizationId === organizationId,
    )

    if (index >= 0) {
      this.blockedSlots.splice(index, 1)
    }
  }
}
