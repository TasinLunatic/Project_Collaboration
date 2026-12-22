<script setup>
import { computed, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import TaskStatusBadge from '@/components/common/TaskStatusBadge.vue'
import OverdueBadge from '@/components/common/OverdueBadge.vue'
import taskService from '@/services/task.service'
import { errorMessage } from '@/services/http'
import { todayISO } from '@/utils/dates'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  projectId: { type: [String, Number], required: true },
  task: { type: Object, default: null },
  members: { type: Array, default: () => [] },
  myRole: { type: String, required: true }
})

const emit = defineEmits(['update:modelValue', 'saved', 'deleted'])

const visible = computed({
  get: () => props.modelValue,
  set: (v) => emit('update:modelValue', v)
})

const isEdit = computed(() => Boolean(props.task))
const canEdit = computed(() => props.myRole === 'TEAM_LEADER')

const formRef = ref()
const saving = ref(false)
const deleting = ref(false)

const form = reactive({
  title: '',
  description: '',
  assigneeId: null,
  startDate: todayISO(),
  dueDate: '',
  priority: 'MEDIUM'
})

const rules = {
  title: [
    { required: true, message: 'Task title is required', trigger: 'blur' },
    { max: 200, message: 'At most 200 characters', trigger: 'blur' }
  ],
  startDate: [{ required: true, message: 'Start date is required', trigger: 'change' }],
  dueDate: [
    { required: true, message: 'Due date is required', trigger: 'change' },
    {
      validator: (_rule, value, callback) => {
        if (form.startDate && value && value < form.startDate) {
          callback(new Error('Due date must be on or after the start date'))
        } else {
          callback()
        }
      },
      trigger: 'change'
    }
  ]
}

function reset() {
  if (props.task) {
    form.title = props.task.title
    form.description = props.task.description || ''
    form.assigneeId = props.task.assignedTo?.id ?? null
    form.startDate = props.task.startDate
    form.dueDate = props.task.dueDate
    form.priority = props.task.priority
  } else {
    form.title = ''
    form.description = ''
    form.assigneeId = null
    form.startDate = todayISO()
    form.dueDate = ''
    form.priority = 'MEDIUM'
  }
}

async function save() {
  await formRef.value.validate()
  saving.value = true
  const payload = {
    title: form.title,
    description: form.description || null,
    assigneeId: form.assigneeId,
    startDate: form.startDate,
    dueDate: form.dueDate,
    priority: form.priority
  }
  try {
    if (isEdit.value) {
      await taskService.update(props.task.id, payload)
      ElMessage.success('Task updated')
    } else {
      await taskService.create(props.projectId, payload)
      ElMessage.success('Task created')
    }
    emit('saved')
  } catch (e) {
    ElMessage.error(errorMessage(e, 'Could not save the task'))
  } finally {
    saving.value = false
  }
}

async function removeTask() {
  try {
    await ElMessageBox.confirm(
      `Delete task "${props.task.title}"? This cannot be undone.`,
      'Delete task',
      { type: 'warning', confirmButtonText: 'Delete', confirmButtonClass: 'el-button--danger' }
    )
  } catch {
    return // cancelled
  }
  deleting.value = true
  try {
    await taskService.remove(props.task.id)
    ElMessage.success('Task deleted')
    emit('deleted')
  } catch (e) {
    ElMessage.error(errorMessage(e, 'Could not delete the task'))
  } finally {
    deleting.value = false
  }
}

defineExpose({ reset })
</script>

<template>
  <el-dialog
    v-model="visible"
    :title="isEdit ? 'Task details' : 'New task'"
    width="560px"
    destroy-on-close
    @open="reset"
  >
    <!-- read-only header for members/advisor -->
    <div v-if="!canEdit && task" class="readonly-meta">
      <TaskStatusBadge :status="task.status" />
      <OverdueBadge v-if="task.overdue" :days="task.daysOverdue" />
      <span class="text-secondary">Due {{ task.dueDate }}</span>
    </div>

    <el-form ref="formRef" :model="form" :rules="rules" label-position="top" :disabled="!canEdit">
      <el-form-item label="Title" prop="title">
        <el-input v-model="form.title" maxlength="200" show-word-limit />
      </el-form-item>

      <el-form-item label="Description">
        <el-input
          v-model="form.description"
          type="textarea"
          :rows="3"
          maxlength="5000"
          placeholder="Optional details..."
        />
      </el-form-item>

      <el-form-item label="Assignee">
        <el-select
          v-model="form.assigneeId"
          placeholder="Unassigned"
          clearable
          style="width: 100%"
        >
          <el-option
            v-for="m in members.filter((x) => x.role !== 'FACULTY_ADVISOR')"
            :key="m.id"
            :label="m.fullName"
            :value="m.userId"
          />
        </el-select>
      </el-form-item>

      <div class="form-row">
        <el-form-item label="Start date" prop="startDate" class="form-half">
          <el-date-picker v-model="form.startDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item label="Due date" prop="dueDate" class="form-half">
          <el-date-picker v-model="form.dueDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
      </div>

      <el-form-item label="Priority">
        <el-select v-model="form.priority" style="width: 100%">
          <el-option label="Low" value="LOW" />
          <el-option label="Medium" value="MEDIUM" />
          <el-option label="High" value="HIGH" />
          <el-option label="Urgent" value="URGENT" />
        </el-select>
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button v-if="canEdit && isEdit" type="danger" plain :loading="deleting" @click="removeTask">
        Delete
      </el-button>
      <el-button @click="visible = false">Close</el-button>
      <el-button v-if="canEdit" type="primary" :loading="saving" @click="save">
        {{ isEdit ? 'Save changes' : 'Create task' }}
      </el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.readonly-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
  padding: 10px 12px;
  background: var(--surface-2);
  border-radius: 10px;
}
.form-row {
  display: flex;
  gap: 12px;
}
.form-half {
  flex: 1;
}
</style>
