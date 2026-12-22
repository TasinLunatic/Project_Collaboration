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
      <div>
        <h1 class="page-title">Dashboard</h1>
        <p class="page-subtitle">Progress across all projects you participate in</p>
      </div>
      <el-button :icon="'Refresh'" text @click="load">Refresh</el-button>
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
        <StatCard label="Projects" :value="stats.totalProjects" icon="Folder" />
        <StatCard label="Total tasks" :value="stats.totalTasks" icon="List" />
        <StatCard label="Completed" :value="stats.completedTasks" color="#16a34a" icon="CircleCheck" />
        <StatCard label="In progress" :value="stats.inProgressTasks" color="#d97706" icon="Loading" />
        <StatCard label="To do" :value="stats.todoTasks" color="#71717a" icon="Tickets" />
        <StatCard label="Overdue" :value="stats.overdueTasks" color="#dc2626" icon="Clock" />
      </div>

      <div class="dashboard-grid">
        <!-- left: completion + distribution -->
        <div class="left-column">
          <div class="page-card rate-card">
            <div class="rate-heading">
              <div>
                <div class="rate-title">Overall completion</div>
                <div class="rate-caption">
                  {{ stats.completedTasks }} of {{ stats.totalTasks }} tasks done
                </div>
              </div>
              <span class="mono rate-value">{{ stats.completionRate }}%</span>
            </div>
            <el-progress :percentage="Math.round(stats.completionRate)" :stroke-width="8" :show-text="false" />
          </div>

          <div class="page-card">
            <div class="card-heading">
              <span class="section-label">Distribution</span>
              <span class="card-title">Task status</span>
            </div>
            <TaskStatusDoughnut v-if="hasChartData" :distribution="stats.statusDistribution" />
            <EmptyState v-else title="No tasks yet" description="Create tasks to see the distribution." />
          </div>
        </div>

        <!-- right: project progress -->
        <div class="page-card">
          <div class="card-heading">
            <span class="section-label">Portfolio</span>
            <span class="card-title">Project progress</span>
          </div>
          <div v-if="stats.projects.length" class="project-list">
            <div
              v-for="p in stats.projects"
              :key="p.projectId"
              class="project-row"
              @click="openProject(p.projectId)"
            >
              <div class="project-row-top">
                <span class="project-name">{{ p.projectName }}</span>
                <span class="mono project-rate">{{ p.tasks.completionRate }}%</span>
              </div>
              <el-progress
                :percentage="Math.round(p.tasks.completionRate)"
                :stroke-width="6"
                :show-text="false"
              />
              <div class="project-row-bottom">
                <span>{{ p.tasks.completed }}/{{ p.tasks.total }} completed</span>
                <span v-if="p.tasks.overdue > 0" class="overdue-text">
                  <el-icon :size="11"><Clock /></el-icon>
                  {{ p.tasks.overdue }} overdue
                </span>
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
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 20px;
}
.stat-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(158px, 1fr));
  gap: 12px;
  margin-bottom: 16px;
}
.dashboard-grid {
  display: grid;
  grid-template-columns: 5fr 7fr;
  gap: 16px;
  align-items: start;
}
.left-column {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.card-heading {
  display: flex;
  flex-direction: column;
  gap: 3px;
  margin-bottom: 10px;
}
.card-title {
  font-size: 15px;
  font-weight: 650;
  letter-spacing: -0.014em;
}
.rate-heading {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 12px;
}
.rate-title {
  font-size: 15px;
  font-weight: 650;
  letter-spacing: -0.014em;
}
.rate-caption {
  font-size: 12.5px;
  color: var(--ink-3);
  margin-top: 2px;
}
.rate-value {
  font-weight: 700;
  font-size: 22px;
  letter-spacing: -0.02em;
  color: var(--brand);
}
.project-list {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.project-row {
  cursor: pointer;
  padding: 10px 10px;
  border-radius: 10px;
  transition: background-color 0.15s ease;
}
.project-row:hover {
  background: var(--surface-2);
}
.project-row-top,
.project-row-bottom {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
  margin: 4px 0;
}
.project-row-bottom {
  font-size: 12px;
  color: var(--ink-4);
}
.project-name {
  font-weight: 550;
}
.project-rate {
  font-weight: 600;
  color: var(--ink-2);
}
.overdue-text {
  color: var(--danger);
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

@media (max-width: 900px) {
  .dashboard-grid {
    grid-template-columns: 1fr;
  }
}
</style>
