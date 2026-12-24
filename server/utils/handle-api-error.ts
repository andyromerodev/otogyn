import { ZodError } from 'zod'
import { BusinessRuleError } from '../../src/domain/errors/business-rule-error'
import { NotFoundError } from '../../src/domain/errors/not-found-error'
import { logSafeError } from '../../src/infrastructure/logging/safe-error-log'

export interface ApiErrorEventContext {
  path?: string
  method?: string
}

const isH3Error = (error: object): boolean => {
  try {
    return (
      (error as { constructor?: { __h3_error__?: unknown } }).constructor?.__h3_error__ === true
    )
  } catch {
    return false
  }
}

const readNonEmptyString = (error: object, key: string): string | undefined => {
  try {
    const value = (error as Record<string, unknown>)[key]
    return typeof value === 'string' && value.length > 0 ? value : undefined
  } catch {
    return undefined
  }
}

const readRequestContext = (event?: ApiErrorEventContext): ApiErrorEventContext => {
  if (!event) return {}

  try {
    return { path: event.path, method: event.method }
  } catch {
    return {}
  }
}

// h3 drops every non-ASCII character from the status line, which the apps show
// to the user, so accents are removed first. `message` keeps the original text.
const readableError = (statusCode: number, message: string) =>
  createError({
    statusCode,
    statusMessage: message.normalize('NFD').replace(/[\u0300-\u036f]/g, ''),
    message,
  })

export const handleApiError = (error: unknown, event?: ApiErrorEventContext) => {
  const requestContext = readRequestContext(event)

  if (
    error &&
    typeof error === 'object' &&
    'statusCode' in error &&
    typeof error.statusCode === 'number'
  ) {
    if (error.statusCode >= 500) {
      logSafeError(error, {
        scope: 'handleApiError',
        event: 'unexpected_error',
        statusCode: error.statusCode,
        route: requestContext.path,
        method: requestContext.method,
      })
    }

    if (isH3Error(error)) {
      throw error
    }

    const statusMessage =
      readNonEmptyString(error, 'statusMessage') ?? readNonEmptyString(error, 'statusText')

    throw createError({
      statusCode: error.statusCode,
      statusMessage: statusMessage ?? 'Server Error',
      message: 'Server Error',
    })
  }

  if (error instanceof NotFoundError) {
    throw readableError(404, error.message)
  }

  if (error instanceof BusinessRuleError) {
    throw readableError(400, error.message)
  }

  if (error instanceof ZodError) {
    const firstIssue = error.issues[0]
    const field = firstIssue?.path.join('.') || 'campo'
    const message = firstIssue?.message ?? 'Validation failed.'
    throw readableError(400, `${field}: ${message}`)
  }

  // Expected 4xx errors are deterministic client outcomes; their messages can
  // contain patient input, so they are not logged.
  logSafeError(error, {
    scope: 'handleApiError',
    event: 'unexpected_error',
    statusCode: 500,
    route: requestContext.path,
    method: requestContext.method,
  })

  throw createError({
    statusCode: 500,
    statusMessage: 'Error inesperado del servidor.',
  })
}
