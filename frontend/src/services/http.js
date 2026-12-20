import axios from 'axios'
import { ElMessage } from 'element-plus'

/**
 * Shared Axios instance: attaches the JWT, redirects to login on 401,
 * and extracts backend error messages for the views.
 */
const http = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api/v1',
  timeout: 30000
})

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('kanban_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem('kanban_token')
      localStorage.removeItem('kanban_user')
      if (!window.location.pathname.startsWith('/login')) {
        window.location.assign('/login')
      }
    } else if (!error.response) {
      ElMessage.error('Cannot reach the server. Is the backend running?')
    }
    return Promise.reject(error)
  }
)

/** The backend's human-readable error message, with a fallback. */
export function errorMessage(error, fallback = 'Something went wrong') {
  const fieldErrors = error?.response?.data?.fieldErrors
  if (fieldErrors && typeof fieldErrors === 'object') {
    const first = Object.values(fieldErrors)[0]
    if (first) return first
  }
  return error?.response?.data?.message || fallback
}

export default http
