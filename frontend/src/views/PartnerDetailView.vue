<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import http, { errorMessage } from '../api/http'
import {
  PARTNER_STATUSES,
  PARTNER_TYPES,
  canChangeStatus,
  canViewBankAccounts,
  canWritePartners,
  type BankAccount,
  type Partner,
  type PartnerStatus
} from '../api/partners'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const auth = useAuthStore()
const id = Number(route.params.id)
const partner = ref<Partner | null>(null)
const accounts = ref<BankAccount[]>([])
const edit = reactive({ name: '', type: 'CONTRACTOR', taxNo: '', contactName: '', phone: '', email: '', address: '' })
const acct = reactive({ bankName: '', accountNo: '', accountName: '' })

const roles = computed(() => auth.me?.roles ?? [])
const canWrite = computed(() => canWritePartners(roles.value))
const showBank = computed(() => canViewBankAccounts(roles.value))
const statusTargets = computed(() =>
  partner.value ? PARTNER_STATUSES.filter((s) => canChangeStatus(roles.value, partner.value!.status, s)) : []
)

async function load() {
  try {
    const { data } = await http.get<Partner>(`/partners/${id}`)
    partner.value = data
    Object.assign(edit, {
      name: data.name,
      type: data.type,
      taxNo: data.taxNo ?? '',
      contactName: data.contactName ?? '',
      phone: data.phone ?? '',
      email: data.email ?? '',
      address: data.address ?? ''
    })
    if (showBank.value) accounts.value = (await http.get<BankAccount[]>(`/partners/${id}/bank-accounts`)).data
  } catch (e) {
    ElMessage.error(errorMessage(e))
  }
}

async function save() {
  try {
    await http.put(`/partners/${id}`, { ...edit, version: partner.value!.version })
    ElMessage.success('Saved')
    await load()
  } catch (e) {
    ElMessage.error(errorMessage(e))
  }
}

async function changeStatus(status: PartnerStatus) {
  try {
    await ElMessageBox.confirm(`Change status to ${status}?`, 'Confirm')
    await http.post(`/partners/${id}/status`, { status, version: partner.value!.version })
    await load()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(errorMessage(e))
  }
}

async function addAccount() {
  try {
    await http.post(`/partners/${id}/bank-accounts`, { ...acct })
    Object.assign(acct, { bankName: '', accountNo: '', accountName: '' })
    await load()
  } catch (e) {
    ElMessage.error(errorMessage(e))
  }
}

async function removeAccount(a: BankAccount) {
  try {
    await http.delete(`/partners/${id}/bank-accounts/${a.id}`)
    await load()
  } catch (e) {
    ElMessage.error(errorMessage(e))
  }
}

onMounted(load)
</script>

<template>
  <template v-if="partner">
    <div class="bar">
      <h2>{{ partner.code }} — {{ partner.name }}</h2>
      <el-tag :type="partner.status === 'ACTIVE' ? 'success' : partner.status === 'BLACKLISTED' ? 'danger' : 'info'">{{ partner.status }}</el-tag>
    </div>

    <el-card header="Details" class="section">
      <el-form label-position="top" :disabled="!canWrite">
        <el-form-item label="Name"><el-input v-model="edit.name" /></el-form-item>
        <el-form-item label="Type">
          <el-select v-model="edit.type"><el-option v-for="t in PARTNER_TYPES" :key="t" :label="t" :value="t" /></el-select>
        </el-form-item>
        <el-form-item label="Tax number"><el-input v-model="edit.taxNo" /></el-form-item>
        <el-form-item label="Contact"><el-input v-model="edit.contactName" /></el-form-item>
        <el-form-item label="Phone"><el-input v-model="edit.phone" /></el-form-item>
        <el-form-item label="Email"><el-input v-model="edit.email" /></el-form-item>
        <el-form-item label="Address"><el-input v-model="edit.address" type="textarea" /></el-form-item>
        <el-button v-if="canWrite" type="primary" @click="save">Save</el-button>
      </el-form>
      <div v-if="statusTargets.length" style="margin-top: 16px">
        <span style="margin-right: 8px">Set status:</span>
        <el-button v-for="s in statusTargets" :key="s" size="small" @click="changeStatus(s)">{{ s }}</el-button>
      </div>
    </el-card>

    <el-card v-if="showBank" header="Bank accounts" class="section">
      <el-table :data="accounts">
        <el-table-column prop="bankName" label="Bank" />
        <el-table-column prop="accountNo" label="Account no." />
        <el-table-column prop="accountName" label="Account name" />
        <el-table-column width="100">
          <template #default="{ row }"><el-button link type="danger" @click="removeAccount(row)">Remove</el-button></template>
        </el-table-column>
      </el-table>
      <div class="add">
        <el-input v-model="acct.bankName" placeholder="Bank" />
        <el-input v-model="acct.accountNo" placeholder="Account no." />
        <el-input v-model="acct.accountName" placeholder="Account name" />
        <el-button type="primary" @click="addAccount">Add</el-button>
      </div>
    </el-card>
  </template>
</template>

<style scoped>
.bar { display: flex; align-items: center; gap: 12px; }
.section { margin-bottom: 16px; }
.add { display: flex; gap: 8px; margin-top: 12px; }
</style>
