export type RequestHeaders = Pick<Headers, 'get' | 'keys'>

export const isBrowserAuthRequest = (headers: RequestHeaders): boolean => {
  if (headers.get('cookie') !== null || headers.get('origin') !== null) {
    return true
  }

  for (const name of headers.keys()) {
    if (name.toLowerCase().startsWith('sec-fetch-')) {
      return true
    }
  }

  return false
}

export const sanitizeAuthResponseHeaders = (
  requestHeaders: RequestHeaders,
  responseHeaders: Headers,
): Headers => {
  if (!isBrowserAuthRequest(requestHeaders)) {
    return responseHeaders
  }

  const sanitized = new Headers(responseHeaders)
  sanitized.delete('set-auth-token')

  const exposeHeaders = sanitized.get('access-control-expose-headers')

  if (exposeHeaders !== null) {
    const remainingHeaders = exposeHeaders
      .split(',')
      .map((header) => header.trim())
      .filter((header) => header.length > 0 && header.toLowerCase() !== 'set-auth-token')

    if (remainingHeaders.length > 0) {
      sanitized.set('access-control-expose-headers', remainingHeaders.join(', '))
    } else {
      sanitized.delete('access-control-expose-headers')
    }
  }

  return sanitized
}
