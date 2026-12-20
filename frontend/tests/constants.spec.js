import { describe, expect, it } from 'vitest'
import {
  KANBAN_COLUMNS,
  TASK_STATUS_META,
  TASK_STATUS_CHART_COLORS,
  PRIORITY_META,
  ROLE_META,
  formatBytes
} from '@/utils/constants'

describe('kanban constants', () => {
  it('has exactly the three mandatory statuses in workflow order', () => {
    expect(KANBAN_COLUMNS).toEqual(['TODO', 'IN_PROGRESS', 'COMPLETED'])
  })

  it('every status has display metadata', () => {
    KANBAN_COLUMNS.forEach((s) => {
      expect(TASK_STATUS_META[s].label).toBeTruthy()
      expect(TASK_STATUS_META[s].color).toMatch(/^#[0-9a-f]{6}$/i)
    })
  })

  it('chart colors are valid hex', () => {
    Object.values(TASK_STATUS_CHART_COLORS).forEach((c) => {
      expect(c).toMatch(/^#[0-9a-f]{6}$/i)
    })
  })

  it('all priorities have labels', () => {
    expect(PRIORITY_META.LOW.label).toBe('Low')
    expect(PRIORITY_META.MEDIUM.label).toBe('Medium')
    expect(PRIORITY_META.HIGH.label).toBe('High')
    expect(PRIORITY_META.URGENT.label).toBe('Urgent')
  })

  it('all three roles have labels', () => {
    expect(ROLE_META.TEAM_LEADER.label).toBeTruthy()
    expect(ROLE_META.MEMBER.label).toBeTruthy()
    expect(ROLE_META.FACULTY_ADVISOR.label).toBeTruthy()
  })

  it('formats byte sizes', () => {
    expect(formatBytes(500)).toBe('500 B')
    expect(formatBytes(2048)).toBe('2.0 KB')
    expect(formatBytes(5 * 1024 * 1024)).toBe('5.0 MB')
    expect(formatBytes(null)).toBe('—')
  })
})
