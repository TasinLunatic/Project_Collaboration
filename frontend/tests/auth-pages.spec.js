import { describe, expect, it, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createRouter, createMemoryHistory } from 'vue-router'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'

vi.mock('@/services/auth.service', () => ({
  default: {
    login: vi.fn(async () => ({ token: 'tok', user: { id: 1, username: 'alice', fullName: 'Alice' } })),
    register: vi.fn(async () => ({ token: 'tok', user: { id: 1, username: 'alice', fullName: 'Alice' } }))
  }
}))
vi.mock('@/services/social.service', () => ({
  default: {
    providers: vi.fn(async () => [
      { id: 'google', name: 'Google', enabled: false, note: null },
      { id: 'github', name: 'GitHub', enabled: false, note: null },
      { id: 'apple', name: 'Apple', enabled: false, note: 'Apple requires a developer account.' }
    ])
  }
}))

import LoginView from '@/views/auth/LoginView.vue'
import RegisterView from '@/views/auth/RegisterView.vue'
import AuthCallbackView from '@/views/auth/AuthCallbackView.vue'
import { useAuthStore } from '@/stores/auth'

const Dummy = { template: '<div />' }

async function makeRouter(initialPath) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/login', name: 'login', component: Dummy },
      { path: '/register', name: 'register', component: Dummy },
      { path: '/dashboard', name: 'dashboard', component: Dummy },
      { path: '/auth-callback', name: 'auth-callback', component: Dummy }
    ]
  })
  router.push(initialPath)
  await router.isReady()
  return router
}

async function mountView(component, path) {
  const router = await makeRouter(path)
  const wrapper = mount(component, {
    global: { plugins: [ElementPlus, createPinia(), router] },
    attachTo: document.body
  })
  await flushPromises()
  return { wrapper, router }
}

describe('auth pages', () => {
  beforeEach(() => {
    localStorage.clear()
  })

  it('login page renders the split-screen branding and all three social buttons', async () => {
    const { wrapper } = await mountView(LoginView, '/login')

    expect(wrapper.text()).toContain('Ship course projects with total clarity.')
    expect(wrapper.text()).toContain('Welcome back')

    const buttons = wrapper.findAll('.social-btn')
    expect(buttons.length).toBe(3)
    expect(buttons.map((b) => b.text())).toEqual(
      expect.arrayContaining([
        expect.stringContaining('Google'),
        expect.stringContaining('GitHub'),
        expect.stringContaining('Apple')
      ])
    )
    // the email form is still there
    expect(wrapper.find('input[autocomplete="username"]').exists()).toBe(true)
  })

  it('register page renders its form and social buttons', async () => {
    const { wrapper } = await mountView(RegisterView, '/register')

    expect(wrapper.text()).toContain('Create your account')
    expect(wrapper.findAll('.social-btn').length).toBe(3)
    expect(wrapper.find('input[placeholder="e.g. Tasin Rahman"]').exists()).toBe(true)
  })

  it('clicking a disabled social provider opens the setup dialog', async () => {
    const { wrapper } = await mountView(LoginView, '/login')

    const githubBtn = wrapper
      .findAll('.social-btn')
      .find((b) => b.text().includes('GitHub'))
    await githubBtn.trigger('click')
    await flushPromises()

    // dialog is teleported to the document body
    expect(document.body.textContent).toContain('Enable GitHub sign-in')
    expect(document.body.textContent).toContain('GITHUB_CLIENT_ID')
  })

  it('callback view stores the session from URL params and lands on the dashboard', async () => {
    localStorage.setItem('kanban_token', '')
    const userJson = btoa(JSON.stringify({ id: 7, username: 'oauth_user', fullName: 'OAuth User' }))
    const { router } = await mountView(AuthCallbackView, '/auth-callback?token=jwt-123&user=' + userJson)

    const auth = useAuthStore()
    expect(auth.token).toBe('jwt-123')
    expect(auth.user.username).toBe('oauth_user')
    await flushPromises()
    expect(router.currentRoute.value.name).toBe('dashboard')
  })
})
