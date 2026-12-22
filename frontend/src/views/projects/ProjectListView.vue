<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import projectService from '@/services/project.service'
import ProjectCard from '@/components/projects/ProjectCard.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import { errorMessage } from '@/services/http'

const router = useRouter()

const loading = ref(true)
const error = ref('')
const projects = ref([])

/**
 * Mirrors the backend creation rule (decision D11): the button shows when the
 * user leads a project or has no projects at all.
 */
const canCreate = computed(
  () => projects.value.length === 0 || projects.value.some((p) => p.myRole === 'TEAM_LEADER')
)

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
    <div class="list-heading">
      <div>
        <h1 class="page-title">My Projects</h1>
        <p class="page-subtitle">Every project you lead, joined, or advise</p>
      </div>
      <el-button v-if="canCreate" type="primary" :icon="'Plus'" @click="router.push({ name: 'project-new' })">
        New Project
      </el-button>
    </div>

    <div v-if="error" class="page-card">
      <EmptyState title="Could not load projects" :description="error">
        <el-button @click="load">Retry</el-button>
      </EmptyState>
    </div>

    <div v-else v-loading="loading" class="project-grid">
      <ProjectCard v-for="p in projects" :key="p.id" :project="p" />
      <div v-if="!loading && projects.length === 0" class="page-card grid-empty">
        <EmptyState
          title="No projects yet"
          description="Create your first project to start collaborating."
        >
          <el-button type="primary" @click="router.push({ name: 'project-new' })">
            Create a project
          </el-button>
        </EmptyState>
      </div>
    </div>
  </div>
</template>

<style scoped>
.list-heading {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 20px;
}
.project-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(310px, 1fr));
  gap: 16px;
  min-height: 120px;
}
.grid-empty {
  grid-column: 1 / -1;
}
</style>
