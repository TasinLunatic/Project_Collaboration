<script setup>
import { KanbanSquare, FolderKanban, MessageSquareText, ChartColumn } from 'lucide-vue-next'

const features = [
  {
    icon: FolderKanban,
    title: 'Kanban workflows',
    desc: 'Drag tasks from To Do to Completed with automatic overdue detection.'
  },
  {
    icon: MessageSquareText,
    title: 'Advisor feedback',
    desc: 'Archive documents and get structured review comments from your faculty advisor.'
  },
  {
    icon: ChartColumn,
    title: 'Live analytics',
    desc: 'Completion rates and team workload charts, always up to date.'
  }
]
</script>

<template>
  <div class="auth-shell">
    <!-- brand panel -->
    <aside class="brand-panel">
      <div class="brand-top">
        <span class="logo-mark"><KanbanSquare :size="16" :stroke-width="2" /></span>
        <span class="brand-name">KanbanFlow</span>
      </div>

      <div class="brand-body">
        <h1 class="headline">Ship course projects with total clarity.</h1>
        <p class="subline">
          A modern collaboration space for student teams — Kanban boards,
          document review and progress analytics in one place.
        </p>
        <ul class="features">
          <li v-for="f in features" :key="f.title">
            <span class="feature-icon">
              <component :is="f.icon" :size="16" :stroke-width="1.9" />
            </span>
            <div class="feature-text">
              <strong>{{ f.title }}</strong>
              <span>{{ f.desc }}</span>
            </div>
          </li>
        </ul>
      </div>

      <p class="brand-foot">Spring Boot · Vue 3 · MySQL</p>
    </aside>

    <!-- form panel -->
    <main class="form-panel">
      <div class="auth-card">
        <slot />
      </div>
    </main>
  </div>
</template>

<style scoped>
.auth-shell {
  min-height: 100%;
  display: grid;
  grid-template-columns: 1.15fr 1fr;
}

/* ---------- brand panel: deep navy + decorations ---------- */
.brand-panel {
  position: relative;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  padding: 44px 52px;
  color: #f2f5ff;
  background:
    radial-gradient(720px 420px at 110% -8%, rgba(99, 102, 241, 0.35), transparent 62%),
    radial-gradient(560px 380px at -12% 108%, rgba(37, 99, 235, 0.28), transparent 60%),
    linear-gradient(158deg, #0e1a33 0%, #131f3d 55%, #10182e 100%);
}
.brand-panel::before {
  content: '';
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(148, 163, 255, 0.07) 1px, transparent 1px),
    linear-gradient(90deg, rgba(148, 163, 255, 0.07) 1px, transparent 1px);
  background-size: 44px 44px;
  mask-image: radial-gradient(ellipse at 30% 30%, black 30%, transparent 75%);
  -webkit-mask-image: radial-gradient(ellipse at 30% 30%, black 30%, transparent 75%);
  pointer-events: none;
}
.brand-top {
  display: flex;
  align-items: center;
  gap: 10px;
  position: relative;
}
.logo-mark {
  width: 32px;
  height: 32px;
  border-radius: 10px;
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  box-shadow: 0 4px 18px rgba(99, 102, 241, 0.45);
  display: inline-flex;
  align-items: center;
  justify-content: center;
}
.brand-name {
  font-weight: 700;
  font-size: 16px;
  letter-spacing: -0.02em;
}
.brand-body {
  position: relative;
  max-width: 480px;
}
.headline {
  font-size: 36px;
  font-weight: 750;
  letter-spacing: -0.03em;
  line-height: 1.15;
  margin: 0 0 14px;
}
.subline {
  font-size: 15px;
  line-height: 1.65;
  color: rgba(226, 232, 255, 0.78);
  margin: 0 0 30px;
}
.features {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.features li {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}
.feature-icon {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: rgba(129, 140, 248, 0.16);
  border: 1px solid rgba(165, 180, 252, 0.25);
  color: #a5b4fc;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.feature-text {
  display: flex;
  flex-direction: column;
  gap: 3px;
}
.feature-text strong {
  font-size: 14px;
  font-weight: 650;
}
.feature-text span {
  font-size: 13px;
  line-height: 1.55;
  color: rgba(226, 232, 255, 0.66);
}
.brand-foot {
  position: relative;
  font-size: 12px;
  color: rgba(226, 232, 255, 0.45);
  letter-spacing: 0.02em;
}

/* ---------- form panel ---------- */
.form-panel {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 24px;
  background: var(--bg);
}
.auth-card {
  width: 100%;
  max-width: 400px;
}

@media (max-width: 900px) {
  .auth-shell {
    grid-template-columns: 1fr;
  }
  .brand-panel {
    padding: 26px 24px 30px;
  }
  .headline {
    font-size: 26px;
  }
  .subline,
  .features {
    display: none;
  }
  .brand-foot {
    display: none;
  }
}
</style>
