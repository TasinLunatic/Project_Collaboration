<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import { errorMessage } from '@/services/http'

const auth = useAuthStore()
const router = useRouter()

const formRef = ref()
const loading = ref(false)

const form = reactive({
  fullName: '',
  username: '',
  email: '',
  password: '',
  confirmPassword: ''
})

const rules = {
  fullName: [{ required: true, message: 'Full name is required', trigger: 'blur' }],
  username: [
    { required: true, message: 'Username is required', trigger: 'blur' },
    { min: 3, max: 50, message: '3-50 characters', trigger: 'blur' },
    {
      pattern: /^[a-zA-Z0-9._-]+$/,
      message: 'Letters, digits, dots, underscores, hyphens only',
      trigger: 'blur'
    }
  ],
  email: [
    { required: true, message: 'Email is required', trigger: 'blur' },
    { type: 'email', message: 'Enter a valid email address', trigger: 'blur' }
  ],
  password: [
    { required: true, message: 'Password is required', trigger: 'blur' },
    {
      pattern: /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{8,64}$/,
      message: '8-64 chars with uppercase, lowercase and a digit',
      trigger: 'blur'
    }
  ],
  confirmPassword: [
    { required: true, message: 'Please confirm the password', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (value !== form.password) {
          callback(new Error('Passwords do not match'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ]
}

async function submit() {
  await formRef.value.validate()
  loading.value = true
  try {
    await auth.register({ ...form })
    ElMessage.success('Account created — welcome!')
    router.push({ name: 'dashboard' })
  } catch (e) {
    ElMessage.error(errorMessage(e, 'Registration failed'))
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="auth-page">
    <div class="auth-card">
      <div class="auth-brand">
        <span class="logo-mark"><el-icon :size="20"><DataBoard /></el-icon></span>
        <h1 class="auth-title">Create your account</h1>
        <p class="auth-subtitle">
          You'll be able to join projects when a Team Leader adds you.
        </p>
      </div>

      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @keyup.enter="submit">
        <el-form-item label="Full name" prop="fullName">
          <el-input v-model="form.fullName" placeholder="e.g. Tasin Rahman" />
        </el-form-item>

        <el-form-item label="Username" prop="username">
          <el-input v-model="form.username" placeholder="e.g. tasin" />
        </el-form-item>

        <el-form-item label="Email" prop="email">
          <el-input v-model="form.email" placeholder="you@example.com" />
        </el-form-item>

        <el-form-item label="Password" prop="password">
          <el-input v-model="form.password" type="password" show-password placeholder="Min 8 chars" />
        </el-form-item>

        <el-form-item label="Confirm password" prop="confirmPassword">
          <el-input v-model="form.confirmPassword" type="password" show-password placeholder="Repeat it" />
        </el-form-item>

        <el-button type="primary" size="large" class="submit-btn" :loading="loading" @click="submit">
          Register
        </el-button>
      </el-form>

      <div class="auth-footer">
        <span class="text-secondary">Already registered?</span>
        <router-link to="/login" class="link">Log in</router-link>
      </div>
    </div>
  </div>
</template>

<style scoped>
.auth-page {
  min-height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  background:
    radial-gradient(900px 480px at 88% -12%, rgba(99, 102, 241, 0.28), transparent 62%),
    radial-gradient(760px 420px at -8% 108%, rgba(56, 189, 248, 0.2), transparent 60%),
    var(--app-bg);
}
.auth-card {
  width: 100%;
  max-width: 440px;
  background: var(--glass);
  backdrop-filter: blur(14px);
  -webkit-backdrop-filter: blur(14px);
  border: 1px solid var(--app-border);
  border-radius: 18px;
  box-shadow: var(--app-shadow);
  padding: 32px;
}
.auth-brand {
  text-align: center;
  margin-bottom: 20px;
}
.logo-mark {
  width: 46px;
  height: 46px;
  border-radius: 14px;
  background: linear-gradient(135deg, #4f6df5, #8b5cf6);
  box-shadow: 0 0 22px var(--glow-primary);
  color: #fff;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}
.auth-title {
  margin: 12px 0 4px;
  font-size: 20px;
  letter-spacing: -0.01em;
}
.auth-subtitle {
  margin: 0;
  color: var(--app-text-secondary);
  font-size: 13px;
}
.submit-btn {
  width: 100%;
  margin-top: 4px;
}
.auth-footer {
  text-align: center;
  margin-top: 16px;
  font-size: 14px;
}
.link {
  color: var(--app-primary);
  text-decoration: none;
  font-weight: 500;
  margin-left: 6px;
}
</style>
