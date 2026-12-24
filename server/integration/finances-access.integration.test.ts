import { fileURLToPath } from 'node:url'
import postgres from 'postgres'
import { afterAll, beforeAll, describe, expect, it } from 'vitest'
import { fetch, setup } from '@nuxt/test-utils/e2e'

const TEST_PORT = 3015
const TEST_BASE_URL = `http://localhost:${TEST_PORT}`
const ADMIN_EMAIL = `test-finances-admin-${crypto.randomUUID()}@otogyn.test`
const ASSISTANT_EMAIL = `test-finances-assistant-${crypto.randomUUID()}@otogyn.test`
const TEST_PASSWORD = 'TestPassword123!'
const OTHER_ORG_SLUG = `otogyn-fin-${crypto.randomUUID().slice(0, 8)}`

await setup({
  rootDir: fileURLToPath(new URL('../../', import.meta.url)),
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
  if (!setCookie) throw new Error('El endpoint de auth no devolvió set-cookie.')

  return setCookie.split(',').map((part) => part.split(';')[0]?.trim()).join('; ')
}

const ensureFinanceSchema = async (sql: postgres.Sql) => {
  await sql`
    ALTER TABLE appointments
    ADD COLUMN IF NOT EXISTS agreed_price numeric(10, 2);
  `

  await sql`
    DO $$
    BEGIN
      IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'payment_method') THEN
        CREATE TYPE payment_method AS ENUM ('efectivo', 'tarjeta', 'transferencia');
      END IF;
    END
    $$;
  `

  await sql`
    CREATE TABLE IF NOT EXISTS payments (
      id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
      organization_id uuid NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
      patient_id uuid,
      appointment_id uuid,
      consultation_id uuid,
      amount numeric(10, 2) NOT NULL,
      method payment_method NOT NULL,
      concept varchar(255) NOT NULL,
      paid_at timestamptz NOT NULL,
      notes text,
      created_by uuid NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
      created_at timestamptz NOT NULL DEFAULT now(),
      updated_at timestamptz NOT NULL DEFAULT now()
    );
  `

  await sql`
    CREATE UNIQUE INDEX IF NOT EXISTS payments_appointment_unique_idx
    ON payments (appointment_id);
  `

  await sql`
    CREATE TABLE IF NOT EXISTS expense_categories (
      id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
      organization_id uuid NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
      name varchar(120) NOT NULL,
      is_active boolean NOT NULL DEFAULT true,
      created_at timestamptz NOT NULL DEFAULT now(),
      updated_at timestamptz NOT NULL DEFAULT now()
    );
  `

  await sql`
    CREATE UNIQUE INDEX IF NOT EXISTS expense_categories_org_name_idx
    ON expense_categories (organization_id, name);
  `

  await sql`
    CREATE TABLE IF NOT EXISTS expenses (
      id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
      organization_id uuid NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
      category_id uuid NOT NULL REFERENCES expense_categories(id) ON DELETE RESTRICT,
      amount numeric(10, 2) NOT NULL,
      description varchar(255) NOT NULL,
      expense_date timestamptz NOT NULL,
      notes text,
      created_by uuid NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
      created_at timestamptz NOT NULL DEFAULT now(),
      updated_at timestamptz NOT NULL DEFAULT now()
    );
  `
}

describe('finances access and scoping (integration, HTTP real)', () => {
  let adminCookie: string
  let assistantCookie: string
  let adminCategoryId: string
  let adminUserId: string
  let adminOrganizationId: string
  let otherOrganizationId: string | null = null
  let organizationExistedBeforeTest: boolean | null = null
  let baselineIncome = 0
  let baselineExpenses = 0
  let baselineBalance = 0
  let baselineSeriesIncome = 0
  let baselineSeriesExpenses = 0
  const createdPaymentIds: string[] = []
  const createdExpenseIds: string[] = []
  const createdCategoryIds: string[] = []
  const createdServiceIds: string[] = []
  const createdPatientIds: string[] = []
  const createdAppointmentIds: string[] = []

  beforeAll(async () => {
    const sql = postgres(process.env.TEST_DATABASE_URL!, { prepare: false })
    await ensureFinanceSchema(sql)

    const existingOrganizations = await sql`SELECT 1 FROM organizations WHERE slug = 'otogyn' LIMIT 1`
    organizationExistedBeforeTest = existingOrganizations.length > 0

    const signUp = async (email: string, name: string) => {
      const response = await fetch('/api/auth/sign-up/email', {
        method: 'POST',
        headers: { 'content-type': 'application/json' },
        body: JSON.stringify({ name, email, password: TEST_PASSWORD }),
      })

      if (response.status !== 200) {
        throw new Error(`No se pudo crear el usuario ${email} (status ${response.status}).`)
      }

      return extractSessionCookie(response.headers)
    }

    adminCookie = await signUp(ADMIN_EMAIL, 'Test Finances Admin')
    assistantCookie = await signUp(ASSISTANT_EMAIL, 'Test Finances Assistant')

    await sql`
      UPDATE organization_members
      SET role = 'admin_doctor'
      WHERE user_id IN (SELECT id FROM users WHERE email = ${ADMIN_EMAIL})
    `

    await sql`
      UPDATE organization_members
      SET role = 'assistant'
      WHERE user_id IN (SELECT id FROM users WHERE email = ${ASSISTANT_EMAIL})
    `

    const adminUser = await sql<{ id: string }[]>`
      SELECT id FROM users WHERE email = ${ADMIN_EMAIL}
    `
    adminUserId = adminUser[0]?.id ?? ''
    if (!adminUserId) {
      throw new Error('No se encontró el usuario admin principal.')
    }

    const adminMember = await sql<{ organization_id: string }[]>`
      SELECT organization_id
      FROM organization_members
      WHERE user_id = ${adminUserId}
      LIMIT 1
    `
    adminOrganizationId = adminMember[0]?.organization_id ?? ''
    if (!adminOrganizationId) {
      throw new Error('No se encontró la organización principal del admin.')
    }

    const createdOrg = await sql<{ id: string }[]>`
      INSERT INTO organizations (name, slug)
      VALUES ('OtoGyn Finanzas Org 2', ${OTHER_ORG_SLUG})
      RETURNING id
    `
    const otherOrgId = createdOrg[0]?.id ?? null
    otherOrganizationId = otherOrgId
    if (!otherOrgId) {
      throw new Error('No se pudo crear la organización secundaria.')
    }

    const adminCategoryResponse = await fetch('/api/expense-categories', {
      method: 'POST',
      headers: { 'content-type': 'application/json', cookie: adminCookie },
      body: JSON.stringify({ name: 'Operación principal' }),
    })
    const adminCategoryBody = await adminCategoryResponse.json() as { id?: string }
    if (adminCategoryBody.id) {
      adminCategoryId = adminCategoryBody.id
      createdCategoryIds.push(adminCategoryBody.id)
    }
    expect(adminCategoryResponse.status).toBe(200)

    const baselineSummaryResponse = await fetch('/api/finances/summary', {
      headers: { cookie: adminCookie },
    })
    const baselineSummaryBody = await baselineSummaryResponse.json() as {
      income: number
      expenses: number
      balance: number
      series: Array<{ income: number; expenses: number }>
    }
    baselineIncome = baselineSummaryBody.income
    baselineExpenses = baselineSummaryBody.expenses
    baselineBalance = baselineSummaryBody.balance
    baselineSeriesIncome = baselineSummaryBody.series.reduce(
      (total, item) => total + item.income,
      0,
    )
    baselineSeriesExpenses = baselineSummaryBody.series.reduce(
      (total, item) => total + item.expenses,
      0,
    )
    expect(baselineSummaryResponse.status).toBe(200)

    const seededMonthStart = new Date()
    const seededPaidAt = new Date(
      Date.UTC(seededMonthStart.getUTCFullYear(), seededMonthStart.getUTCMonth(), 1, 15, 0, 0),
    ).toISOString()

    const seedFinanceData = async (cookie: string, categoryId: string, concept: string, description: string, amount: number) => {
      const paymentResponse = await fetch('/api/payments', {
        method: 'POST',
        headers: { 'content-type': 'application/json', cookie },
        body: JSON.stringify({
          amount,
          method: 'transferencia',
          concept,
          paidAt: seededPaidAt,
          notes: `${concept} note`,
        }),
      })
      const paymentBody = await paymentResponse.json() as { id?: string }
      if (paymentBody.id) {
        createdPaymentIds.push(paymentBody.id)
      }
      expect(paymentResponse.status).toBe(200)

      const expenseResponse = await fetch('/api/expenses', {
        method: 'POST',
        headers: { 'content-type': 'application/json', cookie },
        body: JSON.stringify({
          categoryId,
          amount: amount / 2,
          description,
          expenseDate: seededPaidAt,
          notes: `${description} note`,
        }),
      })
      const expenseBody = await expenseResponse.json() as { id?: string }
      if (expenseBody.id) {
        createdExpenseIds.push(expenseBody.id)
      }
      expect(expenseResponse.status).toBe(200)
    }

    await seedFinanceData(
      adminCookie,
      adminCategoryId,
      'Ingreso org principal',
      'Gasto org principal',
      500,
    )

    const otherCategoryRows = await sql<{ id: string }[]>`
      INSERT INTO expense_categories (organization_id, name, is_active)
      VALUES (${otherOrgId}, 'Operación secundaria', true)
      RETURNING id
    `
    const otherCategoryId = otherCategoryRows[0]?.id ?? null
    if (otherCategoryId) {
      createdCategoryIds.push(otherCategoryId)
    }
    if (!otherCategoryId) {
      throw new Error('No se pudo crear la categoría secundaria.')
    }

    const otherPaymentRows = await sql<{ id: string }[]>`
      INSERT INTO payments (
        organization_id,
        created_by,
        amount,
        method,
        concept,
        paid_at,
        notes
      )
      VALUES (
        ${otherOrgId},
        ${adminUserId},
        900,
        'transferencia',
        'Ingreso org secundaria',
        ${seededPaidAt},
        'Ingreso org secundaria note'
      )
      RETURNING id
    `
    const otherPaymentId = otherPaymentRows[0]?.id
    if (otherPaymentId) {
      createdPaymentIds.push(otherPaymentId)
    }

    const otherExpenseRows = await sql<{ id: string }[]>`
      INSERT INTO expenses (
        organization_id,
        category_id,
        created_by,
        amount,
        description,
        expense_date,
        notes
      )
      VALUES (
        ${otherOrgId},
        ${otherCategoryId},
        ${adminUserId},
        450,
        'Gasto org secundaria',
        ${seededPaidAt},
        'Gasto org secundaria note'
      )
      RETURNING id
    `
    const otherExpenseId = otherExpenseRows[0]?.id
    if (otherExpenseId) {
      createdExpenseIds.push(otherExpenseId)
    }

    await sql.end()
  })

  afterAll(async () => {
    const sql = postgres(process.env.TEST_DATABASE_URL!, { prepare: false })
    for (const expenseId of createdExpenseIds) {
      await sql`DELETE FROM expenses WHERE id = ${expenseId}`
    }
    for (const paymentId of createdPaymentIds) {
      await sql`DELETE FROM payments WHERE id = ${paymentId}`
    }
    for (const appointmentId of createdAppointmentIds) {
      await sql`DELETE FROM appointments WHERE id = ${appointmentId}`
    }
    for (const patientId of createdPatientIds) {
      await sql`DELETE FROM patients WHERE id = ${patientId}`
    }
    for (const serviceId of createdServiceIds) {
      await sql`DELETE FROM services WHERE id = ${serviceId}`
    }
    for (const categoryId of createdCategoryIds) {
      await sql`DELETE FROM expense_categories WHERE id = ${categoryId}`
    }
    await sql`
      DELETE FROM organization_members
      WHERE user_id IN (
        SELECT id FROM users WHERE email IN (${ADMIN_EMAIL}, ${ASSISTANT_EMAIL})
      )
    `
    await sql`
      DELETE FROM profiles
      WHERE user_id IN (
        SELECT id FROM users WHERE email IN (${ADMIN_EMAIL}, ${ASSISTANT_EMAIL})
      )
    `
    await sql`
      DELETE FROM accounts
      WHERE user_id IN (
        SELECT id FROM users WHERE email IN (${ADMIN_EMAIL}, ${ASSISTANT_EMAIL})
      )
    `
    await sql`
      DELETE FROM sessions
      WHERE user_id IN (
        SELECT id FROM users WHERE email IN (${ADMIN_EMAIL}, ${ASSISTANT_EMAIL})
      )
    `
    await sql`
      DELETE FROM users
      WHERE email IN (${ADMIN_EMAIL}, ${ASSISTANT_EMAIL})
    `
    if (otherOrganizationId) {
      await sql`DELETE FROM organizations WHERE id = ${otherOrganizationId}`
    }
    if (organizationExistedBeforeTest === false) {
      await sql`DELETE FROM organizations WHERE slug = 'otogyn'`
    }
    await sql.end()
  })

  it('devuelve 403 para asistente en rutas de finanzas protegidas', async () => {
    const [paymentsResponse, expensesResponse, exportResponse, summaryResponse] = await Promise.all([
      fetch('/api/payments', { headers: { cookie: assistantCookie } }),
      fetch('/api/expenses', { headers: { cookie: assistantCookie } }),
      fetch('/api/finances/export?type=payments', { headers: { cookie: assistantCookie } }),
      fetch('/api/finances/summary', { headers: { cookie: assistantCookie } }),
    ])

    expect(paymentsResponse.status).toBe(403)
    expect(expensesResponse.status).toBe(403)
    expect(exportResponse.status).toBe(403)
    expect(summaryResponse.status).toBe(403)
  })

  it('aísla pagos, gastos y resumen por organización', async () => {
    // La busqueda coincide con los registros de ambas organizaciones: asi la
    // prueba no depende de la paginacion y sigue detectando una fuga.
    const [paymentsResponse, expensesResponse, summaryResponse] = await Promise.all([
      fetch('/api/payments?search=Ingreso%20org', { headers: { cookie: adminCookie } }),
      fetch('/api/expenses?search=Gasto%20org', { headers: { cookie: adminCookie } }),
      fetch('/api/finances/summary', { headers: { cookie: adminCookie } }),
    ])

    expect(paymentsResponse.status).toBe(200)
    expect(expensesResponse.status).toBe(200)
    expect(summaryResponse.status).toBe(200)

    const paymentsBody = await paymentsResponse.json() as { items: Array<{ concept: string }> }
    const expensesBody = await expensesResponse.json() as { items: Array<{ description: string }> }
    const summaryBody = await summaryResponse.json() as {
      income: number
      expenses: number
      balance: number
      series: Array<{ income: number; expenses: number }>
    }

    expect(paymentsBody.items.some((item) => item.concept === 'Ingreso org principal')).toBe(true)
    expect(paymentsBody.items.some((item) => item.concept === 'Ingreso org secundaria')).toBe(false)

    expect(expensesBody.items.some((item) => item.description === 'Gasto org principal')).toBe(true)
    expect(expensesBody.items.some((item) => item.description === 'Gasto org secundaria')).toBe(false)

    expect(summaryBody.income).toBeCloseTo(baselineIncome + 500, 2)
    expect(summaryBody.expenses).toBeCloseTo(baselineExpenses + 250, 2)
    expect(summaryBody.balance).toBeCloseTo(baselineBalance + 250, 2)
    expect(summaryBody.series.reduce((total, item) => total + item.income, 0))
      .toBeCloseTo(baselineSeriesIncome + 500, 2)
    expect(summaryBody.series.reduce((total, item) => total + item.expenses, 0))
      .toBeCloseTo(baselineSeriesExpenses + 250, 2)
  })

  it('valida query inválida en export y mantiene el CSV dentro del scope de la organización', async () => {
    const invalidResponse = await fetch('/api/finances/export?type=expenses&categoryId=bad-id', {
      headers: { cookie: adminCookie },
    })
    expect(invalidResponse.status).toBe(400)

    const exportResponse = await fetch('/api/finances/export?type=payments', {
      headers: { cookie: adminCookie },
    })
    const csv = await exportResponse.text()

    expect(exportResponse.status).toBe(200)
    expect(csv).toContain('Ingreso org principal')
    expect(csv).not.toContain('Ingreso org secundaria')
  })

  it('enriquece el detalle de cita con el pago ligado y bloquea duplicados por appointment_id', async () => {
    const sql = postgres(process.env.TEST_DATABASE_URL!, { prepare: false })
    const suffix = crypto.randomUUID().slice(0, 8)
    let paymentId: string | null = null

    const serviceRows = await sql<{ id: string }[]>`
      INSERT INTO services (
        organization_id,
        name,
        description,
        default_duration_minutes,
        price,
        is_active
      )
      VALUES (
        ${adminOrganizationId},
        ${`Consulta pago ${suffix}`},
        null,
        30,
        650,
        true
      )
      RETURNING id
    `
    const serviceId = serviceRows[0]?.id ?? null
    if (serviceId) {
      createdServiceIds.push(serviceId)
    }

    const patientRows = await sql<{ id: string }[]>`
      INSERT INTO patients (
        organization_id,
        full_name,
        phone,
        email,
        is_urgent
      )
      VALUES (
        ${adminOrganizationId},
        ${`Paciente pago ${suffix}`},
        ${`555-${suffix}`},
        ${`paciente-pago-${suffix}@otogyn.test`},
        false
      )
      RETURNING id
    `
    const patientId = patientRows[0]?.id ?? null
    if (patientId) {
      createdPatientIds.push(patientId)
    }

    if (!serviceId || !patientId) {
      if (patientId) {
        await sql`DELETE FROM patients WHERE id = ${patientId}`
      }
      if (serviceId) {
        await sql`DELETE FROM services WHERE id = ${serviceId}`
      }
      await sql.end()
      throw new Error('No se pudieron crear el servicio o el paciente para la prueba de pago por cita.')
    }

    const appointmentRows = await sql<{ id: string }[]>`
      INSERT INTO appointments (
        organization_id,
        patient_id,
        service_id,
        professional_id,
        start_at,
        end_at,
        status,
        is_urgent,
        reason,
        notes,
        created_by,
        updated_by
      )
      VALUES (
        ${adminOrganizationId},
        ${patientId},
        ${serviceId},
        null,
        ${new Date('2026-07-07T15:00:00.000Z')},
        ${new Date('2026-07-07T15:30:00.000Z')},
        'scheduled',
        false,
        'Consulta con pago',
        null,
        ${adminUserId},
        null
      )
      RETURNING id
    `
    const appointmentId = appointmentRows[0]?.id ?? null
    if (appointmentId) {
      createdAppointmentIds.push(appointmentId)
    }

    if (!appointmentId) {
      await sql`DELETE FROM patients WHERE id = ${patientId}`
      await sql`DELETE FROM services WHERE id = ${serviceId}`
      await sql.end()
      throw new Error('No se pudieron crear los datos base para la prueba de pago por cita.')
    }

    try {
      const detailBeforeResponse = await fetch(`/api/appointments/${appointmentId}`, {
        headers: { cookie: adminCookie },
      })
      expect(detailBeforeResponse.status).toBe(200)

      const detailBeforeBody = await detailBeforeResponse.json() as {
        agreedPrice: number | null
        linkedPayment: null | { id: string }
      }
      expect(detailBeforeBody.agreedPrice).toBe(650)
      expect(detailBeforeBody.linkedPayment).toBeNull()

      const paymentPayload = {
        patientId,
        appointmentId,
        amount: 650,
        method: 'tarjeta',
        concept: `Consulta pago ${suffix}`,
        paidAt: '2026-07-06T18:00:00.000Z',
        notes: 'Pago desde cita',
      }

      const paymentResponse = await fetch('/api/payments', {
        method: 'POST',
        headers: { 'content-type': 'application/json', cookie: adminCookie },
        body: JSON.stringify(paymentPayload),
      })
      const paymentBody = await paymentResponse.json() as { id?: string }
      if (paymentBody.id) {
        paymentId = paymentBody.id
        createdPaymentIds.push(paymentBody.id)
      }
      expect(paymentResponse.status).toBe(200)

      const detailAfterResponse = await fetch(`/api/appointments/${appointmentId}`, {
        headers: { cookie: adminCookie },
      })
      expect(detailAfterResponse.status).toBe(200)

      const detailAfterBody = await detailAfterResponse.json() as {
        linkedPayment: null | { id: string; amount: number; method: string; paidAt: string }
      }
      expect(detailAfterBody.linkedPayment).toMatchObject({
        id: paymentBody.id,
        amount: 650,
        method: 'tarjeta',
      })

      const duplicateResponse = await fetch('/api/payments', {
        method: 'POST',
        headers: { 'content-type': 'application/json', cookie: adminCookie },
        body: JSON.stringify(paymentPayload),
      })
      expect(duplicateResponse.status).toBe(400)
      expect(await duplicateResponse.text()).toContain('Esta cita ya tiene un pago registrado.')

      await expect(sql`
        INSERT INTO payments (
          organization_id,
          patient_id,
          appointment_id,
          amount,
          method,
          concept,
          paid_at,
          notes,
          created_by
        )
        VALUES (
          ${adminOrganizationId},
          ${patientId},
          ${appointmentId},
          650,
          'efectivo',
          'Pago duplicado directo SQL',
          ${new Date('2026-07-06T19:00:00.000Z')},
          null,
          ${adminUserId}
        )
      `).rejects.toThrow()
    } finally {
      if (paymentId) {
        await sql`DELETE FROM payments WHERE id = ${paymentId}`
      }
      if (appointmentId) {
        await sql`DELETE FROM payments WHERE appointment_id = ${appointmentId}`
        await sql`DELETE FROM appointments WHERE id = ${appointmentId}`
      }
      if (patientId) {
        await sql`DELETE FROM patients WHERE id = ${patientId}`
      }
      if (serviceId) {
        await sql`DELETE FROM services WHERE id = ${serviceId}`
      }
      await sql.end()
    }
  })

  it('enriquece GET /api/appointments con estado de pago y respeta scoping por organización', async () => {
    const sql = postgres(process.env.TEST_DATABASE_URL!, { prepare: false })
    const suffix = crypto.randomUUID().slice(0, 8)
    let appointmentId: string | null = null
    let paymentId: string | null = null
    let outOfScopePaymentId: string | null = null

    const serviceRows = await sql<{ id: string }[]>`
      INSERT INTO services (
        organization_id,
        name,
        description,
        default_duration_minutes,
        price,
        is_active
      )
      VALUES (
        ${adminOrganizationId},
        ${`Consulta listado ${suffix}`},
        null,
        30,
        550,
        true
      )
      RETURNING id
    `
    const serviceId = serviceRows[0]?.id ?? null
    if (serviceId) {
      createdServiceIds.push(serviceId)
    }

    const patientRows = await sql<{ id: string }[]>`
      INSERT INTO patients (
        organization_id,
        full_name,
        phone,
        email,
        is_urgent
      )
      VALUES (
        ${adminOrganizationId},
        ${`Paciente listado ${suffix}`},
        ${`555-list-${suffix}`},
        ${`paciente-listado-${suffix}@otogyn.test`},
        false
      )
      RETURNING id
    `
    const patientId = patientRows[0]?.id ?? null
    if (patientId) {
      createdPatientIds.push(patientId)
    }

    if (!serviceId || !patientId) {
      if (patientId) {
        await sql`DELETE FROM patients WHERE id = ${patientId}`
      }
      if (serviceId) {
        await sql`DELETE FROM services WHERE id = ${serviceId}`
      }
      await sql.end()
      throw new Error('No se pudieron crear el servicio o el paciente para la prueba del listado de citas.')
    }

    const appointmentRows = await sql<{ id: string }[]>`
      INSERT INTO appointments (
        organization_id,
        patient_id,
        service_id,
        professional_id,
        start_at,
        end_at,
        status,
        is_urgent,
        reason,
        notes,
        created_by,
        updated_by
      )
      VALUES (
        ${adminOrganizationId},
        ${patientId},
        ${serviceId},
        null,
        ${new Date('2026-09-08T18:00:00.000Z')},
        ${new Date('2026-09-08T18:30:00.000Z')},
        'scheduled',
        false,
        'Consulta para listado',
        null,
        ${adminUserId},
        null
      )
      RETURNING id
    `
    appointmentId = appointmentRows[0]?.id ?? null
    if (appointmentId) {
      createdAppointmentIds.push(appointmentId)
    }

    if (!appointmentId) {
      await sql`DELETE FROM patients WHERE id = ${patientId}`
      await sql`DELETE FROM services WHERE id = ${serviceId}`
      await sql.end()
      throw new Error('No se pudo crear la cita para la prueba del listado.')
    }

    try {
      const outOfScopePaymentRows = await sql<{ id: string }[]>`
        INSERT INTO payments (
          organization_id,
          patient_id,
          appointment_id,
          amount,
          method,
          concept,
          paid_at,
          notes,
          created_by
        )
        VALUES (
          (SELECT id FROM organizations WHERE slug = ${OTHER_ORG_SLUG}),
          ${patientId},
          ${appointmentId},
          999,
          'transferencia',
          'Pago fuera de scope',
          ${new Date('2026-07-06T19:00:00.000Z')},
          null,
          ${adminUserId}
        )
        RETURNING id
      `
      outOfScopePaymentId = outOfScopePaymentRows[0]?.id ?? null
      if (outOfScopePaymentId) {
        createdPaymentIds.push(outOfScopePaymentId)
      }

      const listBeforeResponse = await fetch('/api/appointments?search=Consulta%20para%20listado', {
        headers: { cookie: adminCookie },
      })
      expect(listBeforeResponse.status).toBe(200)

      const listBeforeBody = await listBeforeResponse.json() as {
        items: Array<{
          id: string
          paymentStatus: 'paid' | 'pending'
          linkedPayment: null | { id: string }
        }>
      }

      const itemBefore = listBeforeBody.items.find((item) => item.id === appointmentId)
      expect(itemBefore).toMatchObject({
        id: appointmentId,
        paymentStatus: 'pending',
        linkedPayment: null,
      })

      if (outOfScopePaymentId) {
        await sql`DELETE FROM payments WHERE id = ${outOfScopePaymentId}`
      }

      const paymentResponse = await fetch('/api/payments', {
        method: 'POST',
        headers: { 'content-type': 'application/json', cookie: adminCookie },
        body: JSON.stringify({
          patientId,
          appointmentId,
          amount: 550,
          method: 'efectivo',
          concept: `Consulta listado ${suffix}`,
          paidAt: '2026-07-06T20:00:00.000Z',
          notes: null,
        }),
      })
      const paymentBody = await paymentResponse.json() as { id?: string }
      if (paymentBody.id) {
        paymentId = paymentBody.id
        createdPaymentIds.push(paymentBody.id)
      }
      expect(paymentResponse.status).toBe(200)

      const listAfterResponse = await fetch('/api/appointments?search=Consulta%20para%20listado', {
        headers: { cookie: adminCookie },
      })
      expect(listAfterResponse.status).toBe(200)

      const listAfterBody = await listAfterResponse.json() as {
        items: Array<{
          id: string
          paymentStatus: 'paid' | 'pending'
          linkedPayment: null | { id: string; amount: number; method: string; paidAt: string }
        }>
      }

      const itemAfter = listAfterBody.items.find((item) => item.id === appointmentId)
      expect(itemAfter).toMatchObject({
        id: appointmentId,
        paymentStatus: 'paid',
        linkedPayment: {
          id: paymentBody.id,
          amount: 550,
          method: 'efectivo',
        },
      })
    } finally {
      if (paymentId) {
        await sql`DELETE FROM payments WHERE id = ${paymentId}`
      }
      if (outOfScopePaymentId) {
        await sql`DELETE FROM payments WHERE id = ${outOfScopePaymentId}`
      }
      if (appointmentId) {
        await sql`DELETE FROM payments WHERE appointment_id = ${appointmentId}`
        await sql`DELETE FROM appointments WHERE id = ${appointmentId}`
      }
      if (patientId) {
        await sql`DELETE FROM patients WHERE id = ${patientId}`
      }
      if (serviceId) {
        await sql`DELETE FROM services WHERE id = ${serviceId}`
      }
      await sql.end()
    }
  }, 90_000)
})
