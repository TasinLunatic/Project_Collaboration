<script setup>
defineProps({
  title: { type: String, default: 'Nothing here yet' },
  description: { type: String, default: '' }
})
</script>

<template>
  <div class="empty-state">
    <el-icon :size="40" color="#94a3b8"><Inbox /></el-icon>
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
  gap: 6px;
  padding: 36px 16px;
  text-align: center;
}
.empty-title {
  margin: 4px 0 0;
  font-weight: 600;
  color: var(--app-text);
}
.empty-description {
  margin: 0;
  font-size: 13px;
  color: var(--app-text-secondary);
  max-width: 360px;
}
</style>
