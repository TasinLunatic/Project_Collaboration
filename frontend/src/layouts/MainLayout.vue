<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { Menu, PanelLeftClose, PanelLeftOpen, Sun, Moon } from 'lucide-vue-next'
import { useTheme } from '@/composables/useTheme'
import SidebarNav from '@/components/layout/SidebarNav.vue'

const route = useRoute()
const { isDark, toggleTheme } = useTheme()

const isMobile = ref(window.innerWidth < 900)
const drawerOpen = ref(false)

const collapsed = ref(localStorage.getItem('kanban_sidebar_collapsed') === '1')
function toggleCollapsed() {
  collapsed.value = !collapsed.value
  localStorage.setItem('kanban_sidebar_collapsed', collapsed.value ? '1' : '0')
}

const onResize = () => {
  isMobile.value = window.innerWidth < 900
}
onMounted(() => window.addEventListener('resize', onResize))
onBeforeUnmount(() => window.removeEventListener('resize', onResize))

const breadcrumbs = computed(() => {
  const map = {
    dashboard: ['Dashboard'],
    projects: ['My Projects'],
    'project-new': ['My Projects', 'New Project'],
    'project-edit': ['My Projects', 'Edit Project'],
    'project-detail': ['My Projects', 'Project'],
    'document-detail': ['My Projects', 'Documents'],
    analytics: ['Analytics'],
    settings: ['Settings']
  }
  return map[route.name] || []
})
</script>

<template>
  <el-container class="app-shell">
    <!-- desktop sidebar -->
    <el-aside v-if="!isMobile" :width="collapsed ? '72px' : '236px'" class="app-aside">
      <SidebarNav :collapsed="collapsed" />
    </el-aside>

    <!-- mobile drawer -->
    <el-drawer
      v-model="drawerOpen"
      direction="ltr"
      size="252px"
      :with-header="false"
      :body-style="{ padding: '6px' }"
    >
      <SidebarNav :collapsed="false" @navigate="drawerOpen = false" />
    </el-drawer>

    <el-container>
      <el-header class="app-header">
        <el-button
          v-if="isMobile"
          text
          circle
          aria-label="Open navigation"
          @click="drawerOpen = true"
        >
          <Menu :size="18" :stroke-width="1.9" />
        </el-button>

        <el-tooltip :content="collapsed ? 'Expand sidebar' : 'Collapse sidebar'" placement="bottom">
          <el-button
            v-if="!isMobile"
            text
            circle
            class="collapse-btn"
            aria-label="Toggle sidebar"
            @click="toggleCollapsed"
          >
            <PanelLeftOpen v-if="collapsed" :size="18" :stroke-width="1.9" />
            <PanelLeftClose v-else :size="18" :stroke-width="1.9" />
          </el-button>
        </el-tooltip>

        <el-breadcrumb separator="/">
          <el-breadcrumb-item v-for="crumb in breadcrumbs" :key="crumb">
            {{ crumb }}
          </el-breadcrumb-item>
        </el-breadcrumb>

        <div class="header-spacer"></div>

        <el-tooltip :content="isDark ? 'Switch to light mode' : 'Switch to dark mode'" placement="bottom">
          <el-button text circle aria-label="Toggle theme" @click="toggleTheme">
            <Sun v-if="isDark" :size="18" :stroke-width="1.9" />
            <Moon v-else :size="18" :stroke-width="1.9" />
          </el-button>
        </el-tooltip>
      </el-header>

      <el-main class="app-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<style scoped>
.collapse-btn {
  color: var(--ink-3);
  transition: color 0.15s ease;
}
.collapse-btn:hover {
  color: var(--ink);
}
</style>
