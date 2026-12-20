<script setup>
defineProps({
  label: { type: String, required: true },
  color: { type: String, default: '#475569' },
  bg: { type: String, default: '#f1f5f9' }
})
</script>

<template>
  <span class="badge" :style="{ color, background: bg }">{{ label }}</span>
</template>
