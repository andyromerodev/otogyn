import { inspect } from 'node:util'
import { DrizzleQueryError } from 'drizzle-orm'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { NotFoundError } from '../../src/domain/errors/not-found-error'
import { handleApiError } from './handle-api-error'

type ApiEventLike = { path?: string; method?: string }

const toHttpError = (error: unknown, event?: ApiEventLike) => {
  try {
    handleApiError(error, event)
  } catch (httpError) {
    return httpError
  }
}

type SpyLike = { mock: { calls: readonly (readonly unknown[])[] } }

const describeLogs = (spy: SpyLike) =>
  spy.mock.calls
    .map((args) =>
      args
        .map((arg) => (typeof arg === 'string' ? arg : inspect(arg, { depth: null, getters: true })))
        .join(' '),
    )
    .join('\n')

describe('handleApiError logging', () => {
  let errorSpy: ReturnType<typeof vi.spyOn>

  beforeEach(() => {
    vi.stubGlobal('createError', (input: { statusCode: number; statusMessage: string }) =>
      Object.assign(new Error(input.statusMessage), input))
    errorSpy = vi.spyOn(console, 'error').mockImplementation(() => {})
  })

  afterEach(() => {
    vi.unstubAllGlobals()
    vi.restoreAllMocks()
  })

  it('logs a structured safe entry without patient data, params or tokens for unexpected errors', () => {
    const fakeName = 'Paciente Falsa Prueba'
    const fakePhone = '555-0199-0000'
    const fakeToken = 'fake-token-123456'
    const query = `insert into patients (full_name, phone, token) values ('${fakeName}', '${fakePhone}', '${fakeToken}')`
    const cause = Object.assign(
      new Error(`duplicate key value violates unique constraint: ${fakeName} ${fakePhone} ${fakeToken}`),
      { code: '23505', constraint_name: 'patients_phone_unique' },
    )
    const error = new DrizzleQueryError(query, [fakeName, fakePhone, fakeToken], cause)

    const response = toHttpError(error, { path: '/api/patients', method: 'POST' })
    const logged = describeLogs(errorSpy)

    expect(response).toMatchObject({ statusCode: 500, statusMessage: 'Unexpected server error.' })
    expect(logged).not.toContain(fakeName)
    expect(logged).not.toContain(fakePhone)
    expect(logged).not.toContain(fakeToken)
    expect(logged).not.toContain('insert into patients')
    expect(logged).toContain('DrizzleQueryError')
    expect(logged).toContain('23505')
    expect(logged).toContain('patients_phone_unique')
    expect(logged).toContain('/api/patients')
    expect(logged).toContain('POST')
    expect(logged).toContain('500')
  })

  it('logs unexpected 5xx status errors safely and rethrows them unchanged', () => {
    const fakeToken = 'fake-token-xyz'
    const error = Object.assign(new Error(`upstream rejected ${fakeToken}`), {
      statusCode: 503,
      statusMessage: 'Service unavailable',
    })

    const response = toHttpError(error, { path: '/api/services', method: 'GET' })
    const logged = describeLogs(errorSpy)

    expect(response).toBe(error)
    expect(response).toMatchObject({ statusCode: 503, statusMessage: 'Service unavailable' })
    expect(logged).not.toContain(fakeToken)
    expect(logged).toContain('503')
    expect(logged).toContain('Error')
  })

  it('does not log expected 4xx error messages that may contain patient data', () => {
    const message = 'Paciente Falsa Prueba 555-0199-0000 fake-token-123456 not found'

    const response = toHttpError(new NotFoundError(message), { path: '/api/patients/1', method: 'GET' })
    const logged = describeLogs(errorSpy)

    expect(response).toMatchObject({ statusCode: 404, statusMessage: message })
    expect(logged).not.toContain('Paciente Falsa Prueba')
    expect(logged).not.toContain('555-0199-0000')
    expect(logged).not.toContain('fake-token-123456')
  })
})
