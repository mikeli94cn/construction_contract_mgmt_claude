<script setup lang="ts">
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const router = useRouter()

function logout() {
  auth.logout()
  router.push('/login')
}
</script>

<template>
  <el-container style="height: 100vh">
    <el-aside width="200px" class="aside">
      <div class="brand">CCM</div>
      <el-menu router :default-active="$route.path">
        <el-menu-item index="/">Home</el-menu-item>
        <el-menu-item index="/projects">Projects</el-menu-item>
        <el-menu-item index="/partners">Partners</el-menu-item>
        <el-menu-item v-if="auth.hasRole('ADMIN')" index="/users">Users</el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="header">
        <span>{{ auth.me?.username }}</span>
        <el-button link @click="logout">Sign out</el-button>
      </el-header>
      <el-main><router-view /></el-main>
    </el-container>
  </el-container>
</template>

<style scoped>
.aside { border-right: 1px solid #e4e7ed; }
.brand { padding: 16px; font-weight: 700; font-size: 18px; }
.header { display: flex; justify-content: flex-end; align-items: center; gap: 12px; border-bottom: 1px solid #e4e7ed; }
</style>
