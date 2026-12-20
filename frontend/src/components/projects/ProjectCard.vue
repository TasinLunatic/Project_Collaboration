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

    <div v-if="project.category" class="text-secondary card-category">{{ project.category }}</div>

    <p v-if="project.description" class="card-description">{{ project.description }}</p>

    <div class="progress-row">
      <el-progress
        :percentage="Math.round(project.tasks.completionRate)"
        :stroke-width="8"
        :show-text="false"
      />
      <span class="mono text-secondary">{{ project.tasks.completionRate }}%</span>
    </div>

    <div class="counts text-secondary mono">
      <span>{{ project.tasks.completed }}/{{ project.tasks.total }} done</span>
      <span v-if="project.tasks.overdue > 0" class="overdue-text">
        <el-icon :size="12"><Clock /></el-icon>
        {{ project.tasks.overdue }} overdue
      </span>
    </div>

    <div class="card-meta">
      <div class="meta-line">
        <span class="text-secondary">Leader</span>
        <span>{{ project.leaderName || '—' }}</span>
      </div>
      <div class="meta-line">
        <span class="text-secondary">Advisor</span>
        <span>{{ project.advisorNames?.join(', ') || '—' }}</span>
      </div>
      <div class="meta-line">
        <span class="text-secondary">Deadline</span>
        <span>{{ formatDate(project.deadline) }}</span>
      </div>
    </div>

    <div class="card-footer">
      <RoleBadge :role="project.myRole" />
      <span class="text-secondary">{{ project.memberCount }} member{{ project.memberCount === 1 ? '' : 's' }}</span>
    </div>
  </div>
</template>

<style scoped>
.project-card {
  background: var(--app-surface);
  border: 1px solid var(--app-border);
  border-radius: var(--app-radius);
  box-shadow: var(--app-shadow);
  padding: 18px;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  gap: 10px;
  transition: box-shadow 0.15s ease, transform 0.15s ease;
}
.project-card:hover {
  box-shadow: 0 2px 6px rgba(15, 23, 42, 0.08), 0 10px 28px rgba(15, 23, 42, 0.1);
  transform: translateY(-2px);
}
.card-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
}
.card-title {
  font-weight: 700;
  font-size: 15px;
}
.card-category {
  font-size: 12px;
  margin-top: -6px;
}
.card-description {
  font-size: 13px;
  color: var(--app-text-secondary);
  margin: 0;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  min-height: 34px;
}
.progress-row {
  display: flex;
  align-items: center;
  gap: 10px;
}
.progress-row .el-progress {
  flex: 1;
}
.counts {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
}
.overdue-text {
  color: #b91c1c;
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.card-meta {
  display: flex;
  flex-direction: column;
  gap: 4px;
  font-size: 13px;
}
.meta-line {
  display: flex;
  justify-content: space-between;
  gap: 12px;
}
.card-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-top: 1px solid var(--app-border);
  padding-top: 10px;
  font-size: 12px;
}
</style>
