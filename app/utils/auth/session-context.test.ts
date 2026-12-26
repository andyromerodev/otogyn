import { inspect } from 'node:util'
import { describe, expect, it, vi } from 'vitest'
import { logServerSessionCheckFailure, resolveSessionContext } from './session-context'

describe('resolveSessionContext over HTTP/2', () => {
  it('recognizes a deactivated account from the response body', async () => {
    vi.stubGlobal('useRequestFetch', () => () => Promise.reject({
      statusCode: 403,
      statusMessage: '',
      data: { statusMessage: 'User account is deactivated.' },
    }))

    await expect(resolveSessionContext()).resolves.toBe('deactivated')

    vi.unstubAllGlobals()
  })
})

describe('logServerSessionCheckFailure', () => {
  it('logs safe metadata without path query, message, params or tokens', () => {
    const fakeName = 'Paciente Falsa Prueba'
    const fakePhone = '555-0199-0000'
    const fakeToken = 'fake-token-123456'

    class SessionLookupError extends Error {
      code = 'SESSION_LOOKUP_FAILED'
      params = [fakeName, fakePhone, fakeToken]
      override cause = Object.assign(new Error(`failed for ${fakeName} ${fakePhone} ${fakeToken}`), {
        constraint_name: 'session_lookup_key',
      })

      constructor() {
        super(`session failed for ${fakeName} ${fakePhone} ${fakeToken}`)
      }
    }

    const errorSpy = vi.spyOn(console, 'error').mockImplementation(() => {})

    try {
      logServerSessionCheckFailure(
        new SessionLookupError(),
        `/patients?search=${encodeURIComponent(fakeName)}&token=${fakeToken}`,
        500,
      )

      const logged = errorSpy.mock.calls
        .map((args) =>
          args
            .map((arg) =>
              typeof arg === 'string' ? arg : inspect(arg, { depth: null, getters: true }),
            )
            .join(' '),
        )
        .join('\n')

      expect(logged).not.toContain(fakeName)
      expect(logged).not.toContain(encodeURIComponent(fakeName))
      expect(logged).not.toContain(fakePhone)
      expect(logged).not.toContain(fakeToken)
      expect(logged).toContain('SessionLookupError')
      expect(logged).toContain('SESSION_LOOKUP_FAILED')
      expect(logged).toContain('session_lookup_key')
      expect(logged).toContain('/patients')
      expect(logged).toContain('500')
    } finally {
      errorSpy.mockRestore()
    }
  })
})
