<template>
  <div class="timeblocks-page">
    <nav class="top-nav">
      <div class="top-nav-brand">SmartTask</div>
      <div class="top-nav-links">
        <router-link to="/">Dashboard</router-link>
        <router-link to="/tasks">Tasks</router-link>
        <router-link to="/timeblocks" class="active">Time Blocks</router-link>
        <router-link to="/week">Week</router-link>
        <router-link to="/month">Month</router-link>
      </div>
      <div class="top-nav-user">
        <span>{{ authStore.user?.username }}</span>
        <button @click="handleLogout" class="btn btn-secondary">Logout</button>
      </div>
    </nav>

    <main class="timeblocks-content">
      <div class="timeblocks-header">
        <h1>Time Blocks</h1>
        <button class="btn btn-primary" @click="openCreateForm">+ New Block</button>
      </div>

      <div v-if="loading" class="loading">Loading...</div>

      <div class="timeblocks-layout">
        <div class="timeblocks-list">
          <h2>All Blocks</h2>
          <div v-if="!loading && !timeBlocks.length" class="empty-state">
            <p>No time blocks yet. Create recurring or one-time blocks.</p>
          </div>
          <div v-for="block in timeBlocks" :key="block.id" class="timeblock-card">
            <div class="timeblock-info">
              <span :class="['type-chip', block.type]">{{ block.type }}</span>
              <span class="timeblock-day" v-if="block.type === 'recurring'">{{ dayName(block.dayOfWeek) }}</span>
              <span class="timeblock-day" v-else>{{ block.date }}</span>
              <span class="timeblock-time">{{ block.startTime }} - {{ block.endTime }}</span>
              <span class="timeblock-duration">{{ block.duration }}min</span>
            </div>
            <div class="timeblock-actions">
              <button class="btn btn-sm btn-secondary" @click="openEditForm(block)">Edit</button>
              <button class="btn btn-sm btn-secondary btn-danger" @click="handleDelete(block)">Delete</button>
            </div>
          </div>
        </div>

        <div class="weekly-overview">
          <h2>Weekly Overview</h2>
          <div class="week-navigation">
            <button class="btn btn-sm btn-secondary" @click="prevWeek">&larr;</button>
            <span class="week-label">{{ weekStartLabel }} - {{ weekEndLabel }}</span>
            <button class="btn btn-sm btn-secondary" @click="nextWeek">&rarr;</button>
          </div>
          <div v-if="!weeklyBlocks.length" class="empty-state">
            <p>No blocks for this week.</p>
          </div>
          <div v-for="(blocks, day) in weeklyGrouped" :key="day" class="weekly-day-group">
            <div class="weekly-day-header">{{ day }}</div>
            <div v-for="block in blocks" :key="block.id" class="weekly-block-item">
              <span class="weekly-block-time">{{ block.startTime }} - {{ block.endTime }}</span>
              <span class="weekly-block-type" v-if="block.type === 'recurring'">(recurring)</span>
            </div>
          </div>
        </div>
      </div>

      <div v-if="showForm" class="form-overlay" @click.self="closeForm">
        <div class="form-modal">
          <h2>{{ editingBlock ? 'Edit Time Block' : 'New Time Block' }}</h2>

          <div class="form-group">
            <label>Type</label>
            <div class="type-toggle">
              <button
                :class="['btn', form.type === 'recurring' ? 'btn-primary' : 'btn-secondary']"
                @click="form.type = 'recurring'"
              >Recurring</button>
              <button
                :class="['btn', form.type === 'one-time' ? 'btn-primary' : 'btn-secondary']"
                @click="form.type = 'one-time'"
              >One-time</button>
            </div>
          </div>

          <div v-if="form.type === 'recurring'" class="form-group">
            <label>Day of Week</label>
            <select v-model="form.dayOfWeek" class="text-input">
              <option :value="1">Monday</option>
              <option :value="2">Tuesday</option>
              <option :value="3">Wednesday</option>
              <option :value="4">Thursday</option>
              <option :value="5">Friday</option>
              <option :value="6">Saturday</option>
              <option :value="7">Sunday</option>
            </select>
          </div>

          <div v-if="form.type === 'one-time'" class="form-group">
            <label>Date</label>
            <input v-model="form.date" type="date" class="text-input" />
          </div>

          <div class="form-row">
            <div class="form-group">
              <label>Start Time</label>
              <input v-model="form.startTime" type="time" class="text-input" />
            </div>
            <div class="form-group">
              <label>End Time</label>
              <input v-model="form.endTime" type="time" class="text-input" />
            </div>
          </div>

          <div v-if="formError" class="error-message">{{ formError }}</div>

          <div class="form-actions">
            <button class="btn btn-secondary" @click="closeForm">Cancel</button>
            <button class="btn btn-primary" @click="saveBlock" :disabled="saving">
              {{ saving ? 'Saving...' : editingBlock ? 'Update' : 'Create' }}
            </button>
          </div>
        </div>
      </div>
    </main>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/authStore'
import { useTimeBlockStore } from '@/stores/timeBlockStore'
import { useNotificationStore } from '@/stores/notificationStore'
import { format, startOfWeek, addWeeks, subWeeks } from 'date-fns'

const router = useRouter()
const authStore = useAuthStore()
const timeBlockStore = useTimeBlockStore()
const notificationStore = useNotificationStore()

const timeBlocks = computed(() => timeBlockStore.timeBlocks)
const weeklyBlocks = computed(() => timeBlockStore.weeklyBlocks)
const loading = ref(false)
const showForm = ref(false)
const editingBlock = ref(null)
const saving = ref(false)
const formError = ref('')
const weekOffset = ref(0)

const DAY_NAMES = ['', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday', 'Sunday']

const form = reactive({
  type: 'recurring',
  dayOfWeek: 1,
  date: '',
  startTime: '09:00',
  endTime: '10:00'
})

const currentWeekStart = computed(() => {
  const base = startOfWeek(new Date(), { weekStartsOn: 1 })
  if (weekOffset.value === 0) return base
  return weekOffset.value > 0
    ? addWeeks(base, weekOffset.value)
    : subWeeks(base, Math.abs(weekOffset.value))
})

const weekStartLabel = computed(() => format(currentWeekStart.value, 'MMM d'))
const weekEndLabel = computed(() => format(addWeeks(currentWeekStart.value, 1), 'MMM d'))

const weeklyGrouped = computed(() => {
  const groups = {}
  for (const block of weeklyBlocks.value) {
    const day = block.date || dayName(block.dayOfWeek)
    if (!groups[day]) groups[day] = []
    groups[day].push(block)
  }
  return groups
})

function dayName(dow) {
  return DAY_NAMES[dow] || ''
}

onMounted(async () => {
  loading.value = true
  try {
    await timeBlockStore.fetchTimeBlocks()
    await fetchWeekly()
  } catch {
    router.push('/login')
  } finally {
    loading.value = false
  }
})

async function fetchWeekly() {
  const ws = format(currentWeekStart.value, 'yyyy-MM-dd')
  await timeBlockStore.fetchWeeklyOverview(ws)
}

function prevWeek() {
  weekOffset.value--
  fetchWeekly()
}

function nextWeek() {
  weekOffset.value++
  fetchWeekly()
}

function openCreateForm() {
  editingBlock.value = null
  form.type = 'recurring'
  form.dayOfWeek = 1
  form.date = ''
  form.startTime = '09:00'
  form.endTime = '10:00'
  formError.value = ''
  showForm.value = true
}

function openEditForm(block) {
  editingBlock.value = block
  form.type = block.type
  form.dayOfWeek = block.dayOfWeek || 1
  form.date = block.date || ''
  form.startTime = block.startTime
  form.endTime = block.endTime
  formError.value = ''
  showForm.value = true
}

function closeForm() {
  showForm.value = false
  editingBlock.value = null
}

async function saveBlock() {
  if (!form.startTime || !form.endTime) {
    formError.value = 'Start and end times are required'
    return
  }
  if (form.startTime >= form.endTime) {
    formError.value = 'End time must be after start time'
    return
  }

  saving.value = true
  formError.value = ''

  try {
    if (editingBlock.value) {
      await timeBlockStore.updateTimeBlock(editingBlock.value.id, form.startTime, form.endTime)
      notificationStore.show('Time block updated', 'success')
    } else if (form.type === 'recurring') {
      await timeBlockStore.createRecurring(form.dayOfWeek, form.startTime, form.endTime)
      notificationStore.show('Recurring block created', 'success')
    } else {
      if (!form.date) {
        formError.value = 'Date is required for one-time blocks'
        saving.value = false
        return
      }
      await timeBlockStore.createOneTime(form.date, form.startTime, form.endTime)
      notificationStore.show('One-time block created', 'success')
    }
    closeForm()
  } catch (err) {
    formError.value = err.response?.data?.message || 'Failed to save time block'
  } finally {
    saving.value = false
  }
}

async function handleDelete(block) {
  try {
    await timeBlockStore.deleteTimeBlock(block.id)
    notificationStore.show('Time block deleted', 'success')
  } catch (err) {
    notificationStore.show(err.response?.data?.message || 'Failed to delete time block', 'error')
  }
}

function handleLogout() {
  authStore.logout()
  router.push('/login')
}
</script>

<style scoped>
.timeblocks-page {
  min-height: 100vh;
  background: var(--color-canvas);
}

.top-nav-links a.active {
  color: var(--color-primary);
}

.timeblocks-content {
  max-width: 1000px;
  margin: 0 auto;
  padding: var(--spacing-xl);
}

.timeblocks-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--spacing-lg);
}

.timeblocks-header h1 {
  font-size: 32px;
}

.loading {
  text-align: center;
  padding: var(--spacing-xxl);
  color: var(--color-muted);
}

.empty-state {
  text-align: center;
  padding: var(--spacing-lg);
  color: var(--color-muted);
  font-size: 14px;
}

.timeblocks-layout {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: var(--spacing-lg);
}

.timeblocks-list h2,
.weekly-overview h2 {
  font-size: 18px;
  margin-bottom: var(--spacing-md);
}

.timeblock-card {
  background: var(--color-surface-card);
  border: 1px solid var(--color-hairline);
  border-radius: var(--rounded-lg);
  padding: var(--spacing-sm) var(--spacing-md);
  margin-bottom: var(--spacing-xs);
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.timeblock-info {
  display: flex;
  align-items: center;
  gap: var(--spacing-sm);
  font-size: 14px;
  flex-wrap: wrap;
}

.type-chip {
  font-size: 11px;
  text-transform: uppercase;
  padding: 1px 6px;
  border-radius: var(--rounded-pill);
  border: 1px solid;
}

.type-chip.recurring {
  border-color: var(--color-info);
  color: var(--color-info);
  background: rgba(91, 139, 212, 0.1);
}

.type-chip.one-time {
  border-color: var(--color-warning);
  color: var(--color-warning);
  background: rgba(212, 160, 23, 0.1);
}

.timeblock-day {
  font-weight: 500;
}

.timeblock-time {
  color: var(--color-body);
}

.timeblock-duration {
  color: var(--color-muted);
  font-size: 12px;
}

.timeblock-actions {
  display: flex;
  gap: 4px;
}

.btn-sm {
  height: 30px;
  padding: 0 var(--spacing-sm);
  font-size: 12px;
}

.btn-danger {
  color: var(--color-error);
}

.btn-danger:hover {
  background: rgba(198, 69, 69, 0.1);
}

.week-navigation {
  display: flex;
  align-items: center;
  gap: var(--spacing-sm);
  margin-bottom: var(--spacing-md);
}

.week-label {
  font-size: 14px;
  font-weight: 500;
  flex: 1;
  text-align: center;
}

.weekly-day-group {
  margin-bottom: var(--spacing-sm);
}

.weekly-day-header {
  font-size: 13px;
  font-weight: 600;
  color: var(--color-muted);
  margin-bottom: 2px;
}

.weekly-block-item {
  font-size: 13px;
  padding: 2px var(--spacing-xs);
  background: var(--color-surface-card);
  border-radius: var(--rounded-sm);
  margin-bottom: 2px;
  display: flex;
  gap: var(--spacing-xs);
}

.weekly-block-time {
  font-family: var(--font-code);
}

.weekly-block-type {
  color: var(--color-muted);
  font-size: 11px;
}

.form-overlay {
  position: fixed;
  inset: 0;
  background: rgba(0,0,0,0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 9997;
  padding: var(--spacing-lg);
}

.form-modal {
  background: var(--color-canvas);
  border-radius: var(--rounded-xl);
  padding: var(--spacing-xl);
  width: 100%;
  max-width: 450px;
  box-shadow: var(--shadow-lg);
}

.form-modal h2 {
  font-size: 24px;
  margin-bottom: var(--spacing-lg);
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 4px;
  margin-bottom: var(--spacing-sm);
}

.form-group label {
  font-size: 13px;
  font-weight: 500;
  color: var(--color-body);
}

.form-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: var(--spacing-sm);
}

.type-toggle {
  display: flex;
  gap: var(--spacing-xs);
}

.type-toggle .btn {
  flex: 1;
  height: 36px;
  font-size: 13px;
}

.form-actions {
  display: flex;
  justify-content: flex-end;
  gap: var(--spacing-sm);
  margin-top: var(--spacing-lg);
}

.error-message {
  color: var(--color-error);
  font-size: 14px;
  padding: var(--spacing-xs);
  background: rgba(198,69,69,0.1);
  border-radius: var(--rounded-sm);
  margin-top: var(--spacing-sm);
}
</style>
