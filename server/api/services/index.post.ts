import { serviceSchema } from '../../../src/presentation/validators/service'
import { requireAuthorizedUser } from '../../utils/authorization'
import { handleApiError } from '../../utils/handle-api-error'
import { serverServiceLocator } from '../../utils/server-service-locator'

export default defineEventHandler(async (event) => {
  try {
    const session = await requireAuthorizedUser(event, 'services:write')
    const payload = await readBody(event)

    console.info('[services][create] request received', {
      organizationId: session.organizationId,
      role: session.role,
      hasName: typeof payload?.name === 'string' && payload.name.trim().length > 0,
      defaultDurationMinutes: payload?.defaultDurationMinutes,
      hasPrice: payload?.price !== null && payload?.price !== undefined && payload?.price !== '',
      isActive: payload?.isActive,
    })

    const input = serviceSchema.parse(payload)
    const service = await serverServiceLocator.services.createServiceUseCase.execute({
      organizationId: session.organizationId,
      name: input.name,
      description: input.description ?? null,
      defaultDurationMinutes: input.defaultDurationMinutes,
      price: input.price ?? null,
      isActive: input.isActive,
    })

    console.info('[services][create] created', {
      serviceId: service.id,
      organizationId: service.organizationId,
      isActive: service.isActive,
    })

    return service
  } catch (error) {
    handleApiError(error, event)
  }
})
