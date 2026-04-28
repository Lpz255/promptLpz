<template>
  <div class="app-shell">
    <header class="app-shell__header">
      <h1>提示词优化工厂</h1>
      <nav>
        <RouterLink to="/optimize">优化</RouterLink>
        <RouterLink to="/history">历史</RouterLink>
        <span v-if="username" class="app-shell__user">
          {{ username }}
          <el-button link type="danger" @click="logout">退出</el-button>
        </span>
      </nav>
    </header>
    <main class="app-shell__main">
      <slot />
    </main>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'

const router = useRouter()
const username = computed(() => localStorage.getItem('username'))

function logout() {
  localStorage.removeItem('token')
  localStorage.removeItem('username')
  router.push('/login')
}
</script>

<style scoped>
.app-shell__user {
  margin-left: 16px;
  font-size: 14px;
  color: #606266;
}
</style>
