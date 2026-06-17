<template>
  <div class="auth-container">
    <div class="auth-card">
      <h1 class="auth-title">创建账户</h1>
      <p class="auth-subtitle">加入 SmartTask，管理您的任务</p>
      
      <form @submit.prevent="handleRegister" class="auth-form">
        <div class="form-group">
          <label for="username">用户名</label>
          <input 
            id="username"
            v-model="form.username"
            type="text" 
            class="text-input"
            placeholder="请选择用户名"
            required
          />
        </div>
        
        <div class="form-group">
          <label for="email">邮箱</label>
          <input 
            id="email"
            v-model="form.email"
            type="email" 
            class="text-input"
            placeholder="请输入邮箱"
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
            placeholder="请设置密码"
            required
          />
          <div class="password-hints">
            <span :class="{ valid: hasMinLength }">至少8位</span>
            <span :class="{ valid: hasUppercase }">大写字母</span>
            <span :class="{ valid: hasLowercase }">小写字母</span>
            <span :class="{ valid: hasDigit }">数字</span>
            <span :class="{ valid: hasSpecial }">特殊字符</span>
          </div>
        </div>
        
        <div v-if="error" class="error-message">{{ error }}</div>
        
        <button type="submit" class="btn btn-primary auth-button" :disabled="loading">
          {{ loading ? '注册中...' : '创建账户' }}
        </button>
      </form>
      
      <p class="auth-switch">
        已有账户？ 
        <router-link to="/login">登录</router-link>
      </p>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/authStore'

const router = useRouter()
const authStore = useAuthStore()

const form = reactive({
  username: '',
  email: '',
  password: ''
})

const loading = ref(false)
const error = ref('')

const hasMinLength = computed(() => form.password.length >= 8)
const hasUppercase = computed(() => /[A-Z]/.test(form.password))
const hasLowercase = computed(() => /[a-z]/.test(form.password))
const hasDigit = computed(() => /[0-9]/.test(form.password))
const hasSpecial = computed(() => /[!@#$%^&*()_+\-=\[\]{};':"\\|,.<>\/?]/.test(form.password))

async function handleRegister() {
  if (!hasMinLength.value || !hasUppercase.value || !hasLowercase.value || !hasDigit.value || !hasSpecial.value) {
    error.value = '密码不符合要求'
    return
  }
  
  loading.value = true
  error.value = ''
  
  try {
    await authStore.register(form.username, form.email, form.password)
    router.push('/')
  } catch (err) {
    error.value = err.response?.data?.message || '注册失败，请重试'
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

.password-hints {
  display: flex;
  gap: var(--spacing-xs);
  font-size: 11px;
  flex-wrap: wrap;
}

.password-hints span {
  padding: 2px 6px;
  background-color: var(--color-hairline);
  border-radius: var(--rounded-sm);
  color: var(--color-muted);
}

.password-hints span.valid {
  background-color: rgba(93, 184, 114, 0.2);
  color: var(--color-success);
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