import { BusinessRuleError } from '../../../domain/errors/business-rule-error'
import type { PresurgicalForm } from '../../../domain/entities/presurgical-form'
import type { PresurgicalFormRepository } from '../../../domain/repositories/presurgical-form-repository'

export class MarkPresurgicalFormReviewedUseCase {
  constructor(private readonly presurgicalFormRepository: PresurgicalFormRepository) {}

  async execute(input: { formId: string; organizationId: string }): Promise<PresurgicalForm> {
    const form = await this.presurgicalFormRepository.findById(input.formId, input.organizationId)

    if (!form) {
      throw new BusinessRuleError('Formulario prequirurgico no encontrado.')
    }

    return this.presurgicalFormRepository.update({
      ...form,
      status: 'reviewed',
      updatedAt: new Date(),
    })
  }
}
