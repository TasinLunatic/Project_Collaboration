<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import authService from '@/services/auth.service'
import { errorMessage } from '@/services/http'

const auth = useAuthStore()

// --- profile form ---
const profileFormRef = ref()
const savingProfile = ref(false)
const profileForm = reactive({ fullName: '', email: '', username: '' })

const profileRules = {
  fullName: [{ required: true, message: 'Full name is required', trigger: 'blur' }],
  email: [
    { required: true, message: 'Email is required', trigger: 'blur' },
    { type: 'email', message: 'Enter a valid email address', trigger: 'blur' }
  ]
}

async function saveProfile() {
  await profileFormRef.value.validate()
  savingProfile.value = true
  try {
    const updated = await authService.updateProfile({
      fullName: profileForm.fullName,
      email: profileForm.email
    })
    auth.user = { ...auth.user, ...updated }
    localStorage.setItem('kanban_user', JSON.stringify(auth.user))
    ElMessage.success('Profile updated')
  } catch (e) {
    ElMessage.error(errorMessage(e, 'Could not update the profile'))
  } finally {
    savingProfile.value = false
  }
}

// --- password form ---
const passwordFormRef = ref()
const savingPassword = ref(false)
const passwordForm = reactive({ currentPassword: '', newPassword: '', confirmPassword: '' })

const passwordRules = {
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
  savingPassword.value = true
  try {
    await authService.changePassword({ ...passwordForm })
    ElMessage.success('Password changed')
    passwordForm.currentPassword = ''
    passwordForm.newPassword = ''
    passwordForm.confirmPassword = ''
  } catch (e) {
    ElMessage.error(errorMessage(e, 'Could not change the password'))
  } finally {
    savingPassword.value = false
  }
}

onMounted(async () => {
  await auth.fetchProfile().catch(() => {})
  profileForm.fullName = auth.user?.fullName || ''
  profileForm.email = auth.user?.email || ''
  profileForm.username = auth.user?.username || ''
})
</script>

<template>
  <div>
    <div class="page-heading">
      <h1 class="page-title">Profile</h1>
      <p class="page-subtitle">Manage your account</p>
    </div>

    <div class="cards">
      <div class="page-card">
        <h3 class="card-title">Account information</h3>
        <el-form ref="profileFormRef" :model="profileForm" :rules="profileRules" label-position="top">
          <el-form-item label="Username">
            <el-input :model-value="profileForm.username" disabled />
          </el-form-item>
          <el-form-item label="Full name" prop="fullName">
            <el-input v-model="profileForm.fullName" maxlength="100" />
          </el-form-item>
          <el-form-item label="Email" prop="email">
            <el-input v-model="profileForm.email" maxlength="120" />
          </el-form-item>
          <el-button type="primary" :loading="savingProfile" @click="saveProfile">
            Save changes
          </el-button>
        </el-form>
      </div>

      <div class="page-card">
        <h3 class="card-title">Change password</h3>
        <el-form
          ref="passwordFormRef"
          :model="passwordForm"
          :rules="passwordRules"
          label-position="top"
        >
          <el-form-item label="Current password" prop="currentPassword">
            <el-input v-model="passwordForm.currentPassword" type="password" show-password />
          </el-form-item>
          <el-form-item label="New password" prop="newPassword">
            <el-input v-model="passwordForm.newPassword" type="password" show-password />
          </el-form-item>
          <el-form-item label="Confirm new password" prop="confirmPassword">
            <el-input v-model="passwordForm.confirmPassword" type="password" show-password />
          </el-form-item>
          <el-button type="primary" :loading="savingPassword" @click="savePassword">
            Update password
          </el-button>
        </el-form>
      </div>
    </div>
  </div>
</template>

<style scoped>
.page-heading {
  margin-bottom: 18px;
}
.cards {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
  max-width: 900px;
}
.card-title {
  margin: 0 0 14px;
  font-size: 15px;
}
@media (max-width: 700px) {
  .cards {
    grid-template-columns: 1fr;
  }
}
</style>
