import type { Logger } from 'better-auth'
import { logSafeError } from './safe-error-log'

const isObjectLike = (value: unknown): value is object =>
  typeof value === 'object' && value !== null

const pickErrorCandidate = (message: unknown, args: readonly unknown[]): unknown => {
  if (message instanceof Error) return message

  for (const arg of args) {
    if (arg instanceof Error) return arg
  }

  for (const arg of args) {
    if (isObjectLike(arg)) return arg
  }

  return isObjectLike(message) ? message : undefined
}

export const createSafeBetterAuthLogger = (): Logger => ({
  level: 'error',
  log(level, message, ...args) {
    logSafeError(pickErrorCandidate(message, args), {
      level: level === 'warn' ? 'warn' : 'error',
      scope: 'better-auth',
      event: 'auth library error',
    })
  },
})
