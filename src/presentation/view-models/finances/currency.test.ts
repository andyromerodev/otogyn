import { describe, expect, it } from 'vitest'

import { formatCurrency } from './currency'

describe('formatCurrency', () => {
  it('formats amounts in Peruvian soles', () => {
    expect(formatCurrency(1234.5).replace(/\s/g, ' ')).toBe('S/ 1,234.50')
  })

  it('keeps the sign of negative balances', () => {
    expect(formatCurrency(-20).replace(/\s/g, ' ')).toBe('-S/ 20.00')
  })
})
