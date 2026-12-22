<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import RoleBadge from '@/components/common/RoleBadge.vue'
import UserAvatar from '@/components/common/UserAvatar.vue'
import projectService from '@/services/project.service'
import authService from '@/services/auth.service'
import { errorMessage } from '@/services/http'
import { formatDate } from '@/utils/dates'

const props = defineProps({
  project: { type: Object, required: true },
  myUserId: { type: Number, default: null }
})

const emit = defineEmits(['changed'])

const isLeader = () => props.project.myRole === 'TEAM_LEADER'

// --- add member ---
const searchQuery = ref('')
const searchResults = ref([])
const searching = ref(false)
const addingUserId = ref(null)
const addingRole = ref('MEMBER')
const adding = ref(false)

async function search() {
  if (!searchQuery.value || searchQuery.value.trim().length < 2) {
    ElMessage.warning('Type at least 2 characters to search')
    return
  }
  searching.value = true
  try {
    searchResults.value = await authService.searchUsers(searchQuery.value.trim())
    if (searchResults.value.length === 0) {
      ElMessage.info('No users found')
    }
  } catch (e) {
    ElMessage.error(errorMessage(e, 'Search failed'))
  } finally {
    searching.value = false
  }
}

async function addMember() {
  if (!addingUserId.value) {
    ElMessage.warning('Pick a user from the search results first')
    return
  }
  adding.value = true
  try {
    const added = await projectService.addMember(props.project.id, {
      usernameOrEmail: searchResults.value.find((u) => u.id === addingUserId.value).username,
      role: addingRole.value
    })
    ElMessage.success(`${added.fullName} added as ${added.role.replaceAll('_', ' ').toLowerCase()}`)
    addingUserId.value = null
    searchQuery.value = ''
    searchResults.value = []
    emit('changed')
  } catch (e) {
    ElMessage.error(errorMessage(e, 'Could not add the member'))
  } finally {
    adding.value = false
  }
}

// --- role change / remove ---
const busyIds = ref(new Set())

async function changeRole(member, role) {
  if (member.role === role) return
  busyIds.value.add(member.id)
  try {
    await projectService.updateMemberRole(props.project.id, member.id, { role })
    ElMessage.success(`${member.fullName} is now ${role.replaceAll('_', ' ').toLowerCase()}`)
    emit('changed')
  } catch (e) {
    ElMessage.error(errorMessage(e, 'Role change failed'))
  } finally {
    busyIds.value.delete(member.id)
  }
}

async function removeMember(member) {
  try {
    await ElMessageBox.confirm(
      `Remove ${member.fullName} from this project?`,
      'Remove member',
      { type: 'warning', confirmButtonText: 'Remove', confirmButtonClass: 'el-button--danger' }
    )
  } catch {
    return
  }
  busyIds.value.add(member.id)
  try {
    await projectService.removeMember(props.project.id, member.id)
    ElMessage.success(`${member.fullName} removed`)
    emit('changed')
  } catch (e) {
    ElMessage.error(errorMessage(e, 'Could not remove the member'))
  } finally {
    busyIds.value.delete(member.id)
  }
}
</script>

<template>
  <div>
    <!-- add member (leader only) -->
    <div v-if="isLeader()" class="add-member page-card">
      <div class="section-title">Add member</div>
      <div class="add-member-row">
        <el-input
          v-model="searchQuery"
          placeholder="Search by username or full name (min 2 chars)"
          class="add-search"
          @keyup.enter="search"
        >
          <template #append>
            <el-button :loading="searching" @click="search">Search</el-button>
          </template>
        </el-input>
        <el-select v-model="addingUserId" placeholder="Pick a user" class="add-select">
          <el-option v-for="u in searchResults" :key="u.id" :label="`${u.fullName} (@${u.username})`" :value="u.id" />
        </el-select>
        <el-select v-model="addingRole" class="add-select">
          <el-option label="Member" value="MEMBER" />
          <el-option label="Faculty Advisor" value="FACULTY_ADVISOR" />
        </el-select>
        <el-button type="primary" :loading="adding" @click="addMember">Add</el-button>
      </div>
    </div>

    <!-- member table -->
    <div class="page-card">
      <div class="section-title">Team ({{ project.members.length }})</div>
      <el-table :data="project.members" style="width: 100%">
        <el-table-column label="Member" min-width="200">
          <template #default="{ row }">
            <div class="member-cell">
              <UserAvatar :name="row.fullName" :user-id="row.userId" :size="28" class="avatar" />
              <div>
                <div>{{ row.fullName }}</div>
                <div class="text-secondary">@{{ row.username }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="Email" min-width="200">
          <template #default="{ row }">
            <span v-if="row.email">{{ row.email }}</span>
            <span v-else class="text-secondary">Hidden by privacy setting</span>
          </template>
        </el-table-column>
        <el-table-column label="Role" min-width="170">
          <template #default="{ row }">
            <el-select
              v-if="isLeader()"
              :model-value="row.role"
              :disabled="busyIds.has(row.id)"
              style="width: 160px"
              @change="(role) => changeRole(row, role)"
            >
              <el-option label="Team Leader" value="TEAM_LEADER" />
              <el-option label="Member" value="MEMBER" />
              <el-option label="Faculty Advisor" value="FACULTY_ADVISOR" />
            </el-select>
            <RoleBadge v-else :role="row.role" />
          </template>
        </el-table-column>
        <el-table-column label="Joined" width="130">
          <template #default="{ row }">{{ formatDate(row.joinedAt?.slice(0, 10)) }}</template>
        </el-table-column>
        <el-table-column v-if="isLeader()" label="" width="90" align="right">
          <template #default="{ row }">
            <el-button
              type="danger"
              text
              :disabled="busyIds.has(row.id)"
              @click="removeMember(row)"
            >
              Remove
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <p class="leader-note text-secondary">
        A project must keep at least one Team Leader — promote another member before demoting or
        removing the last leader.
      </p>
    </div>
  </div>
</template>

<style scoped>
.add-member {
  margin-bottom: 14px;
}
.section-title {
  font-weight: 650;
  font-size: 15px;
  letter-spacing: -0.012em;
  margin-bottom: 12px;
}
.add-member-row {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}
.add-search {
  flex: 1;
  min-width: 240px;
}
.add-select {
  width: 180px;
}
.member-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}
.avatar {
  background: var(--avatar-bg);
  color: var(--avatar-text);
  font-size: 12px;
  flex-shrink: 0;
}
.leader-note {
  margin-top: 12px;
  font-size: 12px;
}
</style>
