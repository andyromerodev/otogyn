import { toWebRequest } from 'h3'
import { sanitizeAuthResponseHeaders } from '~~/src/application/utils/auth/browser-auth-headers'
import { getBetterAuth } from '~~/src/infrastructure/auth/better-auth'

export default defineEventHandler(async (event) => {
  const auth = getBetterAuth()

  if (!auth) {
    console.error('[auth][server] request rejected because auth is not configured', {
      path: event.path,
      method: event.method,
      hasDatabaseUrl: Boolean(process.env.DATABASE_URL),
      hasAuthSecret: Boolean(process.env.AUTH_SECRET),
    })

    throw createError({
      statusCode: 503,
      statusMessage: 'Authentication is not configured.',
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
    console.error('[auth][server] request failed', {
      path: event.path,
      method: event.method,
      error: error instanceof Error ? error.message : 'Unknown auth handler error',
    })

    throw error
  }
})
