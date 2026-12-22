<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import { errorMessage } from '@/services/http'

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
  <div class="auth-page">
    <div class="auth-card">
      <div class="auth-brand">
        <span class="logo-mark"><el-icon :size="20"><DataBoard /></el-icon></span>
        <h1 class="auth-title">KanbanFlow</h1>
        <p class="auth-subtitle">Project Collaboration &amp; Progress Kanban System</p>
      </div>

      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-position="top"
        size="large"
        @keyup.enter="submit"
      >
        <el-form-item label="Username or email" prop="username">
          <el-input v-model="form.username" placeholder="e.g. teamleader" autocomplete="username">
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

        <el-button type="primary" size="large" class="submit-btn" :loading="loading" @click="submit">
          Log in
        </el-button>
      </el-form>

      <div class="auth-footer">
        <span class="text-secondary">No account yet?</span>
        <router-link to="/register" class="link">Register</router-link>
      </div>

      <el-alert type="info" :closable="false" class="demo-hint">
        <template #title>
          Demo accounts (development only): teamleader · sarah · omar · advisor — password
          <code>Team@123</code> / <code>Member@123</code> / <code>Advisor@123</code>
        </template>
      </el-alert>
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
    radial-gradient(1000px 520px at 85% -12%, rgba(99, 102, 241, 0.1), transparent 60%),
    radial-gradient(820px 440px at -8% 110%, rgba(56, 189, 248, 0.07), transparent 58%),
    var(--bg);
}
.auth-card {
  width: 100%;
  max-width: 420px;
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 16px;
  box-shadow: var(--shadow-3);
  padding: 34px 32px;
}
.auth-brand {
  text-align: center;
  margin-bottom: 26px;
}
.logo-mark {
  width: 46px;
  height: 46px;
  border-radius: 13px;
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  box-shadow: 0 4px 16px rgba(99, 102, 241, 0.35);
  color: #fff;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}
.auth-title {
  margin: 14px 0 4px;
  font-size: 23px;
  font-weight: 700;
  letter-spacing: -0.02em;
}
.auth-subtitle {
  margin: 0;
  color: var(--ink-3);
  font-size: 13px;
}
.submit-btn {
  width: 100%;
  margin-top: 6px;
}
.auth-footer {
  text-align: center;
  margin: 16px 0;
  font-size: 13.5px;
}
.link {
  color: var(--brand);
  text-decoration: none;
  font-weight: 550;
  margin-left: 6px;
}
.demo-hint {
  margin-top: 8px;
  border-radius: 10px;
}
.demo-hint :deep(code) {
  background: var(--brand-soft);
  padding: 1px 5px;
  border-radius: 4px;
}
</style>
