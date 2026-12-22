<script setup>
import MetaBadge from './MetaBadge.vue'
import { ROLE_META } from '@/utils/constants'

const props = defineProps({
  role: { type: String, required: true }
})

function meta() {
  return ROLE_META[props.role] || { label: props.role, color: '#475467', bg: '#eef0f6' }
}
</script>

<template>
  <MetaBadge :label="meta().label" :color="meta().color" :bg="meta().bg" />
</template>
