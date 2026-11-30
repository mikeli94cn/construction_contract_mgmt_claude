<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import http, { errorMessage } from '../api/http'
import { NEXT_STATUSES, PROJECT_ROLES, type Member, type Project, type ProjectRole, type ProjectStatus } from '../api/projects'
import { useAuthStore } from '../stores/auth'

interface DirectoryUser { id: number; username: string; fullName: string }

const route = useRoute()
const auth = useAuthStore()
const id = Number(route.params.id)
const project = ref<Project | null>(null)
const members = ref<Member[]>([])
const directory = ref<DirectoryUser[]>([])
const edit = reactive({ name: '', budget: 0, dates: [] as string[] })
const newMember = reactive({ userId: null as number | null, role: 'MEMBER' as ProjectRole })

const myRole = computed(() => members.value.find((m) => m.userId === auth.me?.id)?.projectRole)
const canManage = computed(() => auth.hasRole('ADMIN') || myRole.value === 'MANAGER')
const editable = computed(() => project.value && !['COMPLETED', 'CANCELLED'].includes(project.value.status))

async function load() {
  try {
    const [p, m] = await Promise.all([http.get<Project>(`/projects/${id}`), http.get<Member[]>(`/projects/${id}/members`)])
    project.value = p.data
    members.value = m.data
    Object.assign(edit, {
      name: p.data.name,
      budget: p.data.budget,
      dates: p.data.startDate && p.data.endDate ? [p.data.startDate, p.data.endDate] : []
    })
  } catch (e) {
    ElMessage.error(errorMessage(e))
  }
}

async function save() {
  try {
    await http.put(`/projects/${id}`, {
      name: edit.name,
      budget: edit.budget,
      startDate: edit.dates?.[0] ?? null,
      endDate: edit.dates?.[1] ?? null,
      ownerOrgUnitId: project.value!.ownerOrgUnitId,
      version: project.value!.version
    })
    ElMessage.success('Saved')
    await load()
  } catch (e) {
    ElMessage.error(errorMessage(e))
  }
}

async function changeStatus(status: ProjectStatus) {
  try {
    await ElMessageBox.confirm(`Change status to ${status}?`, 'Confirm')
    await http.post(`/projects/${id}/status`, { status, version: project.value!.version })
    await load()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(errorMessage(e))
  }
}

async function addMember() {
  if (newMember.userId == null) return
  try {
    await http.put(`/projects/${id}/members`, { userId: newMember.userId, projectRole: newMember.role })
    newMember.userId = null
    await load()
  } catch (e) {
    ElMessage.error(errorMessage(e))
  }
}

async function setRole(m: Member, role: ProjectRole) {
  try {
    await http.put(`/projects/${id}/members`, { userId: m.userId, projectRole: role })
  } catch (e) {
    ElMessage.error(errorMessage(e))
  }
  await load()
}

async function remove(m: Member) {
  try {
    await http.delete(`/projects/${id}/members/${m.userId}`)
    await load()
  } catch (e) {
    ElMessage.error(errorMessage(e))
  }
}

onMounted(async () => {
  await load()
  try {
    directory.value = (await http.get<DirectoryUser[]>('/user-directory')).data
  } catch {
    directory.value = []
  }
})
</script>

<template>
  <template v-if="project">
    <div class="bar">
      <h2>{{ project.code }} — {{ project.name }}</h2>
      <el-tag>{{ project.status }}</el-tag>
    </div>

    <el-card header="Details" class="section">
      <el-form label-position="top" :disabled="!canManage || !editable">
        <el-form-item label="Name"><el-input v-model="edit.name" /></el-form-item>
        <el-form-item label="Budget"><el-input-number v-model="edit.budget" :min="0" :precision="2" :step="1000" /></el-form-item>
        <el-form-item label="Start / end date">
          <el-date-picker v-model="edit.dates" type="daterange" value-format="YYYY-MM-DD" />
        </el-form-item>
        <el-button type="primary" @click="save">Save</el-button>
      </el-form>
      <div v-if="canManage" style="margin-top: 16px">
        <span style="margin-right: 8px">Move to:</span>
        <el-button v-for="s in NEXT_STATUSES[project.status]" :key="s" size="small" @click="changeStatus(s)">{{ s }}</el-button>
        <span v-if="!NEXT_STATUSES[project.status].length">No further transitions</span>
      </div>
    </el-card>

    <el-card header="Members" class="section">
      <el-table :data="members">
        <el-table-column prop="fullName" label="Name" />
        <el-table-column label="Project role" width="200">
          <template #default="{ row }">
            <el-select v-if="canManage" :model-value="row.projectRole" size="small" @change="(r: ProjectRole) => setRole(row, r)">
              <el-option v-for="r in PROJECT_ROLES" :key="r" :label="r" :value="r" />
            </el-select>
            <span v-else>{{ row.projectRole }}</span>
          </template>
        </el-table-column>
        <el-table-column v-if="canManage" width="100">
          <template #default="{ row }"><el-button link type="danger" @click="remove(row)">Remove</el-button></template>
        </el-table-column>
      </el-table>
      <div v-if="canManage" class="add">
        <el-select v-model="newMember.userId" filterable placeholder="Select user" style="width: 260px">
          <el-option v-for="u in directory" :key="u.id" :label="`${u.fullName} (${u.username})`" :value="u.id" />
        </el-select>
        <el-select v-model="newMember.role" style="width: 140px">
          <el-option v-for="r in PROJECT_ROLES" :key="r" :label="r" :value="r" />
        </el-select>
        <el-button type="primary" @click="addMember">Add / update</el-button>
      </div>
    </el-card>
  </template>
</template>

<style scoped>
.bar { display: flex; align-items: center; gap: 12px; }
.section { margin-bottom: 16px; }
.add { display: flex; gap: 8px; margin-top: 12px; }
</style>
