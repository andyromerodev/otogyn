import { describe, expect, it } from 'vitest'
import { isBrowserAuthRequest, sanitizeAuthResponseHeaders } from './browser-auth-headers'

const nativeRequestHeaders = () => new Headers({ authorization: 'Bearer signed.token' })

const responseHeadersWithToken = () => new Headers({
  'content-type': 'application/json',
  'set-auth-token': 'signed.token',
  'access-control-expose-headers': 'Content-Type, set-auth-token, X-Custom',
})

describe('browser auth headers', () => {
  it('treats native requests without browser headers as non-browser', () => {
    expect(isBrowserAuthRequest(nativeRequestHeaders())).toBe(false)
  })

  it('treats a Cookie header as a browser request', () => {
    expect(isBrowserAuthRequest(new Headers({ cookie: 'session=abc' }))).toBe(true)
    expect(isBrowserAuthRequest(new Headers({ cookie: '' }))).toBe(true)
  })

  it('treats an Origin header as a browser request', () => {
    expect(isBrowserAuthRequest(new Headers({ origin: 'https://otogyn.tamayoclinic.com' }))).toBe(true)
  })

  it('treats any Sec-Fetch-* header as a browser request', () => {
    expect(isBrowserAuthRequest(new Headers({ 'Sec-Fetch-Mode': 'cors' }))).toBe(true)
    expect(isBrowserAuthRequest(new Headers({ 'sec-fetch-site': 'same-origin' }))).toBe(true)
  })

  it('keeps set-auth-token and its exposure for native requests', () => {
    const sanitized = sanitizeAuthResponseHeaders(nativeRequestHeaders(), responseHeadersWithToken())

    expect(sanitized.get('set-auth-token')).toBe('signed.token')
    expect(sanitized.get('access-control-expose-headers')).toBe('Content-Type, set-auth-token, X-Custom')
  })

  it('removes set-auth-token and its exposure for browser requests without mutating input', () => {
    const original = responseHeadersWithToken()
    const browserRequests = [
      new Headers({ cookie: 'session=abc' }),
      new Headers({ origin: 'https://otogyn.tamayoclinic.com' }),
      new Headers({ 'sec-fetch-mode': 'cors' }),
    ]

    for (const requestHeaders of browserRequests) {
      const sanitized = sanitizeAuthResponseHeaders(requestHeaders, original)

      expect(sanitized.get('set-auth-token')).toBeNull()
      expect(sanitized.get('access-control-expose-headers')).toBe('Content-Type, X-Custom')
      expect(sanitized.get('content-type')).toBe('application/json')
    }

    expect(original.get('set-auth-token')).toBe('signed.token')
    expect(original.get('access-control-expose-headers')).toBe('Content-Type, set-auth-token, X-Custom')
  })

  it('removes Access-Control-Expose-Headers when it only exposes set-auth-token', () => {
    const responseHeaders = new Headers({
      'set-auth-token': 'signed.token',
      'access-control-expose-headers': 'Set-Auth-Token',
    })

    const sanitized = sanitizeAuthResponseHeaders(new Headers({ cookie: 'session=abc' }), responseHeaders)

    expect(sanitized.get('set-auth-token')).toBeNull()
    expect(sanitized.get('access-control-expose-headers')).toBeNull()
  })
})
