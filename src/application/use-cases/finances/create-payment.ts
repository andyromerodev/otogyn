import { BusinessRuleError } from '../../../domain/errors/business-rule-error'
import type { Payment } from '../../../domain/entities/payment'
import type { AppointmentRepository } from '../../../domain/repositories/appointment-repository'
import type { ConsultationRepository } from '../../../domain/repositories/consultation-repository'
import type { PatientRepository } from '../../../domain/repositories/patient-repository'
import type { PaymentRepository } from '../../../domain/repositories/payment-repository'
import type { PaymentMutationInput } from '../../dto/payment'

export interface CreatePaymentInput extends PaymentMutationInput {
  organizationId: string
  createdBy: string
}

export class CreatePaymentUseCase {
  constructor(
    private readonly paymentRepository: PaymentRepository,
    private readonly appointmentRepository: AppointmentRepository,
    private readonly patientRepository: PatientRepository,
    private readonly consultationRepository: ConsultationRepository,
  ) {}

  async execute(input: CreatePaymentInput): Promise<Payment> {
    if (input.amount <= 0) {
      throw new BusinessRuleError('El monto del pago debe ser mayor a cero.')
    }

    const concept = input.concept.trim()

    if (!concept) {
      throw new BusinessRuleError('El concepto del pago es obligatorio.')
    }

    await this.assertLinkedRecordsBelongToOrganization(input)

    if (input.appointmentId) {
      const existingPayment = await this.paymentRepository.findByAppointmentId({
        organizationId: input.organizationId,
        appointmentId: input.appointmentId,
      })

      if (existingPayment) {
        throw new BusinessRuleError('Esta cita ya tiene un pago registrado.')
      }
    }

    const now = new Date()

    return this.paymentRepository.create({
      id: crypto.randomUUID(),
      organizationId: input.organizationId,
      patientId: input.patientId ?? null,
      appointmentId: input.appointmentId ?? null,
      consultationId: input.consultationId ?? null,
      amount: input.amount,
      method: input.method,
      concept,
      paidAt: input.paidAt,
      notes: input.notes ?? null,
      createdBy: input.createdBy,
      createdAt: now,
      updatedAt: now,
    })
  }

  private async assertLinkedRecordsBelongToOrganization(input: {
    organizationId: string
    patientId?: string | null
    appointmentId?: string | null
    consultationId?: string | null
  }): Promise<void> {
    if (input.appointmentId) {
      const appointment = await this.appointmentRepository.findById(input.appointmentId)

      if (!appointment || appointment.organizationId !== input.organizationId) {
        throw new BusinessRuleError('Cita no encontrada.')
      }
    }

    if (input.patientId) {
      const patient = await this.patientRepository.findById(input.patientId)

      if (!patient || patient.organizationId !== input.organizationId) {
        throw new BusinessRuleError('Paciente no encontrado.')
      }
    }

    if (input.consultationId) {
      const consultation = await this.consultationRepository.findById(
        input.consultationId,
        input.organizationId,
      )

      if (!consultation || consultation.organizationId !== input.organizationId) {
        throw new BusinessRuleError('Consulta no encontrada.')
      }
    }
  }
}
