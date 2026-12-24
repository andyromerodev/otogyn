import { BusinessRuleError } from '../../../domain/errors/business-rule-error'
import type { Payment } from '../../../domain/entities/payment'
import type { AppointmentRepository } from '../../../domain/repositories/appointment-repository'
import type { ConsultationRepository } from '../../../domain/repositories/consultation-repository'
import type { PatientRepository } from '../../../domain/repositories/patient-repository'
import type { PaymentRepository } from '../../../domain/repositories/payment-repository'
import type { PaymentUpdateInput } from '../../dto/payment'

export interface UpdatePaymentUseCaseInput extends PaymentUpdateInput {
  organizationId: string
}

export class UpdatePaymentUseCase {
  constructor(
    private readonly paymentRepository: PaymentRepository,
    private readonly appointmentRepository: AppointmentRepository,
    private readonly patientRepository: PatientRepository,
    private readonly consultationRepository: ConsultationRepository,
  ) {}

  async execute(input: UpdatePaymentUseCaseInput): Promise<Payment> {
    const existing = await this.paymentRepository.findById(input.id)

    if (!existing || existing.organizationId !== input.organizationId) {
      throw new BusinessRuleError('Pago no encontrado.')
    }

    if (input.amount !== undefined && input.amount <= 0) {
      throw new BusinessRuleError('El monto del pago debe ser mayor a cero.')
    }

    const concept = input.concept?.trim()

    if (concept !== undefined && !concept) {
      throw new BusinessRuleError('El concepto del pago es obligatorio.')
    }

    await this.assertLinkedRecordsBelongToOrganization(input)

    return this.paymentRepository.update({
      id: input.id,
      patientId: input.patientId,
      appointmentId: input.appointmentId,
      consultationId: input.consultationId,
      amount: input.amount,
      method: input.method,
      concept,
      paidAt: input.paidAt,
      notes: input.notes,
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
