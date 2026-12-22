<script setup>
import MetaBadge from './MetaBadge.vue'
import { PRIORITY_META } from '@/utils/constants'

const props = defineProps({
  priority: { type: String, required: true }
})

function meta() {
  return PRIORITY_META[props.priority] || { label: props.priority, color: '#475467', bg: '#eef0f6' }
}
</script>

<template>
  <MetaBadge :label="meta().label" :color="meta().color" :bg="meta().bg" />
</template>
