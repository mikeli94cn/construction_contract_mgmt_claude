<script setup lang="ts">
import { useAuthStore } from '../stores/auth'
const auth = useAuthStore()
</script>

<template>
  <h2>Welcome, {{ auth.me?.username }}</h2>
  <p>Roles: {{ auth.me?.roles.join(', ') || 'none' }}</p>
</template>
