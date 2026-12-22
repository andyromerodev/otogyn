import type { ErrorLogger, ErrorLogContext } from '../../application/ports/error-logger'
import { logSafeError } from './safe-error-log'

export class SafeErrorLogger implements ErrorLogger {
  log(error: unknown, context: ErrorLogContext): void {
    logSafeError(error, {
      scope: context.scope,
      event: context.event,
      route: context.route,
      method: context.method,
      statusCode: context.statusCode,
    })
  }
}
