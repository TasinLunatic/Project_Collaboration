<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import DocumentUploadDialog from './DocumentUploadDialog.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import documentService from '@/services/document.service'
import { errorMessage } from '@/services/http'
import { downloadBlob, filenameFromDisposition } from '@/utils/download'
import {
  DOCUMENT_CATEGORY_META,
  formatBytes
} from '@/utils/constants'
import { formatDateTime } from '@/utils/dates'

const props = defineProps({
  project: { type: Object, required: true }
})

const router = useRouter()

const documents = ref([])
const loading = ref(true)
const error = ref('')
const categoryFilter = ref(null)
const uploadVisible = ref(false)
const downloadingId = ref(null)

const canUpload = () => props.project.myRole !== 'FACULTY_ADVISOR'
const isLeader = () => props.project.myRole === 'TEAM_LEADER'

async function load() {
  loading.value = true
  error.value = ''
  try {
    documents.value = await documentService.list(props.project.id, categoryFilter.value)
  } catch (e) {
    error.value = errorMessage(e, 'Could not load documents')
  } finally {
    loading.value = false
  }
}

async function download(document) {
  downloadingId.value = document.id
  try {
    const response = await documentService.download(document.id)
    downloadBlob(
      response.data,
      filenameFromDisposition(response.headers['content-disposition'], document.originalFilename)
    )
  } catch (e) {
    ElMessage.error(errorMessage(e, 'Download failed'))
  } finally {
    downloadingId.value = null
  }
}

async function removeDocument(document) {
  try {
    await ElMessageBox.confirm(
      `Delete "${document.originalFilename}"? The file and its feedback will be removed.`,
      'Delete document',
      { type: 'warning', confirmButtonText: 'Delete', confirmButtonClass: 'el-button--danger' }
    )
  } catch {
    return
  }
  try {
    await documentService.remove(document.id)
    ElMessage.success('Document deleted')
    load()
  } catch (e) {
    ElMessage.error(errorMessage(e, 'Could not delete the document'))
  }
}

onMounted(load)
</script>

<template>
  <div>
    <div class="toolbar">
      <el-select
        v-model="categoryFilter"
        placeholder="All categories"
        clearable
        style="width: 220px"
        @change="load"
      >
        <el-option
          v-for="(label, value) in DOCUMENT_CATEGORY_META"
          :key="value"
          :label="label"
          :value="value"
        />
      </el-select>
      <div class="toolbar-spacer"></div>
      <el-button v-if="canUpload()" type="primary" :icon="'Upload'" @click="uploadVisible = true">
        Upload document
      </el-button>
    </div>

    <div v-if="error" class="page-card">
      <EmptyState title="Could not load documents" :description="error">
        <el-button @click="load">Retry</el-button>
      </EmptyState>
    </div>

    <div v-else v-loading="loading" class="page-card">
      <el-table v-if="documents.length" :data="documents" style="width: 100%">
        <el-table-column label="Name" min-width="220">
          <template #default="{ row }">
            <div class="doc-name" @click="router.push({ name: 'document-detail', params: { id: row.id } })">
              <el-icon :size="16" color="#64748b"><Document /></el-icon>
              {{ row.originalFilename }}
            </div>
          </template>
        </el-table-column>
        <el-table-column label="Category" width="200">
          <template #default="{ row }">
            {{ DOCUMENT_CATEGORY_META[row.category] || row.category }}
          </template>
        </el-table-column>
        <el-table-column label="Size" width="100">
          <template #default="{ row }">{{ formatBytes(row.fileSize) }}</template>
        </el-table-column>
        <el-table-column label="Uploaded by" width="150">
          <template #default="{ row }">{{ row.uploadedBy?.fullName }}</template>
        </el-table-column>
        <el-table-column label="Uploaded" width="150">
          <template #default="{ row }">{{ formatDateTime(row.uploadedAt) }}</template>
        </el-table-column>
        <el-table-column label="" width="200" align="right">
          <template #default="{ row }">
            <el-button
              size="small"
              :icon="'Download'"
              :loading="downloadingId === row.id"
              @click="download(row)"
            >
              Download
            </el-button>
            <el-button size="small" text @click="router.push({ name: 'document-detail', params: { id: row.id } })">
              Details
            </el-button>
            <el-button v-if="isLeader()" size="small" type="danger" text @click="removeDocument(row)">
              Delete
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <EmptyState
        v-else-if="!loading"
        title="No documents yet"
        description="Upload requirement specs, design documents, test reports and more."
      >
        <el-button v-if="canUpload()" type="primary" @click="uploadVisible = true">
          Upload the first document
        </el-button>
      </EmptyState>
    </div>

    <DocumentUploadDialog v-model="uploadVisible" :project-id="props.project.id" @uploaded="load" />
  </div>
</template>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
}
.toolbar-spacer {
  flex: 1;
}
.doc-name {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-weight: 550;
  cursor: pointer;
  transition: color 0.15s ease;
}
.doc-name:hover {
  color: var(--brand);
}
</style>
