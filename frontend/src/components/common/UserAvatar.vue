<script setup>
import { computed, ref, watch } from 'vue'
import { avatarUrl, avatarVersion } from '@/utils/avatar'

/**
 * Avatar with automatic fallback to initials:
 * - loads the profile picture when the user has one (and the viewer may see it),
 * - falls back to the first letter of the name on load error (e.g. no picture),
 * - reacts to the GLOBAL avatar version, so an upload anywhere in the app
 *   makes every avatar retry (and clear its fallback state).
 */
const props = defineProps({
  name: { type: String, default: '' },
  userId: { type: [Number, String], default: null },
  size: { type: Number, default: 30 },
  version: { type: Number, default: 0 }
})

const failed = ref(false)

const src = computed(() => {
  // reactive dependency on the global version: re-evaluates after any upload
  const global = avatarVersion.value
  if (!props.userId || failed.value) return ''
  return avatarUrl(props.userId, props.version + global)
})

watch(
  () => [props.userId, props.version, avatarVersion.value],
  () => {
    failed.value = false // retry after an upload, a version bump, or a user change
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
