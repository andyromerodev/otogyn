import { z } from 'zod'
import { requireAuthorizedUser } from '../../../utils/authorization'
import { handleApiError } from '../../../utils/handle-api-error'
import { serverServiceLocator } from '../../../utils/server-service-locator'

const toggleSchema = z.object({
  isActive: z.boolean(),
})

export default defineEventHandler(async (event) => {
  try {
    const session = await requireAuthorizedUser(event, 'availability:write')
    const availabilityId = getRouterParam(event, 'id')

    if (!availabilityId) {
      throw createError({
        statusCode: 400,
        statusMessage: 'Falta el identificador del horario.',
      })
    }

    const payload = await readBody(event)
    const { isActive } = toggleSchema.parse(payload)

    return await serverServiceLocator.availability.toggleAvailabilityActiveUseCase.execute({
      id: availabilityId,
      organizationId: session.organizationId,
      isActive,
    })
  } catch (error) {
    handleApiError(error, event)
  }
})
