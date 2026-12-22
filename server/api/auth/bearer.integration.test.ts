import { request as httpRequest, type IncomingHttpHeaders } from 'node:http'
import { fileURLToPath } from 'node:url'
import postgres from 'postgres'
import { afterAll, beforeAll, describe, expect, it } from 'vitest'
import { setup } from '@nuxt/test-utils/e2e'

const TEST_PORT = 3016
const TEST_BASE_URL = `http://localhost:${TEST_PORT}`
const TEST_EMAIL = `test-bearer-${crypto.randomUUID()}@otogyn.test`
const TEST_PASSWORD = 'TestPassword123!'

await setup({
  rootDir: fileURLToPath(new URL('../../../', import.meta.url)),
  dev: true,
  server: true,
  port: TEST_PORT,
  setupTimeout: 120_000,
  env: {
    NODE_ENV: 'test',
    DATABASE_URL: process.env.TEST_DATABASE_URL,
    AUTH_SECRET: process.env.AUTH_SECRET,
    AUTH_URL: TEST_BASE_URL,
  },
})

interface RawRequestOptions {
  method?: string
  headers?: Record<string, string>
  body?: string
}

interface RawRequestResponse {
  status: number
  headers: IncomingHttpHeaders
  body: string
}

// fetch de Node agrega sec-fetch-mode: cors, que dispara la regla de navegador.
// Las pruebas de app nativa usan http.request para enviar solo las cabeceras indicadas.
const rawRequest = (path: string, options: RawRequestOptions = {}): Promise<RawRequestResponse> =>
  new Promise((resolve, reject) => {
    const headers = { ...options.headers }
    if (
      options.body !== undefined
      && !Object.keys(headers).some((name) => name.toLowerCase() === 'content-length')
    ) {
      headers['content-length'] = String(Buffer.byteLength(options.body))
    }

    const request = httpRequest(
      new URL(path, TEST_BASE_URL),
      {
        method: options.method ?? 'GET',
        headers,
        agent: false,
      },
      (response) => {
        const chunks: string[] = []
        response.setEncoding('utf8')
        response.on('data', (chunk: string) => chunks.push(chunk))
        response.on('end', () => {
          resolve({
            status: response.statusCode ?? 0,
            headers: response.headers,
            body: chunks.join(''),
          })
        })
      },
    )

    request.on('error', reject)
    if (options.body !== undefined) {
      request.write(options.body)
    }
    request.end()
  })

const getHeader = (headers: IncomingHttpHeaders, name: string): string | undefined => {
  const value = headers[name.toLowerCase()]
  return Array.isArray(value) ? value[0] : value
}

const extractSessionCookie = (headers: IncomingHttpHeaders): string => {
  const setCookie = headers['set-cookie']
  if (!setCookie) throw new Error('El endpoint de auth no devolvio set-cookie.')

  const cookies = Array.isArray(setCookie) ? setCookie : [setCookie]
  return cookies.map((part) => part.split(';')[0]?.trim()).join('; ')
}

const expectNoExposedBearerToken = (headers: IncomingHttpHeaders) => {
  expect(getHeader(headers, 'set-auth-token')).toBeUndefined()
  expect((getHeader(headers, 'access-control-expose-headers') ?? '').toLowerCase()).not.toContain(
    'set-auth-token',
  )
}

describe('bearer token (integration, HTTP real)', () => {
  let signInHeaders: IncomingHttpHeaders
  let sessionCookie = ''
  let token = ''
  let tamperedToken = ''
  let unsignedToken = ''
  let organizationExistedBeforeTest: boolean | null = null

  beforeAll(async () => {
    const sql = postgres(process.env.TEST_DATABASE_URL!, { prepare: false })
    const existingOrganizations = await sql`SELECT 1 FROM organizations WHERE slug = 'otogyn' LIMIT 1`
    organizationExistedBeforeTest = existingOrganizations.length > 0
    await sql.end()

    const signUpResponse = await rawRequest('/api/auth/sign-up/email', {
      method: 'POST',
      headers: { 'content-type': 'application/json' },
      body: JSON.stringify({ name: 'Test Bearer', email: TEST_EMAIL, password: TEST_PASSWORD }),
    })

    if (signUpResponse.status !== 200) {
      throw new Error(`No se pudo crear el usuario de prueba (status ${signUpResponse.status}).`)
    }

    const signInResponse = await rawRequest('/api/auth/sign-in/email', {
      method: 'POST',
      headers: { 'content-type': 'application/json' },
      body: JSON.stringify({ email: TEST_EMAIL, password: TEST_PASSWORD }),
    })

    if (signInResponse.status !== 200) {
      throw new Error(`No se pudo iniciar sesion para el test (status ${signInResponse.status}).`)
    }

    signInHeaders = signInResponse.headers
    sessionCookie = extractSessionCookie(signInResponse.headers)
    token = getHeader(signInResponse.headers, 'set-auth-token') ?? ''
    unsignedToken = token.split('.')[0] ?? ''
    const signatureStart = token.indexOf('.') + 1
    tamperedToken = token && signatureStart > 0 && signatureStart < token.length
      ? `${token.slice(0, signatureStart)}${token[signatureStart] === 'a' ? 'b' : 'a'}${token.slice(signatureStart + 1)}`
      : 'tampered.token'
  })

  afterAll(async () => {
    const sql = postgres(process.env.TEST_DATABASE_URL!, { prepare: false })
    await sql`DELETE FROM organization_members WHERE user_id IN (SELECT id FROM users WHERE email = ${TEST_EMAIL})`
    await sql`DELETE FROM profiles WHERE user_id IN (SELECT id FROM users WHERE email = ${TEST_EMAIL})`
    await sql`DELETE FROM accounts WHERE user_id IN (SELECT id FROM users WHERE email = ${TEST_EMAIL})`
    await sql`DELETE FROM sessions WHERE user_id IN (SELECT id FROM users WHERE email = ${TEST_EMAIL})`
    await sql`DELETE FROM users WHERE email = ${TEST_EMAIL}`
    if (organizationExistedBeforeTest === false) {
      // Organizacion por defecto que better-auth bootstrapea en el primer signup.
      await sql`DELETE FROM organizations WHERE slug = 'otogyn'`
    }
    await sql.end()
  })

  it('entrega un token firmado al iniciar sesion sin cabeceras de navegador', () => {
    expect(getHeader(signInHeaders, 'set-auth-token')).toContain('.')
  })

  it('no expone el token al iniciar sesion con Origin', async () => {
    const response = await rawRequest('/api/auth/sign-in/email', {
      method: 'POST',
      headers: {
        'content-type': 'application/json',
        origin: TEST_BASE_URL,
      },
      body: JSON.stringify({ email: TEST_EMAIL, password: TEST_PASSWORD }),
    })

    expect(response.status).toBe(200)
    expectNoExposedBearerToken(response.headers)
  })

  it('acepta el token sin cookies', async () => {
    const response = await rawRequest('/api/auth/session-context', {
      headers: { authorization: `Bearer ${token}` },
    })

    expect(response.status).toBe(200)
    expect(JSON.parse(response.body)).toMatchObject({ email: TEST_EMAIL })
  })

  it('rechaza un token manipulado', async () => {
    const response = await rawRequest('/api/auth/session-context', {
      headers: { authorization: `Bearer ${tamperedToken}` },
    })
    expect(response.status).toBe(401)
  })

  it('rechaza un token sin firma', async () => {
    const response = await rawRequest('/api/auth/session-context', {
      headers: { authorization: `Bearer ${unsignedToken}` },
    })
    expect(response.status).toBe(401)
  })

  it('no expone el token al refrescar una sesion con cookie', async () => {
    const sql = postgres(process.env.TEST_DATABASE_URL!, { prepare: false })
    await sql`
      UPDATE sessions
      SET expires_at = now() + interval '1 hour'
      WHERE user_id IN (SELECT id FROM users WHERE email = ${TEST_EMAIL})
    `
    await sql.end()

    const response = await rawRequest('/api/auth/get-session', {
      headers: { cookie: sessionCookie },
    })

    expect(response.status).toBe(200)
    expect(response.headers['set-cookie']).toBeDefined()
    expectNoExposedBearerToken(response.headers)
  })

  it('invalida el token al cerrar sesion', async () => {
    const signOut = await rawRequest('/api/auth/sign-out', {
      method: 'POST',
      headers: {
        authorization: `Bearer ${token}`,
        'content-type': 'application/json',
      },
      body: '{}',
    })
    expect(signOut.status).toBe(200)

    const afterSignOut = await rawRequest('/api/auth/session-context', {
      headers: { authorization: `Bearer ${token}` },
    })
    expect(afterSignOut.status).toBe(401)
  })
})
