<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import statisticsService from '@/services/statistics.service'
import projectService from '@/services/project.service'
import TaskStatusDoughnut from '@/components/charts/TaskStatusDoughnut.vue'
import MemberWorkloadBar from '@/components/charts/MemberWorkloadBar.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import StatCard from '@/components/common/StatCard.vue'
import OverdueBadge from '@/components/common/OverdueBadge.vue'
import { errorMessage } from '@/services/http'

const props = defineProps({
  /**
   * When provided (e.g. the project's Analytics tab), the selector is hidden
   * and this project is used directly. When null, the page shows the global
   * selector (route /analytics).
   */
  projectId: { type: [String, Number], default: null }
})

const projects = ref([])
const selectedProjectId = ref(props.projectId ? Number(props.projectId) : null)
const statistics = ref(null)
const loading = ref(true)
const error = ref('')

const lockedToProject = computed(() => props.projectId != null)

const selectedProject = computed(() =>
  projects.value.find((p) => p.id === selectedProjectId.value)
)
const hasTasks = computed(() => (statistics.value?.tasks?.total || 0) > 0)
const hasDistribution = computed(() => {
  const d = statistics.value?.statusDistribution
  return d && d.TODO + d.IN_PROGRESS + d.COMPLETED > 0
})

async function loadProjects() {
  try {
    projects.value = await projectService.list()
    if (!selectedProjectId.value && projects.value.length > 0) {
      selectedProjectId.value = projects.value[0].id
    }
  } catch (e) {
    error.value = errorMessage(e, 'Could not load projects')
  }
}

async function loadStatistics() {
  if (!selectedProjectId.value) {
    statistics.value = null
    loading.value = false
    return
  }
  loading.value = true
  error.value = ''
  try {
    statistics.value = await statisticsService.project(selectedProjectId.value)
  } catch (e) {
    error.value = errorMessage(e, 'Could not load statistics')
  } finally {
    loading.value = false
  }
}

watch(selectedProjectId, loadStatistics)

onMounted(async () => {
  if (lockedToProject.value) {
    await loadStatistics()
  } else {
    await loadProjects()
    await loadStatistics()
  }
})
</script>

<template>
  <div>
    <div class="analytics-heading">
      <div>
        <h1 class="page-title">Analytics</h1>
        <p class="page-subtitle">Live progress statistics from the backend</p>
      </div>
      <el-select
        v-if="!lockedToProject"
        v-model="selectedProjectId"
        placeholder="Select a project"
        style="width: 280px"
        :disabled="projects.length === 0"
      >
        <el-option v-for="p in projects" :key="p.id" :label="p.name" :value="p.id" />
      </el-select>
    </div>

    <div v-if="error" class="page-card">
      <EmptyState title="Could not load statistics" :description="error">
        <el-button @click="loadStatistics">Retry</el-button>
      </EmptyState>
    </div>

    <template v-else-if="!lockedToProject && projects.length === 0 && !loading">
      <div class="page-card">
        <EmptyState
          title="No projects yet"
          description="Analytics appear once you create or join a project."
        />
      </div>
    </template>

    <template v-else>
      <div v-loading="loading">
        <template v-if="statistics">
          <div class="stat-grid">
            <StatCard label="Total tasks" :value="statistics.tasks.total" />
            <StatCard label="Completed" :value="statistics.tasks.completed" color="#067647" />
            <StatCard label="In progress" :value="statistics.tasks.inProgress" color="#b45309" />
            <StatCard label="To do" :value="statistics.tasks.todo" color="#475467" />
            <StatCard label="Overdue" :value="statistics.tasks.overdue" color="#b42318" />
            <StatCard
              label="Completion rate"
              :value="`${statistics.tasks.completionRate}%`"
              :hint="`${statistics.projectName}`"
            />
          </div>

          <div class="charts-grid">
            <div class="page-card">
              <h3 class="card-title">Task status distribution</h3>
              <TaskStatusDoughnut v-if="hasDistribution" :distribution="statistics.statusDistribution" />
              <EmptyState v-else title="No tasks yet" />
            </div>

            <div class="page-card">
              <h3 class="card-title">Workload per team member</h3>
              <MemberWorkloadBar v-if="statistics.memberWorkload.length" :workload="statistics.memberWorkload" />
              <EmptyState v-else title="No team members" />
            </div>
          </div>

          <!-- companion table view (identity never depends on color alone) -->
          <div class="page-card" v-if="statistics.memberWorkload.length">
            <h3 class="card-title">Workload table</h3>
            <el-table :data="statistics.memberWorkload" style="width: 100%">
              <el-table-column prop="fullName" label="Member" min-width="180" />
              <el-table-column prop="role" label="Role" width="140" />
              <el-table-column label="Total" width="90" align="center">
                <template #default="{ row }">{{ row.total }}</template>
              </el-table-column>
              <el-table-column label="Completed" width="110" align="center">
                <template #default="{ row }">{{ row.completed }}</template>
              </el-table-column>
              <el-table-column label="In progress" width="110" align="center">
                <template #default="{ row }">{{ row.inProgress }}</template>
              </el-table-column>
              <el-table-column label="To do" width="90" align="center">
                <template #default="{ row }">{{ row.todo }}</template>
              </el-table-column>
              <el-table-column label="Overdue" width="120" align="center">
                <template #default="{ row }">
                  <OverdueBadge v-if="row.overdue > 0" :days="0" />
                  <span v-else class="text-secondary">—</span>
                </template>
              </el-table-column>
            </el-table>
          </div>
        </template>
      </div>
    </template>
  </div>
</template>

<style scoped>
.analytics-heading {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 20px;
  flex-wrap: wrap;
}
.stat-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(158px, 1fr));
  gap: 12px;
  margin-bottom: 16px;
}
.charts-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
  margin-bottom: 16px;
}
.card-title {
  margin: 0 0 8px;
  font-size: 15px;
  font-weight: 650;
  letter-spacing: -0.012em;
}
@media (max-width: 900px) {
  .charts-grid {
    grid-template-columns: 1fr;
  }
}
</style>
