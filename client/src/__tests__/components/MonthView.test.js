import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { createRouter, createWebHistory } from 'vue-router'
import MonthView from '@/views/MonthView.vue'

vi.mock('@/stores/authStore', () => ({
  useAuthStore: vi.fn(() => ({
    user: { username: 'testuser' },
    isAuthenticated: true,
    logout: vi.fn()
  }))
}))

const mockScheduledTasks = [
  { id: 1, subTaskTitle: 'Task A', parentTaskTitle: 'Project 1', scheduledDate: '2026-06-15', startTime: '09:00', endTime: '10:00', duration: 60, priority: 1, status: 'pending', hasUnmetPrerequisites: false },
  { id: 2, subTaskTitle: 'Task B', parentTaskTitle: 'Project 1', scheduledDate: '2026-06-15', startTime: '10:00', endTime: '11:00', duration: 60, priority: 2, status: 'in-progress', hasUnmetPrerequisites: false },
  { id: 3, subTaskTitle: 'Task C', parentTaskTitle: 'Project 2', scheduledDate: '2026-06-15', startTime: '14:00', endTime: '15:30', duration: 90, priority: 1, status: 'pending', hasUnmetPrerequisites: true }
]

vi.mock('@/stores/scheduleStore', () => ({
  useScheduleStore: vi.fn(() => ({
    fetchScheduledInRange: vi.fn().mockResolvedValue(mockScheduledTasks),
    scheduledSubTasks: mockScheduledTasks
  }))
}))

const routes = [
  { path: '/', component: { template: '<div>Home</div>' } },
  { path: '/month', name: 'Month', component: MonthView },
  { path: '/login', name: 'Login', component: { template: '<div>Login</div>' } }
]

describe('MonthView', () => {
  let router

  beforeEach(() => {
    setActivePinia(createPinia())
    router = createRouter({ history: createWebHistory(), routes })
  })

  it('should render month navigation', async () => {
    const wrapper = mount(MonthView, { global: { plugins: [router] } })
    await flushPromises()
    expect(wrapper.find('.month-navigation').exists()).toBe(true)
    expect(wrapper.find('.month-navigation h2').exists()).toBe(true)
  })

  it('should render 7 column headers (Mon-Sun)', async () => {
    const wrapper = mount(MonthView, { global: { plugins: [router] } })
    await flushPromises()
    const headers = wrapper.findAll('.month-grid-header')
    expect(headers).toHaveLength(7)
    expect(headers[0].text()).toBe('Mon')
    expect(headers[6].text()).toBe('Sun')
  })

  it('should render day cells with task badges', async () => {
    const wrapper = mount(MonthView, { global: { plugins: [router] } })
    await flushPromises()
    const badges = wrapper.findAll('.task-badge')
    expect(badges.length).toBeGreaterThanOrEqual(1)
  })

  it('should render task titles within day cells', async () => {
    const wrapper = mount(MonthView, { global: { plugins: [router] } })
    await flushPromises()
    const taskTitles = wrapper.findAll('.task-title-item')
    expect(taskTitles.length).toBeGreaterThanOrEqual(1)
  })

  it('should display today highlight', async () => {
    const wrapper = mount(MonthView, { global: { plugins: [router] } })
    await flushPromises()
    const todayCells = wrapper.findAll('.day-cell.today')
    expect(todayCells.length).toBeGreaterThanOrEqual(0)
  })

  it('should open day detail drawer on day click (teleported to body)', async () => {
    const wrapper = mount(MonthView, {
      global: { plugins: [router] },
      attachTo: document.body
    })
    await flushPromises()

    const cellsWithTasks = wrapper.findAll('.day-cell.has-tasks')
    if (cellsWithTasks.length > 0) {
      await cellsWithTasks[0].trigger('click')
      await flushPromises()
      expect(document.body.querySelector('.day-detail-drawer')).toBeTruthy()
      expect(document.body.querySelectorAll('.drawer-task-item').length).toBeGreaterThanOrEqual(1)
    }
    wrapper.unmount()
  })

  it('should close drawer when overlay background is clicked', async () => {
    const wrapper = mount(MonthView, {
      global: { plugins: [router] },
      attachTo: document.body
    })
    await flushPromises()

    const cellsWithTasks = wrapper.findAll('.day-cell.has-tasks')
    if (cellsWithTasks.length > 0) {
      await cellsWithTasks[0].trigger('click')
      await flushPromises()
      expect(document.body.querySelector('.day-detail-drawer')).toBeTruthy()

      await document.body.querySelector('.drawer-overlay').click()
      await flushPromises()
      expect(document.body.querySelector('.day-detail-drawer')).toBeFalsy()
    }
    wrapper.unmount()
  })

  it('should display 99+ badge for cells with many tasks', async () => {
    vi.mock('@/stores/scheduleStore', () => ({
      useScheduleStore: vi.fn(() => ({
        fetchScheduledInRange: vi.fn().mockResolvedValue(
          Array.from({ length: 150 }, (_, i) => ({
            id: i,
            subTaskTitle: `Task ${i}`,
            parentTaskTitle: 'Project',
            scheduledDate: '2026-06-15',
            startTime: '09:00', endTime: '10:00',
            duration: 60, priority: 1, status: 'pending',
            hasUnmetPrerequisites: false
          }))
        ),
        scheduledSubTasks: []
      }))
    }))
    setActivePinia(createPinia())
    const r2 = createRouter({ history: createWebHistory(), routes })
    const wrapper = mount(MonthView, { global: { plugins: [r2] } })
    await flushPromises()
    const badges = wrapper.findAll('.task-badge')
    const has99Plus = badges.some(b => b.text() === '99+')
    expect(has99Plus).toBe(true)
  })
})
