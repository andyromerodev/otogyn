import { requireAuthorizedUser } from '../../../utils/authorization'
import { handleApiError } from '../../../utils/handle-api-error'
import { serverServiceLocator } from '../../../utils/server-service-locator'

export default defineEventHandler(async (event) => {
  try {
    const session = await requireAuthorizedUser(event, 'pre_evaluation_forms:write')
    const formId = getRouterParam(event, 'id')

    if (!formId) {
      throw createError({ statusCode: 400, statusMessage: 'Presurgical form id is required.' })
    }

    return await serverServiceLocator.presurgicalForms.markPresurgicalFormReviewedUseCase.execute({
      formId,
      organizationId: session.organizationId,
    })
  } catch (error) {
    handleApiError(error, event)
  }
})
