export interface ErrorLogContext {
  scope: string
  event: string
  route?: string
  method?: string
  statusCode?: number
}

export interface ErrorLogger {
  log(error: unknown, context: ErrorLogContext): void
}
