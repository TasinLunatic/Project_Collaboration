<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import projectService from '@/services/project.service'
import ProjectStatusBadge from '@/components/common/ProjectStatusBadge.vue'
import EmptyState from '@/components/common/EmptyState.vue'

const router = useRouter()
const projects = ref([])
const loading = ref(true)

onMounted(async () => {
  try {
    projects.value = await projectService.list()
  } finally {
    loading.value = false
  }
})

const howTo = [
  {
    title: 'How do I create a project?',
    answer:
      'Use the New Project button on the My Projects page (or the + in the sidebar). You automatically become the project\'s Team Leader.'
  },
  {
    title: 'How do I add teammates?',
    answer:
      'Open your project → Team tab → search by username or full name → add them as Member or Faculty Advisor. The Team Leader can also change roles or remove members.'
  },
  {
    title: 'How does the Kanban board work?',
    answer:
      'Drag cards between To Do, In Progress and Completed. Every move is saved immediately. Members can only move tasks assigned to themselves; the Team Leader can move any card.'
  },
  {
    title: 'When is a task overdue?',
    answer:
      'A task is flagged overdue automatically when its due date is in the past and it is not completed. Completing it (or extending the due date) removes the flag instantly.'
  },
  {
    title: 'What files can I upload?',
    answer:
      'pdf, doc, docx, xls, xlsx, ppt, pptx, txt, md, zip, png, jpg and jpeg — up to 10 MB per file. Files are stored on the server, outside any public folder.'
  },
  {
    title: 'Who can see my documents?',
    answer:
      'Only participants of the project: the Team Leader, members and the faculty advisor. Nobody outside the project can view or download them.'
  },
  {
    title: 'How does advisor feedback work?',
    answer:
      'The faculty advisor opens a document and leaves comments. Everyone in the project can read the feedback thread; only the advisor can post.'
  }
]

const troubleshooting = [
  {
    problem: 'Login or the dashboard fails with "Cannot reach the server"',
    fix: 'The Spring Boot backend is not running. Start it with: mvn -f backend/pom.xml spring-boot:run and wait for "Started ProjectKanbanApplication". Then refresh the browser.'
  },
  {
    problem: 'The backend fails to start with a database error',
    fix: 'Make sure the MySQL80 service is running, and that backend/.env.properties contains your real DB_PASSWORD and a JWT_SECRET of at least 32 characters.'
  },
  {
    problem: 'The backend says port 8080 is already in use',
    fix: 'Another copy is running. Find it with: netstat -ano | findstr :8080 and stop it with: taskkill /PID <pid> /F'
  },
  {
    problem: 'I cannot drag a task card',
    fix: 'Members can only move tasks assigned to themselves. If you need to move someone else\'s card, ask the Team Leader.'
  },
  {
    problem: 'An upload is rejected',
    fix: 'Check the file extension against the allowed list and keep it under 10 MB. Empty files are rejected too.'
  },
  {
    problem: 'Charts show nothing',
    fix: 'The project has no tasks yet. Create task cards and the statistics fill in automatically.'
  }
]
</script>

<template>
  <div class="help-grid">
    <!-- advisor contacts -->
    <div class="page-card">
      <h3 class="card-title">Contact your advisor</h3>
      <p class="card-desc">
        Your faculty advisors review documents and track progress. Reach them
        through your institution's email for course-related questions.
      </p>
      <div v-loading="loading" class="advisor-list">
        <div v-for="p in projects" :key="p.id" class="advisor-row">
          <div class="advisor-project" @click="router.push({ name: 'project-detail', params: { id: p.id } })">
            {{ p.name }}
          </div>
          <ProjectStatusBadge :status="p.status" />
          <div class="advisor-names">
            <span class="advisor-label">Advisor:</span>
            {{ p.advisorNames?.join(', ') || 'Not assigned yet' }}
          </div>
        </div>
        <EmptyState
          v-if="!loading && projects.length === 0"
          title="No projects yet"
          description="Join or create a project and its advisor will be listed here."
        />
      </div>
    </div>

    <!-- how-to -->
    <div class="page-card">
      <h3 class="card-title">How to use the application</h3>
      <el-collapse class="faq">
        <el-collapse-item v-for="item in howTo" :key="item.title" :title="item.title">
          <p class="faq-answer">{{ item.answer }}</p>
        </el-collapse-item>
      </el-collapse>
    </div>

    <!-- troubleshooting -->
    <div class="page-card help-wide">
      <h3 class="card-title">Troubleshooting</h3>
      <div class="trouble-list">
        <div v-for="item in troubleshooting" :key="item.problem" class="trouble-item">
          <div class="trouble-problem">{{ item.problem }}</div>
          <div class="trouble-fix">{{ item.fix }}</div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.help-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
  align-items: start;
}
.help-wide {
  grid-column: 1 / -1;
}
.card-title {
  margin: 0 0 8px;
  font-size: 15px;
  font-weight: 650;
  letter-spacing: -0.012em;
}
.card-desc {
  margin: 0 0 12px;
  font-size: 13px;
  color: var(--ink-3);
  line-height: 1.6;
}
.advisor-list {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-height: 40px;
}
.advisor-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 9px 10px;
  border-radius: 10px;
  transition: background-color 0.15s ease;
}
.advisor-row:hover {
  background: var(--surface-2);
}
.advisor-project {
  font-weight: 550;
  font-size: 13.5px;
  cursor: pointer;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.advisor-project:hover {
  color: var(--brand);
}
.advisor-names {
  margin-left: auto;
  font-size: 12.5px;
  color: var(--ink-3);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.advisor-label {
  color: var(--ink-4);
}
.faq :deep(.el-collapse-item__header) {
  font-size: 13.5px;
  font-weight: 550;
  height: 42px;
}
.faq-answer {
  margin: 0;
  font-size: 13px;
  color: var(--ink-3);
  line-height: 1.65;
  padding-bottom: 4px;
}
.trouble-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.trouble-item {
  border: 1px solid var(--line);
  border-radius: 10px;
  padding: 12px 14px;
}
.trouble-problem {
  font-size: 13.5px;
  font-weight: 600;
  margin-bottom: 4px;
}
.trouble-fix {
  font-size: 13px;
  color: var(--ink-3);
  line-height: 1.6;
}
@media (max-width: 900px) {
  .help-grid {
    grid-template-columns: 1fr;
  }
  .help-wide {
    grid-column: auto;
  }
}
</style>
