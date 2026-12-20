<script setup>
import draggable from 'vuedraggable'
import TaskCard from './TaskCard.vue'
import { TASK_STATUS_META } from '@/utils/constants'

const props = defineProps({
  status: { type: String, required: true },
  tasks: { type: Array, required: true },
  canMove: { type: Function, default: () => true }
})

const emit = defineEmits(['move', 'open-task'])
</script>

<template>
  <div class="kanban-column" :class="'column-' + status.toLowerCase()">
    <div class="kanban-column-header">
      <div class="column-title">
        <span class="dot"></span>
        <strong>{{ TASK_STATUS_META[status]?.label || status }}</strong>
      </div>
      <el-tag size="small" round class="mono">{{ tasks.length }}</el-tag>
    </div>

    <draggable
      class="kanban-column-body"
      :list="tasks"
      group="kanban"
      item-key="id"
      :move="canMove"
      :animation="150"
      ghost-class="task-ghost"
      @change="(evt) => emit('move', status, evt)"
    >
      <template #item="{ element }">
        <TaskCard :task="element" @open="(task) => emit('open-task', task)" />
      </template>
    </draggable>
  </div>
</template>

<style scoped>
.column-title {
  display: flex;
  align-items: center;
  font-size: 14px;
}
</style>
