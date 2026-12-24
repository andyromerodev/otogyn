import { describe, expect, it } from 'vitest'
import { appointmentSchema } from './appointment'

const ID = '3f2b8c1a-9d4e-4f6a-8b7c-1a2b3c4d5e6f'
const valid = { patientId: ID, serviceId: ID, professionalId: ID, startAt: '2030-01-15T10:00' }

describe('appointmentSchema identifiers', () => {
  it('accepts UUIDs and a missing professional', () => {
    expect(appointmentSchema.safeParse(valid).success).toBe(true)
    expect(appointmentSchema.safeParse({ ...valid, professionalId: null }).success).toBe(true)
  })

  it.each(['patientId', 'serviceId', 'professionalId'])('rejects a %s that is not a UUID', (field) => {
    expect(appointmentSchema.safeParse({ ...valid, [field]: 'abc' }).success).toBe(false)
  })
})
