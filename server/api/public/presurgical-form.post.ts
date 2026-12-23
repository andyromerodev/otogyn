import { presurgicalFormSchema } from '../../../src/presentation/validators/presurgical-form'
import { handleApiError } from '../../utils/handle-api-error'
import { getPublicContext } from '../../utils/get-public-context'
import { validatePublicHoneypot, validatePublicSecurityToken } from '../../utils/public-security'
import { serverServiceLocator } from '../../utils/server-service-locator'

export default defineEventHandler(async (event) => {
  try {
    const { organizationId } = await getPublicContext()
    const payload = await readBody(event)
    const input = presurgicalFormSchema.parse(payload)
    const { publicSecurityToken, website, consentAccepted, ...form } = input
    void consentAccepted // validado como `true` por el esquema; el consentimiento se registra con fecha y version
    validatePublicSecurityToken(publicSecurityToken, 'presurgical')
    validatePublicHoneypot(website)

    return await serverServiceLocator.presurgicalForms.createPresurgicalFormUseCase.execute({
      organizationId,
      form,
    })
  } catch (error) {
    handleApiError(error, event)
  }
})
