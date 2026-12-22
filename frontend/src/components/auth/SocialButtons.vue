<script setup>
import { computed, onMounted, ref } from 'vue'
import socialService from '@/services/social.service'

/**
 * Social sign-in buttons (Google / GitHub / Apple).
 * - ENABLED providers become real links to the backend OAuth flow.
 * - DISABLED providers open an honest setup dialog with exact steps —
 *   nothing pretends to work without credentials.
 */

const GOOGLE_LOGO = `<svg width="18" height="18" viewBox="0 0 24 24" aria-hidden="true"><path fill="#4285F4" d="M23.49 12.27c0-.79-.07-1.54-.19-2.27H12v4.51h6.47c-.29 1.48-1.14 2.73-2.4 3.58v3h3.86c2.26-2.09 3.56-5.17 3.56-8.82z"/><path fill="#34A853" d="M12 24c3.24 0 5.95-1.08 7.93-2.91l-3.86-3c-1.08.72-2.45 1.16-4.07 1.16-3.13 0-5.78-2.11-6.73-4.96H1.29v3.09C3.26 21.3 7.31 24 12 24z"/><path fill="#FBBC05" d="M5.27 14.29c-.25-.72-.38-1.49-.38-2.29s.14-1.57.38-2.29V6.62H1.29C.47 8.24 0 10.06 0 12s.47 3.76 1.29 5.38l3.98-3.09z"/><path fill="#EA4335" d="M12 4.75c1.77 0 3.35.61 4.6 1.8l3.42-3.42C17.95 1.19 15.24 0 12 0 7.31 0 3.26 2.7 1.29 6.62l3.98 3.09c.95-2.85 3.6-4.96 6.73-4.96z"/></svg>`

const GITHUB_LOGO = `<svg width="18" height="18" viewBox="0 0 24 24" aria-hidden="true" fill="currentColor"><path d="M12 .5C5.65.5.5 5.65.5 12c0 5.08 3.29 9.39 7.86 10.91.58.11.79-.25.79-.55v-2.17c-3.2.7-3.87-1.36-3.87-1.36-.52-1.33-1.28-1.68-1.28-1.68-1.04-.71.08-.7.08-.7 1.15.08 1.76 1.19 1.76 1.19 1.03 1.76 2.69 1.25 3.35.96.1-.75.4-1.25.72-1.54-2.55-.29-5.23-1.28-5.23-5.68 0-1.25.45-2.28 1.19-3.09-.12-.29-.52-1.46.11-3.04 0 0 .97-.31 3.17 1.18a11 11 0 0 1 5.77 0c2.2-1.49 3.16-1.18 3.16-1.18.63 1.58.24 2.75.12 3.04.74.81 1.19 1.84 1.19 3.09 0 4.41-2.69 5.38-5.25 5.66.41.35.78 1.05.78 2.12v3.14c0 .31.2.67.8.55A11.51 11.51 0 0 0 23.5 12C23.5 5.65 18.35.5 12 .5z"/></svg>`

const APPLE_LOGO = `<svg width="18" height="18" viewBox="0 0 24 24" aria-hidden="true" fill="currentColor"><path d="M17.05 12.54c-.03-2.89 2.36-4.28 2.47-4.35-1.35-1.97-3.44-2.24-4.18-2.27-1.78-.18-3.47 1.05-4.37 1.05-.9 0-2.29-1.02-3.77-1-1.94.03-3.72 1.13-4.72 2.86-2.01 3.49-.51 8.65 1.44 11.49.96 1.38 2.1 2.93 3.6 2.87 1.44-.06 1.99-.93 3.73-.93s2.23.93 3.76.9c1.55-.02 2.54-1.41 3.49-2.8 1.1-1.6 1.55-3.15 1.58-3.23-.03-.02-3.03-1.16-3.03-4.59zM14.37 4.02c.8-.96 1.33-2.3 1.19-3.63-1.15.05-2.54.77-3.37 1.73-.74.85-1.38 2.21-1.21 3.52 1.28.1 2.59-.66 3.39-1.62z"/></svg>`

const providerInfo = ref([])
const dialogVisible = ref(false)
const dialogProvider = ref(null)

onMounted(async () => {
  try {
    providerInfo.value = await socialService.providers()
  } catch {
    providerInfo.value = []
  }
})

const buttons = computed(() => {
  const infoById = new Map(providerInfo.value.map((p) => [p.id, p]))
  return [
    {
      id: 'google',
      label: 'Google',
      svg: GOOGLE_LOGO,
      enabled: Boolean(infoById.get('google')?.enabled),
      note: infoById.get('google')?.note
    },
    {
      id: 'github',
      label: 'GitHub',
      svg: GITHUB_LOGO,
      enabled: Boolean(infoById.get('github')?.enabled),
      note: infoById.get('github')?.note
    },
    {
      id: 'apple',
      label: 'Apple',
      svg: APPLE_LOGO,
      enabled: Boolean(infoById.get('apple')?.enabled),
      note:
        infoById.get('apple')?.note ||
        'Apple requires an Apple Developer account — not bundled. Use email & password or enable GitHub/Google.'
    }
  ]
})

const setupSteps = computed(() => {
  if (dialogProvider.value?.id === 'github') {
    return [
      'Go to github.com/settings/developers → OAuth Apps → New OAuth App.',
      'Homepage URL: http://localhost:3001',
      'Authorization callback URL: http://localhost:8080/login/oauth2/code/github',
      'Copy the Client ID and generate a Client Secret.',
      'Add them to backend/.env.properties as GITHUB_CLIENT_ID and GITHUB_CLIENT_SECRET, then restart the backend.'
    ]
  }
  if (dialogProvider.value?.id === 'google') {
    return [
      'Go to console.cloud.google.com/apis/credentials → Create credentials → OAuth client ID (Web application).',
      'Authorized JavaScript origins: http://localhost:3001',
      'Authorized redirect URIs: http://localhost:8080/login/oauth2/code/google',
      'Copy the Client ID and Client Secret.',
      'Add them to backend/.env.properties as GOOGLE_CLIENT_ID and GOOGLE_CLIENT_SECRET, then restart the backend.'
    ]
  }
  return []
})

function openDialog(provider) {
  dialogProvider.value = provider
  dialogVisible.value = true
}
</script>

<template>
  <div class="social-buttons">
    <template v-for="b in buttons" :key="b.id">
      <!-- enabled: real OAuth flow -->
      <a v-if="b.enabled" :href="'/oauth2/authorization/' + b.id" class="social-btn">
        <span class="social-logo" v-html="b.svg"></span>
        Continue with {{ b.label }}
      </a>
      <!-- disabled: honest setup dialog -->
      <button v-else type="button" class="social-btn" @click="openDialog(b)">
        <span class="social-logo" v-html="b.svg"></span>
        Continue with {{ b.label }}
      </button>
    </template>

    <el-dialog v-model="dialogVisible" width="520px" :title="'Enable ' + (dialogProvider?.label || '') + ' sign-in'">
      <template v-if="dialogProvider && setupSteps.length">
        <ol class="setup-steps">
          <li v-for="(step, i) in setupSteps" :key="i">{{ step }}</li>
        </ol>
        <p class="setup-note">
          The buttons become live automatically once the credentials are in place —
          no code changes needed. Accounts link by email when it matches an
          existing account.
        </p>
      </template>
      <template v-else-if="dialogProvider">
        <p class="setup-note">{{ dialogProvider.note }}</p>
      </template>
      <template #footer>
        <el-button @click="dialogVisible = false">Got it</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.social-buttons {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.social-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  width: 100%;
  height: 42px;
  border: 1px solid var(--line-strong);
  border-radius: 10px;
  background: var(--surface);
  color: var(--ink);
  font-family: inherit;
  font-size: 13.5px;
  font-weight: 550;
  text-decoration: none;
  cursor: pointer;
  transition: background-color 0.15s ease, border-color 0.15s ease, box-shadow 0.15s ease;
}
.social-btn:hover {
  background: var(--surface-2);
  border-color: var(--line-strong);
  box-shadow: var(--shadow-1);
}
.social-logo {
  display: inline-flex;
  align-items: center;
  justify-content: center;
}
.social-logo :deep(svg) {
  display: block;
}
.setup-steps {
  margin: 0;
  padding-left: 20px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  font-size: 13.5px;
  line-height: 1.55;
  color: var(--ink-2);
}
.setup-note {
  margin: 14px 0 0;
  font-size: 13px;
  color: var(--ink-3);
  line-height: 1.6;
  background: var(--brand-soft);
  border-radius: 8px;
  padding: 10px 12px;
}
</style>
