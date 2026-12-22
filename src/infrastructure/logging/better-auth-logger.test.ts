import { inspect } from 'node:util'
import { createLogger } from 'better-auth'
import { DrizzleQueryError } from 'drizzle-orm'
import { describe, expect, it, vi } from 'vitest'
import { createSafeBetterAuthLogger } from './better-auth-logger'

const serializeCalls = (calls: readonly (readonly unknown[])[]) =>
  calls
    .map((args) =>
      args
        .map((arg) => (typeof arg === 'string' ? arg : inspect(arg, { depth: null, getters: true })))
        .join(' '),
    )
    .join('\n')

describe('createSafeBetterAuthLogger', () => {
  it('never forwards raw messages, args or error details to console', () => {
    const fakeName = 'Paciente Falsa Prueba'
    const fakePhone = '555-0199-0000'
    const fakeToken = 'fake-token-123456'
    const cause = Object.assign(new Error(`cause ${fakeName} ${fakePhone} ${fakeToken}`), {
      code: '23505',
      constraint_name: 'sessions_token_unique',
    })
    const error = new DrizzleQueryError(
      `select token from sessions where token = '${fakeToken}' and email = '${fakeName}'`,
      [fakeName, fakePhone, fakeToken],
      cause,
    )

    const errorSpy = vi.spyOn(console, 'error').mockImplementation(() => {})
    const warnSpy = vi.spyOn(console, 'warn').mockImplementation(() => {})
    const logSpy = vi.spyOn(console, 'log').mockImplementation(() => {})

    try {
      const logger = createLogger(createSafeBetterAuthLogger())

      logger.error('INTERNAL_SERVER_ERROR', error)
      logger.error(error as unknown as string)
      logger.error(`raw message with ${fakeName} ${fakePhone} ${fakeToken}`, {
        email: fakeName,
        token: fakeToken,
      })

      const logged = [
        serializeCalls(errorSpy.mock.calls),
        serializeCalls(warnSpy.mock.calls),
        serializeCalls(logSpy.mock.calls),
      ].join('\n')

      expect(logged).not.toContain(fakeName)
      expect(logged).not.toContain(fakePhone)
      expect(logged).not.toContain(fakeToken)
      expect(logged).not.toContain('Failed query')
      expect(logged).not.toContain('params:')
      expect(logged).toContain('DrizzleQueryError')
      expect(logged).toContain('23505')
      expect(logged).toContain('sessions_token_unique')
    } finally {
      errorSpy.mockRestore()
      warnSpy.mockRestore()
      logSpy.mockRestore()
    }
  })
})
