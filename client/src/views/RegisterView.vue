<template>
  <div class="auth-container">
    <div class="auth-card">
      <h1 class="auth-title">Create Account</h1>
      <p class="auth-subtitle">Join SmartTask and organize your tasks</p>
      
      <form @submit.prevent="handleRegister" class="auth-form">
        <div class="form-group">
          <label for="username">Username</label>
          <input 
            id="username"
            v-model="form.username"
            type="text" 
            class="text-input"
            placeholder="Choose a username"
            required
          />
        </div>
        
        <div class="form-group">
          <label for="email">Email</label>
          <input 
            id="email"
            v-model="form.email"
            type="email" 
            class="text-input"
            placeholder="Enter your email"
            required
          />
        </div>
        
        <div class="form-group">
          <label for="password">Password</label>
          <input 
            id="password"
            v-model="form.password"
            type="password" 
            class="text-input"
            placeholder="Create a password"
            required
          />
          <div class="password-hints">
            <span :class="{ valid: hasMinLength }">8+ chars</span>
            <span :class="{ valid: hasUppercase }">Uppercase</span>
            <span :class="{ valid: hasLowercase }">Lowercase</span>
            <span :class="{ valid: hasDigit }">Digit</span>
            <span :class="{ valid: hasSpecial }">Special</span>
          </div>
        </div>
        
        <div v-if="error" class="error-message">{{ error }}</div>
        
        <button type="submit" class="btn btn-primary auth-button" :disabled="loading">
          {{ loading ? 'Creating account...' : 'Create Account' }}
        </button>
      </form>
      
      <p class="auth-switch">
        Already have an account? 
        <router-link to="/login">Sign in</router-link>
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
    error.value = 'Password does not meet requirements'
    return
  }
  
  loading.value = true
  error.value = ''
  
  try {
    await authStore.register(form.username, form.email, form.password)
    router.push('/')
  } catch (err) {
    error.value = err.response?.data?.message || 'Registration failed. Please try again.'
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