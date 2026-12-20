<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import statisticsService from '@/services/statistics.service'
import StatCard from '@/components/common/StatCard.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import TaskStatusDoughnut from '@/components/charts/TaskStatusDoughnut.vue'
import { errorMessage } from '@/services/http'

const router = useRouter()

const loading = ref(true)
const error = ref('')
const stats = ref(null)

const hasAnything = computed(
  () => stats.value && (stats.value.totalProjects > 0 || stats.value.totalTasks > 0)
)
const hasChartData = computed(() => {
  const d = stats.value?.statusDistribution
  return d && (d.TODO + d.IN_PROGRESS + d.COMPLETED) > 0
})

async function load() {
  loading.value = true
  error.value = ''
  try {
    stats.value = await statisticsService.dashboard()
  } catch (e) {
    error.value = errorMessage(e, 'Could not load the dashboard')
  } finally {
    loading.value = false
  }
}

function openProject(id) {
  router.push({ name: 'project-detail', params: { id } })
}

onMounted(load)
</script>

<template>
  <div>
    <div class="page-heading">
      <h1 class="page-title">Dashboard</h1>
      <p class="page-subtitle">Progress across all projects you participate in</p>
    </div>

    <div v-if="error" class="page-card">
      <EmptyState title="Could not load the dashboard" :description="error">
        <el-button @click="load">Retry</el-button>
      </EmptyState>
    </div>

    <template v-else-if="loading">
      <el-skeleton :rows="3" animated class="page-card" />
    </template>

    <template v-else-if="!hasAnything">
      <div class="page-card">
        <EmptyState
          title="No projects yet"
          description="Create your first project to start tracking tasks on a Kanban board."
        >
          <el-button type="primary" @click="router.push({ name: 'project-new' })">
            Create a project
          </el-button>
        </EmptyState>
      </div>
    </template>

    <template v-else>
      <!-- stat tiles -->
      <div class="stat-grid">
        <StatCard label="Projects" :value="stats.totalProjects" />
        <StatCard label="Total tasks" :value="stats.totalTasks" />
        <StatCard label="Completed" :value="stats.completedTasks" color="#0aac23" />
        <StatCard label="In progress" :value="stats.inProgressTasks" color="#b45309" />
        <StatCard label="To do" :value="stats.todoTasks" color="#475569" />
        <StatCard label="Overdue" :value="stats.overdueTasks" color="#b91c1c" />
      </div>

      <!-- completion rate -->
      <div class="page-card rate-card">
        <div class="rate-heading">
          <span>Overall completion</span>
          <span class="mono rate-value">{{ stats.completionRate }}%</span>
        </div>
        <el-progress :percentage="Math.round(stats.completionRate)" :stroke-width="10" />
      </div>

      <div class="chart-grid">
        <div class="page-card">
          <h3 class="card-title">Task status across my projects</h3>
          <TaskStatusDoughnut v-if="hasChartData" :distribution="stats.statusDistribution" />
          <EmptyState v-else title="No tasks yet" description="Create tasks to see the distribution." />
        </div>

        <div class="page-card">
          <h3 class="card-title">Project progress</h3>
          <div v-if="stats.projects.length" class="project-list">
            <div
              v-for="p in stats.projects"
              :key="p.projectId"
              class="project-row"
              @click="openProject(p.projectId)"
            >
              <div class="project-row-top">
                <span class="project-name">{{ p.projectName }}</span>
                <span class="mono text-secondary">{{ p.tasks.completionRate }}%</span>
              </div>
              <el-progress :percentage="Math.round(p.tasks.completionRate)" :stroke-width="7" :show-text="false" />
              <div class="project-row-bottom text-secondary mono">
                <span>{{ p.tasks.completed }}/{{ p.tasks.total }} completed</span>
                <span v-if="p.tasks.overdue > 0" class="overdue-text">{{ p.tasks.overdue }} overdue</span>
              </div>
            </div>
          </div>
          <EmptyState v-else title="No projects" />
        </div>
      </div>
    </template>
  </div>
</template>

<style scoped>
.page-heading {
  margin-bottom: 18px;
}
.stat-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
  gap: 12px;
  margin-bottom: 16px;
}
.rate-card {
  margin-bottom: 16px;
}
.rate-heading {
  display: flex;
  justify-content: space-between;
  font-size: 14px;
  font-weight: 500;
  margin-bottom: 8px;
}
.rate-value {
  font-weight: 700;
  color: var(--app-primary);
}
.chart-grid {
  display: grid;
  grid-template-columns: 5fr 7fr;
  gap: 16px;
}
.card-title {
  margin: 0 0 8px;
  font-size: 15px;
}
.project-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.project-row {
  cursor: pointer;
  padding: 6px 8px;
  border-radius: 8px;
}
.project-row:hover {
  background: var(--app-hover);
}
.project-row-top,
.project-row-bottom {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
  margin: 3px 0;
}
.project-name {
  font-weight: 500;
}
.overdue-text {
  color: #b91c1c;
}

@media (max-width: 900px) {
  .chart-grid {
    grid-template-columns: 1fr;
  }
}
</style>
