import { requireAuthorizedUser } from '../../../utils/authorization'
import { handleApiError } from '../../../utils/handle-api-error'
import { serverServiceLocator } from '../../../utils/server-service-locator'

export default defineEventHandler(async (event) => {
  try {
    const session = await requireAuthorizedUser(event, 'availability:write')
    const slotId = getRouterParam(event, 'id')

    if (!slotId) {
      throw createError({
        statusCode: 400,
        statusMessage: 'Falta el identificador del bloqueo.',
      })
    }

    await serverServiceLocator.availability.deleteBlockedSlotUseCase.execute({
      id: slotId,
      organizationId: session.organizationId,
    })

    return { success: true }
  } catch (error) {
    handleApiError(error, event)
  }
})
