import { inspect } from 'node:util'
import { DrizzleQueryError } from 'drizzle-orm'
import { describe, expect, it, vi } from 'vitest'
import { buildSafeErrorLog, logSafeError } from './safe-error-log'

const fakeName = 'Paciente Falsa Prueba'
const fakePhone = '555-0199-0000'
const fakeToken = 'fake-token-123456'

describe('safe error logging', () => {
  it('extracts whitelisted metadata while leaving message lines and params out of the entry', () => {
    const cause = Object.assign(new Error(`constraint failed for ${fakeName} ${fakePhone} ${fakeToken}`), {
      code: '23505',
      constraint_name: 'patients_phone_unique',
    })
    const error = new DrizzleQueryError(
      `insert into patients (full_name, phone) values ('${fakeName}', '${fakePhone}')`,
      [fakeName, fakePhone, fakeToken],
      cause,
    )

    const entry = buildSafeErrorLog(error, {
      scope: 'handleApiError',
      event: 'unexpected_error',
      route: `/api/patients?token=${fakeToken}#fragment`,
      method: 'post',
      statusCode: 500,
    })
    const serialized = inspect(entry, { depth: null })

    expect(entry).toMatchObject({
      level: 'error',
      scope: 'handleApiError',
      event: 'unexpected_error',
      route: '/api/patients',
      method: 'POST',
      statusCode: 500,
      errorClass: 'DrizzleQueryError',
      databaseErrorCode: '23505',
      constraintName: 'patients_phone_unique',
    })
    expect(entry.stackFrames.length).toBeGreaterThan(0)
    expect(entry.stackFrames.every((frame) => frame.startsWith('at '))).toBe(true)
    expect(serialized).not.toContain(fakeName)
    expect(serialized).not.toContain(fakePhone)
    expect(serialized).not.toContain(fakeToken)
    expect(serialized).not.toContain('insert into patients')
  })

  it('does not treat message lines that look like stack frames as stack frames', () => {
    const error = new DrizzleQueryError('select 1', [
      `x\n    at fake (${fakeName} ${fakePhone} ${fakeToken})`,
    ])

    const entry = buildSafeErrorLog(error, {
      scope: 'safe-error-log',
      event: 'message-lines',
    })
    const serialized = JSON.stringify(entry)

    expect(entry.stackFrames.length).toBeGreaterThan(0)
    expect(entry.stackFrames.some((frame) => frame.includes(fakeName))).toBe(false)
    expect(serialized).not.toContain(fakeName)
    expect(serialized).not.toContain(fakePhone)
    expect(serialized).not.toContain(fakeToken)
  })

  it('omits values that do not look like safe database identifiers', () => {
    const error = Object.assign(new Error(`secret ${fakeToken}`), {
      code: `23505 ${fakeName}`,
      constraint: `constraint ${fakePhone}`,
    })

    const entry = buildSafeErrorLog(error, {
      scope: 'test',
      event: 'unsafe identifiers',
    })

    expect(entry.databaseErrorCode).toBeUndefined()
    expect(entry.constraintName).toBeUndefined()
    expect(JSON.stringify(entry)).not.toContain(fakeName)
    expect(JSON.stringify(entry)).not.toContain(fakePhone)
    expect(JSON.stringify(entry)).not.toContain(fakeToken)
  })

  it('logs a serialized safe entry without throwing on hostile error objects', () => {
    const errorSpy = vi.spyOn(console, 'error').mockImplementation(() => {})
    const hostile = {
      get message() {
        throw new Error(`message getter ${fakeToken}`)
      },
      get stack() {
        throw new Error(`stack getter ${fakeToken}`)
      },
      get cause() {
        throw new Error(`cause getter ${fakeToken}`)
      },
      code: '23505',
    }

    expect(() =>
      logSafeError(hostile, {
        scope: 'test',
        event: 'hostile',
        route: '/api/test',
        method: 'GET',
      }),
    ).not.toThrow()

    const logged = errorSpy.mock.calls.map((args) => args.join(' ')).join('\n')
    expect(logged).toContain('23505')
    expect(logged).not.toContain(fakeToken)

    errorSpy.mockRestore()
  })
})
