<script setup>
import { onMounted, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import KanbanColumn from './KanbanColumn.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import TaskFormDialog from '@/views/tasks/TaskFormDialog.vue'
import taskService from '@/services/task.service'
import { errorMessage } from '@/services/http'
import { KANBAN_COLUMNS } from '@/utils/constants'

/**
 * The Kanban board: three columns with drag-and-drop.
 * Every drop calls PATCH /tasks/{id}/status and persists in MySQL;
 * on failure the board is re-synced from the server (no browser-memory-only
 * state). Members may drag only their own cards (the backend re-checks too).
 */
const props = defineProps({
  projectId: { type: [String, Number], required: true },
  myRole: { type: String, required: true },
  myUserId: { type: Number, default: null },
  members: { type: Array, default: () => [] }
})

const tasks = ref([])
const loading = ref(true)
const loadError = ref('')

const filters = reactive({
  search: '',
  status: null,
  priority: null,
  assigneeId: null,
  overdueOnly: false
})
const sortBy = ref('due_date')
const sortDir = ref('asc')

const columns = reactive({ TODO: [], IN_PROGRESS: [], COMPLETED: [] })

const dialogVisible = ref(false)
const editingTask = ref(null)

const isLeader = () => props.myRole === 'TEAM_LEADER'

/** Keep the column arrays in place (splice) so vuedraggable's :list stays stable. */
function syncColumns() {
  KANBAN_COLUMNS.forEach((status) => {
    const list = tasks.value.filter((t) => t.status === status)
    columns[status].splice(0, columns[status].length, ...list)
  })
}

async function load() {
  loading.value = true
  loadError.value = ''
  try {
    tasks.value = await taskService.list(props.projectId, {
      search: filters.search || undefined,
      status: filters.status || undefined,
      priority: filters.priority || undefined,
      assigneeId: filters.assigneeId || undefined,
      overdueOnly: filters.overdueOnly || undefined,
      sort: sortBy.value,
      dir: sortDir.value
    })
    syncColumns()
  } catch (e) {
    loadError.value = errorMessage(e, 'Could not load tasks')
  } finally {
    loading.value = false
  }
}

/** Called by vuedraggable after a drop. Persists via the backend API. */
async function onMove(status, evt) {
  const target = evt.added || evt.moved
  if (!target) {
    syncColumns()
    return
  }
  const task = target.element
  const originalStatus = task.status
  task.status = status
  syncColumns()
  try {
    const updated = await taskService.changeStatus(task.id, status)
    Object.assign(task, updated)
    syncColumns()
  } catch (e) {
    ElMessage.error(errorMessage(e, 'Status change failed'))
    await load() // re-sync from server truth
    if (originalStatus !== status) {
      ElMessage.warning('Move was reverted')
    }
  }
}

/** Members may drag only their own cards. */
function canMove(evt) {
  if (props.myRole !== 'MEMBER') return true
  const task = evt.draggedContext?.element
  return Boolean(task?.assignedTo && task.assignedTo.id === props.myUserId)
}

function openCreate() {
  editingTask.value = null
  dialogVisible.value = true
}

function openTask(task) {
  editingTask.value = { ...task }
  dialogVisible.value = true
}

function onSaved() {
  dialogVisible.value = false
  load()
}

watch(
  () => props.projectId,
  () => {
    tasks.value = []
    syncColumns()
    load()
  }
)

onMounted(load)

defineExpose({ reload: load })
</script>

<template>
  <div>
    <!-- filter bar -->
    <div class="board-toolbar">
      <el-input
        v-model="filters.search"
        placeholder="Search tasks..."
        clearable
        class="toolbar-search"
        @keyup.enter="load"
        @clear="load"
      >
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>

      <el-select v-model="filters.status" placeholder="Status" clearable class="toolbar-select" @change="load">
        <el-option label="To Do" value="TODO" />
        <el-option label="In Progress" value="IN_PROGRESS" />
        <el-option label="Completed" value="COMPLETED" />
      </el-select>

      <el-select v-model="filters.priority" placeholder="Priority" clearable class="toolbar-select" @change="load">
        <el-option label="Low" value="LOW" />
        <el-option label="Medium" value="MEDIUM" />
        <el-option label="High" value="HIGH" />
        <el-option label="Urgent" value="URGENT" />
      </el-select>

      <el-select v-model="filters.assigneeId" placeholder="Assignee" clearable class="toolbar-select" @change="load">
        <el-option
          v-for="m in members.filter((x) => x.role !== 'FACULTY_ADVISOR')"
          :key="m.id"
          :label="m.fullName"
          :value="m.userId"
        />
      </el-select>

      <el-checkbox v-model="filters.overdueOnly" @change="load">Overdue only</el-checkbox>

      <el-select v-model="sortBy" class="toolbar-select" @change="load">
        <el-option label="Sort: due date" value="due_date" />
        <el-option label="Sort: created" value="created_at" />
      </el-select>
      <el-button :icon="sortDir === 'asc' ? 'SortUp' : 'SortDown'" text @click="sortDir = sortDir === 'asc' ? 'desc' : 'asc'; load()">
        {{ sortDir === 'asc' ? 'Asc' : 'Desc' }}
      </el-button>

      <div class="toolbar-spacer"></div>

      <el-button v-if="isLeader()" type="primary" :icon="'Plus'" @click="openCreate">
        New Task
      </el-button>
    </div>

    <!-- board -->
    <div v-if="loadError" class="page-card">
      <EmptyState title="Could not load the board" :description="loadError">
        <el-button @click="load">Retry</el-button>
      </EmptyState>
    </div>

    <div v-else v-loading="loading" class="kanban-board">
      <KanbanColumn
        v-for="status in KANBAN_COLUMNS"
        :key="status"
        :status="status"
        :tasks="columns[status]"
        :can-move="canMove"
        @move="onMove"
        @open-task="openTask"
      >
        <template #footer>
          <button v-if="isLeader()" class="column-new" @click="openCreate">
            <el-icon :size="12"><Plus /></el-icon>
            New
          </button>
        </template>
      </KanbanColumn>
      <div v-if="!loading && tasks.length === 0" class="board-empty">
        <EmptyState
          title="No tasks match"
          description="Try clearing the filters, or create the first task card."
        >
          <el-button v-if="isLeader()" type="primary" @click="openCreate">Create task</el-button>
        </EmptyState>
      </div>
    </div>

    <TaskFormDialog
      v-model="dialogVisible"
      :project-id="projectId"
      :task="editingTask"
      :members="members"
      :my-role="myRole"
      @saved="onSaved"
      @deleted="onSaved"
    />
  </div>
</template>

<style scoped>
.board-toolbar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 16px;
}
.toolbar-search {
  width: 230px;
}
.toolbar-select {
  width: 148px;
}
.toolbar-spacer {
  flex: 1;
}
.board-empty {
  flex: 1;
  min-width: 240px;
  background: var(--surface);
  border: 1px dashed var(--line-strong);
  border-radius: 12px;
}
.column-new {
  display: flex;
  align-items: center;
  gap: 5px;
  margin: 2px 4px 4px;
  padding: 6px 8px;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: var(--ink-3);
  font-family: inherit;
  font-size: 12.5px;
  font-weight: 500;
  cursor: pointer;
  transition: background-color 0.15s ease, color 0.15s ease;
}
.column-new:hover {
  background: var(--surface-2);
  color: var(--ink);
}
</style>
