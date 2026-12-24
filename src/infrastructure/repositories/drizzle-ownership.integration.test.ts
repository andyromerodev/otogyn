import { describe, expect, it } from 'vitest'
import { organizationMembers } from '../database/schema'
import { seedTestOrganization, seedTestUser } from '../database/test/fixtures'
import { withTestTransaction } from '../database/test/test-db'
import { DrizzlePatientRepository } from './drizzle-patient-repository'
import { DrizzleProfessionalDirectory } from './drizzle-professional-directory'

describe('ownership adapters (integration)', () => {
  it('recognizes only active members of the given organization', async () => {
    await withTestTransaction(async (db) => {
      const organization = await seedTestOrganization(db)
      const member = await seedTestUser(db)
      const outsider = await seedTestUser(db)
      const deactivated = await seedTestUser(db)
      await db.insert(organizationMembers).values({
        organizationId: organization.id,
        userId: deactivated.id,
        role: 'assistant',
        isActive: false,
      })
      await db.insert(organizationMembers).values({
        organizationId: organization.id,
        userId: member.id,
        role: 'assistant',
      })
      const directory = new DrizzleProfessionalDirectory(db)

      await expect(directory.isActiveMember(organization.id, member.id)).resolves.toBe(true)
      await expect(directory.isActiveMember(organization.id, outsider.id)).resolves.toBe(false)
      await expect(directory.isActiveMember(organization.id, deactivated.id)).resolves.toBe(false)
    })
  })

  it('discards a patient only within its organization', async () => {
    await withTestTransaction(async (db) => {
      const organization = await seedTestOrganization(db)
      const other = await seedTestOrganization(db)
      const repository = new DrizzlePatientRepository(db)
      const patient = await repository.create({
        id: crypto.randomUUID(),
        organizationId: organization.id,
        fullName: 'Paciente Prueba',
        phone: '900000000',
        email: null,
        birthDate: null,
        documentId: null,
        administrativeNotes: null,
        isUrgent: false,
        createdAt: new Date(),
        updatedAt: new Date(),
        deletedAt: null,
      })

      await repository.discard(other.id, patient.id)
      await expect(repository.findById(patient.id)).resolves.not.toBeNull()

      await repository.discard(organization.id, patient.id)
      await expect(repository.findById(patient.id)).resolves.toBeNull()
    })
  })
})
