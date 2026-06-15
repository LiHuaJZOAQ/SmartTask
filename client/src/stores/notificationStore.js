import { defineStore } from 'pinia'

export const useNotificationStore = defineStore('notification', {
  state: () => ({
    notifications: []
  }),

  actions: {
    show(message, type = 'info', duration) {
      if (type === 'reschedule') {
        if (duration < 5000) {
          throw new Error('RescheduleDurationViolation: durationMs must be >= 5000')
        }
      }
      const id = Date.now() + Math.random()
      this.notifications.push({ id, message, type, duration: duration || 3000 })
      setTimeout(() => this.dismiss(id), duration || 3000)
      return id
    },

    dismiss(id) {
      this.notifications = this.notifications.filter(n => n.id !== id)
    },

    clear() {
      this.notifications = []
    }
  }
})
