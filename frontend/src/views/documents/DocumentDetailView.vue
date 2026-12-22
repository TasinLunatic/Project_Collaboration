<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import EmptyState from '@/components/common/EmptyState.vue'
import UserAvatar from '@/components/common/UserAvatar.vue'
import documentService from '@/services/document.service'
import projectService from '@/services/project.service'
import { errorMessage } from '@/services/http'
import { downloadBlob, filenameFromDisposition } from '@/utils/download'
import { DOCUMENT_CATEGORY_META, formatBytes } from '@/utils/constants'
import { formatDateTime } from '@/utils/dates'

const route = useRoute()
const router = useRouter()

const documentId = computed(() => route.params.id)

const documentInfo = ref(null)
const myRole = ref(null)
const feedback = ref([])
const loading = ref(true)
const error = ref('')
const downloading = ref(false)

const newComment = ref('')
const posting = ref(false)

const isAdvisor = computed(() => myRole.value === 'FACULTY_ADVISOR')
const isLeader = computed(() => myRole.value === 'TEAM_LEADER')

async function load() {
  loading.value = true
  error.value = ''
  try {
    documentInfo.value = await documentService.get(documentId.value)
    const project = await projectService.get(documentInfo.value.projectId)
    myRole.value = project.myRole
    feedback.value = await documentService.feedbackList(documentId.value)
  } catch (e) {
    error.value = errorMessage(e, 'Could not load the document')
  } finally {
    loading.value = false
  }
}

async function download() {
  downloading.value = true
  try {
    const response = await documentService.download(documentInfo.value.id)
    downloadBlob(
      response.data,
      filenameFromDisposition(
        response.headers['content-disposition'],
        documentInfo.value.originalFilename
      )
    )
  } catch (e) {
    ElMessage.error(errorMessage(e, 'Download failed'))
  } finally {
    downloading.value = false
  }
}

async function postFeedback() {
  if (!newComment.value.trim()) {
    ElMessage.warning('Write a comment first')
    return
  }
  posting.value = true
  try {
    await documentService.addFeedback(documentId.value, newComment.value.trim())
    ElMessage.success('Feedback posted')
    newComment.value = ''
    feedback.value = await documentService.feedbackList(documentId.value)
  } catch (e) {
    ElMessage.error(errorMessage(e, 'Could not post feedback'))
  } finally {
    posting.value = false
  }
}

async function removeDocument() {
  try {
    await ElMessageBox.confirm(
      `Delete "${documentInfo.value.originalFilename}"?`,
      'Delete document',
      { type: 'warning', confirmButtonText: 'Delete', confirmButtonClass: 'el-button--danger' }
    )
  } catch {
    return
  }
  try {
    await documentService.remove(documentInfo.value.id)
    ElMessage.success('Document deleted')
    router.push({ name: 'project-detail', params: { id: documentInfo.value.projectId } })
  } catch (e) {
    ElMessage.error(errorMessage(e, 'Could not delete the document'))
  }
}

onMounted(load)
</script>

<template>
  <div>
    <el-button text :icon="'ArrowLeft'" @click="router.back()">Back</el-button>

    <div v-if="error" class="page-card">
      <EmptyState title="Document not available" :description="error" />
    </div>

    <div v-else v-loading="loading">
      <template v-if="documentInfo">
        <div class="detail-grid">
          <!-- metadata -->
          <div class="page-card">
            <div class="doc-heading">
              <el-icon :size="22" color="#64748b"><Document /></el-icon>
              <h1 class="doc-title">{{ documentInfo.originalFilename }}</h1>
            </div>
            <p v-if="documentInfo.description" class="description">
              {{ documentInfo.description }}
            </p>

            <el-descriptions :column="1" border size="small">
              <el-descriptions-item label="Category">
                {{ DOCUMENT_CATEGORY_META[documentInfo.category] || documentInfo.category }}
              </el-descriptions-item>
              <el-descriptions-item label="Size">
                {{ formatBytes(documentInfo.fileSize) }}
              </el-descriptions-item>
              <el-descriptions-item label="Uploaded by">
                {{ documentInfo.uploadedBy?.fullName }}
              </el-descriptions-item>
              <el-descriptions-item label="Uploaded">
                {{ formatDateTime(documentInfo.uploadedAt) }}
              </el-descriptions-item>
            </el-descriptions>

            <div class="actions">
              <el-button type="primary" :icon="'Download'" :loading="downloading" @click="download">
                Download
              </el-button>
              <el-button v-if="isLeader" type="danger" plain :icon="'Delete'" @click="removeDocument">
                Delete
              </el-button>
            </div>
          </div>

          <!-- feedback thread -->
          <div class="page-card">
            <h2 class="card-title">Advisor feedback ({{ feedback.length }})</h2>

            <div v-if="feedback.length" class="thread">
              <div v-for="item in feedback" :key="item.id" class="comment">
                <div class="comment-head">
                  <UserAvatar
                    :name="item.advisor?.fullName || ''"
                    :user-id="item.advisor?.id"
                    :size="26"
                    class="avatar"
                  />
                  <div>
                    <div class="comment-author">{{ item.advisor?.fullName }}</div>
                    <div class="comment-date">{{ formatDateTime(item.createdAt) }}</div>
                  </div>
                </div>
                <p class="comment-body">{{ item.comment }}</p>
              </div>
            </div>

            <EmptyState
              v-else
              title="No feedback yet"
              description="The faculty advisor has not commented on this document."
            />

            <div v-if="isAdvisor" class="reply-box">
              <el-input
                v-model="newComment"
                type="textarea"
                :rows="3"
                maxlength="2000"
                show-word-limit
                placeholder="Leave your feedback as the faculty advisor..."
              />
              <el-button
                type="primary"
                class="reply-button"
                :loading="posting"
                @click="postFeedback"
              >
                Post feedback
              </el-button>
            </div>
          </div>
        </div>
      </template>
    </div>
  </div>
</template>

<style scoped>
.detail-grid {
  display: grid;
  grid-template-columns: 5fr 6fr;
  gap: 16px;
  margin-top: 12px;
}
.doc-heading {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
}
.doc-title {
  font-size: 17px;
  font-weight: 650;
  letter-spacing: -0.012em;
  margin: 0;
  word-break: break-all;
}
.description {
  color: var(--ink-3);
  margin: 0 0 14px;
  line-height: 1.6;
}
.actions {
  margin-top: 16px;
  display: flex;
  gap: 8px;
}
.card-title {
  font-size: 15px;
  font-weight: 650;
  letter-spacing: -0.012em;
  margin: 0 0 14px;
}
.thread {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-bottom: 16px;
}
.comment {
  border: 1px solid var(--line);
  border-radius: 10px;
  padding: 12px 14px;
  background: var(--surface-2);
  transition: border-color 0.15s ease;
}
.comment:hover {
  border-color: var(--line-strong);
}
.comment-head {
  display: flex;
  align-items: center;
  gap: 10px;
}
.comment-author {
  font-weight: 600;
  font-size: 13px;
}
.comment-date {
  font-size: 12px;
  color: var(--ink-4);
}
.comment-body {
  margin: 10px 0 0;
  line-height: 1.6;
  font-size: 13.5px;
  white-space: pre-wrap;
}
.avatar {
  background: var(--avatar-bg);
  color: var(--avatar-text);
  font-size: 12px;
}
.reply-box {
  border-top: 1px solid var(--line);
  padding-top: 14px;
}
.reply-button {
  margin-top: 10px;
}
@media (max-width: 900px) {
  .detail-grid {
    grid-template-columns: 1fr;
  }
}
</style>
