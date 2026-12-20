<script setup>
import { useRouter } from 'vue-router'
const router = useRouter()
</script>

<template>
  <div class="error-page">
    <el-result icon="warning" title="403 — Unauthorized" sub-title="You don't have permission to view this page.">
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
