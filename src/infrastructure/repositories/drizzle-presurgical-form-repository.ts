import { and, count, desc, eq, ilike, or } from 'drizzle-orm'
import { BusinessRuleError } from '../../domain/errors/business-rule-error'
import type { PresurgicalForm } from '../../domain/entities/presurgical-form'
import type {
  PresurgicalFormListPageQuery,
  PresurgicalFormListPageResult,
  PresurgicalFormRepository,
} from '../../domain/repositories/presurgical-form-repository'
import type { DrizzleClient } from '../database/drizzle/client'
import { getDrizzleClient } from '../database/drizzle/client'
import { presurgicalForms } from '../database/schema'

const toBirthDate = (birthDate: string | null) => {
  if (!birthDate) return null
  return new Date(`${birthDate}T00:00:00.000Z`)
}

const mapPresurgicalForm = (row: typeof presurgicalForms.$inferSelect): PresurgicalForm => ({
  id: row.id,
  organizationId: row.organizationId,
  patientId: row.patientId,

  fullName: row.fullName,
  documentId: row.documentId,
  birthDate: row.birthDate ? row.birthDate.toISOString().slice(0, 10) : null,
  phone: row.phone,
  email: row.email,
  emergencyContact: row.emergencyContact,
  emergencyRelation: row.emergencyRelation,

  proposedProcedure: row.proposedProcedure,
  scheduledDateAndFacility: row.scheduledDateAndFacility,
  attendingDoctor: row.attendingDoctor,
  weightKg: row.weightKg,
  heightCm: row.heightCm,
  occupation: row.occupation,

  answers: row.answers,

  declarantName: row.declarantName,
  declarantDocumentId: row.declarantDocumentId,
  consentAcceptedAt: row.consentAcceptedAt,
  consentTextVersion: row.consentTextVersion,

  status: row.status,

  createdAt: row.createdAt,
  updatedAt: row.updatedAt,
})

export class DrizzlePresurgicalFormRepository implements PresurgicalFormRepository {
  constructor(private readonly db: DrizzleClient = getDrizzleClient()) {}

  async create(form: PresurgicalForm): Promise<PresurgicalForm> {
    const row = await this.db
      .insert(presurgicalForms)
      .values({
        id: form.id,
        organizationId: form.organizationId,
        patientId: form.patientId,

        fullName: form.fullName,
        documentId: form.documentId,
        birthDate: toBirthDate(form.birthDate),
        phone: form.phone,
        email: form.email,
        emergencyContact: form.emergencyContact,
        emergencyRelation: form.emergencyRelation,

        proposedProcedure: form.proposedProcedure,
        scheduledDateAndFacility: form.scheduledDateAndFacility,
        attendingDoctor: form.attendingDoctor,
        weightKg: form.weightKg,
        heightCm: form.heightCm,
        occupation: form.occupation,

        answers: form.answers,

        declarantName: form.declarantName,
        declarantDocumentId: form.declarantDocumentId,
        consentAcceptedAt: form.consentAcceptedAt,
        consentTextVersion: form.consentTextVersion,

        status: form.status,

        createdAt: form.createdAt,
        updatedAt: form.updatedAt,
      })
      .returning()

    return mapPresurgicalForm(row[0]!)
  }

  async listPage(query: PresurgicalFormListPageQuery): Promise<PresurgicalFormListPageResult> {
    const pageSize = Math.min(Math.max(query.pageSize, 1), 50)

    const conditions = [eq(presurgicalForms.organizationId, query.organizationId)]

    const trimmedSearch = query.search.trim()
    if (trimmedSearch) {
      const searchLike = `%${trimmedSearch}%`
      conditions.push(
        or(
          ilike(presurgicalForms.fullName, searchLike),
          ilike(presurgicalForms.documentId, searchLike),
          ilike(presurgicalForms.phone, searchLike),
          ilike(presurgicalForms.proposedProcedure, searchLike),
        )!,
      )
    }

    if (query.filter === 'pending_review' || query.filter === 'reviewed') {
      conditions.push(eq(presurgicalForms.status, query.filter))
    }

    const [{ value: allTotal = 0 } = { value: 0 }] = await this.db
      .select({ value: count() })
      .from(presurgicalForms)
      .where(eq(presurgicalForms.organizationId, query.organizationId))

    const [{ value: total = 0 } = { value: 0 }] = await this.db
      .select({ value: count() })
      .from(presurgicalForms)
      .where(and(...conditions))

    const totalPages = Math.max(1, Math.ceil(total / pageSize))
    const page = Math.min(Math.max(query.page, 1), totalPages)
    const offset = (page - 1) * pageSize

    const rows = await this.db
      .select()
      .from(presurgicalForms)
      .where(and(...conditions))
      .orderBy(desc(presurgicalForms.createdAt))
      .limit(pageSize)
      .offset(offset)

    return {
      items: rows.map(mapPresurgicalForm),
      total,
      allTotal,
      page,
      pageSize,
      totalPages,
    }
  }

  async findById(id: string, organizationId: string): Promise<PresurgicalForm | null> {
    const row = await this.db
      .select()
      .from(presurgicalForms)
      .where(and(eq(presurgicalForms.id, id), eq(presurgicalForms.organizationId, organizationId)))
      .limit(1)

    return row[0] ? mapPresurgicalForm(row[0]) : null
  }

  async update(form: PresurgicalForm): Promise<PresurgicalForm> {
    const row = await this.db
      .update(presurgicalForms)
      .set({
        patientId: form.patientId,
        status: form.status,
        updatedAt: form.updatedAt,
      })
      .where(
        and(
          eq(presurgicalForms.id, form.id),
          eq(presurgicalForms.organizationId, form.organizationId),
        ),
      )
      .returning()

    if (!row[0]) {
      throw new BusinessRuleError('Formulario prequirurgico no encontrado.')
    }

    return mapPresurgicalForm(row[0])
  }
}
