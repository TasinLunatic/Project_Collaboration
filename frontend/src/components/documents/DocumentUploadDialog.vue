<script setup>
import { computed, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import documentService from '@/services/document.service'
import { errorMessage } from '@/services/http'
import {
  ALLOWED_DOCUMENT_EXTENSIONS,
  DOCUMENT_CATEGORY_META,
  MAX_UPLOAD_SIZE_BYTES,
  formatBytes
} from '@/utils/constants'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  projectId: { type: [String, Number], required: true }
})

const emit = defineEmits(['update:modelValue', 'uploaded'])

const visible = computed({
  get: () => props.modelValue,
  set: (v) => emit('update:modelValue', v)
})

const selectedFile = ref(null)
const form = reactive({ category: 'OTHER', description: '' })
const uploading = ref(false)

function onFileChange(file) {
  selectedFile.value = file
}

function beforeUpload(file) {
  const ext = file.name.includes('.')
    ? file.name.split('.').pop().toLowerCase()
    : ''
  if (!ALLOWED_DOCUMENT_EXTENSIONS.includes(ext)) {
    ElMessage.error(`File type ".${ext}" is not allowed`)
    return false
  }
  if (file.size > MAX_UPLOAD_SIZE_BYTES) {
    ElMessage.error(`File exceeds the ${formatBytes(MAX_UPLOAD_SIZE_BYTES)} limit`)
    return false
  }
  return true
}

async function submit() {
  if (!selectedFile.value) {
    ElMessage.warning('Choose a file first')
    return
  }
  uploading.value = true
  try {
    await documentService.upload(props.projectId, {
      file: selectedFile.value,
      category: form.category,
      description: form.description || undefined
    })
    ElMessage.success('Document uploaded')
    selectedFile.value = null
    form.category = 'OTHER'
    form.description = ''
    emit('uploaded')
    visible.value = false
  } catch (e) {
    ElMessage.error(errorMessage(e, 'Upload failed'))
  } finally {
    uploading.value = false
  }
}
</script>

<template>
  <el-dialog v-model="visible" title="Upload document" width="520px" destroy-on-close>
    <el-upload
      drag
      :auto-upload="false"
      :limit="1"
      :before-upload="beforeUpload"
      :on-change="onFileChange"
      :on-remove="() => (selectedFile = null)"
      :accept="ALLOWED_DOCUMENT_EXTENSIONS.map((e) => '.' + e).join(',')"
    >
      <el-icon :size="36" color="#94a3b8"><UploadFilled /></el-icon>
      <div class="el-upload__text">Drop a file here or <em>click to browse</em></div>
      <template #tip>
        <div class="el-upload__tip">
          Allowed: {{ ALLOWED_DOCUMENT_EXTENSIONS.join(', ') }} · max
          {{ formatBytes(MAX_UPLOAD_SIZE_BYTES) }}
        </div>
      </template>
    </el-upload>

    <el-form label-position="top" style="margin-top: 14px">
      <div class="form-row">
        <el-form-item label="Category" class="form-half">
          <el-select v-model="form.category" style="width: 100%">
            <el-option
              v-for="(label, value) in DOCUMENT_CATEGORY_META"
              :key="value"
              :label="label"
              :value="value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="Description (optional)" class="form-half">
          <el-input v-model="form.description" maxlength="1000" placeholder="Short note" />
        </el-form-item>
      </div>
    </el-form>

    <template #footer>
      <el-button @click="visible = false">Cancel</el-button>
      <el-button type="primary" :loading="uploading" @click="submit">Upload</el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.form-row {
  display: flex;
  gap: 12px;
}
.form-half {
  flex: 1;
}
</style>
