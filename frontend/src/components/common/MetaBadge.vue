<script setup>
defineProps({
  label: { type: String, required: true },
  color: { type: String, default: '#475467' },
  bg: { type: String, default: '#eef0f6' }
})
</script>

<template>
  <span class="badge" :style="{ color, background: bg }">{{ label }}</span>
</template>
