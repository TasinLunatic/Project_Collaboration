<script setup>
import { reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import authService from '@/services/auth.service'
import { errorMessage } from '@/services/http'

const router = useRouter()
const auth = useAuthStore()

const passwordFormRef = ref()
const saving = ref(false)

const passwordForm = reactive({ currentPassword: '', newPassword: '', confirmPassword: '' })

const rules = {
  currentPassword: [{ required: true, message: 'Current password is required', trigger: 'blur' }],
  newPassword: [
    { required: true, message: 'New password is required', trigger: 'blur' },
    {
      pattern: /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{8,64}$/,
      message: '8-64 chars with uppercase, lowercase and a digit',
      trigger: 'blur'
    }
  ],
  confirmPassword: [
    { required: true, message: 'Please confirm the new password', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (value !== passwordForm.newPassword) {
          callback(new Error('Passwords do not match'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ]
}

async function savePassword() {
  await passwordFormRef.value.validate()
  saving.value = true
  try {
    await authService.changePassword({ ...passwordForm })
    ElMessage.success('Password changed')
    passwordForm.currentPassword = ''
    passwordForm.newPassword = ''
    passwordForm.confirmPassword = ''
  } catch (e) {
    ElMessage.error(errorMessage(e, 'Could not change the password'))
  } finally {
    saving.value = false
  }
}

async function logout() {
  try {
    await ElMessageBox.confirm('Log out of this session?', 'Log out', {
      type: 'warning',
      confirmButtonText: 'Log out'
    })
  } catch {
    return
  }
  auth.clearSession()
  ElMessage.success('Logged out')
  router.push({ name: 'login' })
}
</script>

<template>
  <div class="security-grid">
    <div class="page-card">
      <h3 class="card-title">Change password</h3>
      <el-form
        ref="passwordFormRef"
        :model="passwordForm"
        :rules="rules"
        label-position="top"
      >
        <el-form-item label="Current password" prop="currentPassword">
          <el-input v-model="passwordForm.currentPassword" type="password" show-password />
        </el-form-item>
        <div class="form-row">
          <el-form-item label="New password" prop="newPassword" class="form-half">
            <el-input v-model="passwordForm.newPassword" type="password" show-password />
          </el-form-item>
          <el-form-item label="Confirm new password" prop="confirmPassword" class="form-half">
            <el-input v-model="passwordForm.confirmPassword" type="password" show-password />
          </el-form-item>
        </div>
        <el-button type="primary" :loading="saving" @click="savePassword">
          Update password
        </el-button>
      </el-form>
    </div>

    <div class="page-card">
      <h3 class="card-title">Session</h3>
      <p class="session-info">
        You are signed in as <strong>{{ auth.fullName }}</strong>. Sessions use
        stateless JWT tokens that expire after 24 hours. Logging out removes the
        token from this browser immediately.
      </p>
      <el-button type="danger" plain :icon="'SwitchButton'" @click="logout">
        Log out
      </el-button>
    </div>
  </div>
</template>

<style scoped>
.security-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
  align-items: start;
}
.card-title {
  margin: 0 0 14px;
  font-size: 15px;
  font-weight: 650;
  letter-spacing: -0.012em;
}
.form-row {
  display: flex;
  gap: 14px;
}
.form-half {
  flex: 1;
}
.session-info {
  font-size: 13px;
  color: var(--ink-3);
  line-height: 1.65;
  margin: 0 0 16px;
}
.session-info strong {
  color: var(--ink);
}
@media (max-width: 900px) {
  .security-grid {
    grid-template-columns: 1fr;
  }
  .form-row {
    flex-direction: column;
    gap: 0;
  }
}
</style>
