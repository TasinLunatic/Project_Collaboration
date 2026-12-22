<script setup>
defineProps({
  title: { type: String, default: 'Nothing here yet' },
  description: { type: String, default: '' }
})
</script>

<template>
  <div class="empty-state">
    <div class="empty-icon">
      <el-icon :size="22"><Inbox /></el-icon>
    </div>
    <p class="empty-title">{{ title }}</p>
    <p v-if="description" class="empty-description">{{ description }}</p>
    <slot />
  </div>
</template>

<style scoped>
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 5px;
  padding: 40px 16px;
  text-align: center;
}
.empty-icon {
  width: 48px;
  height: 48px;
  border-radius: 14px;
  background: var(--surface-2);
  color: var(--ink-4);
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 6px;
}
.empty-title {
  margin: 0;
  font-weight: 600;
  font-size: 14px;
  color: var(--ink);
}
.empty-description {
  margin: 0;
  font-size: 13px;
  color: var(--ink-3);
  max-width: 360px;
  line-height: 1.55;
}
.empty-state :deep(.el-button) {
  margin-top: 8px;
}
</style>
