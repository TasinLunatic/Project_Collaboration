import { describe, expect, it, beforeEach, vi } from 'vitest'
import { setActivePinia, createPinia } from 'pinia'
import { useAuthStore } from '@/stores/auth'
import authService from '@/services/auth.service'

vi.mock('@/services/auth.service', () => ({
  default: {
    login: vi.fn(async ({ username }) => ({
      token: 'tok-123',
      user: { id: 1, username, fullName: 'Test User' }
    })),
    register: vi.fn(async () => ({
      token: 'tok-456',
      user: { id: 2, username: 'newbie', fullName: 'New User' }
    })),
    me: vi.fn(async () => ({ id: 2, username: 'newbie', fullName: 'New User', email: 'n@x.com' }))
  }
}))

describe('auth store', () => {
  beforeEach(() => {
    localStorage.clear()
    setActivePinia(createPinia())
  })

  it('starts unauthenticated with no stored session', () => {
    const store = useAuthStore()
    expect(store.isAuthenticated).toBe(false)
    expect(store.user).toBeNull()
  })

  it('login stores the token and user, including in localStorage', async () => {
    const store = useAuthStore()
    await store.login({ username: 'alice', password: 'Passw0rd!' })

    expect(store.isAuthenticated).toBe(true)
    expect(store.token).toBe('tok-123')
    expect(store.fullName).toBe('Test User')
    expect(localStorage.getItem('kanban_token')).toBe('tok-123')
  })

  it('register also establishes a session', async () => {
    const store = useAuthStore()
    await store.register({ username: 'newbie' })

    expect(store.isAuthenticated).toBe(true)
    expect(store.user.username).toBe('newbie')
  })

  it('clearSession wipes state and storage', async () => {
    const store = useAuthStore()
    await store.login({ username: 'alice', password: 'Passw0rd!' })
    store.clearSession()

    expect(store.isAuthenticated).toBe(false)
    expect(store.user).toBeNull()
    expect(localStorage.getItem('kanban_token')).toBeNull()
  })

  it('fetchProfile refreshes the stored user', async () => {
    const store = useAuthStore()
    await store.fetchProfile()

    expect(store.user.email).toBe('n@x.com')
  })
})
