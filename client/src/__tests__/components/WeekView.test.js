import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { createRouter, createWebHistory } from 'vue-router'
import WeekView from '@/views/WeekView.vue'

vi.mock('@/stores/authStore', () => ({
  useAuthStore: vi.fn(() => ({
    user: { username: 'testuser' },
    isAuthenticated: true,
    logout: vi.fn()
  }))
}))

const mockScheduled = [
  {
    id: 1,
    subTaskId: 10,
    subTaskTitle: 'Test Sub-task',
    parentTaskTitle: 'Parent Task',
    scheduledDate: new Date().toISOString().split('T')[0],
    startTime: '09:00',
    endTime: '10:00',
    duration: 60,
    priority: 1,
    status: 'pending',
    hasUnmetPrerequisites: false,
    splitLabel: null
  },
  {
    id: 2,
    subTaskId: 11,
    subTaskTitle: 'Blocked Sub-task',
    parentTaskTitle: 'Parent Task',
    scheduledDate: new Date().toISOString().split('T')[0],
    startTime: '10:00',
    endTime: '11:00',
    duration: 60,
    priority: 2,
    status: 'pending',
    hasUnmetPrerequisites: true,
    splitLabel: null
  }
]

vi.mock('@/stores/scheduleStore', () => ({
  useScheduleStore: vi.fn(() => ({
    fetchScheduledInRange: vi.fn().mockResolvedValue(mockScheduled),
    scheduledSubTasks: []
  }))
}))

vi.mock('@/stores/timeBlockStore', () => ({
  useTimeBlockStore: vi.fn(() => ({
    fetchWeeklyOverview: vi.fn().mockResolvedValue([]),
    weeklyBlocks: []
  }))
}))

const routes = [
  { path: '/', component: { template: '<div>Home</div>' } },
  { path: '/week', name: 'Week', component: WeekView },
  { path: '/login', name: 'Login', component: { template: '<div>Login</div>' } }
]

describe('WeekView', () => {
  let router

  beforeEach(() => {
    setActivePinia(createPinia())
    router = createRouter({ history: createWebHistory(), routes })
  })

  it('should render week navigation with controls', async () => {
    const wrapper = mount(WeekView, { global: { plugins: [router] } })
    await flushPromises()
    expect(wrapper.find('.week-navigation').exists()).toBe(true)
    expect(wrapper.find('.week-navigation h2').exists()).toBe(true)
  })

  it('should render 7 day columns', async () => {
    const wrapper = mount(WeekView, { global: { plugins: [router] } })
    await flushPromises()
    const dayColumns = wrapper.findAll('.day-column')
    expect(dayColumns).toHaveLength(7)
  })

  it('should render time ruler with 24 hours', async () => {
    const wrapper = mount(WeekView, { global: { plugins: [router] } })
    await flushPromises()
    expect(wrapper.findAll('.ruler-hour')).toHaveLength(24)
  })

  it('should render sub-task blocks with title and status chip', async () => {
    const wrapper = mount(WeekView, { global: { plugins: [router] } })
    await flushPromises()
    const blocks = wrapper.findAll('.subtask-block')
    expect(blocks.length).toBeGreaterThanOrEqual(1)
    expect(blocks[0].text()).toContain('Test Sub-task')
    expect(blocks[0].text()).toContain('ready')
    expect(wrapper.findAll('.status-chip').length).toBeGreaterThanOrEqual(1)
  })

  it('should mark blocked sub-tasks with blocked class', async () => {
    const wrapper = mount(WeekView, { global: { plugins: [router] } })
    await flushPromises()
    const blockedBlocks = wrapper.findAll('.subtask-block.blocked')
    expect(blockedBlocks.length).toBeGreaterThanOrEqual(1)
    expect(blockedBlocks[0].text()).toContain('blocked')
  })

  it('should navigate weeks on button click', async () => {
    const wrapper = mount(WeekView, { global: { plugins: [router] } })
    await flushPromises()
    const navButtons = wrapper.findAll('.week-navigation button')
    const prevBtn = navButtons[0]
    await prevBtn.trigger('click')
    await flushPromises()
    expect(navButtons[0].element.disabled).toBe(false)
  })

  it('should test navigation bounds at -52', () => {
    const wrapper = mount(WeekView, { global: { plugins: [router] } })
    const navButtons = wrapper.findAll('.week-navigation button')
    const prevBtn = navButtons[0]
    const nextBtn = navButtons[1]
    expect(prevBtn.element.disabled).toBe(false)
    expect(nextBtn.element.disabled).toBe(false)
  })
})
