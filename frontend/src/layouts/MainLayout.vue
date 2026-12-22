<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import authService from '@/services/auth.service'
import { useTheme } from '@/composables/useTheme'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const { isDark, toggleTheme } = useTheme()

const isMobile = ref(window.innerWidth < 900)
const drawerOpen = ref(false)

const onResize = () => {
  isMobile.value = window.innerWidth < 900
}
onMounted(() => window.addEventListener('resize', onResize))
onBeforeUnmount(() => window.removeEventListener('resize', onResize))

const menuItems = [
  { path: '/dashboard', label: 'Dashboard', icon: 'Odometer' },
  { path: '/projects', label: 'My Projects', icon: 'Folder' },
  { path: '/analytics', label: 'Analytics', icon: 'TrendCharts' },
  { path: '/profile', label: 'Profile', icon: 'User' }
]

const activeMenu = computed(() =>
  route.path.startsWith('/projects') || route.path.startsWith('/documents')
    ? '/projects'
    : route.path
)

const breadcrumbs = computed(() => {
  const map = {
    dashboard: ['Dashboard'],
    projects: ['My Projects'],
    'project-new': ['My Projects', 'New Project'],
    'project-edit': ['My Projects', 'Edit Project'],
    'project-detail': ['My Projects', 'Project'],
    'document-detail': ['My Projects', 'Documents'],
    analytics: ['Analytics'],
    profile: ['Profile']
  }
  return map[route.name] || []
})

function navigate(path) {
  router.push(path)
  drawerOpen.value = false
}

async function handleCommand(command) {
  if (command === 'profile') {
    router.push({ name: 'profile' })
    return
  }
  if (command === 'logout') {
    try {
      await authService.logout()
    } catch {
      // stateless logout: even if the call fails, the client discards the token
    }
    auth.clearSession()
    ElMessage.success('Logged out')
    router.push({ name: 'login' })
  }
}
</script>

<template>
  <el-container class="app-shell">
    <!-- desktop sidebar -->
    <el-aside v-if="!isMobile" width="228px" class="app-aside">
      <div class="app-logo">
        <span class="logo-mark"><el-icon :size="16"><DataBoard /></el-icon></span>
        KanbanFlow
      </div>
      <el-menu :default-active="activeMenu" class="app-menu" router>
        <el-menu-item v-for="item in menuItems" :key="item.path" :index="item.path">
          <el-icon :size="16"><component :is="item.icon" /></el-icon>
          <span>{{ item.label }}</span>
        </el-menu-item>
      </el-menu>
      <div class="aside-footer">
        <div class="aside-user" @click="router.push({ name: 'profile' })">
          <el-avatar :size="26" class="aside-avatar">{{ (auth.fullName || '?')[0] }}</el-avatar>
          <div class="aside-user-meta">
            <div class="aside-user-name">{{ auth.fullName }}</div>
            <div class="aside-user-role">Signed in</div>
          </div>
        </div>
        <div class="version-caption">KanbanFlow · v1.0</div>
      </div>
    </el-aside>

    <!-- mobile drawer -->
    <el-drawer v-model="drawerOpen" direction="ltr" size="248px" :with-header="false">
      <div class="app-logo">
        <span class="logo-mark"><el-icon :size="16"><DataBoard /></el-icon></span>
        KanbanFlow
      </div>
      <el-menu :default-active="activeMenu" class="app-menu" @select="navigate">
        <el-menu-item v-for="item in menuItems" :key="item.path" :index="item.path">
          <el-icon :size="16"><component :is="item.icon" /></el-icon>
          <span>{{ item.label }}</span>
        </el-menu-item>
      </el-menu>
    </el-drawer>

    <el-container>
      <el-header class="app-header">
        <el-button
          v-if="isMobile"
          text
          :icon="'Menu'"
          @click="drawerOpen = true"
          aria-label="Open navigation"
        />
        <el-breadcrumb separator="/">
          <el-breadcrumb-item v-for="crumb in breadcrumbs" :key="crumb">
            {{ crumb }}
          </el-breadcrumb-item>
        </el-breadcrumb>

        <div class="header-spacer"></div>

        <el-tooltip :content="isDark ? 'Switch to light mode' : 'Switch to dark mode'" placement="bottom">
          <el-button
            text
            circle
            :icon="isDark ? 'Sunny' : 'Moon'"
            aria-label="Toggle theme"
            @click="toggleTheme"
          />
        </el-tooltip>

        <el-dropdown trigger="click" @command="handleCommand">
          <div class="user-chip">
            <el-avatar :size="28" class="avatar">{{ (auth.fullName || '?')[0] }}</el-avatar>
            <span class="user-name">{{ auth.fullName }}</span>
            <el-icon :size="12" color="var(--ink-4)"><ArrowDown /></el-icon>
          </div>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile">
                <el-icon><User /></el-icon>Profile
              </el-dropdown-item>
              <el-dropdown-item command="logout" divided>
                <el-icon><SwitchButton /></el-icon>Log out
              </el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </el-header>

      <el-main class="app-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<style scoped>
.avatar {
  background: var(--brand);
  color: #fff;
  font-size: 12px;
}
.user-name {
  font-size: 13.5px;
  font-weight: 550;
  max-width: 150px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.aside-footer {
  margin-top: auto;
  padding: 12px 10px 14px;
  border-top: 1px solid var(--line);
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.aside-user {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 6px 8px;
  border-radius: 8px;
  cursor: pointer;
  transition: background-color 0.15s ease;
}
.aside-user:hover {
  background: var(--surface-2);
}
.aside-avatar {
  background: var(--brand);
  color: #fff;
  font-size: 11px;
  flex-shrink: 0;
}
.aside-user-name {
  font-size: 13px;
  font-weight: 600;
  line-height: 1.2;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 130px;
}
.aside-user-role {
  font-size: 11px;
  color: var(--ink-4);
}
.version-caption {
  font-size: 11px;
  color: var(--ink-4);
  padding: 0 8px;
}
</style>
