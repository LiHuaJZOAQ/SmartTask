import { defineStore } from 'pinia'
import api from '@/services/api'

export const useTimeBlockStore = defineStore('timeBlocks', {
  state: () => ({
    timeBlocks: [],
    weeklyBlocks: [],
    loading: false,
    error: null
  }),
  
  actions: {
    async fetchTimeBlocks() {
      this.loading = true
      try {
        const response = await api.get('/timeblocks')
        this.timeBlocks = response.data
        return this.timeBlocks
      } catch (error) {
        this.error = error.message
        throw error
      } finally {
        this.loading = false
      }
    },
    
    async fetchWeeklyOverview(weekStart) {
      this.loading = true
      try {
        const response = await api.get('/timeblocks/weekly', { params: { weekStart } })
        this.weeklyBlocks = response.data
        return this.weeklyBlocks
      } catch (error) {
        this.error = error.message
        throw error
      } finally {
        this.loading = false
      }
    },
    
    async createRecurring(dayOfWeek, startTime, endTime) {
      this.loading = true
      try {
        const response = await api.post('/timeblocks/recurring', null, {
          params: { dayOfWeek, startTime, endTime }
        })
        this.timeBlocks.push(response.data)
        return response.data
      } catch (error) {
        this.error = error.message
        throw error
      } finally {
        this.loading = false
      }
    },
    
    async createOneTime(date, startTime, endTime) {
      this.loading = true
      try {
        const response = await api.post('/timeblocks/onetime', null, {
          params: { date, startTime, endTime }
        })
        this.timeBlocks.push(response.data)
        return response.data
      } catch (error) {
        this.error = error.message
        throw error
      } finally {
        this.loading = false
      }
    },
    
    async updateTimeBlock(id, startTime, endTime) {
      this.loading = true
      try {
        const response = await api.put(`/timeblocks/${id}`, null, {
          params: { startTime, endTime }
        })
        const index = this.timeBlocks.findIndex(b => b.id === id)
        if (index !== -1) {
          this.timeBlocks[index] = response.data
        }
        return response.data
      } catch (error) {
        this.error = error.message
        throw error
      } finally {
        this.loading = false
      }
    },
    
    async deleteTimeBlock(id) {
      this.loading = true
      try {
        await api.delete(`/timeblocks/${id}`)
        this.timeBlocks = this.timeBlocks.filter(b => b.id !== id)
      } catch (error) {
        this.error = error.message
        throw error
      } finally {
        this.loading = false
      }
    }
  }
})