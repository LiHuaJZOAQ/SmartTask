<template>
  <div class="month-page">
    <nav class="top-nav">
      <div class="top-nav-brand">SmartTask</div>
      <div class="top-nav-links">
        <router-link to="/">Dashboard</router-link>
        <router-link to="/tasks">Tasks</router-link>
        <router-link to="/timeblocks">Time Blocks</router-link>
        <router-link to="/week">Week</router-link>
        <router-link to="/month" class="active">Month</router-link>
      </div>
      <div class="top-nav-user">
        <span>{{ authStore.user?.username }}</span>
        <button @click="handleLogout" class="btn btn-secondary">Logout</button>
      </div>
    </nav>

    <main class="month-content">
      <div class="month-navigation">
        <button class="btn btn-secondary" @click="navigateMonth(-1)">&larr; Prev</button>
        <h2>{{ monthLabel }}</h2>
        <button class="btn btn-secondary" @click="navigateMonth(1)">Next &rarr;</button>
      </div>

      <div v-if="loading" class="loading">Loading...</div>

      <div class="month-grid">
        <div v-for="dayName in dayNames" :key="dayName" class="month-grid-header">
          {{ dayName }}
        </div>

        <div
          v-for="cell in calendarCells"
          :key="cell.date"
          :class="['day-cell', {
            'padding-day': cell.isPadding,
            'has-tasks': cell.taskCount > 0,
            'today': cell.isToday
          }]"
          @click="cell.taskCount > 0 && openDayDetail(cell)"
        >
          <span class="day-cell-number" :class="{ 'today-circle': cell.isToday }">
            {{ cell.day }}
          </span>

          <span v-if="cell.taskCount > 0" class="task-badge">
            {{ cell.taskCount > 99 ? '99+' : cell.taskCount }}
          </span>

          <div v-if="cell.taskCount > 0" class="task-titles">
            <div v-for="(task, i) in cell.topTasks" :key="i" class="task-title-item">
              {{ task }}
            </div>
          </div>
        </div>
      </div>

      <Teleport to="body">
        <div v-if="showDrawer" class="drawer-overlay" @click.self="showDrawer = false">
          <div class="day-detail-drawer">
            <div class="drawer-header">
              <h3>{{ selectedDateLabel }}</h3>
              <button class="btn btn-sm btn-secondary" @click="showDrawer = false">&times;</button>
            </div>
            <div class="drawer-body">
              <div v-if="!dayDetailTasks.length" class="empty-state">No tasks for this day.</div>
              <div v-for="task in dayDetailTasks" :key="task.id" class="drawer-task-item">
                <div class="drawer-task-title">{{ task.subTaskTitle }}</div>
                <div class="drawer-task-parent">{{ task.parentTaskTitle }}</div>
                <div class="drawer-task-meta">
                  <span class="drawer-task-time">{{ task.scheduledTime }}</span>
                  <span>{{ task.duration }}min</span>
                  <span :class="['status-chip', task.status]">{{ task.status }}</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </Teleport>
    </main>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/authStore'
import { useScheduleStore } from '@/stores/scheduleStore'
import {
  startOfMonth, endOfMonth, startOfWeek, endOfWeek,
  format, addMonths, subMonths, isToday, isSameMonth,
  getDate, getDay, eachDayOfInterval
} from 'date-fns'

const router = useRouter()
const authStore = useAuthStore()
const scheduleStore = useScheduleStore()

const loading = ref(false)
const monthOffset = ref(0)
const showDrawer = ref(false)
const selectedDateLabel = ref('')
const dayDetailTasks = ref([])

const dayNames = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun']

const currentMonth = computed(() => {
  const base = new Date()
  base.setDate(1)
  if (monthOffset.value === 0) return base
  return monthOffset.value > 0
    ? addMonths(base, monthOffset.value)
    : subMonths(base, Math.abs(monthOffset.value))
})

const monthLabel = computed(() => format(currentMonth.value, 'MMMM yyyy'))

const calendarCells = computed(() => {
  const monthStart = startOfMonth(currentMonth.value)
  const monthEnd = endOfMonth(currentMonth.value)
  const calStart = startOfWeek(monthStart, { weekStartsOn: 1 })
  const calEnd = endOfWeek(monthEnd, { weekStartsOn: 1 })

  const days = eachDayOfInterval({ start: calStart, end: calEnd })

  return days.map(date => {
    const dateStr = format(date, 'yyyy-MM-dd')
    const dayTasks = scheduledByDate.value[dateStr] || []
    const sorted = [...dayTasks].sort((a, b) => (a.priority || 5) - (b.priority || 5))

    return {
      date: dateStr,
      day: getDate(date),
      isPadding: !isSameMonth(date, currentMonth.value),
      isToday: isToday(date),
      taskCount: dayTasks.length,
      topTasks: sorted.slice(0, 3).map(t => t.subTaskTitle || '')
    }
  })
})

const scheduledByDate = ref({})

onMounted(async () => {
  loading.value = true
  try {
    await loadMonthData()
  } catch {
    router.push('/login')
  } finally {
    loading.value = false
  }
})

async function loadMonthData() {
  const monthStart = startOfMonth(currentMonth.value)
  const monthEnd = endOfMonth(currentMonth.value)
  const start = format(startOfWeek(monthStart, { weekStartsOn: 1 }), 'yyyy-MM-dd')
  const end = format(endOfWeek(monthEnd, { weekStartsOn: 1 }), 'yyyy-MM-dd')

  const scheduled = await scheduleStore.fetchScheduledInRange(start, end)

  scheduledByDate.value = {}
  for (const st of scheduled) {
    const date = st.scheduledDate
    if (!scheduledByDate.value[date]) {
      scheduledByDate.value[date] = []
    }
    scheduledByDate.value[date].push(st)
  }
}

function navigateMonth(offset) {
  monthOffset.value += offset
  loadMonthData()
}

function openDayDetail(cell) {
  selectedDateLabel.value = cell.date
  dayDetailTasks.value = scheduledByDate.value[cell.date] || []
  showDrawer.value = true
}

function handleLogout() {
  authStore.logout()
  router.push('/login')
}
</script>

<style scoped>
.month-page {
  min-height: 100vh;
  background: var(--color-canvas);
}

.top-nav-links a.active {
  color: var(--color-primary);
}

.month-content {
  max-width: 1100px;
  margin: 0 auto;
  padding: var(--spacing-md) var(--spacing-lg);
}

.month-navigation {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--spacing-md);
}

.month-navigation h2 {
  font-size: 24px;
}

.loading {
  text-align: center;
  padding: var(--spacing-xxl);
  color: var(--color-muted);
}

.month-grid {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 1px;
  background: var(--color-hairline);
  border-radius: var(--rounded-lg);
  overflow: hidden;
}

.month-grid-header {
  background: var(--color-surface-card);
  padding: var(--spacing-xs);
  text-align: center;
  font-size: 13px;
  font-weight: 600;
  color: var(--color-muted);
  text-transform: uppercase;
}

.day-cell {
  background: var(--color-canvas);
  min-height: 100px;
  padding: var(--spacing-xxs) var(--spacing-xs);
  cursor: default;
  position: relative;
  transition: background 0.2s;
}

.day-cell.padding-day {
  background: rgba(250, 249, 245, 0.5);
}

.day-cell.has-tasks {
  cursor: pointer;
}

.day-cell.has-tasks:hover {
  background: var(--color-surface-card);
}

.day-cell.today {
  background: rgba(204, 120, 92, 0.05);
}

.day-cell-number {
  font-size: 14px;
  font-weight: 500;
  color: var(--color-body);
}

.day-cell.padding-day .day-cell-number {
  color: var(--color-muted);
}

.today-circle {
  background: var(--color-primary);
  color: white;
  width: 24px;
  height: 24px;
  border-radius: 50%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.task-badge {
  position: absolute;
  top: var(--spacing-xxs);
  right: var(--spacing-xs);
  background: var(--color-primary);
  color: white;
  font-size: 11px;
  font-weight: 600;
  padding: 0 5px;
  border-radius: var(--rounded-pill);
  min-width: 18px;
  text-align: center;
  line-height: 18px;
}

.task-titles {
  margin-top: var(--spacing-xxs);
  display: flex;
  flex-direction: column;
  gap: 1px;
}

.task-title-item {
  font-size: 11px;
  padding: 1px 4px;
  background: var(--color-surface-card);
  border-radius: 3px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  color: var(--color-body);
}

.drawer-overlay {
  position: fixed;
  inset: 0;
  background: rgba(0,0,0,0.3);
  z-index: 9998;
  display: flex;
  justify-content: flex-end;
}

.day-detail-drawer {
  width: 380px;
  max-width: 90vw;
  background: var(--color-canvas);
  height: 100%;
  overflow-y: auto;
  box-shadow: var(--shadow-lg);
  animation: slideInRight 0.3s ease;
}

.drawer-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: var(--spacing-lg);
  border-bottom: 1px solid var(--color-hairline);
}

.drawer-header h3 {
  font-size: 18px;
}

.drawer-body {
  padding: var(--spacing-md);
}

.empty-state {
  text-align: center;
  padding: var(--spacing-xl);
  color: var(--color-muted);
  font-size: 14px;
}

.drawer-task-item {
  padding: var(--spacing-sm);
  background: var(--color-surface-card);
  border-radius: var(--rounded-md);
  margin-bottom: var(--spacing-xs);
}

.drawer-task-title {
  font-weight: 600;
  font-size: 15px;
  margin-bottom: 2px;
}

.drawer-task-parent {
  font-size: 12px;
  color: var(--color-muted);
  margin-bottom: var(--spacing-xs);
}

.drawer-task-meta {
  display: flex;
  gap: var(--spacing-sm);
  font-size: 13px;
  align-items: center;
}

.drawer-task-time {
  font-family: var(--font-code);
  font-size: 12px;
}

.btn-sm {
  height: 30px;
  padding: 0 var(--spacing-sm);
  font-size: 12px;
}

@keyframes slideInRight {
  from { transform: translateX(100%); }
  to { transform: translateX(0); }
}
</style>
