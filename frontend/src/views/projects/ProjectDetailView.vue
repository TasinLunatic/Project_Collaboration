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
import UserAvatar from '@/components/common/UserAvatar.vue'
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
          <div class="heading-main">
            <div class="title-row">
              <el-button text class="back-btn" :icon="'ArrowLeft'" @click="router.push({ name: 'projects' })">
                Projects
              </el-button>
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
            <div class="strip-top">
              <span class="section-label">Completion</span>
              <span class="mono strip-rate">{{ project.tasks.completionRate }}%</span>
            </div>
            <el-progress
              :percentage="Math.round(project.tasks.completionRate)"
              :stroke-width="9"
              :show-text="false"
            />
            <div class="strip-counts">
              <span>{{ project.tasks.completed }} completed</span>
              <span>{{ project.tasks.total - project.tasks.completed }} pending</span>
              <span v-if="project.tasks.overdue > 0" class="overdue-text">
                {{ project.tasks.overdue }} overdue
              </span>
            </div>
          </div>
          <div class="page-card strip-card">
            <span class="section-label">Deadline</span>
            <div class="strip-value">{{ formatDate(project.deadline) }}</div>
            <span class="section-label" style="margin-top: 8px">Start date</span>
            <div class="strip-value small">{{ formatDate(project.startDate) }}</div>
          </div>
          <div class="page-card strip-card">
            <span class="section-label">Team</span>
            <div class="strip-value">{{ project.members.length }} people</div>
            <div class="team-line">
              <span>Leader</span>
              <span class="team-line-value">{{ project.leader?.fullName || '—' }}</span>
            </div>
            <div class="team-line">
              <span>Advisors</span>
              <span class="team-line-value">
                {{ project.advisors?.map((a) => a.fullName).join(', ') || '—' }}
              </span>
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
                  <UserAvatar :name="m.fullName" :user-id="m.userId" :size="30" class="avatar" />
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
  gap: 8px;
  flex-wrap: wrap;
}
.back-btn {
  color: var(--ink-3);
  font-size: 13px;
  padding-left: 0;
}
.title-row .page-title {
  font-size: 22px;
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
  gap: 7px;
}
.strip-top {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
}
.strip-rate {
  font-weight: 700;
  font-size: 17px;
  letter-spacing: -0.02em;
  color: var(--brand);
}
.strip-value {
  font-size: 17px;
  font-weight: 650;
  letter-spacing: -0.014em;
}
.strip-value.small {
  font-size: 14px;
  font-weight: 500;
}
.strip-counts {
  display: flex;
  gap: 14px;
  font-size: 12px;
  color: var(--ink-4);
  flex-wrap: wrap;
}
.overdue-text {
  color: var(--danger);
}
.team-line {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  font-size: 13px;
  color: var(--ink-4);
}
.team-line-value {
  color: var(--ink-2);
  font-weight: 500;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.detail-tabs :deep(.el-tabs__item) {
  font-size: 13.5px;
  font-weight: 500;
  color: var(--ink-3);
}
.detail-tabs :deep(.el-tabs__item.is-active) {
  font-weight: 650;
}
.detail-tabs :deep(.el-tabs__nav-wrap::after) {
  background-color: var(--line);
  height: 1px;
}
.tab-title {
  margin: 0 0 10px;
  font-size: 15px;
  font-weight: 650;
  letter-spacing: -0.012em;
}
.description {
  color: var(--ink-3);
  line-height: 1.65;
  margin: 0 0 18px;
}
.member-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}
.member-chip {
  display: flex;
  align-items: center;
  gap: 10px;
  border: 1px solid var(--line);
  border-radius: 10px;
  padding: 8px 12px;
  transition: border-color 0.15s ease;
}
.member-chip:hover {
  border-color: var(--line-strong);
}
.chip-name {
  font-size: 13px;
  font-weight: 550;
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
