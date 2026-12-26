import { describe, expect, it } from 'vitest'
import { resolveServerErrorMessage } from './server-error-message'

// What $fetch throws over HTTP/2: the status line carries no text.
const overHttp2 = (data: Record<string, unknown>, statusCode = 400) => ({ statusCode, statusMessage: '', data })

describe('resolveServerErrorMessage', () => {
  it('reads the message of the response body, with its accents', () => {
    const error = overHttp2({ statusMessage: 'Cita no disponible.', message: 'Cita no está disponible.' })

    expect(resolveServerErrorMessage(error, 'fallback')).toBe('Cita no está disponible.')
  })

  it('skips the generic "Server Error" body message', () => {
    const error = overHttp2({ statusMessage: 'No autorizado.', message: 'Server Error' }, 403)

    expect(resolveServerErrorMessage(error, 'fallback')).toBe('No autorizado.')
  })

  it('uses the status text when there is no body', () => {
    expect(resolveServerErrorMessage({ statusMessage: 'Not Found' }, 'fallback')).toBe('Not Found')
  })

  it('falls back instead of showing an empty message', () => {
    expect(resolveServerErrorMessage({ statusMessage: '' }, 'fallback')).toBe('fallback')
    expect(resolveServerErrorMessage(new Error('boom'), 'fallback')).toBe('fallback')
    expect(resolveServerErrorMessage(null, 'fallback')).toBe('fallback')
  })
})
