import { ref } from 'vue'

/**
 * Dark / light theme state (Change Request 1).
 * One module-level ref is shared by every component and the charts, so a
 * toggle re-renders the whole app. The choice persists in localStorage and
 * falls back to the OS preference on first visit.
 */
const isDark = ref(false)

export function useTheme() {
  function apply(dark) {
    isDark.value = dark
    document.documentElement.classList.toggle('dark', dark)
    localStorage.setItem('kanban_theme', dark ? 'dark' : 'light')
  }

  /** Called once from main.js BEFORE mounting (avoids a flash of wrong theme). */
  function initTheme() {
    const saved = localStorage.getItem('kanban_theme')
    if (saved) {
      apply(saved === 'dark')
    } else {
      const prefersDark =
        typeof window.matchMedia === 'function' &&
        window.matchMedia('(prefers-color-scheme: dark)').matches
      apply(Boolean(prefersDark))
    }
  }

  function toggleTheme() {
    apply(!isDark.value)
  }

  return { isDark, initTheme, toggleTheme }
}
