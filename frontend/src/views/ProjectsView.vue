<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import http, { errorMessage } from '../api/http'
import type { Project } from '../api/projects'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const router = useRouter()
const projects = ref<Project[]>([])
const loading = ref(false)
const dialog = ref(false)
const form = reactive({ code: '', name: '', budget: 0, dates: [] as string[] })
const canCreate = computed(() => auth.hasRole('ADMIN') || auth.hasRole('PROJECT_MANAGER'))

async function load() {
  loading.value = true
  try {
    const { data } = await http.get('/projects', { params: { size: 100, sort: 'code' } })
    projects.value = data.content
  } catch (e) {
    ElMessage.error(errorMessage(e))
  } finally {
    loading.value = false
  }
}

async function create() {
  try {
    const { data } = await http.post<Project>('/projects', {
      code: form.code,
      name: form.name,
      budget: form.budget,
      startDate: form.dates?.[0] ?? null,
      endDate: form.dates?.[1] ?? null
    })
    dialog.value = false
    Object.assign(form, { code: '', name: '', budget: 0, dates: [] })
    ElMessage.success('Project created')
    await router.push(`/projects/${data.id}`)
  } catch (e) {
    ElMessage.error(errorMessage(e))
  }
}

onMounted(load)
</script>

<template>
  <div class="bar">
    <h2>Projects</h2>
    <el-button v-if="canCreate" type="primary" @click="dialog = true">New project</el-button>
  </div>
  <el-table :data="projects" v-loading="loading" @row-click="(r: Project) => router.push(`/projects/${r.id}`)">
    <el-table-column prop="code" label="Code" width="140" />
    <el-table-column prop="name" label="Name" />
    <el-table-column prop="status" label="Status" width="130" />
    <el-table-column label="Budget" width="160" align="right">
      <template #default="{ row }">{{ row.budget.toLocaleString(undefined, { minimumFractionDigits: 2 }) }}</template>
    </el-table-column>
    <el-table-column prop="startDate" label="Start" width="120" />
    <el-table-column prop="endDate" label="End" width="120" />
  </el-table>

  <el-dialog v-model="dialog" title="New project" width="460px">
    <el-form label-position="top">
      <el-form-item label="Code"><el-input v-model="form.code" /></el-form-item>
      <el-form-item label="Name"><el-input v-model="form.name" /></el-form-item>
      <el-form-item label="Budget"><el-input-number v-model="form.budget" :min="0" :precision="2" :step="1000" style="width: 100%" /></el-form-item>
      <el-form-item label="Start / end date">
        <el-date-picker v-model="form.dates" type="daterange" value-format="YYYY-MM-DD" style="width: 100%" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dialog = false">Cancel</el-button>
      <el-button type="primary" @click="create">Create</el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.bar { display: flex; justify-content: space-between; align-items: center; }
:deep(.el-table__row) { cursor: pointer; }
</style>
