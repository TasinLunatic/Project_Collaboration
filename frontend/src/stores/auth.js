import { defineStore } from 'pinia'
import authService from '@/services/auth.service'

/**
 * Session store. The JWT is kept in localStorage and sent as a Bearer header
 * (trade-off vs. cookies documented in docs/design/DESIGN.md §7). The token is
 * NOT stored in this Pinia state's serialized form beyond localStorage.
 */
export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('kanban_token') || '',
    user: JSON.parse(localStorage.getItem('kanban_user') || 'null')
  }),

  getters: {
    isAuthenticated: (state) => Boolean(state.token),
    fullName: (state) => state.user?.fullName || state.user?.username || 'User',
    userId: (state) => state.user?.id ?? null
  },

  actions: {
    setSession({ token, user }) {
      this.token = token
      this.user = user
      localStorage.setItem('kanban_token', token)
      localStorage.setItem('kanban_user', JSON.stringify(user))
    },

    async login(payload) {
      this.setSession(await authService.login(payload))
    },

    async register(payload) {
      this.setSession(await authService.register(payload))
    },

    async fetchProfile() {
      this.user = await authService.me()
      localStorage.setItem('kanban_user', JSON.stringify(this.user))
    },

    clearSession() {
      this.token = ''
      this.user = null
      localStorage.removeItem('kanban_token')
      localStorage.removeItem('kanban_user')
    }
  }
})
