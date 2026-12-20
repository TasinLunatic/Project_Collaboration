<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import projectService from '@/services/project.service'
import KanbanBoard from '@/components/kanban/KanbanBoard.vue'
import TeamPanel from '@/components/projects/TeamPanel.vue'
import DocumentCenterPanel from '@/components/documents/DocumentCenterPanel.vue'
import AnalyticsView from '@/views/analytics/AnalyticsView.vue'
import ProjectStatusBadge from '@/components/common/ProjectStatusBadge.vue'
import RoleBadge from '@/components/common/RoleBadge.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import { errorMessage } from '@/services/http'
import { formatDate } from '@/utils/dates'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const projectId = computed(() => route.params.id)
const project = ref(null)
const loading = ref(true)
const error = ref('')
const activeTab = ref('overview')
const deleting = ref(false)

const isLeader = computed(() => project.value?.myRole === 'TEAM_LEADER')

async function load() {
  loading.value = true
  error.value = ''
  try {
    project.value = await projectService.get(projectId.value)
  } catch (e) {
    error.value = errorMessage(e, 'Could not load the project')
  } finally {
    loading.value = false
  }
}

async function removeProject() {
  try {
    await ElMessageBox.confirm(
      `Delete "${project.value.name}"? All tasks, documents and feedback will be permanently removed.`,
      'Delete project',
      { type: 'warning', confirmButtonText: 'Delete', confirmButtonClass: 'el-button--danger' }
    )
  } catch {
    return
  }
  deleting.value = true
  try {
    await projectService.remove(project.value.id)
    ElMessage.success('Project deleted')
    router.push({ name: 'projects' })
  } catch (e) {
    ElMessage.error(errorMessage(e, 'Could not delete the project'))
  } finally {
    deleting.value = false
  }
}

onMounted(load)
</script>

<template>
  <div>
    <!-- not found / no access -->
    <div v-if="error" class="page-card">
      <EmptyState title="Project not available" :description="error">
        <el-button @click="router.push({ name: 'projects' })">Back to My Projects</el-button>
      </EmptyState>
    </div>

    <div v-else v-loading="loading">
      <template v-if="project">
        <!-- header -->
        <div class="detail-heading">
          <div>
            <div class="title-row">
              <el-button text :icon="'ArrowLeft'" @click="router.push({ name: 'projects' })">Projects</el-button>
              <h1 class="page-title">{{ project.name }}</h1>
              <ProjectStatusBadge :status="project.status" />
            </div>
            <p v-if="project.category" class="page-subtitle">{{ project.category }}</p>
          </div>
          <div class="heading-actions">
            <el-button v-if="isLeader" :icon="'Edit'" @click="router.push({ name: 'project-edit', params: { id: project.id } })">
              Edit
            </el-button>
            <el-button v-if="isLeader" type="danger" plain :icon="'Delete'" :loading="deleting" @click="removeProject">
              Delete
            </el-button>
          </div>
        </div>

        <!-- overview strip -->
        <div class="overview-strip">
          <div class="page-card strip-card">
            <div class="strip-label text-secondary">Completion</div>
            <el-progress
              :percentage="Math.round(project.tasks.completionRate)"
              :stroke-width="10"
            />
            <div class="strip-counts mono text-secondary">
              <span>{{ project.tasks.completed }} completed</span>
              <span>{{ project.tasks.total - project.tasks.completed }} pending</span>
              <span v-if="project.tasks.overdue > 0" class="overdue-text">
                {{ project.tasks.overdue }} overdue
              </span>
            </div>
          </div>
          <div class="page-card strip-card">
            <div class="strip-label text-secondary">Deadline</div>
            <div class="strip-value">{{ formatDate(project.deadline) }}</div>
            <div class="strip-label text-secondary">Start date</div>
            <div class="strip-value small">{{ formatDate(project.startDate) }}</div>
          </div>
          <div class="page-card strip-card">
            <div class="strip-label text-secondary">Team</div>
            <div class="strip-value">{{ project.members.length }} people</div>
            <div class="leader-line">
              <span class="text-secondary">Leader:</span> {{ project.leader?.fullName || '—' }}
            </div>
            <div class="advisor-line">
              <span class="text-secondary">Advisors:</span>
              {{ project.advisors?.map((a) => a.fullName).join(', ') || '—' }}
            </div>
          </div>
        </div>

        <!-- tabs -->
        <el-tabs v-model="activeTab" class="detail-tabs">
          <el-tab-pane label="Overview" name="overview">
            <div class="page-card">
              <h3 class="tab-title">About this project</h3>
              <p class="description">{{ project.description || 'No description provided.' }}</p>

              <div class="member-chips">
                <div v-for="m in project.members" :key="m.id" class="member-chip">
                  <el-avatar :size="30" class="avatar">{{ (m.fullName || '?')[0] }}</el-avatar>
                  <div>
                    <div class="chip-name">{{ m.fullName }}</div>
                    <RoleBadge :role="m.role" />
                  </div>
                </div>
              </div>
            </div>
          </el-tab-pane>

          <el-tab-pane label="Kanban Board" name="kanban">
            <KanbanBoard
              :project-id="project.id"
              :my-role="project.myRole"
              :my-user-id="auth.userId"
              :members="project.members"
            />
          </el-tab-pane>

          <el-tab-pane label="Team" name="team">
            <TeamPanel :project="project" :my-user-id="auth.userId" @changed="load" />
          </el-tab-pane>

          <el-tab-pane label="Documents" name="documents">
            <DocumentCenterPanel :project="project" />
          </el-tab-pane>

          <el-tab-pane label="Analytics" name="analytics">
            <AnalyticsView :project-id="project.id" />
          </el-tab-pane>
        </el-tabs>
      </template>
    </div>
  </div>
</template>

<style scoped>
.detail-heading {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 16px;
}
.title-row {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}
.title-row .page-title {
  margin: 0;
}
.heading-actions {
  display: flex;
  gap: 8px;
}
.overview-strip {
  display: grid;
  grid-template-columns: 2fr 1fr 1fr;
  gap: 12px;
  margin-bottom: 12px;
}
.strip-card {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.strip-label {
  font-size: 12px;
}
.strip-value {
  font-size: 18px;
  font-weight: 600;
}
.strip-value.small {
  font-size: 14px;
  font-weight: 500;
}
.strip-counts {
  display: flex;
  gap: 14px;
  font-size: 12px;
  flex-wrap: wrap;
}
.overdue-text {
  color: #b91c1c;
}
.leader-line,
.advisor-line {
  font-size: 13px;
}
.detail-tabs {
  margin-top: 8px;
}
.tab-title {
  margin: 0 0 10px;
  font-size: 15px;
}
.description {
  color: var(--app-text-secondary);
  line-height: 1.6;
  margin: 0 0 18px;
}
.member-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}
.member-chip {
  display: flex;
  align-items: center;
  gap: 10px;
  border: 1px solid var(--app-border);
  border-radius: 10px;
  padding: 8px 12px;
}
.chip-name {
  font-size: 13px;
  font-weight: 500;
  margin-bottom: 2px;
}
.avatar {
  background: var(--avatar-bg);
  color: var(--avatar-text);
  font-size: 12px;
}

@media (max-width: 900px) {
  .overview-strip {
    grid-template-columns: 1fr;
  }
}
</style>
