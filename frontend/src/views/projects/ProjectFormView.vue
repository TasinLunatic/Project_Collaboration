<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import projectService from '@/services/project.service'
import { errorMessage } from '@/services/http'
import { todayISO } from '@/utils/dates'

const route = useRoute()
const router = useRouter()

const isEdit = computed(() => route.name === 'project-edit')
const projectId = computed(() => route.params.id)

const formRef = ref()
const loading = ref(false)
const submitting = ref(false)

const form = reactive({
  name: '',
  description: '',
  startDate: todayISO(),
  deadline: '',
  status: 'ACTIVE',
  category: '',
  advisorUsernameOrEmail: ''
})

const rules = {
  name: [
    { required: true, message: 'Project name is required', trigger: 'blur' },
    { max: 150, message: 'At most 150 characters', trigger: 'blur' }
  ],
  startDate: [{ required: true, message: 'Start date is required', trigger: 'change' }],
  deadline: [
    { required: true, message: 'Deadline is required', trigger: 'change' },
    {
      validator: (_rule, value, callback) => {
        if (form.startDate && value && value < form.startDate) {
          callback(new Error('Deadline must be on or after the start date'))
        } else {
          callback()
        }
      },
      trigger: 'change'
    }
  ]
}

async function loadProject() {
  loading.value = true
  try {
    const project = await projectService.get(projectId.value)
    form.name = project.name
    form.description = project.description || ''
    form.startDate = project.startDate
    form.deadline = project.deadline
    form.status = project.status
    form.category = project.category || ''
  } catch (e) {
    ElMessage.error(errorMessage(e, 'Could not load the project'))
    router.push({ name: 'projects' })
  } finally {
    loading.value = false
  }
}

async function submit() {
  await formRef.value.validate()
  submitting.value = true
  try {
    if (isEdit.value) {
      await projectService.update(projectId.value, {
        name: form.name,
        description: form.description || null,
        startDate: form.startDate,
        deadline: form.deadline,
        status: form.status,
        category: form.category || null
      })
      ElMessage.success('Project updated')
      router.push({ name: 'project-detail', params: { id: projectId.value } })
    } else {
      const created = await projectService.create({
        name: form.name,
        description: form.description || null,
        startDate: form.startDate,
        deadline: form.deadline,
        status: form.status,
        category: form.category || null,
        advisorUsernameOrEmail: form.advisorUsernameOrEmail || null
      })
      ElMessage.success('Project created — you are its Team Leader')
      router.push({ name: 'project-detail', params: { id: created.id } })
    }
  } catch (e) {
    ElMessage.error(errorMessage(e, 'Could not save the project'))
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  if (isEdit.value) loadProject()
})
</script>

<template>
  <div>
    <div class="page-heading">
      <h1 class="page-title">{{ isEdit ? 'Edit project' : 'New project' }}</h1>
      <p class="page-subtitle">
        {{ isEdit ? 'Update the project information' : 'You will become the Team Leader of this project' }}
      </p>
    </div>

    <div class="page-card form-card" v-loading="loading">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="Project name" prop="name">
          <el-input v-model="form.name" maxlength="150" show-word-limit />
        </el-form-item>

        <el-form-item label="Description">
          <el-input v-model="form.description" type="textarea" :rows="4" maxlength="5000" />
        </el-form-item>

        <div class="form-row">
          <el-form-item label="Start date" prop="startDate" class="form-half">
            <el-date-picker v-model="form.startDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
          </el-form-item>
          <el-form-item label="Deadline" prop="deadline" class="form-half">
            <el-date-picker v-model="form.deadline" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
          </el-form-item>
        </div>

        <div class="form-row">
          <el-form-item label="Status" class="form-half">
            <el-select v-model="form.status" style="width: 100%">
              <el-option label="Active" value="ACTIVE" />
              <el-option label="Completed" value="COMPLETED" />
              <el-option label="Archived" value="ARCHIVED" />
            </el-select>
          </el-form-item>
          <el-form-item label="Category (optional)" class="form-half">
            <el-input v-model="form.category" maxlength="80" placeholder="e.g. Web Application" />
          </el-form-item>
        </div>

        <el-form-item v-if="!isEdit" label="Faculty advisor (optional)">
          <el-input
            v-model="form.advisorUsernameOrEmail"
            maxlength="120"
            placeholder="Username or email of a registered user"
          />
        </el-form-item>

        <div class="actions">
          <el-button @click="router.back()">Cancel</el-button>
          <el-button type="primary" :loading="submitting" @click="submit">
            {{ isEdit ? 'Save changes' : 'Create project' }}
          </el-button>
        </div>
      </el-form>
    </div>
  </div>
</template>

<style scoped>
.page-heading {
  margin-bottom: 18px;
}
.form-card {
  max-width: 720px;
}
.form-row {
  display: flex;
  gap: 14px;
}
.form-half {
  flex: 1;
}
.actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 8px;
}
@media (max-width: 600px) {
  .form-row {
    flex-direction: column;
    gap: 0;
  }
}
</style>
