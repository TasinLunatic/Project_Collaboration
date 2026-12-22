<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  LayoutDashboard,
  FolderKanban,
  ChartColumn,
  LogOut,
  Plus,
  KanbanSquare
} from 'lucide-vue-next'
import { useAuthStore } from '@/stores/auth'
import authService from '@/services/auth.service'
import projectService from '@/services/project.service'
import UserAvatar from '@/components/common/UserAvatar.vue'
import { PROJECT_STATUS_META } from '@/utils/constants'

/**
 * Premium sidebar navigation (Linear/Notion-inspired):
 * - Lucide icons, active pills, hover micro-animations
 * - collapsible to an icon rail (width animates; labels fade via v-if)
 * - live project shortcuts with status dots
 * - profile section: click navigates straight to Settings (plain button —
 *   no dropdown/tooltip wrappers that can swallow the click), plus a
 *   dedicated log-out button
 * Shared by the desktop aside and the mobile drawer.
 */
const props = defineProps({
  collapsed: { type: Boolean, default: false }
})

const emit = defineEmits(['navigate'])

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const workspaceItems = [
  { path: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { path: '/projects', label: 'My Projects', icon: FolderKanban },
  { path: '/analytics', label: 'Analytics', icon: ChartColumn }
]

const projects = ref([])

async function loadProjects() {
  try {
    projects.value = await projectService.list()
  } catch {
    projects.value = [] // navigation must never fail loudly
  }
}
onMounted(loadProjects)
watch(() => route.fullPath, loadProjects)

/** Mirrors the backend creation rule (decision D11). */
const canCreate = computed(
  () => projects.value.length === 0 || projects.value.some((p) => p.myRole === 'TEAM_LEADER')
)

const activePath = computed(() => {
  const p = route.path
  if (p.startsWith('/projects') || p.startsWith('/documents')) return '/projects'
  return p
})

function isActive(path) {
  return activePath.value === path
}

function isProjectActive(id) {
  return route.params.id === String(id)
}

function statusColor(project) {
  return (PROJECT_STATUS_META[project.status] || {}).color || '#475467'
}

function go(path) {
  router.push(path)
  emit('navigate')
}

async function logout() {
  try {
    await authService.logout()
  } catch {
    // stateless logout: even if the call fails, the client discards the token
  }
  auth.clearSession()
  ElMessage.success('Logged out')
  emit('navigate')
  router.push({ name: 'login' })
}
</script>

<template>
  <div class="sidebar" :class="{ collapsed }">
    <!-- brand -->
    <el-tooltip content="KanbanFlow" placement="right" :disabled="!collapsed" :show-after="300">
      <div class="brand" @click="go('/dashboard')">
        <span class="logo-mark"><KanbanSquare :size="16" :stroke-width="2" /></span>
        <span v-if="!collapsed" class="brand-name">KanbanFlow</span>
      </div>
    </el-tooltip>

    <nav class="sections">
      <!-- workspace -->
      <div class="section">
        <div v-if="!collapsed" class="section-label">Workspace</div>
        <div v-else class="section-divider"></div>

        <el-tooltip
          v-for="item in workspaceItems"
          :key="item.path"
          :content="item.label"
          placement="right"
          :disabled="!collapsed"
          :show-after="300"
        >
          <button
            class="nav-item"
            :class="{ 'is-active': isActive(item.path) }"
            @click="go(item.path)"
          >
            <component :is="item.icon" :size="17" :stroke-width="1.9" class="nav-icon" />
            <span v-if="!collapsed" class="nav-label">{{ item.label }}</span>
          </button>
        </el-tooltip>
      </div>

      <!-- project shortcuts -->
      <div class="section">
        <div class="section-head">
          <span v-if="!collapsed" class="section-label">Projects</span>
          <button
            v-if="!collapsed && canCreate"
            class="add-project"
            title="New project"
            @click="go('/projects/new')"
          >
            <Plus :size="14" :stroke-width="2" />
          </button>
          <div v-else-if="collapsed" class="section-divider"></div>
        </div>

        <p v-if="!collapsed && projects.length === 0" class="projects-empty">No projects yet</p>

        <el-tooltip
          v-for="p in projects"
          :key="p.id"
          :content="p.name"
          placement="right"
          :disabled="!collapsed"
          :show-after="300"
        >
          <button
            class="nav-item project-item"
            :class="{ 'is-active': isProjectActive(p.id) }"
            @click="go('/projects/' + p.id)"
          >
            <span class="status-dot" :style="{ background: statusColor(p) }"></span>
            <span v-if="!collapsed" class="nav-label">{{ p.name }}</span>
          </button>
        </el-tooltip>
      </div>
    </nav>

    <!-- profile section: plain button -> Settings (click reliability over wrappers) -->
    <div class="profile">
      <div class="profile-row">
        <button
          class="profile-chip"
          :title="collapsed ? auth.fullName : undefined"
          @click="go('/settings')"
        >
          <UserAvatar
            :name="auth.fullName"
            :user-id="auth.userId"
            :size="30"
            class="profile-avatar"
          />
          <span v-if="!collapsed" class="profile-meta">
            <span class="profile-name">{{ auth.fullName }}</span>
            <span class="profile-sub">Settings & profile</span>
          </span>
        </button>
        <el-tooltip v-if="!collapsed" content="Log out" placement="top" :show-after="300">
          <button class="logout-btn" aria-label="Log out" @click="logout">
            <LogOut :size="15" :stroke-width="1.9" />
          </button>
        </el-tooltip>
      </div>
      <div v-if="!collapsed" class="version-caption">KanbanFlow · v1.0</div>
    </div>
  </div>
</template>

<style scoped>
.sidebar {
  display: flex;
  flex-direction: column;
  height: 100%;
  padding: 10px 10px 12px;
  overflow: hidden;
}

/* ---------- brand ---------- */
.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 6px 8px 14px;
  cursor: pointer;
  user-select: none;
}
.collapsed .brand {
  justify-content: center;
  padding: 6px 0 14px;
}
.logo-mark {
  width: 30px;
  height: 30px;
  border-radius: 9px;
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  box-shadow: 0 2px 10px rgba(99, 102, 241, 0.35);
  color: #fff;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.brand-name {
  font-weight: 700;
  font-size: 15px;
  letter-spacing: -0.02em;
  white-space: nowrap;
}

/* ---------- sections ---------- */
.sections {
  flex: 1;
  overflow-y: auto;
  overflow-x: hidden;
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding-right: 2px;
}
.section {
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.section-label {
  font-size: 10.5px;
  font-weight: 600;
  letter-spacing: 0.06em;
  text-transform: uppercase;
  color: var(--ink-4);
  padding: 0 10px 5px;
  white-space: nowrap;
}
.section-divider {
  height: 1px;
  background: var(--line);
  margin: 2px 10px 4px;
}
.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 19px;
}
.add-project {
  border: none;
  background: transparent;
  color: var(--ink-4);
  width: 20px;
  height: 20px;
  border-radius: 6px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  margin-right: 6px;
  transition: background-color 0.15s ease, color 0.15s ease;
}
.add-project:hover {
  background: var(--surface-2);
  color: var(--brand);
}

/* ---------- nav items ---------- */
.nav-item {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  border: none;
  background: transparent;
  color: var(--ink-2);
  font-family: inherit;
  font-size: 13.5px;
  font-weight: 500;
  padding: 7px 10px;
  border-radius: 8px;
  cursor: pointer;
  text-align: left;
  white-space: nowrap;
  overflow: hidden;
  transition: background-color 0.15s ease, color 0.15s ease, transform 0.15s ease;
}
.collapsed .nav-item {
  justify-content: center;
  padding: 8px 0;
}
.nav-item:hover {
  background: var(--surface-2);
  color: var(--ink);
  transform: translateX(2px);
}
.collapsed .nav-item:hover {
  transform: none;
}
.nav-icon {
  color: var(--ink-3);
  flex-shrink: 0;
  transition: color 0.15s ease, transform 0.15s ease;
}
.nav-item:hover .nav-icon {
  color: var(--ink);
  transform: scale(1.08);
}
.nav-item.is-active {
  background: var(--brand-soft);
  color: var(--brand);
  font-weight: 600;
}
.nav-item.is-active .nav-icon {
  color: var(--brand);
}
.nav-label {
  overflow: hidden;
  text-overflow: ellipsis;
}

/* ---------- project shortcuts ---------- */
.project-item {
  font-size: 13px;
  font-weight: 450;
  padding: 5px 10px;
}
.project-item .status-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  flex-shrink: 0;
}
.project-item.is-active {
  background: var(--surface-2);
  color: var(--ink);
}
.collapsed .project-item {
  padding: 7px 0;
}
.projects-empty {
  font-size: 12px;
  color: var(--ink-4);
  padding: 2px 10px;
  margin: 0;
}

/* ---------- profile ---------- */
.profile {
  border-top: 1px solid var(--line);
  margin-top: 10px;
  padding-top: 10px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.collapsed .profile {
  border-top: none;
  margin-top: 4px;
  padding-top: 4px;
}
.profile-row {
  display: flex;
  align-items: center;
  gap: 4px;
}
.profile-chip {
  display: flex;
  align-items: center;
  gap: 9px;
  flex: 1;
  min-width: 0;
  padding: 6px 8px;
  border: none;
  background: transparent;
  border-radius: 10px;
  cursor: pointer;
  transition: background-color 0.15s ease;
  font-family: inherit;
  text-align: left;
}
.collapsed .profile-chip {
  justify-content: center;
  padding: 6px 0;
}
.profile-chip:hover {
  background: var(--surface-2);
}
.profile-avatar {
  background: var(--brand);
  color: #fff;
  font-size: 12px;
  flex-shrink: 0;
}
.profile-meta {
  display: flex;
  flex-direction: column;
  min-width: 0;
}
.profile-name {
  font-size: 13px;
  font-weight: 600;
  color: var(--ink);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.profile-sub {
  font-size: 11px;
  color: var(--ink-4);
}
.logout-btn {
  width: 30px;
  height: 30px;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: var(--ink-4);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  flex-shrink: 0;
  transition: background-color 0.15s ease, color 0.15s ease;
}
.logout-btn:hover {
  background: var(--danger-soft);
  color: var(--danger);
}
.version-caption {
  font-size: 10.5px;
  color: var(--ink-4);
  padding: 0 8px;
  white-space: nowrap;
}
</style>
