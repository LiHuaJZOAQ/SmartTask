<template>
  <div class="week-page">
    <nav class="top-nav">
      <div class="top-nav-brand">SmartTask</div>
      <div class="top-nav-links">
        <router-link to="/">Dashboard</router-link>
        <router-link to="/tasks">Tasks</router-link>
        <router-link to="/timeblocks">Time Blocks</router-link>
        <router-link to="/week" class="active">Week</router-link>
        <router-link to="/month">Month</router-link>
      </div>
      <div class="top-nav-user">
        <span>{{ authStore.user?.username }}</span>
        <button @click="handleLogout" class="btn btn-secondary">Logout</button>
      </div>
    </nav>

    <main class="week-content">
      <div class="week-navigation">
        <button class="btn btn-secondary" @click="navigateWeek(-1)" :disabled="weekOffset <= -52">&larr; Prev</button>
        <h2>{{ weekRangeLabel }}</h2>
        <button class="btn btn-secondary" @click="navigateWeek(1)" :disabled="weekOffset >= 52">Next &rarr;</button>
      </div>

      <div v-if="loading" class="loading">Loading...</div>

      <div class="week-grid">
        <div class="time-ruler">
          <div v-for="hour in 24" :key="hour" class="ruler-hour">
            <span class="ruler-label">{{ String(hour - 1).padStart(2, '0') }}:00</span>
            <div class="ruler-half"></div>
          </div>
        </div>

        <div
          v-for="(day, index) in weekDays"
          :key="day.date"
          :class="['day-column', { 'current-day': day.isToday }]"
        >
          <div class="day-header">
            <span class="day-name">{{ day.name }}</span>
            <span class="day-number" :class="{ 'today-badge': day.isToday }">{{ day.number }}</span>
          </div>
          <div class="day-slots" ref="daySlotRefs" :data-day="day.date">
            <div v-for="hour in 24" :key="hour" class="hour-slot" :style="{ top: (hour - 1) * 60 + 'px' }">
              <div class="half-slot"></div>
            </div>

            <div
              v-for="block in day.timeBlocks"
              :key="'tb-' + block.id"
              class="time-block-shade"
              :style="timeBlockStyle(block)"
            ></div>

            <div
              v-for="st in day.scheduled"
              :key="st.id"
              class="subtask-block"
              :class="{ blocked: st.hasUnmetPrerequisites, split: st.splitLabel }"
              :style="subTaskStyle(st)"
              :title="st.subTaskTitle"
            >
              <div class="subtask-block-title">{{ st.subTaskTitle }}</div>
              <div class="subtask-block-meta">
                <span>{{ st.duration }}min</span>
                <span :class="['status-chip', st.hasUnmetPrerequisites ? 'blocked' : 'ready']">
                  {{ st.hasUnmetPrerequisites ? 'blocked' : 'ready' }}
                </span>
              </div>
              <div v-if="st.splitLabel" class="split-label">{{ st.splitLabel }}</div>
            </div>

            <div v-if="day.isToday" class="current-time-line" :style="{ top: currentTimeOffset + 'px' }"></div>
          </div>
        </div>
      </div>
    </main>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/authStore'
import { useScheduleStore } from '@/stores/scheduleStore'
import { useTimeBlockStore } from '@/stores/timeBlockStore'
import { startOfWeek, addWeeks, subWeeks, format, isToday, addDays } from 'date-fns'

const router = useRouter()
const authStore = useAuthStore()
const scheduleStore = useScheduleStore()
const timeBlockStore = useTimeBlockStore()

const loading = ref(false)
const weekOffset = ref(0)
const currentTimeOffset = ref(0)
let timeInterval = null

const HOUR_HEIGHT = 60
const MIN_SLOT_HEIGHT = 15

const weekStart = computed(() => {
  const base = startOfWeek(new Date(), { weekStartsOn: 1 })
  if (weekOffset.value === 0) return base
  return weekOffset.value > 0
    ? addWeeks(base, weekOffset.value)
    : subWeeks(base, Math.abs(weekOffset.value))
})

const weekDays = computed(() => {
  const days = []
  for (let i = 0; i < 7; i++) {
    const date = addDays(weekStart.value, i)
    days.push({
      date: format(date, 'yyyy-MM-dd'),
      name: format(date, 'EEE'),
      number: format(date, 'd'),
      isToday: isToday(date),
      scheduled: [],
      timeBlocks: []
    })
  }

  for (const st of scheduledData.value) {
    const dayIndex = days.findIndex(d => d.date === st.scheduledDate)
    if (dayIndex !== -1) {
      days[dayIndex].scheduled.push(st)
    }
  }

  for (const tb of weeklyBlocks.value) {
    const dayIndex = days.findIndex(d => d.date === tb.date)
    if (dayIndex !== -1) {
      days[dayIndex].timeBlocks.push(tb)
    }
  }

  return days
})

const weekRangeLabel = computed(() => {
  const start = weekStart.value
  const end = addDays(start, 6)
  return `${format(start, 'MMM d')} - ${format(end, 'MMM d, yyyy')}`
})

const scheduledData = ref([])
const weeklyBlocks = ref([])

function subTaskStyle(st) {
  const startHour = parseTime(st.startTime)
  const endHour = parseTime(st.endTime)
  const top = startHour * HOUR_HEIGHT
  const height = Math.max((endHour - startHour) * HOUR_HEIGHT, MIN_SLOT_HEIGHT)
  return {
    top: top + 'px',
    height: height + 'px'
  }
}

function timeBlockStyle(block) {
  const startHour = parseTime(block.startTime)
  const endHour = parseTime(block.endTime)
  const top = startHour * HOUR_HEIGHT
  const height = (endHour - startHour) * HOUR_HEIGHT
  return {
    top: top + 'px',
    height: height + 'px'
  }
}

function parseTime(time) {
  const [h, m] = time.split(':').map(Number)
  return h + m / 60
}

function navigateWeek(offset) {
  const newOffset = weekOffset.value + offset
  if (newOffset < -52 || newOffset > 52) return
  weekOffset.value = newOffset
  loadWeekData()
}

function updateCurrentTime() {
  const now = new Date()
  const hours = now.getHours()
  const minutes = now.getMinutes()
  currentTimeOffset.value = (hours + minutes / 60) * HOUR_HEIGHT
}

onMounted(async () => {
  loading.value = true
  try {
    await loadWeekData()
    updateCurrentTime()
    timeInterval = setInterval(updateCurrentTime, 60000)
  } catch {
    router.push('/login')
  } finally {
    loading.value = false
  }
})

onUnmounted(() => {
  if (timeInterval) clearInterval(timeInterval)
})

async function loadWeekData() {
  const start = format(weekStart.value, 'yyyy-MM-dd')
  const end = format(addDays(weekStart.value, 6), 'yyyy-MM-dd')

  const [scheduled, blocks] = await Promise.all([
    scheduleStore.fetchScheduledInRange(start, end),
    timeBlockStore.fetchWeeklyOverview(start)
  ])

  scheduledData.value = scheduled
  weeklyBlocks.value = blocks
}

function handleLogout() {
  authStore.logout()
  router.push('/login')
}
</script>

<style scoped>
.week-page {
  min-height: 100vh;
  background: var(--color-canvas);
}

.top-nav-links a.active {
  color: var(--color-primary);
}

.week-content {
  max-width: 1400px;
  margin: 0 auto;
  padding: var(--spacing-md) var(--spacing-lg);
}

.week-navigation {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--spacing-md);
}

.week-navigation h2 {
  font-size: 20px;
}

.loading {
  text-align: center;
  padding: var(--spacing-xxl);
  color: var(--color-muted);
}

.week-grid {
  display: grid;
  grid-template-columns: 90px repeat(7, 1fr);
  background: var(--color-surface-dark);
  border-radius: var(--rounded-xl);
  overflow: hidden;
  min-height: 1440px;
}

.time-ruler {
  position: relative;
  background: var(--color-surface-dark);
  padding-top: 60px;
}

.ruler-hour {
  height: 60px;
  position: relative;
  border-top: 1px solid rgba(255,255,255,0.08);
}

.ruler-label {
  position: absolute;
  top: -8px;
  left: 4px;
  font-family: var(--font-code);
  font-size: 11px;
  color: var(--color-muted);
}

.ruler-half {
  position: absolute;
  top: 30px;
  left: 0;
  right: 0;
  border-top: 1px dashed rgba(255,255,255,0.04);
}

.day-column {
  position: relative;
  border-left: 1px solid rgba(255,255,255,0.08);
  background: var(--color-surface-dark);
}

.day-column.current-day {
  background: #252320;
  box-shadow: inset 1px 0 0 var(--color-primary);
}

.day-header {
  text-align: center;
  padding: var(--spacing-sm) 0;
  border-bottom: 1px solid rgba(255,255,255,0.1);
  height: 60px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}

.day-name {
  font-size: 11px;
  color: var(--color-muted);
  text-transform: uppercase;
}

.day-number {
  font-size: 16px;
  color: var(--color-on-dark);
}

.today-badge {
  background: var(--color-primary);
  color: white;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.day-slots {
  position: relative;
  height: 1440px;
}

.hour-slot {
  position: absolute;
  left: 0;
  right: 0;
  height: 60px;
  border-top: 1px solid rgba(255,255,255,0.06);
}

.half-slot {
  position: absolute;
  top: 30px;
  left: 0;
  right: 0;
  border-top: 1px dashed rgba(255,255,255,0.03);
}

.time-block-shade {
  position: absolute;
  left: 2px;
  right: 2px;
  background: rgba(204, 120, 92, 0.1);
  border-radius: 4px;
  z-index: 1;
  pointer-events: none;
}

.subtask-block {
  position: absolute;
  left: 3px;
  right: 3px;
  background: var(--color-primary);
  border-radius: 4px;
  padding: 2px 4px;
  z-index: 2;
  overflow: hidden;
  min-height: 15px;
  cursor: pointer;
  transition: opacity 0.2s;
}

.subtask-block:hover {
  opacity: 0.9;
}

.subtask-block.blocked {
  background: var(--color-error);
  opacity: 0.7;
}

.subtask-block-title {
  font-size: 11px;
  font-weight: 600;
  color: white;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.subtask-block-meta {
  display: flex;
  gap: 4px;
  font-size: 9px;
  color: rgba(255,255,255,0.8);
}

.split-label {
  font-size: 9px;
  color: rgba(255,255,255,0.6);
  font-style: italic;
}

.current-time-line {
  position: absolute;
  left: 0;
  right: 0;
  height: 2px;
  background: var(--color-primary);
  z-index: 3;
  pointer-events: none;
}

.current-time-line::before {
  content: '';
  position: absolute;
  left: -4px;
  top: -4px;
  width: 10px;
  height: 10px;
  background: var(--color-primary);
  border-radius: 50%;
}

.status-chip.ready {
  background: rgba(93, 184, 114, 0.2);
  border: 1px solid var(--color-success);
  color: var(--color-success);
  font-size: 9px;
  padding: 0 4px;
}

.status-chip.blocked {
  background: rgba(198, 69, 69, 0.2);
  border: 1px solid var(--color-error);
  color: var(--color-error);
  font-size: 9px;
  padding: 0 4px;
}
</style>
