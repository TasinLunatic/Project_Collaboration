<script setup>
import { ref } from 'vue'
import PersonalSection from './sections/PersonalSection.vue'
import PrivacySection from './sections/PrivacySection.vue'
import SecuritySection from './sections/SecuritySection.vue'
import HelpSection from './sections/HelpSection.vue'

const activeTab = ref('personal')
</script>

<template>
  <div>
    <div class="page-heading">
      <h1 class="page-title">Settings</h1>
      <p class="page-subtitle">
        Manage your personal details, privacy, security and help resources
      </p>
    </div>

    <el-tabs v-model="activeTab" class="settings-tabs">
      <el-tab-pane label="Personal" name="personal">
        <PersonalSection />
      </el-tab-pane>
      <el-tab-pane label="Privacy" name="privacy">
        <PrivacySection />
      </el-tab-pane>
      <el-tab-pane label="Security" name="security">
        <SecuritySection />
      </el-tab-pane>
      <el-tab-pane label="Help" name="help">
        <HelpSection />
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<style scoped>
.page-heading {
  margin-bottom: 16px;
}
.settings-tabs :deep(.el-tabs__item) {
  font-size: 13.5px;
  font-weight: 500;
  color: var(--ink-3);
}
.settings-tabs :deep(.el-tabs__item.is-active) {
  font-weight: 650;
}
.settings-tabs :deep(.el-tabs__nav-wrap::after) {
  background-color: var(--line);
  height: 1px;
}
</style>
