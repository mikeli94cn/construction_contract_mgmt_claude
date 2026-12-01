<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import http, { errorMessage } from '../api/http'
import { PARTNER_STATUSES, PARTNER_TYPES, canWritePartners, type Partner } from '../api/partners'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const router = useRouter()
const partners = ref<Partner[]>([])
const total = ref(0)
const loading = ref(false)
const dialog = ref(false)
const filter = reactive({ q: '', type: '', status: '', page: 1, size: 20 })
const form = reactive({ code: '', name: '', type: 'CONTRACTOR', taxNo: '', contactName: '', phone: '', email: '', address: '' })
const canWrite = computed(() => canWritePartners(auth.me?.roles ?? []))

async function load() {
  loading.value = true
  try {
    const { data } = await http.get('/partners', {
      params: {
        q: filter.q || undefined,
        type: filter.type || undefined,
        status: filter.status || undefined,
        page: filter.page - 1,
        size: filter.size,
        sort: 'code'
      }
    })
    partners.value = data.content
    total.value = data.totalElements
  } catch (e) {
    ElMessage.error(errorMessage(e))
  } finally {
    loading.value = false
  }
}

function search() {
  filter.page = 1
  load()
}

async function create() {
  try {
    const { data } = await http.post<Partner>('/partners', { ...form })
    dialog.value = false
    ElMessage.success('Partner created')
    await router.push(`/partners/${data.id}`)
  } catch (e) {
    ElMessage.error(errorMessage(e))
  }
}

onMounted(load)
</script>

<template>
  <div class="bar">
    <h2>Business partners</h2>
    <el-button v-if="canWrite" type="primary" @click="dialog = true">New partner</el-button>
  </div>
  <div class="filters">
    <el-input v-model="filter.q" placeholder="Search name or code" clearable style="width: 260px" @keyup.enter="search" @clear="search" />
    <el-select v-model="filter.type" placeholder="Type" clearable style="width: 160px" @change="search">
      <el-option v-for="t in PARTNER_TYPES" :key="t" :label="t" :value="t" />
    </el-select>
    <el-select v-model="filter.status" placeholder="Status" clearable style="width: 160px" @change="search">
      <el-option v-for="s in PARTNER_STATUSES" :key="s" :label="s" :value="s" />
    </el-select>
    <el-button @click="search">Search</el-button>
  </div>
  <el-table :data="partners" v-loading="loading" @row-click="(r: Partner) => router.push(`/partners/${r.id}`)">
    <el-table-column prop="code" label="Code" width="140" />
    <el-table-column prop="name" label="Name" />
    <el-table-column prop="type" label="Type" width="130" />
    <el-table-column prop="status" label="Status" width="130" />
    <el-table-column prop="taxNo" label="Tax no." width="160" />
    <el-table-column prop="contactName" label="Contact" width="160" />
  </el-table>
  <el-pagination
    v-model:current-page="filter.page"
    :page-size="filter.size"
    :total="total"
    layout="total, prev, pager, next"
    style="margin-top: 12px"
    @current-change="load"
  />

  <el-dialog v-model="dialog" title="New partner" width="480px">
    <el-form label-position="top">
      <el-form-item label="Code"><el-input v-model="form.code" /></el-form-item>
      <el-form-item label="Name"><el-input v-model="form.name" /></el-form-item>
      <el-form-item label="Type">
        <el-select v-model="form.type" style="width: 100%"><el-option v-for="t in PARTNER_TYPES" :key="t" :label="t" :value="t" /></el-select>
      </el-form-item>
      <el-form-item label="Tax number"><el-input v-model="form.taxNo" /></el-form-item>
      <el-form-item label="Contact"><el-input v-model="form.contactName" /></el-form-item>
      <el-form-item label="Phone"><el-input v-model="form.phone" /></el-form-item>
      <el-form-item label="Email"><el-input v-model="form.email" /></el-form-item>
      <el-form-item label="Address"><el-input v-model="form.address" type="textarea" /></el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dialog = false">Cancel</el-button>
      <el-button type="primary" @click="create">Create</el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.bar { display: flex; justify-content: space-between; align-items: center; }
.filters { display: flex; gap: 8px; margin-bottom: 12px; }
:deep(.el-table__row) { cursor: pointer; }
</style>
