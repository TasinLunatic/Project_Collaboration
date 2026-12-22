import { ref } from 'vue'

/**
 * Global avatar version: bumped after any profile-picture upload/removal so
 * EVERY UserAvatar in the app (sidebar, team, kanban, comments, settings)
 * reloads — otherwise avatars that already failed to load would stay stuck
 * on initials forever.
 */
export const avatarVersion = ref(0)

export function bumpAvatarVersion() {
  avatarVersion.value++
}

/**
 * Builds the protected avatar URL. The backend decides who may see it
 * (the user or project-mates); the frontend only needs the user id.
 */
export function avatarUrl(userId, version = 0) {
  const base = import.meta.env.VITE_API_BASE_URL || '/api/v1'
  const query = version ? `?v=${version}` : ''
  return `${base}/users/${userId}/avatar${query}`
}
