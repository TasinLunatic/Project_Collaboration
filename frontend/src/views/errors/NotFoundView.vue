<script setup>
import { useRouter } from 'vue-router'
const router = useRouter()
</script>

<template>
  <div class="error-page">
    <el-result icon="warning" title="404 — Not Found" sub-title="The page you are looking for does not exist.">
      <template #extra>
        <el-button type="primary" @click="router.push({ name: 'dashboard' })">Go to dashboard</el-button>
      </template>
    </el-result>
  </div>
</template>

<style scoped>
.error-page {
  min-height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
}
</style>
