// CORS solo para los endpoints publicos que consume el sitio de la clinica desde otro dominio.
// El resto de /api/public/* sigue siendo de mismo origen.
const CROSS_ORIGIN_PATHS = new Set(['/api/public/security-token', '/api/public/presurgical-form'])

const DEFAULT_ALLOWED_ORIGINS = [
  'https://tamayoclinic.com',
  'https://www.tamayoclinic.com',
  'https://erislaine.pages.dev',
]

function getAllowedOrigins(): string[] {
  const configured = process.env.PUBLIC_FORM_ALLOWED_ORIGINS?.split(',')
    .map((origin) => origin.trim())
    .filter(Boolean)

  return configured?.length ? configured : DEFAULT_ALLOWED_ORIGINS
}

export default defineEventHandler((event) => {
  const url = getRequestURL(event)
  if (!CROSS_ORIGIN_PATHS.has(url.pathname)) return

  const origin = getRequestHeader(event, 'origin')
  if (!origin || !getAllowedOrigins().includes(origin)) return

  setResponseHeaders(event, {
    'Access-Control-Allow-Origin': origin,
    'Access-Control-Allow-Methods': 'GET, POST, OPTIONS',
    'Access-Control-Allow-Headers': 'Content-Type',
    'Access-Control-Max-Age': '600',
    Vary: 'Origin',
  })

  if (getMethod(event) === 'OPTIONS') {
    setResponseStatus(event, 204)
    return ''
  }
})
