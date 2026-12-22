import type { DoctorAvailability } from '../../../domain/entities/doctor-availability'
import type { AvailabilityRepository, UpdateAvailabilityInput } from '../../../domain/repositories/availability-repository'

export interface UpdateAvailabilityUseCaseInput extends UpdateAvailabilityInput {
  organizationId: string
}

export class UpdateAvailabilityUseCase {
  constructor(private readonly availabilityRepository: AvailabilityRepository) {}

  execute(id: string, input: UpdateAvailabilityUseCaseInput): Promise<DoctorAvailability> {
    const { organizationId, ...updateInput } = input
    return this.availabilityRepository.updateAvailability(id, organizationId, updateInput)
  }
}
