<template>
  <div id="app">
    <router-view />
    <NotificationToast />
  </div>
</template>

<script setup>
import NotificationToast from '@/components/NotificationToast.vue'
</script>

<style>
#app {
  min-height: 100vh;
}
</style>
