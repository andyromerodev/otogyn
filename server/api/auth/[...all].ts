import { toWebRequest } from 'h3'
import { sanitizeAuthResponseHeaders } from '~~/src/application/utils/auth/browser-auth-headers'
import { getBetterAuth } from '~~/src/infrastructure/auth/better-auth'
import { logSafeError, sanitizeRoute } from '~~/src/infrastructure/logging/safe-error-log'

export default defineEventHandler(async (event) => {
  const auth = getBetterAuth()

  if (!auth) {
    console.error('[auth][server] request rejected because auth is not configured', {
      path: sanitizeRoute(event.path),
      method: event.method,
      hasDatabaseUrl: Boolean(process.env.DATABASE_URL),
      hasAuthSecret: Boolean(process.env.AUTH_SECRET),
    })

    throw createError({
      statusCode: 503,
      statusMessage: 'La autenticacion no esta configurada.',
    })
  }

  try {
    const request = toWebRequest(event)
    const response = await auth.handler(request)
    // El plugin bearer agrega set-auth-token en su hook after; se filtra sobre la
    // respuesta final para cubrir sign-in y refresco de sesion.
    const sanitizedHeaders = sanitizeAuthResponseHeaders(request.headers, response.headers)

    if (sanitizedHeaders === response.headers) {
      return response
    }

    return new Response(response.body, {
      status: response.status,
      statusText: response.statusText,
      headers: sanitizedHeaders,
    })
  } catch (error) {
    logSafeError(error, {
      scope: 'auth',
      event: 'request failed',
      route: event.path,
      method: event.method,
    })

    throw createError({
      statusCode: 500,
      statusMessage: 'Server Error',
    })
  }
})
