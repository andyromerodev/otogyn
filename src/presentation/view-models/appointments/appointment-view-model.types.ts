import { setAppTime, toAppDatetimeLocalValue } from '../../../application/utils/date/local-date'
import type { AppointmentStatus } from '../../../domain/value-objects/appointment-status'
import { resolveServerErrorMessage } from '../../../application/utils/errors/server-error-message'

// Equivale a la interfaz genérica de UseCase en Android (ej. AppointmentUseCase<TInput, TResult>)
export interface AppointmentViewModelPort<TInput, TResult> {
  execute(input: TInput): Promise<TResult>
}

export interface AppointmentFormState {
  patientId: string
  serviceId: string
  agreedPrice: string | number
  startAt: string
  isUrgent: boolean
  reason: string
  notes: string
}

export const toDatetimeLocalValue = (date: Date) => {
  return toAppDatetimeLocalValue(date)
}

export const defaultStartAt = () => {
  return toDatetimeLocalValue(setAppTime(new Date(), 9))
}

export const fromIsoToDatetimeLocalValue = (value: string) => {
  const date = new Date(value)
  return toDatetimeLocalValue(date)
}

export const createInitialAppointmentForm = (): AppointmentFormState => ({
  patientId: '',
  serviceId: '',
  agreedPrice: '',
  startAt: defaultStartAt(),
  isUrgent: false,
  reason: '',
  notes: '',
})

export const appointmentStatusesForUi: Array<{
  value: Exclude<AppointmentStatus, 'cancelled'>
  label: string
}> = [
  { value: 'scheduled', label: 'Programada' },
  { value: 'confirmed', label: 'Confirmada' },
  { value: 'checked_in', label: 'En sala' },
  { value: 'in_progress', label: 'En consulta' },
  { value: 'completed', label: 'Completada' },
  { value: 'no_show', label: 'No asistió' },
]

export interface NormalizedApiError {
  message: string
  // 'validation': error de negocio o de datos (4xx), accionable por el usuario.
  // 'server': error tecnico/inesperado (5xx o sin respuesta), sugiere reintentar.
  kind: 'validation' | 'server'
}

const extractStatusCode = (error: unknown): number | undefined => {
  if (error && typeof error === 'object' && 'statusCode' in error && typeof error.statusCode === 'number') {
    return error.statusCode
  }
  return undefined
}

export const normalizeApiError = (error: unknown, fallback: string): NormalizedApiError => {
  const statusCode = extractStatusCode(error)

  return {
    message: resolveServerErrorMessage(error, fallback),
    kind: statusCode !== undefined && statusCode < 500 ? 'validation' : 'server',
  }
}
