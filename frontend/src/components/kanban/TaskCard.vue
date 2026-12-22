<script setup>
import OverdueBadge from '@/components/common/OverdueBadge.vue'
import UserAvatar from '@/components/common/UserAvatar.vue'
import { PRIORITY_META } from '@/utils/constants'
import { formatDate } from '@/utils/dates'

const props = defineProps({
  task: { type: Object, required: true }
})

const emit = defineEmits(['open'])

function priorityMeta() {
  return PRIORITY_META[props.task.priority] || PRIORITY_META.MEDIUM
}
</script>

<template>
  <div class="task-card" @click="emit('open', task)">
    <div class="task-title-row">
      <p class="task-title">{{ task.title }}</p>
    </div>
    <div class="task-meta">
      <span class="priority" :style="{ color: priorityMeta().color }">
        <span class="priority-dot" :style="{ background: priorityMeta().color }"></span>
        {{ priorityMeta().label }}
      </span>
      <span class="assignee">
        <UserAvatar
          :name="task.assignedTo?.fullName || ''"
          :user-id="task.assignedTo?.id"
          :size="18"
          class="avatar"
        />
        {{ task.assignedTo ? task.assignedTo.fullName : 'Unassigned' }}
      </span>
    </div>
    <div class="task-meta">
      <span class="due">
        <el-icon :size="12"><Calendar /></el-icon>
        {{ formatDate(task.dueDate) }}
      </span>
      <OverdueBadge v-if="task.overdue" :days="task.daysOverdue" />
    </div>
  </div>
</template>

<style scoped>
.task-title-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
}
.priority {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 11.5px;
  font-weight: 550;
}
.priority-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
}
.assignee {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.avatar {
  font-size: 9px;
  background: var(--avatar-bg);
  color: var(--avatar-text);
  flex-shrink: 0;
}
.due {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
</style>
