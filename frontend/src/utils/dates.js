/** Date formatting helpers. Backend dates arrive as 'yyyy-MM-dd' or ISO datetimes. */

/** '2026-01-05' -> '05 Jan 2026' (local timezone, no shifting). */
export function formatDate(value) {
  if (!value) return '—'
  const iso = value.length === 10 ? value + 'T00:00:00' : value
  const date = new Date(iso)
  if (Number.isNaN(date.getTime())) return '—'
  return date.toLocaleDateString('en-GB', {
    day: '2-digit',
    month: 'short',
    year: 'numeric'
  })
}

/** ISO datetime -> '05 Jan 2026, 14:30'. */
export function formatDateTime(value) {
  if (!value) return '—'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return '—'
  return date.toLocaleString('en-GB', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit'
  })
}

/** Today's date as 'yyyy-MM-dd' in local time (used for default picker values). */
export function todayISO() {
  const now = new Date()
  const local = new Date(now.getTime() - now.getTimezoneOffset() * 60000)
  return local.toISOString().slice(0, 10)
}
