<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'

const props = defineProps<{
  duration: number
  onTimeUp?: () => void
}>()

const remainingSeconds = ref(props.duration * 60)
let timer: ReturnType<typeof setInterval> | null = null

const timeText = computed(() => {
  const minutes = Math.floor(remainingSeconds.value / 60)
  const seconds = remainingSeconds.value % 60
  return `${String(minutes).padStart(2, '0')}:${String(seconds).padStart(2, '0')}`
})

const isWarning = computed(() => {
  return remainingSeconds.value <= 300
})

const isDanger = computed(() => {
  return remainingSeconds.value <= 60
})

function startTimer() {
  stopTimer()
  if (remainingSeconds.value <= 0) return

  timer = setInterval(() => {
    if (remainingSeconds.value <= 1) {
      remainingSeconds.value = 0
      stopTimer()
      props.onTimeUp?.()
      return
    }
    remainingSeconds.value -= 1
  }, 1000)
}

function stopTimer() {
  if (timer) {
    clearInterval(timer)
    timer = null
  }
}

function resetTimer(duration: number) {
  remainingSeconds.value = duration * 60
  startTimer()
}

watch(() => props.duration, (newDuration) => {
  resetTimer(newDuration)
})

onMounted(() => {
  startTimer()
})

onBeforeUnmount(() => {
  stopTimer()
})

defineExpose({
  startTimer,
  stopTimer,
  resetTimer,
  remainingSeconds
})
</script>

<template>
  <div class="countdown-timer" :class="{ warning: isWarning, danger: isDanger }">
    <div class="timer-icon">
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
        <circle cx="12" cy="12" r="10"/>
        <polyline points="12 6 12 12 16 14"/>
      </svg>
    </div>
    <div class="timer-content">
      <div class="timer-label">剩余时间</div>
      <div class="timer-value">{{ timeText }}</div>
    </div>
  </div>
</template>

<style scoped>
.countdown-timer {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 20px;
  background: rgba(255, 255, 255, 0.95);
  border-radius: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  transition: all 0.3s ease;
  border: 2px solid transparent;
}

.countdown-timer.warning {
  background: rgba(255, 243, 205, 0.95);
  border-color: #ffc107;
  animation: pulse-warning 2s ease-in-out infinite;
}

.countdown-timer.danger {
  background: rgba(248, 215, 218, 0.95);
  border-color: #dc3545;
  animation: pulse-danger 1s ease-in-out infinite;
}

.timer-icon {
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #409eff;
}

.warning .timer-icon {
  color: #ffc107;
}

.danger .timer-icon {
  color: #dc3545;
}

.timer-icon svg {
  width: 32px;
  height: 32px;
}

.timer-content {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.timer-label {
  font-size: 12px;
  color: #667085;
  font-weight: 500;
}

.timer-value {
  font-size: 24px;
  font-weight: 700;
  color: #1f2a44;
  font-family: 'Courier New', monospace;
  line-height: 1;
}

.warning .timer-value {
  color: #856404;
}

.danger .timer-value {
  color: #721c24;
}

@keyframes pulse-warning {
  0%, 100% {
    box-shadow: 0 2px 8px rgba(255, 193, 7, 0.3);
  }
  50% {
    box-shadow: 0 2px 16px rgba(255, 193, 7, 0.6);
  }
}

@keyframes pulse-danger {
  0%, 100% {
    box-shadow: 0 2px 8px rgba(220, 53, 69, 0.3);
  }
  50% {
    box-shadow: 0 2px 16px rgba(220, 53, 69, 0.6);
  }
}
</style>