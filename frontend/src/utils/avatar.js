/**
 * Builds the protected avatar URL. The backend decides who may see it
 * (the user or project-mates); the frontend only needs the user id.
 * `version` is bumped after an upload so a replaced picture reloads.
 */
export function avatarUrl(userId, version = 0) {
  const base = import.meta.env.VITE_API_BASE_URL || '/api/v1'
  const query = version ? `?v=${version}` : ''
  return `${base}/users/${userId}/avatar${query}`
}
