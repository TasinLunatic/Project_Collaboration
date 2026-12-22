/**
 * Display metadata for the domain enums. Colors follow the validated status
 * palette (docs/design/DESIGN.md §8 + dataviz skill reference): status colors
 * always ship with a text label / icon — never color alone.
 */

export const KANBAN_COLUMNS = ['TODO', 'IN_PROGRESS', 'COMPLETED']

export const TASK_STATUS_META = {
  TODO: { label: 'To Do', color: '#475467', bg: '#eef0f6' },
  IN_PROGRESS: { label: 'In Progress', color: '#b45309', bg: '#fdf0dd' },
  COMPLETED: { label: 'Completed', color: '#067647', bg: '#e6f4ed' }
}

// Chart fill colors (status palette, validated 2026-12-20)
export const TASK_STATUS_CHART_COLORS = {
  TODO: '#64748b',
  IN_PROGRESS: '#fbb315',
  COMPLETED: '#0aac23',
  OVERDUE: '#dc3c3d'
}

export const PRIORITY_META = {
  LOW: { label: 'Low', color: '#475467', bg: '#eef0f6' },
  MEDIUM: { label: 'Medium', color: '#1d4ed8', bg: '#e8effd' },
  HIGH: { label: 'High', color: '#b45309', bg: '#fdf0dd' },
  URGENT: { label: 'Urgent', color: '#b42318', bg: '#fdebe9' }
}

/**
 * Display labels use the product vocabulary ("Started" / "On Hold") while the
 * backend enum values stay ACTIVE / ARCHIVED — presentation-only relabel.
 */
export const PROJECT_STATUS_META = {
  ACTIVE: { label: 'Started', color: '#067647', bg: '#e6f4ed' },
  COMPLETED: { label: 'Completed', color: '#4338ca', bg: '#eef0ff' },
  ARCHIVED: { label: 'On Hold', color: '#475467', bg: '#eef0f6' }
}

export const ROLE_META = {
  TEAM_LEADER: { label: 'Team Leader', color: '#4338ca', bg: '#eef0ff' },
  MEMBER: { label: 'Member', color: '#1d4ed8', bg: '#e8effd' },
  FACULTY_ADVISOR: { label: 'Faculty Advisor', color: '#0f766e', bg: '#e0f2f1' }
}

export const DOCUMENT_CATEGORY_META = {
  REQUIREMENT_SPECIFICATION: 'Requirement Specification',
  DESIGN_DOCUMENT: 'Design Document',
  TEST_REPORT: 'Test Report',
  PROJECT_REPORT: 'Project Report',
  PRESENTATION: 'Presentation',
  OTHER: 'Other'
}

/** Formats a byte size for display. */
export function formatBytes(bytes) {
  if (bytes == null) return '—'
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`
}

/** Mirrors the backend whitelist (backend remains the source of truth). */
export const ALLOWED_DOCUMENT_EXTENSIONS = [
  'pdf',
  'doc',
  'docx',
  'xls',
  'xlsx',
  'ppt',
  'pptx',
  'txt',
  'md',
  'zip',
  'png',
  'jpg',
  'jpeg'
]

/** Mirrors app.upload.max-size-bytes (default 10 MB). */
export const MAX_UPLOAD_SIZE_BYTES = 10 * 1024 * 1024

/**
 * Chart chrome per theme (status FILL colors stay constant — they carry the
 * task state and always ship with labels; the INK/grid adapts to the surface).
 */
export const CHART_THEME = {
  light: {
    ink: '#0f172a',
    inkSecondary: '#64748b',
    grid: '#e5e8f0',
    axis: '#d5dae6',
    segmentGap: '#ffffff',
    tooltipBg: '#ffffff',
    tooltipBorder: '#d5dae6'
  },
  dark: {
    ink: '#f4f4f6',
    inkSecondary: '#a1a1ab',
    grid: '#26262e',
    axis: '#3f3f46',
    segmentGap: '#17171b',
    tooltipBg: '#1f1f25',
    tooltipBorder: '#2f2f38'
  }
}
