<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import http, { errorMessage } from '../api/http'

interface User {
  id: number
  username: string
  fullName: string
  email: string | null
  enabled: boolean
  roles: string[]
}

const ROLES = ['ADMIN', 'PROJECT_MANAGER', 'CONTRACT_MANAGER', 'FINANCE', 'APPROVER', 'VIEWER']
const users = ref<User[]>([])
const loading = ref(false)
const dialog = ref(false)
const form = reactive({ username: '', password: '', fullName: '', email: '', roles: [] as string[] })

async function load() {
  loading.value = true
  try {
    const { data } = await http.get('/users', { params: { size: 100 } })
    users.value = data.content
  } catch (e) {
    ElMessage.error(errorMessage(e))
  } finally {
    loading.value = false
  }
}

async function create() {
  try {
    await http.post('/users', { ...form, email: form.email || null })
    dialog.value = false
    Object.assign(form, { username: '', password: '', fullName: '', email: '', roles: [] })
    ElMessage.success('User created')
    await load()
  } catch (e) {
    ElMessage.error(errorMessage(e))
  }
}

onMounted(load)
</script>

<template>
  <div class="bar">
    <h2>Users</h2>
    <el-button type="primary" @click="dialog = true">New user</el-button>
  </div>
  <el-table :data="users" v-loading="loading">
    <el-table-column prop="username" label="Username" />
    <el-table-column prop="fullName" label="Name" />
    <el-table-column prop="email" label="Email" />
    <el-table-column label="Roles">
      <template #default="{ row }">
        <el-tag v-for="r in row.roles" :key="r" style="margin-right: 4px">{{ r }}</el-tag>
      </template>
    </el-table-column>
    <el-table-column label="Enabled" width="90">
      <template #default="{ row }">{{ row.enabled ? 'Yes' : 'No' }}</template>
    </el-table-column>
  </el-table>

  <el-dialog v-model="dialog" title="New user" width="440px">
    <el-form label-position="top">
      <el-form-item label="Username"><el-input v-model="form.username" /></el-form-item>
      <el-form-item label="Password (min 8)"><el-input v-model="form.password" type="password" show-password /></el-form-item>
      <el-form-item label="Full name"><el-input v-model="form.fullName" /></el-form-item>
      <el-form-item label="Email"><el-input v-model="form.email" /></el-form-item>
      <el-form-item label="Roles">
        <el-select v-model="form.roles" multiple style="width: 100%">
          <el-option v-for="r in ROLES" :key="r" :label="r" :value="r" />
        </el-select>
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
</style>
