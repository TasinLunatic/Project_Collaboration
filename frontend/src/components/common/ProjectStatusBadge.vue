<script setup>
import MetaBadge from './MetaBadge.vue'
import { PROJECT_STATUS_META } from '@/utils/constants'

const props = defineProps({
  status: { type: String, required: true }
})

function meta() {
  return PROJECT_STATUS_META[props.status] || { label: props.status, color: '#475569', bg: '#f1f5f9' }
}
</script>

<template>
  <MetaBadge :label="meta().label" :color="meta().color" :bg="meta().bg" />
</template>
