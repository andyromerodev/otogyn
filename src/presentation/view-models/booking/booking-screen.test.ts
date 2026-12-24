import { describe, expect, it, vi } from 'vitest'
import { createBookingScreen } from './booking-screen'
import type { CreatePublicBookingFrontendUseCase } from '../../../application/use-cases/booking/frontend/create-public-booking'
import type { GetPublicServicesFrontendUseCase } from '../../../application/use-cases/booking/frontend/get-public-services'
import type { GetPublicSlotsFrontendUseCase } from '../../../application/use-cases/booking/frontend/get-public-slots'
import type { PublicServiceDto, PublicSlotDto } from '../../../application/dto/public-booking'

const PAST_BOOKING_MESSAGE = 'No se puede reservar una cita en una fecha u hora pasada.'

const SERVICE: PublicServiceDto = {
  id: 'svc_1',
  name: 'Consulta ORL',
  description: null,
  defaultDurationMinutes: 30,
  price: null,
}

const SLOT: PublicSlotDto = {
  startsAt: '2025-06-10T14:00:00.000Z',
  endsAt: '2025-06-10T14:30:00.000Z',
  durationMinutes: 30,
  serviceId: 'svc_1',
}

function makeScreen(createBooking: ReturnType<typeof vi.fn>, availableSlots: PublicSlotDto[] = [SLOT]) {
  const screen = createBookingScreen({
    getPublicServicesUseCase: {
      execute: vi.fn().mockResolvedValue({ items: [], total: 0, page: 1, pageSize: 12, totalPages: 1 }),
    } as unknown as GetPublicServicesFrontendUseCase,
    getPublicSlotsUseCase: {
      execute: vi.fn().mockResolvedValue(availableSlots),
    } as unknown as GetPublicSlotsFrontendUseCase,
    createPublicBookingUseCase: {
      execute: createBooking,
    } as unknown as CreatePublicBookingFrontendUseCase,
  })

  screen.selectedService.value = SERVICE
  screen.selectSlot(SLOT)
  screen.form.name = 'Paciente Prueba'
  screen.form.phone = '999999999'

  return screen
}

describe('createBookingScreen', () => {
  it('shows the server error message when the public booking is rejected', async () => {
    const execute = vi.fn().mockRejectedValue({
      data: {
        statusCode: 400,
        statusMessage: PAST_BOOKING_MESSAGE,
      },
    })
    const screen = makeScreen(execute)

    await screen.submitBooking()

    expect(execute).toHaveBeenCalledTimes(1)
    expect(screen.step.value).toBe(3)
    expect(screen.errorMessage.value).toBe(PAST_BOOKING_MESSAGE)
  })

  it('falls back to a generic message when the error has no server message', async () => {
    const execute = vi.fn().mockRejectedValue(new Error('network'))
    const screen = makeScreen(execute)

    await screen.submitBooking()

    expect(screen.errorMessage.value).toBe('No se pudo registrar la reserva. Intente de nuevo.')
  })

  it('returns to the refreshed slot list when the rejected slot is no longer offered', async () => {
    const execute = vi.fn().mockRejectedValue({ data: { statusMessage: PAST_BOOKING_MESSAGE } })
    const otherSlot = { ...SLOT, startsAt: '2025-06-10T15:00:00.000Z' }
    const screen = makeScreen(execute, [otherSlot])

    await screen.submitBooking()

    expect(screen.step.value).toBe(2)
    expect(screen.selectedSlot.value).toBeNull()
    expect(screen.slots.value).toEqual([otherSlot])
    expect(screen.errorMessage.value).toBe(PAST_BOOKING_MESSAGE)
  })

  it('prefers the full server message, which keeps its accents', async () => {
    const execute = vi.fn().mockRejectedValue({
      data: { statusMessage: 'Categoria', message: 'Categoría' },
    })
    const screen = makeScreen(execute)

    await screen.submitBooking()

    expect(screen.errorMessage.value).toBe('Categoría')
  })
})
