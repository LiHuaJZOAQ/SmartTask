<template>
  <div class="auth-container">
    <div class="auth-card">
      <h1 class="auth-title">欢迎回来</h1>
      <p class="auth-subtitle">登录您的 SmartTask 账户</p>
      
      <form @submit.prevent="handleLogin" class="auth-form">
        <div class="form-group">
          <label for="usernameOrEmail">用户名或邮箱</label>
          <input 
            id="usernameOrEmail"
            v-model="form.usernameOrEmail"
            type="text" 
            class="text-input"
            placeholder="请输入用户名或邮箱"
            required
          />
        </div>
        
        <div class="form-group">
          <label for="password">密码</label>
          <input 
            id="password"
            v-model="form.password"
            type="password" 
            class="text-input"
            placeholder="请输入密码"
            required
          />
        </div>
        
        <div v-if="error" class="error-message">{{ error }}</div>
        
        <button type="submit" class="btn btn-primary auth-button" :disabled="loading">
          {{ loading ? '登录中...' : '登录' }}
        </button>
      </form>
      
      <p class="auth-switch">
        还没有账户？ 
        <router-link to="/register">注册</router-link>
      </p>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/authStore'

const router = useRouter()
const authStore = useAuthStore()

const form = reactive({
  usernameOrEmail: '',
  password: ''
})

const loading = ref(false)
const error = ref('')

async function handleLogin() {
  loading.value = true
  error.value = ''
  
  try {
    await authStore.login(form.usernameOrEmail, form.password)
    router.push('/')
  } catch (err) {
    error.value = err.response?.data?.message || '登录失败，请重试'
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.auth-container {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: var(--color-canvas);
  padding: var(--spacing-lg);
}

.auth-card {
  background-color: var(--color-surface-card);
  border-radius: var(--rounded-xl);
  padding: var(--spacing-xl);
  width: 100%;
  max-width: 400px;
  box-shadow: var(--shadow-lg);
}

.auth-title {
  font-family: var(--font-display);
  font-size: 28px;
  color: var(--color-ink);
  margin-bottom: var(--spacing-xs);
}

.auth-subtitle {
  color: var(--color-muted);
  margin-bottom: var(--spacing-lg);
}

.auth-form {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-md);
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-xxs);
}

.form-group label {
  font-size: 14px;
  font-weight: 500;
  color: var(--color-body);
}

.auth-button {
  margin-top: var(--spacing-sm);
}

.error-message {
  color: var(--color-error);
  font-size: 14px;
  padding: var(--spacing-xs);
  background-color: rgba(198, 69, 69, 0.1);
  border-radius: var(--rounded-sm);
}

.auth-switch {
  text-align: center;
  margin-top: var(--spacing-lg);
  color: var(--color-muted);
}

.auth-switch a {
  color: var(--color-primary);
  text-decoration: none;
  font-weight: 500;
}

.auth-switch a:hover {
  text-decoration: underline;
}
</style>