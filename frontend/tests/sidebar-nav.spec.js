import { describe, expect, it, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createRouter, createMemoryHistory } from 'vue-router'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'

vi.mock('@/services/project.service', () => ({
  default: {
    list: vi.fn(async () => [
      { id: 1, name: 'Alpha Project', status: 'ACTIVE', myRole: 'TEAM_LEADER' },
      { id: 2, name: 'Beta Project', status: 'COMPLETED', myRole: 'MEMBER' }
    ])
  }
}))
vi.mock('@/services/auth.service', () => ({
  default: {
    logout: vi.fn(async () => ({}))
  }
}))

import SidebarNav from '@/components/layout/SidebarNav.vue'

const Dummy = { template: '<div />' }

async function mountAt(path, props = {}) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/dashboard', component: Dummy },
      { path: '/projects', component: Dummy },
      { path: '/projects/:id', component: Dummy },
      { path: '/analytics', component: Dummy },
      { path: '/settings', component: Dummy },
      { path: '/login', component: Dummy }
    ]
  })
  router.push(path)
  await router.isReady()

  localStorage.setItem('kanban_token', 'tok')
  localStorage.setItem(
    'kanban_user',
    JSON.stringify({ id: 1, username: 'alice', fullName: 'Alice Rahman' })
  )
  const pinia = createPinia()

  const wrapper = mount(SidebarNav, {
    props,
    global: { plugins: [ElementPlus, pinia, router] }
  })
  await flushPromises()
  return { wrapper, router }
}

describe('SidebarNav', () => {
  beforeEach(() => {
    localStorage.clear()
  })

  it('renders the workspace items', async () => {
    const { wrapper } = await mountAt('/dashboard')
    const labels = wrapper.findAll('.nav-item .nav-label').map((n) => n.text())
    expect(labels).toEqual(expect.arrayContaining(['Dashboard', 'My Projects', 'Analytics']))
  })

  it('marks the active route', async () => {
    const { wrapper } = await mountAt('/dashboard')
    const active = wrapper.find('.nav-item.is-active')
    expect(active.exists()).toBe(true)
    expect(active.find('.nav-label').text()).toBe('Dashboard')
  })

  it('renders project shortcuts with status dots', async () => {
    const { wrapper } = await mountAt('/dashboard')
    expect(wrapper.text()).toContain('Alpha Project')
    expect(wrapper.text()).toContain('Beta Project')
    expect(wrapper.findAll('.project-item').length).toBe(2)
    expect(wrapper.findAll('.project-item .status-dot').length).toBe(2)
  })

  it('navigates and emits on click', async () => {
    const { wrapper, router } = await mountAt('/projects')
    const dashboardItem = wrapper
      .findAll('.nav-item')
      .find((n) => n.find('.nav-label').text() === 'Dashboard')
    await dashboardItem.trigger('click')
    await flushPromises()

    expect(router.currentRoute.value.path).toBe('/dashboard')
    expect(wrapper.emitted('navigate')).toBeTruthy()
  })

  it('hides labels in collapsed mode', async () => {
    const { wrapper } = await mountAt('/dashboard', { collapsed: true })
    expect(wrapper.findAll('.nav-label').length).toBe(0)
    expect(wrapper.text()).not.toContain('Dashboard')
    // nav items and project shortcuts are still there (icon rail)
    expect(wrapper.findAll('.nav-item').length).toBe(5)
  })

  it('shows the profile chip with the user name', async () => {
    const { wrapper } = await mountAt('/dashboard')
    expect(wrapper.text()).toContain('Alice Rahman')
    expect(wrapper.find('.profile-avatar').exists()).toBe(true)
  })

  it('clicking the profile chip navigates straight to Settings', async () => {
    const { wrapper, router } = await mountAt('/dashboard')
    await wrapper.find('.profile-chip').trigger('click')
    await flushPromises()

    expect(router.currentRoute.value.path).toBe('/settings')
    expect(wrapper.emitted('navigate')).toBeTruthy()
  })

  it('exposes a dedicated log-out button (expanded mode)', async () => {
    const { wrapper } = await mountAt('/dashboard')
    expect(wrapper.find('.logout-btn').exists()).toBe(true)
  })

  it('hides the log-out button in collapsed mode', async () => {
    const { wrapper } = await mountAt('/dashboard', { collapsed: true })
    expect(wrapper.find('.logout-btn').exists()).toBe(false)
  })
})
