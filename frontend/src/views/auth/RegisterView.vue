<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import { errorMessage } from '@/services/http'
import AuthShell from '@/components/auth/AuthShell.vue'
import SocialButtons from '@/components/auth/SocialButtons.vue'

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
  <AuthShell>
    <h2 class="auth-title">Create your account</h2>
    <p class="auth-subtitle">
      Sign up with a social account or an email and password.
    </p>

    <SocialButtons />

    <div class="divider"><span>or register with email</span></div>

    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-position="top"
      @keyup.enter="submit"
    >
      <el-form-item label="Full name" prop="fullName">
        <el-input v-model="form.fullName" placeholder="e.g. Tasin Rahman" />
      </el-form-item>

      <div class="form-row">
        <el-form-item label="Username" prop="username" class="form-half">
          <el-input v-model="form.username" placeholder="e.g. tasin" />
        </el-form-item>
        <el-form-item label="Email" prop="email" class="form-half">
          <el-input v-model="form.email" placeholder="you@example.com" />
        </el-form-item>
      </div>

      <el-form-item label="Password" prop="password">
        <el-input v-model="form.password" type="password" show-password placeholder="Min 8 chars" />
      </el-form-item>

      <el-form-item label="Confirm password" prop="confirmPassword">
        <el-input v-model="form.confirmPassword" type="password" show-password placeholder="Repeat it" />
      </el-form-item>

      <el-button
        type="primary"
        size="large"
        class="submit-btn"
        :loading="loading"
        @click="submit"
      >
        Register
      </el-button>
    </el-form>

    <div class="auth-footer">
      <span class="text-secondary">Already registered?</span>
      <router-link to="/login" class="link">Log in</router-link>
    </div>
  </AuthShell>
</template>

<style scoped>
.auth-title {
  margin: 0 0 4px;
  font-size: 24px;
  font-weight: 700;
  letter-spacing: -0.022em;
}
.auth-subtitle {
  margin: 0 0 22px;
  color: var(--ink-3);
  font-size: 13.5px;
}
.divider {
  display: flex;
  align-items: center;
  gap: 12px;
  margin: 18px 0;
  color: var(--ink-4);
  font-size: 12px;
}
.divider::before,
.divider::after {
  content: '';
  flex: 1;
  height: 1px;
  background: var(--line);
}
.form-row {
  display: flex;
  gap: 12px;
}
.form-half {
  flex: 1;
}
.submit-btn {
  width: 100%;
  margin-top: 6px;
  height: 42px;
}
.auth-footer {
  text-align: center;
  margin: 18px 0 0;
  font-size: 13.5px;
}
.link {
  color: var(--brand);
  text-decoration: none;
  font-weight: 550;
  margin-left: 6px;
}
@media (max-width: 480px) {
  .form-row {
    flex-direction: column;
    gap: 0;
  }
}
</style>
