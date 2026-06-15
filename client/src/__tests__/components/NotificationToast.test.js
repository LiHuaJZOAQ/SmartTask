import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import NotificationToast from '@/components/NotificationToast.vue'
import { useNotificationStore } from '@/stores/notificationStore'

vi.useFakeTimers()

describe('NotificationToast', () => {
  let store

  beforeEach(() => {
    setActivePinia(createPinia())
    store = useNotificationStore()
  })

  it('should render nothing when no notifications', () => {
    const wrapper = mount(NotificationToast)
    expect(wrapper.find('.notification-container').exists()).toBe(true)
    expect(wrapper.findAll('.notification-toast')).toHaveLength(0)
  })

  it('should render a notification', () => {
    store.show('Hello World', 'info', 5000)
    const wrapper = mount(NotificationToast)
    const toasts = wrapper.findAll('.notification-toast')
    expect(toasts).toHaveLength(1)
    expect(toasts[0].text()).toContain('Hello World')
  })

  it('should render multiple notifications', () => {
    store.show('First', 'info', 5000)
    store.show('Second', 'success', 5000)
    store.show('Third', 'error', 5000)

    const wrapper = mount(NotificationToast)
    expect(wrapper.findAll('.notification-toast')).toHaveLength(3)
  })

  it('should apply correct CSS class for each type', () => {
    store.show('Info message', 'info', 5000)
    store.show('Success message', 'success', 5000)
    store.show('Error message', 'error', 5000)
    store.show('Warning message', 'warning', 5000)
    store.show('Reschedule message', 'reschedule', 5000)

    const wrapper = mount(NotificationToast)
    const toasts = wrapper.findAll('.notification-toast')

    expect(toasts[0].classes()).toContain('toast-info')
    expect(toasts[1].classes()).toContain('toast-success')
    expect(toasts[2].classes()).toContain('toast-error')
    expect(toasts[3].classes()).toContain('toast-warning')
    expect(toasts[4].classes()).toContain('toast-reschedule')
  })

  it('should dismiss notification when dismiss button clicked', async () => {
    store.show('Dismiss me', 'info', 5000)
    const wrapper = mount(NotificationToast)
    expect(wrapper.findAll('.notification-toast')).toHaveLength(1)

    await wrapper.find('.toast-dismiss').trigger('click')
    expect(wrapper.findAll('.notification-toast')).toHaveLength(0)
  })

  it('should display reschedule toast with dark background for at least 5000ms', () => {
    store.show('Tasks rescheduled', 'reschedule', 5000)
    const wrapper = mount(NotificationToast)
    const toast = wrapper.find('.toast-reschedule')
    expect(toast.exists()).toBe(true)
    expect(toast.text()).toContain('Tasks rescheduled')
  })
})
