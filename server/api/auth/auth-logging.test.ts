import { inspect } from 'node:util'
import { betterAuth, type BetterAuthOptions } from 'better-auth'
import { memoryAdapter } from 'better-auth/adapters/memory'
import { DrizzleQueryError } from 'drizzle-orm'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { createBetterAuthOptions } from '../../../src/infrastructure/auth/better-auth'

const TEST_BASE_URL = 'http://localhost:3000'
const TEST_SECRET = 'test-secret-value-long-enough-for-better-auth-1234567890'
const FAKE_EMAIL = 'fake-paciente@example.test'
const FAKE_TOKEN = 'fake-session-token-123456'

interface AuthLike {
  handler: (request: Request) => Promise<Response>
}

let currentAuth: AuthLike | null = null

vi.mock('h3', () => ({
  toWebRequest: vi.fn(),
}))

vi.mock('~~/src/application/utils/auth/browser-auth-headers', async () => {
  const actual = await vi.importActual<
    typeof import('../../../src/application/utils/auth/browser-auth-headers')
  >('../../../src/application/utils/auth/browser-auth-headers')
  return actual
})

vi.mock('~~/src/infrastructure/auth/better-auth', () => ({
  getBetterAuth: () => currentAuth,
}))

vi.mock('~~/src/infrastructure/logging/safe-error-log', async () => {
  const actual = await vi.importActual<
    typeof import('../../../src/infrastructure/logging/safe-error-log')
  >('../../../src/infrastructure/logging/safe-error-log')
  return actual
})

const createMemoryDatabase = () => ({
  user: [] as Record<string, unknown>[],
  session: [] as Record<string, unknown>[],
  account: [] as Record<string, unknown>[],
  verification: [] as Record<string, unknown>[],
  rateLimit: [] as Record<string, unknown>[],
})

const createTestAuth = (
  database: BetterAuthOptions['database'],
  overrides: Partial<BetterAuthOptions> = {},
) => {
  const options = createBetterAuthOptions(database)
  return betterAuth({
    ...options,
    secret: TEST_SECRET,
    baseURL: TEST_BASE_URL,
    trustedOrigins: [TEST_BASE_URL],
    databaseHooks: undefined,
    ...overrides,
  })
}

const createWorkingAuth = (overrides: Partial<BetterAuthOptions> = {}) =>
  createTestAuth(memoryAdapter(createMemoryDatabase()), {
    rateLimit: { enabled: false },
    ...overrides,
  })

const createSensitiveFailure = () => {
  const cause = Object.assign(
    new Error(`database failed for ${FAKE_EMAIL} with token ${FAKE_TOKEN}`),
    { code: '23505', constraint_name: 'sessions_token_unique' },
  )
  return new DrizzleQueryError(
    `select * from "user" where email = '${FAKE_EMAIL}' and token = '${FAKE_TOKEN}'`,
    [FAKE_EMAIL, FAKE_TOKEN],
    cause,
  )
}

const createFailingDatabase = (): BetterAuthOptions['database'] => {
  const memory = memoryAdapter(createMemoryDatabase())
  return ((options: BetterAuthOptions) => {
    const adapter = memory(options)
    return {
      ...adapter,
      findOne: async (input: { model: string }) => {
        if (input.model === 'user') throw createSensitiveFailure()
        return adapter.findOne(input as never)
      },
    }
  }) as BetterAuthOptions['database']
}

const captureConsole = () => {
  const calls: string[] = []
  const spies = [
    vi.spyOn(console, 'error'),
    vi.spyOn(console, 'warn'),
    vi.spyOn(console, 'log'),
    vi.spyOn(console, 'info'),
    vi.spyOn(console, 'debug'),
  ]

  for (const spy of spies) {
    spy.mockImplementation((...args: unknown[]) => {
      calls.push(
        args
          .map((arg) =>
            typeof arg === 'string'
              ? arg
              : inspect(arg, { depth: null, getters: true }),
          )
          .join(' '),
      )
    })
  }

  return {
    text: () => calls.join('\n'),
    restore: () => spies.forEach((spy) => spy.mockRestore()),
  }
}

const signUp = async (auth: AuthLike, email: string, password: string) => {
  const response = await auth.handler(
    new Request(`${TEST_BASE_URL}/api/auth/sign-up/email`, {
      method: 'POST',
      headers: { 'content-type': 'application/json', origin: TEST_BASE_URL },
      body: JSON.stringify({ name: 'Paciente Falsa', email, password }),
    }),
  )
  expect(response.status).toBe(200)
}

const callRoute = async (
  auth: AuthLike,
  pathWithQuery: string,
  init: RequestInit = {},
) => {
  currentAuth = auth
  const { toWebRequest } = await import('h3')
  vi.mocked(toWebRequest).mockReturnValue(
    new Request(`${TEST_BASE_URL}${pathWithQuery}`, init) as never,
  )
  const route = await import('./[...all]')
  const handler = route.default as unknown as (event: {
    path: string
    method: string
  }) => Promise<Response>
  return await handler({
    path: pathWithQuery,
    method: (init.method ?? 'GET').toUpperCase(),
  })
}

beforeEach(() => {
  currentAuth = null
  vi.stubGlobal('defineEventHandler', <T>(handler: T) => handler)
  vi.stubGlobal(
    'createError',
    (input: { statusCode?: number; statusMessage?: string; message?: string }) =>
      Object.assign(new Error(input.statusMessage ?? input.message ?? ''), input),
  )
})

afterEach(() => {
  currentAuth = null
  vi.unstubAllGlobals()
  vi.restoreAllMocks()
})

describe('auth handler and route error logging', () => {
  it('never prints the invented email or token when the real auth handler hits a failing adapter', async () => {
    const auth = createTestAuth(createFailingDatabase(), { rateLimit: { enabled: false } })
    const capture = captureConsole()

    try {
      const request = new Request(`${TEST_BASE_URL}/api/auth/sign-in/email`, {
        method: 'POST',
        headers: { 'content-type': 'application/json', origin: TEST_BASE_URL },
        body: JSON.stringify({ email: FAKE_EMAIL, password: 'FakePassword123!' }),
      })

      const outcome = await auth.handler(request).then(
        (response) => ({ response }),
        (error: unknown) => ({ error }),
      )

      expect(outcome).toHaveProperty('error')
      const logged = capture.text()
      expect(logged).not.toContain(FAKE_EMAIL)
      expect(logged).not.toContain(FAKE_TOKEN)
      expect(logged).not.toContain('params:')
    } finally {
      capture.restore()
    }
  })

  it('returns a safe 500 and logs safely through the auth route when the adapter fails', async () => {
    const auth = createTestAuth(createFailingDatabase(), { rateLimit: { enabled: false } })
    const capture = captureConsole()

    try {
      const path = `/api/auth/sign-in/email?token=${FAKE_TOKEN}`
      const init: RequestInit = {
        method: 'POST',
        headers: { 'content-type': 'application/json', origin: TEST_BASE_URL },
        body: JSON.stringify({ email: FAKE_EMAIL, password: 'FakePassword123!' }),
      }

      const outcome = await callRoute(auth, path, init).then(
        (response) => ({ response }),
        (error: unknown) => ({ error }),
      )

      expect(outcome).toHaveProperty('error')
      expect(outcome).toMatchObject({
        error: { statusCode: 500, statusMessage: 'Server Error' },
      })

      const logged = capture.text()
      expect(logged).not.toContain(FAKE_EMAIL)
      expect(logged).not.toContain(FAKE_TOKEN)
      expect(logged).not.toContain('params:')
      expect(logged).toContain('DrizzleQueryError')
      expect(logged).toContain('23505')
      expect(logged).toContain('sessions_token_unique')
      expect(logged).toContain('/api/auth/sign-in/email')
      expect(logged).not.toContain('?token=')
    } finally {
      capture.restore()
    }
  })

  it('keeps wrong password at 401 with the same body through the handler and route', async () => {
    const auth = createWorkingAuth()
    await signUp(auth, FAKE_EMAIL, 'CorrectPassword123!')

    const path = '/api/auth/sign-in/email'
    const init: RequestInit = {
      method: 'POST',
      headers: { 'content-type': 'application/json', origin: TEST_BASE_URL },
      body: JSON.stringify({ email: FAKE_EMAIL, password: 'WrongPassword123!' }),
    }

    const handlerResponse = await auth.handler(new Request(`${TEST_BASE_URL}${path}`, init))
    expect(handlerResponse.status).toBe(401)
    const handlerBody = await handlerResponse.json()
    expect(handlerBody).toEqual({
      code: 'INVALID_EMAIL_OR_PASSWORD',
      message: 'Invalid email or password',
    })

    const routeResponse = await callRoute(auth, path, init)
    expect(routeResponse.status).toBe(401)
    await expect(routeResponse.json()).resolves.toEqual(handlerBody)
  })

  it('keeps validation errors at 400 with the same body through the handler and route', async () => {
    const auth = createWorkingAuth()
    const path = '/api/auth/sign-in/email'
    const init: RequestInit = {
      method: 'POST',
      headers: { 'content-type': 'application/json', origin: TEST_BASE_URL },
      body: JSON.stringify({ email: 'not-an-email', password: 'FakePassword123!' }),
    }

    const handlerResponse = await auth.handler(new Request(`${TEST_BASE_URL}${path}`, init))
    expect(handlerResponse.status).toBe(400)
    const handlerBody = await handlerResponse.json()
    expect(handlerBody).toEqual({ code: 'INVALID_EMAIL', message: 'Invalid email' })

    const routeResponse = await callRoute(auth, path, init)
    expect(routeResponse.status).toBe(400)
    await expect(routeResponse.json()).resolves.toEqual(handlerBody)
  })

  it('keeps schema validation errors at 400 with the same body through the handler and route', async () => {
    const auth = createWorkingAuth()
    const path = '/api/auth/sign-in/email'
    const init: RequestInit = {
      method: 'POST',
      headers: { 'content-type': 'application/json', origin: TEST_BASE_URL },
      body: JSON.stringify({ email: 'valid@example.test' }),
    }

    const handlerResponse = await auth.handler(new Request(`${TEST_BASE_URL}${path}`, init))
    expect(handlerResponse.status).toBe(400)
    const handlerBody = await handlerResponse.json()
    expect(handlerBody).toMatchObject({ code: 'VALIDATION_ERROR' })

    const routeResponse = await callRoute(auth, path, init)
    expect(routeResponse.status).toBe(400)
    await expect(routeResponse.json()).resolves.toEqual(handlerBody)
  })

  it('keeps redirects unchanged through the handler and route', async () => {
    const auth = createWorkingAuth()
    const callbackURL = `${TEST_BASE_URL}/login`
    const path = `/api/auth/verify-email?token=invalid-token&callbackURL=${encodeURIComponent(callbackURL)}`

    const handlerResponse = await auth.handler(new Request(`${TEST_BASE_URL}${path}`))
    expect(handlerResponse.status).toBe(302)
    expect(handlerResponse.headers.get('location')).toBe(`${callbackURL}?error=INVALID_TOKEN`)

    const routeResponse = await callRoute(auth, path)
    expect(routeResponse.status).toBe(302)
    expect(routeResponse.headers.get('location')).toBe(`${callbackURL}?error=INVALID_TOKEN`)
  })

  it('keeps rate limit responses at 429 with the same body through the handler and route', async () => {
    const auth = createWorkingAuth({
      rateLimit: {
        enabled: true,
        window: 60,
        max: 100,
        customRules: {
          '/sign-in/email': { window: 60, max: 1 },
        },
      },
    })
    const path = '/api/auth/sign-in/email'
    const headers = {
      'content-type': 'application/json',
      origin: TEST_BASE_URL,
      'x-forwarded-for': '203.0.113.77',
    }
    const body = JSON.stringify({ email: 'not-an-email', password: 'FakePassword123!' })

    const first = await auth.handler(
      new Request(`${TEST_BASE_URL}${path}`, { method: 'POST', headers, body }),
    )
    expect(first.status).toBe(400)

    const handlerResponse = await auth.handler(
      new Request(`${TEST_BASE_URL}${path}`, { method: 'POST', headers, body }),
    )
    expect(handlerResponse.status).toBe(429)
    const handlerBody = await handlerResponse.json()
    expect(handlerBody).toEqual({ message: 'Too many requests. Please try again later.' })

    const routeResponse = await callRoute(auth, path, { method: 'POST', headers, body })
    expect(routeResponse.status).toBe(429)
    await expect(routeResponse.json()).resolves.toEqual(handlerBody)
  })
})
