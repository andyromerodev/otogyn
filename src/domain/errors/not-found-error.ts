import { BusinessRuleError } from './business-rule-error'

export class NotFoundError extends BusinessRuleError {
  constructor(message: string) {
    super(message)
    this.name = 'NotFoundError'
  }
}
