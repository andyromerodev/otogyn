import { APP_TIME_ZONE, formatLocalDate, parseLocalDate } from '../../../application/utils/date/local-date'

const formatter = new Intl.DateTimeFormat('es-MX', {
  year: 'numeric',
  month: 'short',
  day: 'numeric',
  timeZone: APP_TIME_ZONE,
})

// Older records stored the picked day as UTC midnight, which is the day before in the clinic.
const isLegacyDateOnly = (date: Date) => date.getTime() % 86_400_000 === 0

export const formatFinanceDate = (value: Date | string) => {
  const date = new Date(value)

  return formatter.format(isLegacyDateOnly(date) ? parseLocalDate(date.toISOString().slice(0, 10)) : date)
}

export const toFinanceTimestamp = (dateInput: string) => parseLocalDate(dateInput).toISOString()

export const todayFinanceDateInput = () => formatLocalDate(new Date())
