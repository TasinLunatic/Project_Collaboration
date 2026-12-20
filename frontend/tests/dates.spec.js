import { describe, expect, it } from 'vitest'
import { formatDate, formatDateTime, todayISO } from '@/utils/dates'

describe('dates utils', () => {
  it('formats a date-only string without timezone shifting', () => {
    expect(formatDate('2026-01-05')).toBe('05 Jan 2026')
  })

  it('formats an ISO datetime', () => {
    expect(formatDateTime('2026-01-05T10:30:00')).toContain('05 Jan 2026')
  })

  it('returns an em-dash for missing values', () => {
    expect(formatDate(null)).toBe('—')
    expect(formatDate(undefined)).toBe('—')
    expect(formatDate('')).toBe('—')
  })

  it('returns an em-dash for garbage input instead of NaN', () => {
    expect(formatDate('not-a-date')).toBe('—')
    expect(formatDateTime('not-a-date')).toBe('—')
  })

  it('todayISO returns a valid yyyy-MM-dd string', () => {
    expect(todayISO()).toMatch(/^\d{4}-\d{2}-\d{2}$/)
  })
})
