import { fileURLToPath } from 'node:url'
import postgres from 'postgres'
import { afterAll, beforeAll, describe, expect, it } from 'vitest'
import { $fetch, fetch, setup } from '@nuxt/test-utils/e2e'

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

const extractSessionCookie = (headers: Headers) => {
  const setCookie = headers.get('set-cookie')
  if (!setCookie) throw new Error('El endpoint de auth no devolvio set-cookie.')

  return setCookie.split(',').map((part) => part.split(';')[0]?.trim()).join('; ')
}

describe('bearer token (integration, HTTP real)', () => {
  let signIn: Response
  let token = ''
  let tamperedToken = ''
  let unsignedToken = ''
  let organizationExistedBeforeTest: boolean | null = null

  beforeAll(async () => {
    const sql = postgres(process.env.TEST_DATABASE_URL!, { prepare: false })
    const existingOrganizations = await sql`SELECT 1 FROM organizations WHERE slug = 'otogyn' LIMIT 1`
    organizationExistedBeforeTest = existingOrganizations.length > 0
    await sql.end()

    const signUpResponse = await fetch('/api/auth/sign-up/email', {
      method: 'POST',
      headers: { 'content-type': 'application/json' },
      body: JSON.stringify({ name: 'Test Bearer', email: TEST_EMAIL, password: TEST_PASSWORD }),
    })

    if (signUpResponse.status !== 200) {
      throw new Error(`No se pudo crear el usuario de prueba (status ${signUpResponse.status}).`)
    }

    extractSessionCookie(signUpResponse.headers)

    const signInResponse = await fetch('/api/auth/sign-in/email', {
      method: 'POST',
      headers: { 'content-type': 'application/json' },
      body: JSON.stringify({ email: TEST_EMAIL, password: TEST_PASSWORD }),
    })

    if (signInResponse.status !== 200) {
      throw new Error(`No se pudo iniciar sesion para el test (status ${signInResponse.status}).`)
    }

    signIn = signInResponse
    token = signInResponse.headers.get('set-auth-token') ?? ''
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

  it('entrega un token firmado al iniciar sesion', () => {
    expect(signIn.headers.get('set-auth-token')).toContain('.')
  })

  it('acepta el token sin cookies', async () => {
    const session = await $fetch('/api/auth/session-context', {
      headers: { authorization: `Bearer ${token}` },
    })
    expect(session).toMatchObject({ email: TEST_EMAIL })
  })

  it('rechaza un token manipulado', async () => {
    const response = await fetch('/api/auth/session-context', {
      headers: { authorization: `Bearer ${tamperedToken}` },
    })
    expect(response.status).toBe(401)
  })

  it('rechaza un token sin firma', async () => {
    const response = await fetch('/api/auth/session-context', {
      headers: { authorization: `Bearer ${unsignedToken}` },
    })
    expect(response.status).toBe(401)
  })

  it('invalida el token al cerrar sesion', async () => {
    const signOut = await fetch('/api/auth/sign-out', {
      method: 'POST',
      headers: {
        authorization: `Bearer ${token}`,
        'content-type': 'application/json',
      },
      body: '{}',
    })
    expect(signOut.status).toBe(200)

    const afterSignOut = await fetch('/api/auth/session-context', {
      headers: { authorization: `Bearer ${token}` },
    })
    expect(afterSignOut.status).toBe(401)
  })
})
