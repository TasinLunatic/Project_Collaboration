<script setup>
import { useRouter } from 'vue-router'
import ProjectStatusBadge from '@/components/common/ProjectStatusBadge.vue'
import RoleBadge from '@/components/common/RoleBadge.vue'
import { formatDate } from '@/utils/dates'

const props = defineProps({
  project: { type: Object, required: true }
})

const router = useRouter()

function open() {
  router.push({ name: 'project-detail', params: { id: props.project.id } })
}
</script>

<template>
  <div class="project-row-item" @click="open">
    <div class="col col-project">
      <div class="row-name">{{ project.name }}</div>
      <div v-if="project.category" class="row-category">{{ project.category }}</div>
    </div>

    <div class="col col-status">
      <ProjectStatusBadge :status="project.status" />
    </div>

    <div class="col col-progress">
      <el-progress
        :percentage="Math.round(project.tasks.completionRate)"
        :stroke-width="6"
        :show-text="false"
      />
      <span class="mono progress-num">{{ project.tasks.completionRate }}%</span>
    </div>

    <div class="col col-tasks">
      <span class="mono">{{ project.tasks.completed }}/{{ project.tasks.total }} done</span>
      <span v-if="project.tasks.overdue > 0" class="overdue-text">
        {{ project.tasks.overdue }} overdue
      </span>
    </div>

    <div class="col col-team">
      <span class="team-leader">{{ project.leaderName || '—' }}</span>
      <span class="team-count">{{ project.memberCount }} members</span>
    </div>

    <div class="col col-deadline mono">{{ formatDate(project.deadline) }}</div>

    <div class="col col-role">
      <RoleBadge :role="project.myRole" />
    </div>
  </div>
</template>

<style scoped>
.project-row-item {
  display: grid;
  grid-template-columns:
    minmax(190px, 2.2fr)
    minmax(110px, 1fr)
    minmax(150px, 1.4fr)
    minmax(120px, 1fr)
    minmax(150px, 1.2fr)
    minmax(95px, 0.9fr)
    minmax(110px, 1fr);
  gap: 16px;
  align-items: center;
  padding: 13px 16px;
  border-radius: 10px;
  cursor: pointer;
  transition: background-color 0.15s ease;
}
.project-row-item:hover {
  background: var(--surface-2);
}
.col {
  min-width: 0;
}
.row-name {
  font-weight: 600;
  font-size: 14px;
  letter-spacing: -0.01em;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.row-name:hover {
  color: var(--brand);
}
.row-category {
  font-size: 12px;
  color: var(--ink-4);
  margin-top: 2px;
}
.col-progress {
  display: flex;
  align-items: center;
  gap: 9px;
}
.col-progress .el-progress {
  flex: 1;
}
.progress-num {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--ink-2);
  flex-shrink: 0;
}
.col-tasks {
  display: flex;
  flex-direction: column;
  gap: 2px;
  font-size: 12.5px;
  color: var(--ink-4);
}
.overdue-text {
  color: var(--danger);
  font-weight: 550;
}
.col-team {
  display: flex;
  flex-direction: column;
  gap: 2px;
  font-size: 12.5px;
}
.team-leader {
  font-weight: 550;
  color: var(--ink-2);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.team-count {
  color: var(--ink-4);
}
.col-deadline {
  font-size: 12.5px;
  color: var(--ink-3);
}
.col-role {
  display: flex;
  justify-content: flex-end;
}

@media (max-width: 1100px) {
  .col-deadline {
    display: none;
  }
  .project-row-item {
    grid-template-columns: minmax(190px, 2.2fr) minmax(110px, 1fr) minmax(150px, 1.4fr) minmax(120px, 1fr) minmax(150px, 1.2fr) minmax(110px, 1fr);
  }
}
@media (max-width: 860px) {
  .col-team {
    display: none;
  }
  .project-row-item {
    grid-template-columns: minmax(170px, 2fr) minmax(110px, 1fr) minmax(140px, 1.4fr) minmax(110px, 1fr) minmax(110px, 1fr);
  }
}
@media (max-width: 640px) {
  .col-tasks {
    display: none;
  }
  .project-row-item {
    grid-template-columns: minmax(150px, 2fr) minmax(110px, 1fr) minmax(130px, 1.2fr) minmax(100px, 1fr);
  }
}
</style>
