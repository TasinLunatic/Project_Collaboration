<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import { errorMessage } from '@/services/http'
import AuthShell from '@/components/auth/AuthShell.vue'
import SocialButtons from '@/components/auth/SocialButtons.vue'

const auth = useAuthStore()
const router = useRouter()
const route = useRoute()

const formRef = ref()
const loading = ref(false)

const form = reactive({ username: '', password: '' })

const rules = {
  username: [{ required: true, message: 'Username or email is required', trigger: 'blur' }],
  password: [{ required: true, message: 'Password is required', trigger: 'blur' }]
}

async function submit() {
  await formRef.value.validate()
  loading.value = true
  try {
    await auth.login({ ...form })
    ElMessage.success('Welcome back!')
    router.push(route.query.redirect || { name: 'dashboard' })
  } catch (e) {
    ElMessage.error(errorMessage(e, 'Login failed'))
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <AuthShell>
    <h2 class="auth-title">Welcome back</h2>
    <p class="auth-subtitle">Log in to your workspace</p>

    <SocialButtons />

    <div class="divider"><span>or continue with email</span></div>

    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-position="top"
      size="large"
      @keyup.enter="submit"
    >
      <el-form-item label="Username or email" prop="username">
        <el-input
          v-model="form.username"
          placeholder="e.g. teamleader"
          autocomplete="username"
        >
          <template #prefix><el-icon><User /></el-icon></template>
        </el-input>
      </el-form-item>

      <el-form-item label="Password" prop="password">
        <el-input
          v-model="form.password"
          type="password"
          show-password
          placeholder="Your password"
          autocomplete="current-password"
        >
          <template #prefix><el-icon><Lock /></el-icon></template>
        </el-input>
      </el-form-item>

      <el-button
        type="primary"
        size="large"
        class="submit-btn"
        :loading="loading"
        @click="submit"
      >
        Log in
      </el-button>
    </el-form>

    <div class="auth-footer">
      <span class="text-secondary">No account yet?</span>
      <router-link to="/register" class="link">Register</router-link>
    </div>

    <el-alert type="info" :closable="false" class="demo-hint">
      <template #title>
        Demo accounts (development only): <code>teamleader / Team@123</code> ·
        <code>sarah / Member@123</code> · <code>advisor / Advisor@123</code>
      </template>
    </el-alert>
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
.demo-hint {
  margin-top: 14px;
  border-radius: 10px;
}
.demo-hint :deep(code) {
  background: var(--brand-soft);
  padding: 1px 5px;
  border-radius: 4px;
}
</style>
