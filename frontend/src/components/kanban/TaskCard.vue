<script setup>
import PriorityBadge from '@/components/common/PriorityBadge.vue'
import OverdueBadge from '@/components/common/OverdueBadge.vue'
import { formatDate } from '@/utils/dates'

const props = defineProps({
  task: { type: Object, required: true }
})

const emit = defineEmits(['open'])
</script>

<template>
  <div class="task-card" @click="emit('open', task)">
    <div class="task-row">
      <p class="task-title">{{ task.title }}</p>
      <PriorityBadge :priority="task.priority" />
    </div>
    <div class="task-meta">
      <span class="assignee">
        <el-avatar :size="20" class="avatar">{{ (task.assignedTo?.fullName || '?')[0] }}</el-avatar>
        {{ task.assignedTo ? task.assignedTo.fullName : 'Unassigned' }}
      </span>
    </div>
    <div class="task-meta">
      <span>
        <el-icon :size="12"><Calendar /></el-icon>
        {{ formatDate(task.dueDate) }}
      </span>
      <OverdueBadge v-if="task.overdue" :days="task.daysOverdue" />
    </div>
  </div>
</template>

<style scoped>
.task-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
}
.assignee {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}
.avatar {
  font-size: 11px;
  background: var(--avatar-bg);
  color: var(--avatar-text);
  flex-shrink: 0;
}
.task-meta span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
</style>
