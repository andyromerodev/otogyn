import { BusinessRuleError } from '../../domain/errors/business-rule-error'
import type { MedicalService } from '../../domain/entities/medical-service'
import type { ServiceRepository, UpdateServiceInput } from '../../domain/repositories/service-repository'

export interface UpdateServiceUseCaseInput extends UpdateServiceInput {
  organizationId: string
}

export class UpdateServiceUseCase {
  constructor(private readonly serviceRepository: ServiceRepository) {}

  async execute(input: UpdateServiceUseCaseInput): Promise<MedicalService> {
    const existing = await this.serviceRepository.findById(input.id)

    if (!existing || existing.organizationId !== input.organizationId) {
      throw new BusinessRuleError('Servicio no encontrado.')
    }

    if (input.defaultDurationMinutes !== undefined && input.defaultDurationMinutes <= 0) {
      throw new BusinessRuleError('La duracion del servicio debe ser mayor a cero.')
    }

    return this.serviceRepository.update({
      id: input.id,
      name: input.name,
      description: input.description,
      defaultDurationMinutes: input.defaultDurationMinutes,
      price: input.price,
      isActive: input.isActive,
    })
  }
}
