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
  <div class="project-card" @click="open">
    <div class="card-top">
      <div class="card-title">{{ project.name }}</div>
      <ProjectStatusBadge :status="project.status" />
    </div>

    <div v-if="project.category" class="card-category">{{ project.category }}</div>

    <p v-if="project.description" class="card-description">{{ project.description }}</p>

    <div class="progress-row">
      <el-progress
        :percentage="Math.round(project.tasks.completionRate)"
        :stroke-width="7"
        :show-text="false"
      />
      <span class="mono progress-value">{{ project.tasks.completionRate }}%</span>
    </div>

    <div class="counts">
      <span>{{ project.tasks.completed }}/{{ project.tasks.total }} done</span>
      <span v-if="project.tasks.overdue > 0" class="overdue-text">
        <el-icon :size="11"><Clock /></el-icon>
        {{ project.tasks.overdue }} overdue
      </span>
    </div>

    <div class="card-meta">
      <div class="meta-line">
        <span>Leader</span>
        <span class="meta-value">{{ project.leaderName || '—' }}</span>
      </div>
      <div class="meta-line">
        <span>Advisor</span>
        <span class="meta-value">{{ project.advisorNames?.join(', ') || '—' }}</span>
      </div>
      <div class="meta-line">
        <span>Deadline</span>
        <span class="meta-value mono">{{ formatDate(project.deadline) }}</span>
      </div>
    </div>

    <div class="card-footer">
      <RoleBadge :role="project.myRole" />
      <span class="members">{{ project.memberCount }} members</span>
    </div>
  </div>
</template>

<style scoped>
.project-card {
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-card);
  box-shadow: var(--shadow-1);
  padding: 18px;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  gap: 9px;
  transition: border-color 0.18s ease, box-shadow 0.18s ease, transform 0.18s ease;
}
.project-card:hover {
  border-color: var(--line-strong);
  box-shadow: var(--shadow-3);
  transform: translateY(-2px);
}
.card-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
}
.card-title {
  font-weight: 650;
  font-size: 15px;
  letter-spacing: -0.012em;
}
.card-category {
  font-size: 11.5px;
  font-weight: 500;
  color: var(--ink-4);
  margin-top: -4px;
}
.card-description {
  font-size: 13px;
  color: var(--ink-3);
  margin: 0;
  line-height: 1.55;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  min-height: 40px;
}
.progress-row {
  display: flex;
  align-items: center;
  gap: 10px;
}
.progress-row .el-progress {
  flex: 1;
}
.progress-value {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--ink-2);
}
.counts {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: var(--ink-4);
}
.overdue-text {
  color: var(--danger);
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.card-meta {
  display: flex;
  flex-direction: column;
  gap: 5px;
  font-size: 12.5px;
  color: var(--ink-4);
  border-top: 1px solid var(--line);
  padding-top: 10px;
}
.meta-line {
  display: flex;
  justify-content: space-between;
  gap: 12px;
}
.meta-value {
  color: var(--ink-2);
  font-weight: 500;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.card-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.members {
  font-size: 12px;
  color: var(--ink-4);
}
</style>
