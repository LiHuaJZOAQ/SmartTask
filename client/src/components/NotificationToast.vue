<template>
  <div class="notification-container">
    <transition-group name="toast" tag="div">
      <div
        v-for="n in notifications"
        :key="n.id"
        :class="['notification-toast', `toast-${n.type}`]"
      >
        <div class="toast-content">
          <span class="toast-icon">{{ iconFor(n.type) }}</span>
          <span class="toast-message">{{ n.message }}</span>
        </div>
        <button class="toast-dismiss" @click="notificationStore.dismiss(n.id)">&times;</button>
      </div>
    </transition-group>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useNotificationStore } from '@/stores/notificationStore'

const notificationStore = useNotificationStore()
const notifications = computed(() => notificationStore.notifications)

function iconFor(type) {
  const icons = {
    success: '\u2713',
    error: '\u2717',
    warning: '\u26A0',
    info: '\u2139',
    reschedule: '\u21BB'
  }
  return icons[type] || icons.info
}
</script>

<style scoped>
.notification-container {
  position: fixed;
  top: var(--spacing-md);
  right: var(--spacing-md);
  z-index: 9999;
  display: flex;
  flex-direction: column;
  gap: var(--spacing-xs);
  max-width: 400px;
}

.notification-toast {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: var(--spacing-sm) var(--spacing-md);
  border-radius: var(--rounded-md);
  box-shadow: var(--shadow-lg);
  font-size: 14px;
  line-height: 1.4;
  animation: slideIn 0.3s ease;
}

.toast-success {
  background-color: var(--color-success);
  color: white;
}

.toast-error {
  background-color: var(--color-error);
  color: white;
}

.toast-warning {
  background-color: var(--color-warning);
  color: white;
}

.toast-info {
  background-color: var(--color-info);
  color: white;
}

.toast-reschedule {
  background-color: var(--color-surface-dark);
  color: var(--color-on-dark);
  min-width: 300px;
}

.toast-content {
  display: flex;
  align-items: center;
  gap: var(--spacing-xs);
}

.toast-icon {
  font-size: 16px;
  flex-shrink: 0;
}

.toast-dismiss {
  background: none;
  border: none;
  color: inherit;
  font-size: 18px;
  cursor: pointer;
  opacity: 0.7;
  padding: 0 0 0 var(--spacing-sm);
}

.toast-dismiss:hover {
  opacity: 1;
}

.toast-enter-active {
  transition: all 0.3s ease;
}

.toast-leave-active {
  transition: all 0.3s ease;
}

.toast-enter-from {
  opacity: 0;
  transform: translateX(100%);
}

.toast-leave-to {
  opacity: 0;
  transform: translateX(100%);
}

@keyframes slideIn {
  from {
    opacity: 0;
    transform: translateX(100%);
  }
  to {
    opacity: 1;
    transform: translateX(0);
  }
}
</style>
