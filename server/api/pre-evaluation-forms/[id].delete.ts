import { requireAuthorizedUser } from '../../utils/authorization'
import { handleApiError } from '../../utils/handle-api-error'
import { serverServiceLocator } from '../../utils/server-service-locator'

export default defineEventHandler(async (event) => {
  try {
    const session = await requireAuthorizedUser(event, 'pre_evaluation_forms:write')
    const formId = getRouterParam(event, 'id')

    if (!formId) {
      throw createError({
        statusCode: 400,
        statusMessage: 'Falta el identificador del formulario de pre-evaluacion.',
      })
    }

    await serverServiceLocator.preEvaluationForms.deletePreEvaluationFormUseCase.execute({
      formId,
      organizationId: session.organizationId,
    })

    return {
      success: true,
    }
  } catch (error) {
    handleApiError(error, event)
  }
})
