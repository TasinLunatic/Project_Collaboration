<script setup>
import { computed, ref, watch } from 'vue'
import { avatarUrl } from '@/utils/avatar'

/**
 * Avatar with automatic fallback to initials:
 * - loads the profile picture when the user has one (and the viewer may see it),
 * - falls back to the first letter of the name on load error (e.g. no picture),
 * - `version` can be bumped after an upload to force a reload.
 */
const props = defineProps({
  name: { type: String, default: '' },
  userId: { type: [Number, String], default: null },
  size: { type: Number, default: 30 },
  version: { type: Number, default: 0 }
})

const failed = ref(false)

const src = computed(() => {
  if (!props.userId || failed.value) return ''
  return avatarUrl(props.userId, props.version)
})

watch(
  () => [props.userId, props.version],
  () => {
    failed.value = false
  }
)

const initial = computed(() => (props.name || '?').charAt(0).toUpperCase())

function onError() {
  failed.value = true
}
</script>

<template>
  <el-avatar :size="size" :src="src" class="user-avatar" @error="onError">
    {{ initial }}
  </el-avatar>
</template>
