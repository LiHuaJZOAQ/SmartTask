import { defineStore } from 'pinia'
import api from '@/services/api'

export const useScheduleStore = defineStore('schedule', {
  state: () => ({
    scheduledSubTasks: [],
    unschedulable: [],
    loading: false,
    error: null,
    notification: null
  }),
  
  actions: {
    async generateSchedule() {
      this.loading = true
      try {
        const response = await api.post('/schedule/generate')
        this.scheduledSubTasks = response.data.scheduled
        this.unschedulable = response.data.unschedulableNames
        if (response.data.notificationMessage) {
          this.showNotification(response.data.notificationMessage, 'reschedule')
        }
        return response.data
      } catch (error) {
        this.error = error.message
        throw error
      } finally {
        this.loading = false
      }
    },
    
    async fetchScheduledInRange(start, end) {
      this.loading = true
      try {
        const response = await api.get('/schedule', { params: { start, end } })
        this.scheduledSubTasks = response.data
        return this.scheduledSubTasks
      } catch (error) {
        this.error = error.message
        throw error
      } finally {
        this.loading = false
      }
    },
    
    async fetchUnschedulable() {
      this.loading = true
      try {
        const response = await api.get('/schedule/unschedulable')
        this.unschedulable = response.data
        return this.unschedulable
      } catch (error) {
        this.error = error.message
        throw error
      } finally {
        this.loading = false
      }
    },
    
    showNotification(message, type = 'success') {
      this.notification = { message, type, id: Date.now() }
      setTimeout(() => {
        this.notification = null
      }, type === 'reschedule' ? 5000 : 3000)
    },
    
    clearNotification() {
      this.notification = null
    }
  }
})