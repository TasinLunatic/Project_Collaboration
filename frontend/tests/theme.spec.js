import { describe, expect, it, beforeEach } from 'vitest'
import { useTheme } from '@/composables/useTheme'

describe('useTheme composable', () => {
  beforeEach(() => {
    localStorage.clear()
    document.documentElement.classList.remove('dark')
  })

  it('toggles the html.dark class and persists the choice', () => {
    const { isDark, toggleTheme } = useTheme()

    expect(isDark.value).toBe(false)

    toggleTheme()
    expect(isDark.value).toBe(true)
    expect(document.documentElement.classList.contains('dark')).toBe(true)
    expect(localStorage.getItem('kanban_theme')).toBe('dark')

    toggleTheme()
    expect(isDark.value).toBe(false)
    expect(document.documentElement.classList.contains('dark')).toBe(false)
    expect(localStorage.getItem('kanban_theme')).toBe('light')
  })

  it('initTheme respects a saved dark preference', () => {
    localStorage.setItem('kanban_theme', 'dark')

    const { initTheme, isDark } = useTheme()
    initTheme()

    expect(isDark.value).toBe(true)
    expect(document.documentElement.classList.contains('dark')).toBe(true)
  })

  it('initTheme falls back to light when nothing is saved and the OS is light', () => {
    // jsdom has no matchMedia -> treated as "no dark preference"
    const { initTheme, isDark } = useTheme()
    initTheme()

    expect(isDark.value).toBe(false)
    expect(document.documentElement.classList.contains('dark')).toBe(false)
  })
})
