import { defineStore } from 'pinia'
import api from '@/services/api'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    user: null,
    isAuthenticated: false
  }),
  
  actions: {
    async login(usernameOrEmail, password) {
      const response = await api.post('/auth/login', { usernameOrEmail, password })
      this.user = response.data.user
      this.isAuthenticated = true
      return response.data
    },
    
    async register(username, email, password) {
      const response = await api.post('/auth/register', { username, email, password })
      this.user = response.data.user
      this.isAuthenticated = true
      return response.data
    },
    
    async logout() {
      await api.post('/auth/logout')
      this.user = null
      this.isAuthenticated = false
    },
    
    async fetchCurrentUser() {
      try {
        const response = await api.get('/auth/me')
        this.user = response.data
        this.isAuthenticated = true
        return response.data
      } catch (error) {
        this.user = null
        this.isAuthenticated = false
        throw error
      }
    }
  }
})