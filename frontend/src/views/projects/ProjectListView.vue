<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Search, LayoutGrid, List, Plus } from 'lucide-vue-next'
import projectService from '@/services/project.service'
import ProjectCard from '@/components/projects/ProjectCard.vue'
import ProjectListRow from '@/components/projects/ProjectListRow.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import { errorMessage } from '@/services/http'

const router = useRouter()

const loading = ref(true)
const error = ref('')
const projects = ref([])

const search = ref('')
const statusFilter = ref('ALL')
const viewMode = ref(localStorage.getItem('kanban_projects_view') === 'list' ? 'list' : 'grid')

const statusTabs = [
  { key: 'ALL', label: 'All' },
  { key: 'ACTIVE', label: 'Started' },
  { key: 'ARCHIVED', label: 'On Hold' },
  { key: 'COMPLETED', label: 'Completed' }
]

/** Mirrors the backend creation rule (decision D11). */
const canCreate = computed(
  () => projects.value.length === 0 || projects.value.some((p) => p.myRole === 'TEAM_LEADER')
)

const counts = computed(() => {
  const c = { ALL: projects.value.length, ACTIVE: 0, ARCHIVED: 0, COMPLETED: 0 }
  projects.value.forEach((p) => {
    if (c[p.status] !== undefined) c[p.status]++
  })
  return c
})

const filtered = computed(() => {
  const q = search.value.trim().toLowerCase()
  return projects.value.filter((p) => {
    if (statusFilter.value !== 'ALL' && p.status !== statusFilter.value) return false
    if (!q) return true
    return [p.name, p.category, p.description]
      .some((v) => (v || '').toLowerCase().includes(q))
  })
})

function setView(mode) {
  viewMode.value = mode
  localStorage.setItem('kanban_projects_view', mode)
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    projects.value = await projectService.list()
  } catch (e) {
    error.value = errorMessage(e, 'Could not load projects')
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div>
    <!-- heading -->
    <div class="projects-heading">
      <div>
        <h1 class="page-title">Projects</h1>
        <p class="page-subtitle">
          {{ projects.length }} project{{ projects.length === 1 ? '' : 's' }} ·
          everything you lead, joined, or advise
        </p>
      </div>
      <el-button v-if="canCreate" type="primary" @click="router.push({ name: 'project-new' })">
        <Plus :size="15" :stroke-width="2" class="btn-icon" />
        Add Project
      </el-button>
    </div>

    <!-- toolbar: search + status tabs + view toggle -->
    <div class="toolbar">
      <el-input
        v-model="search"
        placeholder="Search projects..."
        clearable
        class="search"
      >
        <template #prefix>
          <Search :size="15" :stroke-width="1.9" />
        </template>
      </el-input>

      <div class="tabs" role="tablist" aria-label="Filter by status">
        <button
          v-for="t in statusTabs"
          :key="t.key"
          class="tab"
          :class="{ active: statusFilter === t.key }"
          role="tab"
          :aria-selected="statusFilter === t.key"
          @click="statusFilter = t.key"
        >
          {{ t.label }}
          <span class="count mono">{{ counts[t.key] }}</span>
        </button>
      </div>

      <div class="view-toggle" role="group" aria-label="View mode">
        <button
          class="vt"
          :class="{ active: viewMode === 'grid' }"
          title="Grid view"
          aria-label="Grid view"
          @click="setView('grid')"
        >
          <LayoutGrid :size="15" :stroke-width="1.9" />
        </button>
        <button
          class="vt"
          :class="{ active: viewMode === 'list' }"
          title="List view"
          aria-label="List view"
          @click="setView('list')"
        >
          <List :size="15" :stroke-width="1.9" />
        </button>
      </div>
    </div>

    <!-- content -->
    <div v-if="error" class="page-card">
      <EmptyState title="Could not load projects" :description="error">
        <el-button @click="load">Retry</el-button>
      </EmptyState>
    </div>

    <div v-else-if="loading" class="page-card">
      <el-skeleton :rows="4" animated />
    </div>

    <div v-else-if="projects.length === 0" class="page-card">
      <EmptyState
        title="No projects yet"
        description="Create your first project to start collaborating."
      >
        <el-button type="primary" @click="router.push({ name: 'project-new' })">
          Create a project
        </el-button>
      </EmptyState>
    </div>

    <template v-else>
      <!-- grid view -->
      <div v-if="viewMode === 'grid' && filtered.length" class="project-grid">
        <ProjectCard v-for="p in filtered" :key="p.id" :project="p" />
      </div>

      <!-- list view -->
      <div v-else-if="viewMode === 'list' && filtered.length" class="page-card project-rows">
        <ProjectListRow v-for="p in filtered" :key="p.id" :project="p" />
      </div>

      <!-- filter/search empty state -->
      <div v-if="filtered.length === 0" class="page-card">
        <EmptyState
          title="No projects match"
          description="Try a different search or clear the status filter."
        >
          <el-button @click="search = ''; statusFilter = 'ALL'">Clear filters</el-button>
        </EmptyState>
      </div>
    </template>
  </div>
</template>

<style scoped>
.projects-heading {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 18px;
}
.btn-icon {
  margin-right: 6px;
  vertical-align: -2px;
}

/* ---------- toolbar ---------- */
.toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 16px;
}
.search {
  width: 240px;
  flex-shrink: 0;
}
.search :deep(.el-input__wrapper) {
  border-radius: 99px;
}
.tabs {
  display: flex;
  align-items: center;
  gap: 4px;
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 99px;
  padding: 3px;
}
.tab {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  border: none;
  background: transparent;
  color: var(--ink-3);
  font-family: inherit;
  font-size: 12.5px;
  font-weight: 550;
  padding: 6px 12px;
  border-radius: 99px;
  cursor: pointer;
  transition: background-color 0.15s ease, color 0.15s ease;
}
.tab:hover {
  color: var(--ink);
}
.tab.active {
  background: var(--ink);
  color: var(--bg);
}
.tab.active .count {
  color: var(--bg);
}
.tab .count {
  font-size: 11px;
  font-weight: 600;
  background: var(--surface-2);
  border-radius: 99px;
  padding: 0 6px;
  min-width: 18px;
  text-align: center;
  color: var(--ink-4);
}
.tab.active .count {
  background: rgba(255, 255, 255, 0.16);
}
html.dark .tab.active {
  background: #f4f4f6;
  color: #0e0e11;
}
html.dark .tab.active .count {
  color: #0e0e11;
  background: rgba(0, 0, 0, 0.08);
}
.view-toggle {
  margin-left: auto;
  display: flex;
  gap: 2px;
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 99px;
  padding: 3px;
}
.vt {
  width: 30px;
  height: 28px;
  border: none;
  border-radius: 99px;
  background: transparent;
  color: var(--ink-4);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: background-color 0.15s ease, color 0.15s ease;
}
.vt:hover {
  color: var(--ink-2);
}
.vt.active {
  background: var(--brand-soft);
  color: var(--brand);
}

/* ---------- views ---------- */
.project-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(310px, 1fr));
  gap: 16px;
}
.project-rows {
  padding: 6px;
  display: flex;
  flex-direction: column;
}

@media (max-width: 700px) {
  .search {
    width: 100%;
  }
  .view-toggle {
    margin-left: 0;
  }
}
</style>
