import { describe, expect, it, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createRouter, createMemoryHistory } from 'vue-router'
import ElementPlus from 'element-plus'

const sampleProjects = [
  {
    id: 1,
    name: 'Alpha Project',
    description: 'A test project',
    category: 'Web',
    status: 'ACTIVE',
    myRole: 'TEAM_LEADER',
    leaderName: 'Alice',
    advisorNames: ['Prof. Smith'],
    memberCount: 3,
    deadline: '2026-12-31',
    tasks: { total: 5, completed: 2, overdue: 1, completionRate: 40.0 }
  },
  {
    id: 2,
    name: 'Beta Project',
    description: 'Finished long ago',
    category: 'Mobile',
    status: 'COMPLETED',
    myRole: 'MEMBER',
    leaderName: 'Bob',
    advisorNames: [],
    memberCount: 2,
    deadline: '2026-06-01',
    tasks: { total: 8, completed: 8, overdue: 0, completionRate: 100.0 }
  },
  {
    id: 3,
    name: 'Gamma Project',
    description: 'Parked for now',
    category: null,
    status: 'ARCHIVED',
    myRole: 'MEMBER',
    leaderName: 'Carol',
    advisorNames: [],
    memberCount: 2,
    deadline: '2026-09-15',
    tasks: { total: 3, completed: 1, overdue: 0, completionRate: 33.3 }
  }
]

const { list } = vi.hoisted(() => ({ list: vi.fn(async () => sampleProjects) }))
vi.mock('@/services/project.service', () => ({
  default: { list },
  list
}))

import ProjectListView from '@/views/projects/ProjectListView.vue'

const Dummy = { template: '<div />' }

async function mountView() {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/projects', component: Dummy },
      { path: '/projects/:id', component: Dummy },
      { path: '/projects/new', component: Dummy }
    ]
  })
  router.push('/projects')
  await router.isReady()

  const wrapper = mount(ProjectListView, {
    global: { plugins: [ElementPlus, router] }
  })
  await flushPromises()
  return { wrapper, router }
}

describe('ProjectListView', () => {
  beforeEach(() => {
    localStorage.clear()
  })

  it('renders the heading, status tabs and Add Project button', async () => {
    const { wrapper } = await mountView()

    expect(wrapper.find('.page-title').text()).toBe('Projects')
    expect(wrapper.findAll('.tab').length).toBe(4)
    expect(wrapper.find('.tab').text()).toContain('All')
    // one project is TEAM_LEADER -> creation allowed
    expect(wrapper.text()).toContain('Add Project')
  })

  it('shows all projects in grid view by default', async () => {
    const { wrapper } = await mountView()
    expect(wrapper.findAll('.project-grid > *').length).toBe(3)
  })

  it('filters by search text', async () => {
    const { wrapper } = await mountView()
    await wrapper.find('input').setValue('gamma')
    await flushPromises()

    expect(wrapper.findAll('.project-grid > *').length).toBe(1)
    expect(wrapper.text()).toContain('Gamma Project')
  })

  it('filters by status tab', async () => {
    const { wrapper } = await mountView()
    const tabs = wrapper.findAll('.tab')
    const completedTab = tabs.find((t) => t.text().includes('Completed'))
    await completedTab.trigger('click')
    await flushPromises()

    expect(wrapper.findAll('.project-grid > *').length).toBe(1)
    expect(wrapper.text()).toContain('Beta Project')
    expect(completedTab.classes()).toContain('active')
  })

  it('shows an empty state when nothing matches', async () => {
    const { wrapper } = await mountView()
    await wrapper.find('input').setValue('does-not-exist')
    await flushPromises()

    expect(wrapper.text()).toContain('No projects match')
  })

  it('switches to list view and persists the choice', async () => {
    const { wrapper } = await mountView()
    const listToggle = wrapper.findAll('.vt').find((b) => b.attributes('title') === 'List view')
    await listToggle.trigger('click')
    await flushPromises()

    expect(wrapper.find('.project-rows').exists()).toBe(true)
    expect(wrapper.findAll('.project-rows .project-row-item').length).toBe(3)
    expect(localStorage.getItem('kanban_projects_view')).toBe('list')
  })

  it('hides Add Project when the user cannot create projects', async () => {
    list.mockResolvedValueOnce(sampleProjects.map((p) => ({ ...p, myRole: 'MEMBER' })))

    const { wrapper } = await mountView()
    expect(wrapper.text()).not.toContain('Add Project')
  })
})
