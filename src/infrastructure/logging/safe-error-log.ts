export type SafeLogLevel = 'warn' | 'error'

export interface SafeErrorLogOptions {
  scope: string
  event: string
  level?: SafeLogLevel
  route?: unknown
  method?: unknown
  statusCode?: unknown
}

export interface SafeErrorLogEntry {
  level: SafeLogLevel
  scope: string
  event: string
  route?: string
  method?: string
  statusCode?: number
  errorClass: string
  databaseErrorCode?: string
  constraintName?: string
  stackFrames: string[]
}

const MAX_CAUSE_DEPTH = 5
const MAX_STACK_FRAMES = 50
const SAFE_IDENTIFIER = /^[A-Za-z_$][A-Za-z0-9_$]*$/
const SAFE_ERROR_CODE = /^[A-Za-z0-9_]{1,64}$/
const SAFE_CONSTRAINT = /^[A-Za-z0-9_.$-]{1,128}$/
const FRAME_LINE = /^\s+at\s+\S/

const isRecord = (value: unknown): value is Record<string, unknown> =>
  typeof value === 'object' && value !== null

const safeRead = (target: unknown, key: string): unknown => {
  if (!isRecord(target)) return undefined

  try {
    return target[key]
  } catch {
    return undefined
  }
}

const getErrorClass = (error: unknown): string => {
  try {
    const source = error instanceof Error ? error : isRecord(error) ? error : null

    if (source) {
      const constructor = safeRead(source, 'constructor')
      if (typeof constructor === 'function' && SAFE_IDENTIFIER.test(constructor.name)) {
        return constructor.name
      }

      const name = safeRead(source, 'name')
      if (typeof name === 'string' && SAFE_IDENTIFIER.test(name)) {
        return name
      }
    }

    if (error === null) return 'Null'
    return typeof error === 'object' ? 'Object' : typeof error
  } catch {
    return 'Unknown'
  }
}

const normalizeErrorCode = (value: unknown): string | undefined => {
  const candidate =
    typeof value === 'number' && Number.isFinite(value) ? String(value) : value

  if (typeof candidate !== 'string') return undefined

  const trimmed = candidate.trim()
  return SAFE_ERROR_CODE.test(trimmed) ? trimmed : undefined
}

const normalizeConstraint = (value: unknown): string | undefined => {
  if (typeof value !== 'string') return undefined

  const trimmed = value.trim()
  return SAFE_CONSTRAINT.test(trimmed) ? trimmed : undefined
}

const findDatabaseDetails = (error: unknown): Pick<SafeErrorLogEntry, 'databaseErrorCode' | 'constraintName'> => {
  const details: Pick<SafeErrorLogEntry, 'databaseErrorCode' | 'constraintName'> = {}
  const seen = new Set<object>()
  let current: unknown = error

  for (let depth = 0; depth < MAX_CAUSE_DEPTH && isRecord(current); depth += 1) {
    if (seen.has(current)) break
    seen.add(current)

    if (!details.databaseErrorCode) {
      const code = normalizeErrorCode(safeRead(current, 'code'))
      if (code) details.databaseErrorCode = code
    }

    if (!details.constraintName) {
      const constraint = normalizeConstraint(
        safeRead(current, 'constraint') ?? safeRead(current, 'constraint_name'),
      )
      if (constraint) details.constraintName = constraint
    }

    current = safeRead(current, 'cause')
  }

  return details
}

const extractStackFrames = (error: unknown): string[] => {
  try {
    if (!(error instanceof Error) && !isRecord(error)) return []

    const stackValue = safeRead(error, 'stack')
    if (typeof stackValue !== 'string') return []

    let stack = stackValue
    const message = safeRead(error, 'message')
    const name = safeRead(error, 'name')

    if (typeof message === 'string' && message.length > 0) {
      const namedPrefix = typeof name === 'string' && name.length > 0 ? `${name}: ${message}` : undefined
      const prefix = namedPrefix && stack.startsWith(namedPrefix)
        ? namedPrefix
        : stack.startsWith(message)
          ? message
          : undefined

      if (prefix) {
        stack = stack.slice(prefix.length)
      } else {
        const messageIndex = stack.indexOf(message)
        if (messageIndex >= 0) {
          stack = stack.slice(0, messageIndex) + stack.slice(messageIndex + message.length)
        }
      }
    }

    const lines = stack.replace(/\s+$/, '').split(/\r?\n/)
    const frames: string[] = []

    // Frames are the trailing contiguous block; everything before it is the
    // error header and message, which may contain query text or patient data.
    for (let index = lines.length - 1; index >= 0; index -= 1) {
      const line = lines[index] ?? ''
      if (!FRAME_LINE.test(line)) break
      frames.unshift(line.trim())
      if (frames.length >= MAX_STACK_FRAMES) break
    }

    return frames
  } catch {
    return []
  }
}

const sanitizeLabel = (value: string): string =>
  stripControlCharacters(value).trim().slice(0, 160)

const stripControlCharacters = (value: string): string => {
  let result = ''

  for (const character of value) {
    const code = character.charCodeAt(0)
    if (code >= 0x20 && code !== 0x7f) {
      result += character
    }
  }

  return result
}

export const sanitizeRoute = (value: unknown): string | undefined => {
  if (typeof value !== 'string') return undefined

  const pathname = value.split(/[?#]/, 1)[0] ?? ''
  const cleaned = stripControlCharacters(pathname)
  if (!cleaned) return undefined
  return cleaned.slice(0, 256)
}

const sanitizeMethod = (value: unknown): string | undefined => {
  if (typeof value !== 'string') return undefined

  const method = value.trim().toUpperCase()
  return /^[A-Z]{1,16}$/.test(method) ? method : undefined
}

const sanitizeStatus = (value: unknown): number | undefined => {
  if (typeof value !== 'number' || !Number.isInteger(value)) return undefined
  return value >= 100 && value <= 599 ? value : undefined
}

export const buildSafeErrorLog = (
  error: unknown,
  options: SafeErrorLogOptions,
): SafeErrorLogEntry => {
  const entry: SafeErrorLogEntry = {
    level: options.level ?? 'error',
    scope: sanitizeLabel(options.scope) || 'app',
    event: sanitizeLabel(options.event) || 'error',
    errorClass: getErrorClass(error),
    stackFrames: extractStackFrames(error),
  }

  const route = sanitizeRoute(options.route)
  if (route) entry.route = route

  const method = sanitizeMethod(options.method)
  if (method) entry.method = method

  const statusCode = sanitizeStatus(options.statusCode)
  if (statusCode !== undefined) entry.statusCode = statusCode

  Object.assign(entry, findDatabaseDetails(error))

  return entry
}

export const logSafeError = (error: unknown, options: SafeErrorLogOptions): void => {
  try {
    const entry = buildSafeErrorLog(error, options)
    const line = JSON.stringify(entry)

    if (entry.level === 'warn') {
      console.warn(line)
    } else {
      console.error(line)
    }
  } catch {
    // Logging must never change the outcome of the request.
  }
}
