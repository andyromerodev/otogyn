import { describe, expect, it, vi } from 'vitest'
import { formatFinanceDate, todayFinanceDateInput, toFinanceTimestamp } from './finance-date'

describe('finance dates', () => {
  it('saves the picked day as midnight in the clinic time zone', () => {
    expect(toFinanceTimestamp('2026-07-12')).toBe('2026-07-12T05:00:00.000Z')
  })

  it('shows the clinic day of a timestamp', () => {
    expect(formatFinanceDate('2026-07-12T05:00:00.000Z')).toContain('12')
    // 21:00 in Lima is already the next day in UTC.
    expect(formatFinanceDate('2026-07-13T02:00:00.000Z')).toContain('12')
  })

  it('shows the picked day of records saved as UTC midnight', () => {
    expect(formatFinanceDate('2026-07-12T00:00:00.000Z')).toContain('12')
  })

  it('offers today in the clinic time zone as the default date', () => {
    vi.useFakeTimers()
    vi.setSystemTime(new Date('2026-07-13T02:00:00.000Z'))

    expect(todayFinanceDateInput()).toBe('2026-07-12')

    vi.useRealTimers()
  })
})
