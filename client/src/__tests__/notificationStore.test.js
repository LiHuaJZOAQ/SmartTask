import { describe, it, expect, beforeEach, vi } from 'vitest'
import { setActivePinia, createPinia } from 'pinia'
import { useNotificationStore } from '@/stores/notificationStore'

vi.useFakeTimers()

describe('NotificationStore', () => {
  let store

  beforeEach(() => {
    setActivePinia(createPinia())
    store = useNotificationStore()
  })

  describe('show', () => {
    it('should add a notification', () => {
      const id = store.show('Test message', 'info', 3000)
      expect(store.notifications).toHaveLength(1)
      expect(store.notifications[0].message).toBe('Test message')
      expect(store.notifications[0].type).toBe('info')
      expect(store.notifications[0].id).toBe(id)
    })

    it('should auto-dismiss after duration', () => {
      store.show('Auto dismiss', 'info', 3000)
      expect(store.notifications).toHaveLength(1)

      vi.advanceTimersByTime(3000)
      expect(store.notifications).toHaveLength(0)
    })

    it('should allow reschedule type with duration >= 5000', () => {
      const id = store.show('Rescheduled task', 'reschedule', 5000)
      expect(store.notifications).toHaveLength(1)
      expect(store.notifications[0].type).toBe('reschedule')
    })

    it('should throw for reschedule type with duration < 5000', () => {
      expect(() => {
        store.show('Bad reschedule', 'reschedule', 3000)
      }).toThrow('RescheduleDurationViolation')
    })

    it('should accept multiple notifications', () => {
      store.show('First', 'info', 3000)
      store.show('Second', 'success', 5000)
      store.show('Third', 'warning', 4000)
      expect(store.notifications).toHaveLength(3)
    })
  })

  describe('dismiss', () => {
    it('should remove a specific notification by id', () => {
      const id1 = store.show('First', 'info', 3000)
      const id2 = store.show('Second', 'info', 3000)

      store.dismiss(id1)
      expect(store.notifications).toHaveLength(1)
      expect(store.notifications[0].message).toBe('Second')
    })

    it('should do nothing when id not found', () => {
      store.show('Test', 'info', 3000)
      store.dismiss(-1)
      expect(store.notifications).toHaveLength(1)
    })
  })

  describe('clear', () => {
    it('should remove all notifications', () => {
      store.show('A', 'info', 3000)
      store.show('B', 'info', 3000)
      store.clear()
      expect(store.notifications).toHaveLength(0)
    })
  })
})
