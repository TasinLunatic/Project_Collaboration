<script setup>
import { onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

/**
 * Landing point for social sign-in: the backend redirects here with
 * ?token=...&user=<base64 json>. The session is stored and the URL is
 * cleaned before navigating to the dashboard.
 */
const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

onMounted(() => {
  const token = route.query.token
  const userRaw = route.query.user
  try {
    if (typeof token === 'string' && typeof userRaw === 'string') {
      const user = JSON.parse(atob(decodeURIComponent(userRaw)))
      if (token && user && user.id) {
        auth.setSession({ token, user })
        router.replace({ name: 'dashboard' })
        return
      }
    }
  } catch {
    // fall through to login
  }
  router.replace({ name: 'login' })
})
</script>

<template>
  <div class="callback-page">
    <p class="callback-text">Signing you in…</p>
  </div>
</template>

<style scoped>
.callback-page {
  min-height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--bg);
}
.callback-text {
  color: var(--ink-3);
  font-size: 14px;
}
</style>
