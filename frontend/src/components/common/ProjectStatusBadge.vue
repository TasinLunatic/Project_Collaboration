<script setup>
import MetaBadge from './MetaBadge.vue'
import { PROJECT_STATUS_META } from '@/utils/constants'

const props = defineProps({
  status: { type: String, required: true }
})

function meta() {
  return PROJECT_STATUS_META[props.status] || { label: props.status, color: '#475467', bg: '#eef0f6' }
}
</script>

<template>
  <MetaBadge :label="meta().label" :color="meta().color" :bg="meta().bg" />
</template>
