<script setup>
defineProps({
  days: { type: Number, default: 0 }
})
</script>

<!-- Overdue is always shown as label + icon — never color alone. -->
<template>
  <span class="badge overdue-badge">
    <el-icon :size="12"><Clock /></el-icon>
    {{ days > 0 ? `${days}d overdue` : 'Overdue' }}
  </span>
</template>
