import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

vi.mock('h3', () => ({
  toWebRequest: vi.fn(),
}))

vi.mock('~~/src/application/utils/auth/browser-auth-headers', () => ({
  sanitizeAuthResponseHeaders: vi.fn(),
}))

const authHandler = vi.fn()

vi.mock('~~/src/infrastructure/auth/better-auth', () => ({
  getBetterAuth: vi.fn(() => ({ handler: authHandler })),
}))

vi.mock('~~/src/infrastructure/logging/safe-error-log', () => ({
  logSafeError: vi.fn(),
  sanitizeRoute: vi.fn(),
}))

describe('auth route error handling', () => {
  beforeEach(() => {
    vi.stubGlobal('defineEventHandler', <T>(handler: T) => handler)
    vi.stubGlobal('createError', (input: { statusCode: number; statusMessage: string }) =>
      Object.assign(new Error(input.statusMessage), input),
    )
  })

  afterEach(() => {
    vi.unstubAllGlobals()
    vi.restoreAllMocks()
    vi.resetModules()
  })

  it('throws a safe 500 without rethrowing the raw handler error', async () => {
    const { logSafeError } = await import('~~/src/infrastructure/logging/safe-error-log')
    const { toWebRequest } = await import('h3')
    vi.mocked(toWebRequest).mockReturnValue(
      new Request('https://example.test/api/auth/get-session?token=fake-token-123456'),
    )
    const rawError = Object.assign(
      new Error('raw database error with Paciente Falsa Prueba'),
      { params: ['Paciente Falsa Prueba', 'fake-token-123456'] },
    )
    authHandler.mockRejectedValue(rawError)

    const route = await import('./[...all]')
    const handler = route.default as unknown as (event: unknown) => Promise<unknown>
    const event = { path: '/api/auth/get-session?token=fake-token-123456', method: 'GET' }

    const thrown = await handler(event).catch((error: unknown) => error)

    expect(thrown).toMatchObject({ statusCode: 500, statusMessage: 'Server Error' })
    expect(thrown).not.toBe(rawError)
    expect(String((thrown as { message?: unknown }).message)).not.toContain('fake-token-123456')
    expect(logSafeError).toHaveBeenCalledWith(
      rawError,
      expect.objectContaining({
        scope: 'auth',
        event: 'request failed',
        route: event.path,
        method: 'GET',
      }),
    )
  })
})
