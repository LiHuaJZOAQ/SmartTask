import axios from 'axios'

const api = axios.create({
  baseURL: '/api',
  withCredentials: true
})

// Response interceptor for handling 401
api.interceptors.response.use(
  response => response,
  error => {
    if (error.response?.status === 401) {
      // Redirect to login
      window.location.href = '/login'
    }
    return Promise.reject(error)
  }
)

export default api