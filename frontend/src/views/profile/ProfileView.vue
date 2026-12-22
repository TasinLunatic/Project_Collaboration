<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import authService from '@/services/auth.service'
import { errorMessage } from '@/services/http'
import { formatDateTime } from '@/utils/dates'

const auth = useAuthStore()

const profileForm = reactive({
  fullName: '',
  email: '',
  username: '',
  phone: '',
  jobTitle: '',
  department: '',
  location: '',
  bio: '',
  githubUrl: '',
  linkedinUrl: '',
  createdAt: null
})

const initials = computed(() => {
  const name = profileForm.fullName || 'U'
  return name
    .split(' ')
    .filter(Boolean)
    .slice(0, 2)
    .map((w) => w[0].toUpperCase())
    .join('') || 'U'
})

// --- profile form ---
const profileFormRef = ref()
const savingProfile = ref(false)

const optionalLink = (message) => ({
  validator: (_rule, value, callback) => {
    if (!value || /^https?:\/\/.+/.test(value)) callback()
    else callback(new Error(message))
  },
  trigger: 'blur'
})

const profileRules = {
  fullName: [{ required: true, message: 'Full name is required', trigger: 'blur' }],
  email: [
    { required: true, message: 'Email is required', trigger: 'blur' },
    { type: 'email', message: 'Enter a valid email address', trigger: 'blur' }
  ],
  jobTitle: [{ max: 100, message: 'At most 100 characters', trigger: 'blur' }],
  department: [{ max: 100, message: 'At most 100 characters', trigger: 'blur' }],
  location: [{ max: 100, message: 'At most 100 characters', trigger: 'blur' }],
  phone: [
    {
      validator: (_rule, value, callback) => {
        if (!value || /^[+0-9 ()\-]{5,30}$/.test(value)) callback()
        else callback(new Error('Digits, +, spaces, dashes, parentheses only'))
      },
      trigger: 'blur'
    }
  ],
  bio: [{ max: 1000, message: 'At most 1000 characters', trigger: 'blur' }],
  githubUrl: [optionalLink('GitHub URL must be a valid http(s) link')],
  linkedinUrl: [optionalLink('LinkedIn URL must be a valid http(s) link')]
}

async function saveProfile() {
  await profileFormRef.value.validate()
  savingProfile.value = true
  try {
    const updated = await authService.updateProfile({
      fullName: profileForm.fullName,
      email: profileForm.email,
      phone: profileForm.phone,
      jobTitle: profileForm.jobTitle,
      department: profileForm.department,
      location: profileForm.location,
      bio: profileForm.bio,
      githubUrl: profileForm.githubUrl,
      linkedinUrl: profileForm.linkedinUrl
    })
    auth.user = { ...auth.user, ...updated }
    localStorage.setItem('kanban_user', JSON.stringify(auth.user))
    Object.assign(profileForm, updated)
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
  } finally {
    savingPassword.value = false
  }
}

onMounted(async () => {
  await auth.fetchProfile().catch(() => {})
  Object.assign(profileForm, auth.user || {})
})
</script>

<template>
  <div>
    <div class="page-heading">
      <h1 class="page-title">Profile</h1>
      <p class="page-subtitle">Your identity, contact details and account security</p>
    </div>

    <div class="profile-grid">
      <!-- identity card -->
      <div class="page-card identity-card">
        <el-avatar :size="88" class="big-avatar">{{ initials }}</el-avatar>
        <h2 class="identity-name">{{ profileForm.fullName || 'Your name' }}</h2>
        <div class="text-secondary">@{{ profileForm.username }}</div>
        <p v-if="profileForm.bio" class="identity-bio">{{ profileForm.bio }}</p>
        <div class="identity-meta">
          <div v-if="profileForm.jobTitle" class="meta-row">
            <el-icon :size="14"><Suitcase /></el-icon>
            {{ profileForm.jobTitle }}
          </div>
          <div v-if="profileForm.department" class="meta-row">
            <el-icon :size="14"><School /></el-icon>
            {{ profileForm.department }}
          </div>
          <div v-if="profileForm.location" class="meta-row">
            <el-icon :size="14"><Location /></el-icon>
            {{ profileForm.location }}
          </div>
          <div class="meta-row">
            <el-icon :size="14"><Calendar /></el-icon>
            Member since {{ formatDateTime(profileForm.createdAt) }}
          </div>
        </div>
        <div class="identity-links">
          <el-link v-if="profileForm.githubUrl" :href="profileForm.githubUrl" target="_blank" type="primary">
            <el-icon :size="14"><Link /></el-icon> GitHub
          </el-link>
          <el-link v-if="profileForm.linkedinUrl" :href="profileForm.linkedinUrl" target="_blank" type="primary">
            <el-icon :size="14"><Link /></el-icon> LinkedIn
          </el-link>
          <el-link v-if="profileForm.email" :href="'mailto:' + profileForm.email" type="primary">
            <el-icon :size="14"><Message /></el-icon> Email
          </el-link>
        </div>
      </div>

      <!-- details + security -->
      <div class="side-column">
        <div class="page-card">
          <h3 class="card-title">Personal details</h3>
          <el-form ref="profileFormRef" :model="profileForm" :rules="profileRules" label-position="top">
            <div class="form-row">
              <el-form-item label="Full name" prop="fullName" class="form-half">
                <el-input v-model="profileForm.fullName" maxlength="100" />
              </el-form-item>
              <el-form-item label="Username" class="form-half">
                <el-input :model-value="profileForm.username" disabled />
              </el-form-item>
            </div>

            <div class="form-row">
              <el-form-item label="Email" prop="email" class="form-half">
                <el-input v-model="profileForm.email" maxlength="120" />
              </el-form-item>
              <el-form-item label="Phone" prop="phone" class="form-half">
                <el-input v-model="profileForm.phone" maxlength="30" placeholder="+880 1XXX-XXXXXX" />
              </el-form-item>
            </div>

            <div class="form-row">
              <el-form-item label="Job title" prop="jobTitle" class="form-half">
                <el-input v-model="profileForm.jobTitle" maxlength="100" placeholder="e.g. Student / Frontend Developer" />
              </el-form-item>
              <el-form-item label="Department" prop="department" class="form-half">
                <el-input v-model="profileForm.department" maxlength="100" placeholder="e.g. Computer Science" />
              </el-form-item>
            </div>

            <el-form-item label="Location" prop="location">
              <el-input v-model="profileForm.location" maxlength="100" placeholder="e.g. Dhaka, Bangladesh" />
            </el-form-item>

            <el-form-item label="About me" prop="bio">
              <el-input
                v-model="profileForm.bio"
                type="textarea"
                :rows="3"
                maxlength="1000"
                show-word-limit
                placeholder="A short bio that your teammates and advisor will see..."
              />
            </el-form-item>

            <div class="form-row">
              <el-form-item label="GitHub URL" prop="githubUrl" class="form-half">
                <el-input v-model="profileForm.githubUrl" maxlength="255" placeholder="https://github.com/you" />
              </el-form-item>
              <el-form-item label="LinkedIn URL" prop="linkedinUrl" class="form-half">
                <el-input v-model="profileForm.linkedinUrl" maxlength="255" placeholder="https://linkedin.com/in/you" />
              </el-form-item>
            </div>

            <el-button type="primary" :loading="savingProfile" @click="saveProfile">
              Save details
            </el-button>
          </el-form>
        </div>

        <div class="page-card">
          <h3 class="card-title">Security</h3>
          <el-form
            ref="passwordFormRef"
            :model="passwordForm"
            :rules="passwordRules"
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
            <el-button type="primary" :loading="savingPassword" @click="savePassword">
              Update password
            </el-button>
          </el-form>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.page-heading {
  margin-bottom: 20px;
}
.profile-grid {
  display: grid;
  grid-template-columns: 300px 1fr;
  gap: 16px;
  align-items: start;
}
.side-column {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.identity-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  gap: 7px;
  position: sticky;
  top: 16px;
  padding: 26px 20px;
}
.big-avatar {
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  box-shadow: 0 4px 18px rgba(99, 102, 241, 0.4);
  color: #fff;
  font-size: 30px;
  font-weight: 700;
}
.identity-name {
  margin: 10px 0 0;
  font-size: 19px;
  font-weight: 650;
  letter-spacing: -0.016em;
}
.identity-bio {
  margin: 4px 0 0;
  color: var(--ink-3);
  font-size: 13px;
  line-height: 1.6;
}
.identity-meta {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-top: 10px;
  font-size: 13px;
  color: var(--ink-3);
  width: 100%;
  border-top: 1px solid var(--line);
  padding-top: 14px;
}
.meta-row {
  display: flex;
  align-items: center;
  gap: 8px;
  justify-content: flex-start;
  text-align: left;
}
.identity-links {
  display: flex;
  gap: 14px;
  margin-top: 10px;
  flex-wrap: wrap;
  justify-content: center;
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

@media (max-width: 900px) {
  .profile-grid {
    grid-template-columns: 1fr;
  }
  .identity-card {
    position: static;
  }
  .form-row {
    flex-direction: column;
    gap: 0;
  }
}
</style>
