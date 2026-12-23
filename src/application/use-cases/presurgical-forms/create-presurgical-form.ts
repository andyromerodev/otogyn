import type { PatientRepository } from '../../../domain/repositories/patient-repository'
import type { PresurgicalFormRepository } from '../../../domain/repositories/presurgical-form-repository'
import type { PresurgicalAnswers } from '../../../domain/entities/presurgical-form'

export interface CreatePresurgicalFormInput {
  fullName: string
  documentId: string
  birthDate: string | null
  phone: string
  email: string | null
  emergencyContact: string | null
  emergencyRelation: string | null
  proposedProcedure: string
  scheduledDateAndFacility: string | null
  attendingDoctor: string | null
  weightKg: number | null
  heightCm: number | null
  occupation: string | null
  answers: PresurgicalAnswers
  declarantName: string
  declarantDocumentId: string
}

export class CreatePresurgicalFormUseCase {
  constructor(
    private readonly patientRepository: PatientRepository,
    private readonly presurgicalFormRepository: PresurgicalFormRepository,
    private readonly consentTextVersion: string,
  ) {}

  async execute(input: {
    organizationId: string
    form: CreatePresurgicalFormInput
  }): Promise<{ id: string }> {
    const { form } = input
    const phone = form.phone.trim()
    const email = form.email?.trim() || null

    // Solo se vincula en silencio con telefono y correo exactos; el DNI escrito
    // por el paciente no esta verificado, asi que no se usa para vincular.
    const matchedPatient = await this.patientRepository.findByExactPhoneAndEmail(
      input.organizationId,
      phone,
      email,
    )

    const now = new Date()
    const saved = await this.presurgicalFormRepository.create({
      id: crypto.randomUUID(),
      organizationId: input.organizationId,
      patientId: matchedPatient?.id ?? null,

      fullName: form.fullName.trim(),
      documentId: form.documentId.trim(),
      birthDate: form.birthDate,
      phone,
      email,
      emergencyContact: form.emergencyContact,
      emergencyRelation: form.emergencyRelation,

      proposedProcedure: form.proposedProcedure.trim(),
      scheduledDateAndFacility: form.scheduledDateAndFacility,
      attendingDoctor: form.attendingDoctor,
      weightKg: form.weightKg,
      heightCm: form.heightCm,
      occupation: form.occupation,

      answers: form.answers,

      declarantName: form.declarantName.trim(),
      declarantDocumentId: form.declarantDocumentId.trim(),
      consentAcceptedAt: now,
      consentTextVersion: this.consentTextVersion,

      status: 'pending_review',

      createdAt: now,
      updatedAt: now,
    })

    return { id: saved.id }
  }
}
