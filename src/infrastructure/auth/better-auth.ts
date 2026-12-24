import { drizzleAdapter } from '@better-auth/drizzle-adapter'
import { hashPassword } from 'better-auth/crypto'
import { betterAuth, type BetterAuthOptions } from 'better-auth'
import { bearer } from 'better-auth/plugins'
import { and, asc, count, eq } from 'drizzle-orm'
import { getDrizzleClient, hasDatabaseConnection } from '../database/drizzle/client'
import { createSafeBetterAuthLogger } from '../logging/better-auth-logger'
import { getRequestScope } from '../runtime/request-scope'
import {
  accounts,
  organizationMembers,
  organizations,
  profiles,
  sessions,
  users,
  verifications,
} from '../database/schema'

const DEFAULT_ORGANIZATION = {
  name: 'Consulta OtoGyn',
  slug: 'otogyn',
}

const AUTH_CACHE_KEY = 'betterAuth'

// Se crea al usarse (no al cargar el modulo): en Workers process.env aun no tiene
// las variables del request cuando se evalua este archivo.
export const createBetterAuthOptions = (
  database: BetterAuthOptions['database'],
): BetterAuthOptions => {
  const isProduction = process.env.NODE_ENV === 'production'
  // Interruptor para la prueba local. NODE_ENV no sirve: en el build de Cloudflare queda fijo
  // como production. Produccion no define esta variable, asi que el registro sigue cerrado.
  const allowSignUp = process.env.AUTH_ALLOW_SIGN_UP === 'true'
  const baseURL = process.env.AUTH_URL ?? 'http://localhost:3000'

  return {
    appName: 'OtoGyn',
    baseURL,
    basePath: '/api/auth',
    trustedOrigins: [baseURL],
    secret: process.env.AUTH_SECRET,
    database,
    emailAndPassword: {
      enabled: true,
      autoSignIn: true,
      disableSignUp: isProduction && !allowSignUp,
      minPasswordLength: 8,
      maxPasswordLength: 128,
    },
    session: {
      expiresIn: 60 * 60 * 24 * 7,
      updateAge: 60 * 60 * 24,
    },
    plugins: [bearer({ requireSignature: true })],
    advanced: {
      useSecureCookies: isProduction,
      database: {
        generateId: false,
      },
    },
    logger: createSafeBetterAuthLogger(),
    onAPIError: {
      throw: true,
    },
    databaseHooks: {
      user: {
        create: {
          after: async (user) => {
            await bootstrapMembershipForUser(user)
          },
        },
      },
    },
  }
}

const createBetterAuth = () => {
  const db = getDrizzleClient()

  return betterAuth(
    createBetterAuthOptions(
      drizzleAdapter(db, {
        provider: 'pg',
        schema: {
          user: users,
          session: sessions,
          account: accounts,
          verification: verifications,
        },
      }),
    ),
  )
}

type BetterAuthInstance = ReturnType<typeof createBetterAuth>

let authInstance: BetterAuthInstance | null = null

export const isBetterAuthEnabled = () => hasDatabaseConnection() && Boolean(process.env.AUTH_SECRET)

const getOrCreateDefaultOrganizationId = async () => {
  const db = getDrizzleClient()
  const existing = await db
    .select({ id: organizations.id })
    .from(organizations)
    .where(eq(organizations.slug, DEFAULT_ORGANIZATION.slug))
    .limit(1)

  if (existing[0]) {
    return existing[0].id
  }

  const created = await db
    .insert(organizations)
    .values(DEFAULT_ORGANIZATION)
    .returning({ id: organizations.id })

  if (created[0]?.id) {
    return created[0].id
  } else {
    console.error('[auth][server][bootstrap] default organization insert returned no id')
    return undefined
  }
}

const bootstrapMembershipForUser = async (user: { id: string }) => {
  const db = getDrizzleClient()
  const organizationId = await getOrCreateDefaultOrganizationId()

  if (!organizationId) {
    return
  }

  const [memberCountResult, existingMembership] = await Promise.all([
    db.select({ value: count() }).from(organizationMembers),
    db
      .select({ userId: organizationMembers.userId })
      .from(organizationMembers)
      .where(
        and(
          eq(organizationMembers.organizationId, organizationId),
          eq(organizationMembers.userId, user.id),
        ),
      )
      .limit(1),
  ])

  if (!existingMembership[0]) {
    const isFirstMember = (memberCountResult[0]?.value ?? 0) === 0

    await db.insert(organizationMembers).values({
      organizationId,
      userId: user.id,
      role: isFirstMember ? 'admin_doctor' : 'assistant',
      isActive: true,
      deactivatedAt: null,
    })
  }

  const existingProfile = await db
    .select({ id: profiles.id })
    .from(profiles)
    .where(eq(profiles.userId, user.id))
    .limit(1)

  if (!existingProfile[0]) {
    await db.insert(profiles).values({
      userId: user.id,
      specialty: null,
      phone: null,
    })
  }
}

export const getBetterAuth = () => {
  if (!isBetterAuthEnabled()) {
    return null
  }

  const scope = getRequestScope()

  // Workers: una instancia por request, ligada al cliente de ese request.
  if (scope) {
    const cached = scope.cache.get(AUTH_CACHE_KEY) as BetterAuthInstance | undefined

    if (cached) {
      return cached
    }

    const instance = createBetterAuth()
    scope.cache.set(AUTH_CACHE_KEY, instance)

    return instance
  }

  // Node: singleton de siempre.
  if (authInstance) {
    return authInstance
  }

  authInstance = createBetterAuth()

  return authInstance
}

export const getOrganizationRoleForUser = async (userId: string, organizationSlug = DEFAULT_ORGANIZATION.slug) => {
  const membership = await getOrganizationMembershipForUser(userId, organizationSlug)

  if (!membership?.isActive) {
    return null
  }

  return membership
}

export const getOrganizationMembershipForUser = async (
  userId: string,
  organizationSlug = DEFAULT_ORGANIZATION.slug,
) => {
  const db = getDrizzleClient()

  const rows = await db
    .select({
      organizationId: organizationMembers.organizationId,
      role: organizationMembers.role,
      isActive: organizationMembers.isActive,
    })
    .from(organizationMembers)
    .innerJoin(organizations, eq(organizationMembers.organizationId, organizations.id))
    .where(
      and(
        eq(organizationMembers.userId, userId),
        eq(organizations.slug, organizationSlug),
      ),
    )
    .orderBy(asc(organizationMembers.createdAt))
    .limit(1)

  return rows[0] ?? null
}

const createStatusError = (statusCode: number, statusMessage: string) =>
  Object.assign(new Error(statusMessage), {
    statusCode,
    statusMessage,
  })

export interface ProvisionCredentialUserInput {
  name: string
  email: string
  password: string
  organizationId: string
  reuseExistingUser?: boolean
}

export interface ProvisionedCredentialUser {
  id: string
  name: string
  email: string
}

export type ProvisionableAssistantEmailStatus =
  | 'available'
  | 'assistant_active'
  | 'assistant_inactive'
  | 'orphan_reusable'
  | 'existing_unavailable'

export interface ProvisionableAssistantEmailResult {
  status: ProvisionableAssistantEmailStatus
  userId?: string
  name?: string
  email: string
}

export const getProvisionableAssistantEmailStatus = async (
  email: string,
  organizationId: string,
): Promise<ProvisionableAssistantEmailResult> => {
  const normalizedEmail = email.trim().toLowerCase()
  const db = getDrizzleClient()

  const existingUsers = await db
    .select({
      id: users.id,
      name: users.name,
      email: users.email,
    })
    .from(users)
    .where(eq(users.email, normalizedEmail))
    .limit(1)

  const existingUser = existingUsers[0]

  if (!existingUser) {
    return {
      status: 'available',
      email: normalizedEmail,
    }
  }

  const [userAccounts, organizationMemberships] = await Promise.all([
    db
      .select({
        id: accounts.id,
      })
      .from(accounts)
      .where(eq(accounts.userId, existingUser.id))
      .limit(1),
    db
      .select({
        organizationId: organizationMembers.organizationId,
        isActive: organizationMembers.isActive,
      })
      .from(organizationMembers)
      .where(eq(organizationMembers.userId, existingUser.id)),
  ])

  const currentOrganizationMembership = organizationMemberships.find(
    (membership) => membership.organizationId === organizationId,
  )

  if (currentOrganizationMembership?.isActive) {
    return {
      status: 'assistant_active',
      userId: existingUser.id,
      name: existingUser.name,
      email: normalizedEmail,
    }
  }

  if (currentOrganizationMembership && !currentOrganizationMembership.isActive) {
    return {
      status: 'assistant_inactive',
      userId: existingUser.id,
      name: existingUser.name,
      email: normalizedEmail,
    }
  }

  if (!userAccounts[0] && organizationMemberships.length === 0) {
    return {
      status: 'orphan_reusable',
      userId: existingUser.id,
      name: existingUser.name,
      email: normalizedEmail,
    }
  }

  return {
    status: 'existing_unavailable',
    userId: existingUser.id,
    name: existingUser.name,
    email: normalizedEmail,
  }
}

const reuseCredentialUser = async (
  input: Required<Pick<ProvisionCredentialUserInput, 'name' | 'email' | 'password'>>,
): Promise<ProvisionedCredentialUser> => {
  const normalizedEmail = input.email.trim().toLowerCase()
  const db = getDrizzleClient()
  const rows = await db
    .select({
      id: users.id,
      name: users.name,
      email: users.email,
    })
    .from(users)
    .where(eq(users.email, normalizedEmail))
    .limit(1)

  const existingUser = rows[0]

  if (!existingUser) {
    throw createStatusError(404, 'No existe un usuario reutilizable con ese correo.')
  }

  const now = new Date()
  const passwordHash = await hashPassword(input.password)
  const existingCredentialAccount = await db
    .select({
      id: accounts.id,
    })
    .from(accounts)
    .where(and(eq(accounts.userId, existingUser.id), eq(accounts.providerId, 'credential')))
    .limit(1)

  await db
    .update(users)
    .set({
      name: input.name.trim(),
      updatedAt: now,
    })
    .where(eq(users.id, existingUser.id))

  if (existingCredentialAccount[0]) {
    await db
      .update(accounts)
      .set({
        password: passwordHash,
        updatedAt: now,
      })
      .where(eq(accounts.id, existingCredentialAccount[0].id))
  } else {
    await db.insert(accounts).values({
      userId: existingUser.id,
      accountId: existingUser.id,
      providerId: 'credential',
      password: passwordHash,
      createdAt: now,
      updatedAt: now,
    })
  }

  return {
    id: existingUser.id,
    name: input.name.trim(),
    email: normalizedEmail,
  }
}

export const provisionCredentialUser = async (
  input: ProvisionCredentialUserInput,
): Promise<ProvisionedCredentialUser> => {
  const auth = getBetterAuth()

  if (!auth) {
    throw createStatusError(503, 'La autenticacion no esta configurada.')
  }

  const normalizedEmail = input.email.trim().toLowerCase()
  const provisionStatus = await getProvisionableAssistantEmailStatus(normalizedEmail, input.organizationId)

  if (input.reuseExistingUser) {
    if (provisionStatus.status !== 'orphan_reusable') {
      throw createStatusError(409, 'Ese correo ya no esta disponible para reutilizacion segura.')
    }

    return reuseCredentialUser({
      name: input.name,
      email: normalizedEmail,
      password: input.password,
    })
  }

  // Alta directa: el registro publico (sign-up) esta cerrado en produccion, asi que no se
  // llama a la API de sign-up. Se crea el usuario y su contrasena con el mismo hash que usa
  // Better Auth, y la membresia la crea el mismo paso que el registro (bootstrapMembershipForUser).
  const db = getDrizzleClient()
  const existingUsers = await db
    .select({ id: users.id })
    .from(users)
    .where(eq(users.email, normalizedEmail))
    .limit(1)

  if (existingUsers[0]) {
    throw createStatusError(409, 'Ya existe una cuenta con ese correo.')
  }

  const passwordHash = await hashPassword(input.password)
  const createdUser = await db.transaction(async (tx) => {
    const [user] = await tx
      .insert(users)
      .values({
        name: input.name.trim(),
        email: normalizedEmail,
        emailVerified: false,
      })
      .returning({ id: users.id, name: users.name, email: users.email })

    if (!user) {
      throw createStatusError(500, 'No se pudo crear la cuenta del asistente.')
    }

    await tx.insert(accounts).values({
      userId: user.id,
      accountId: user.id,
      providerId: 'credential',
      password: passwordHash,
    })

    return user
  })

  await bootstrapMembershipForUser({ id: createdUser.id })

  return createdUser
}
