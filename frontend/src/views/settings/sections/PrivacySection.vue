<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import authService from '@/services/auth.service'
import { errorMessage } from '@/services/http'

const auth = useAuthStore()

const profile = ref(null)
const showEmail = ref(true)
const saving = ref(false)

onMounted(async () => {
  await auth.fetchProfile().catch(() => {})
  profile.value = auth.user
  showEmail.value = auth.user?.showEmail !== false
})

/**
 * Toggles email visibility in team rosters. The backend enforces the rule —
 * this switch is only the UI (never the security boundary).
 */
async function onToggle(value) {
  showEmail.value = value
  saving.value = true
  try {
    const updated = await authService.updateProfile({
      fullName: profile.value.fullName,
      email: profile.value.email,
      showEmail: value
    })
    auth.user = { ...auth.user, ...updated }
    localStorage.setItem('kanban_user', JSON.stringify(auth.user))
    ElMessage.success(value ? 'Your email is now visible to teammates' : 'Your email is now hidden from teammates')
  } catch (e) {
    showEmail.value = !value // revert on failure
    ElMessage.error(errorMessage(e, 'Could not update the privacy setting'))
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <div class="privacy-grid">
    <div class="page-card">
      <h3 class="card-title">Email visibility</h3>
      <div class="setting-row">
        <div class="setting-info">
          <div class="setting-name">Show my email to teammates</div>
          <div class="setting-desc">
            When off, your email is hidden in project rosters for everyone except
            yourself. Your name and username stay visible.
          </div>
        </div>
        <el-switch
          :model-value="showEmail"
          :loading="saving"
          @change="onToggle"
        />
      </div>
      <div class="setting-state" :class="{ off: !showEmail }">
        <span class="state-dot"></span>
        {{ showEmail ? 'Currently visible in team rosters' : 'Currently hidden from team rosters' }}
      </div>
    </div>

    <div class="page-card">
      <h3 class="card-title">Data & privacy</h3>
      <ul class="privacy-list">
        <li>
          <strong>Where your data lives</strong> — everything is stored on the
          project's own MySQL database and local file storage. No third-party
          services receive your data.
        </li>
        <li>
          <strong>Sessions</strong> — you sign in with a stateless JWT that
          expires after 24 hours. Logging out immediately discards the token
          on this device.
        </li>
        <li>
          <strong>Documents</strong> — uploaded files are visible only to
          participants of the project (team leader, members and the faculty
          advisor).
        </li>
        <li>
          <strong>Passwords</strong> — stored only as BCrypt hashes; nobody,
          including administrators, can read your plaintext password.
        </li>
      </ul>
    </div>
  </div>
</template>

<style scoped>
.privacy-grid {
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
.setting-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}
.setting-info {
  min-width: 0;
}
.setting-name {
  font-size: 14px;
  font-weight: 600;
}
.setting-desc {
  font-size: 12.5px;
  color: var(--ink-3);
  line-height: 1.6;
  margin-top: 4px;
}
.setting-state {
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: 12.5px;
  color: var(--ok);
  background: var(--ok-soft);
  border-radius: 8px;
  padding: 8px 12px;
  margin-top: 14px;
}
.setting-state.off {
  color: var(--warn);
  background: var(--warn-soft);
}
.state-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: currentColor;
  flex-shrink: 0;
}
.privacy-list {
  margin: 0;
  padding: 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.privacy-list li {
  font-size: 13px;
  color: var(--ink-2);
  line-height: 1.6;
}
.privacy-list strong {
  color: var(--ink);
  display: block;
  font-size: 13.5px;
  margin-bottom: 2px;
}
@media (max-width: 900px) {
  .privacy-grid {
    grid-template-columns: 1fr;
  }
}
</style>
