import { defineStore } from 'pinia'
import api from '@/services/api'

export const useTaskStore = defineStore('tasks', {
  state: () => ({
    tasks: [],
    currentTask: null,
    loading: false,
    error: null
  }),
  
  actions: {
    async fetchTasks() {
      this.loading = true
      try {
        const response = await api.get('/tasks')
        this.tasks = response.data
        return this.tasks
      } catch (error) {
        this.error = error.message
        throw error
      } finally {
        this.loading = false
      }
    },
    
    async fetchTaskById(id) {
      this.loading = true
      try {
        const response = await api.get(`/tasks/${id}`)
        this.currentTask = response.data
        return this.currentTask
      } catch (error) {
        this.error = error.message
        throw error
      } finally {
        this.loading = false
      }
    },
    
    async createTask(taskData) {
      this.loading = true
      try {
        const response = await api.post('/tasks', taskData)
        this.tasks.push(response.data)
        return response.data
      } catch (error) {
        this.error = error.message
        throw error
      } finally {
        this.loading = false
      }
    },
    
    async updateTask(id, taskData) {
      this.loading = true
      try {
        const response = await api.put(`/tasks/${id}`, taskData)
        const index = this.tasks.findIndex(t => t.id === id)
        if (index !== -1) {
          this.tasks[index] = response.data
        }
        return response.data
      } catch (error) {
        this.error = error.message
        throw error
      } finally {
        this.loading = false
      }
    },
    
    async deleteTask(id) {
      this.loading = true
      try {
        await api.delete(`/tasks/${id}`)
        this.tasks = this.tasks.filter(t => t.id !== id)
      } catch (error) {
        this.error = error.message
        throw error
      } finally {
        this.loading = false
      }
    },
    
    async markSubTaskCompleted(taskId, subTaskId, completionTime = null) {
      const params = completionTime ? { completionTime } : {}
      await api.post(`/tasks/${taskId}/subtasks/${subTaskId}/complete`, null, { params })
      await this.fetchTaskById(taskId)
      const idx = this.tasks.findIndex(t => t.id === taskId)
      if (idx !== -1) this.tasks[idx] = this.currentTask
      return this.currentTask
    },
    
    async markSubTaskIncomplete(taskId, subTaskId) {
      await api.post(`/tasks/${taskId}/subtasks/${subTaskId}/incomplete`)
      await this.fetchTaskById(taskId)
      const idx = this.tasks.findIndex(t => t.id === taskId)
      if (idx !== -1) this.tasks[idx] = this.currentTask
      return this.currentTask
    },
    
    async addDependency(subTaskId, prereqId) {
      await api.post(`/tasks/subtasks/${subTaskId}/dependencies/${prereqId}`)
    },
    
    async removeDependency(subTaskId, prereqId) {
      await api.delete(`/tasks/subtasks/${subTaskId}/dependencies/${prereqId}`)
    }
  }
})