<template>
  <div class="dashboard">
    <nav class="top-nav">
      <div class="top-nav-brand">SmartTask</div>
      <div class="top-nav-links">
        <router-link to="/tasks">Tasks</router-link>
        <router-link to="/timeblocks">Time Blocks</router-link>
        <router-link to="/week">Week</router-link>
        <router-link to="/month">Month</router-link>
      </div>
      <div class="top-nav-user">
        <span>{{ user?.username }}</span>
        <button @click="handleLogout" class="btn btn-secondary">Logout</button>
      </div>
    </nav>
    
    <main class="dashboard-content">
      <h1>Welcome to SmartTask</h1>
      <p>Organize your tasks with intelligent scheduling</p>
      
      <div class="quick-stats">
        <div class="stat-card">
          <h3>{{ tasks.length }}</h3>
          <p>Total Tasks</p>
        </div>
        <div class="stat-card">
          <h3>{{ pendingCount }}</h3>
          <p>Pending</p>
        </div>
        <div class="stat-card">
          <h3>{{ completedCount }}</h3>
          <p>Completed</p>
        </div>
      </div>
      
      <div class="quick-actions">
        <router-link to="/tasks" class="btn btn-primary">Manage Tasks</router-link>
        <router-link to="/timeblocks" class="btn btn-secondary">Manage Time Blocks</router-link>
        <button @click="generateSchedule" class="btn btn-primary">Generate Schedule</button>
      </div>
    </main>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/authStore'
import { useTaskStore } from '@/stores/taskStore'
import { useScheduleStore } from '@/stores/scheduleStore'

const router = useRouter()
const authStore = useAuthStore()
const taskStore = useTaskStore()
const scheduleStore = useScheduleStore()

const user = computed(() => authStore.user)
const tasks = computed(() => taskStore.tasks)
const pendingCount = computed(() => tasks.value.filter(t => t.status === 'pending').length)
const completedCount = computed(() => tasks.value.filter(t => t.status === 'completed').length)

onMounted(async () => {
  try {
    await authStore.fetchCurrentUser()
    await taskStore.fetchTasks()
  } catch (error) {
    router.push('/login')
  }
})

async function handleLogout() {
  await authStore.logout()
  router.push('/login')
}

async function generateSchedule() {
  try {
    await scheduleStore.generateSchedule()
    alert('Schedule generated successfully!')
  } catch (error) {
    alert('Failed to generate schedule')
  }
}
</script>

<style scoped>
.dashboard {
  min-height: 100vh;
  background-color: var(--color-canvas);
}

.top-nav {
  height: 64px;
  background-color: var(--color-canvas);
  border-bottom: 1px solid var(--color-hairline);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 var(--spacing-lg);
}

.top-nav-brand {
  font-family: var(--font-display);
  font-size: 20px;
  color: var(--color-ink);
}

.top-nav-links {
  display: flex;
  gap: var(--spacing-lg);
}

.top-nav-links a {
  color: var(--color-body);
  text-decoration: none;
  font-weight: 500;
}

.top-nav-links a:hover,
.top-nav-links a.router-link-active {
  color: var(--color-primary);
}

.top-nav-user {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
}

.dashboard-content {
  max-width: 1200px;
  margin: 0 auto;
  padding: var(--spacing-xl);
}

.dashboard-content h1 {
  font-family: var(--font-display);
  font-size: 36px;
  margin-bottom: var(--spacing-xs);
}

.dashboard-content > p {
  color: var(--color-muted);
  margin-bottom: var(--spacing-xl);
}

.quick-stats {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: var(--spacing-md);
  margin-bottom: var(--spacing-xl);
}

.stat-card {
  background-color: var(--color-surface-card);
  border-radius: var(--rounded-lg);
  padding: var(--spacing-lg);
  text-align: center;
}

.stat-card h3 {
  font-size: 32px;
  color: var(--color-primary);
  margin-bottom: var(--spacing-xxs);
}

.stat-card p {
  color: var(--color-muted);
  font-size: 14px;
}

.quick-actions {
  display: flex;
  gap: var(--spacing-md);
}
</style>