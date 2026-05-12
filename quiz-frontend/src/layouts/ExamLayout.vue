<script setup lang="ts">
import { onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'

const router = useRouter()

function preventDefaultBehaviors(e: Event) {
  e.preventDefault()
  return false
}

function handleFullscreenChange() {
  // 检测是否退出了全屏
  if (!document.fullscreenElement && !(document as any).webkitFullscreenElement) {
    console.log('检测到退出全屏')

    // 延迟一下显示弹窗，避免与其他操作冲突
    setTimeout(() => {
      ElMessageBox.confirm(
        '您已退出全屏模式，是否要退出考试？',
        '退出全屏提示',
        {
          confirmButtonText: '继续考试',
          cancelButtonText: '退出考试',
          confirmButtonClass: 'el-button--primary',
          cancelButtonClass: 'el-button--exit-exam',
          type: 'warning',
          distinguishCancelAndClose: true,
        }
      ).then(() => {
        // 用户选择继续考试
        ElMessage.info('请继续完成考试')
        // 尝试重新进入全屏
        tryEnterFullscreen()
      }).catch((action) => {
        // 用户选择退出考试或关闭弹窗
        if (action === 'cancel') {
          // 用户点击"退出考试"按钮
          ElMessage.info('已退出考试')
          router.push('/exams')
        } else {
          // 用户点击关闭或按ESC，默认继续考试
          ElMessage.info('建议重新进入全屏模式')
        }
      })
    }, 300)
  }
}

function tryEnterFullscreen() {
  const elem = document.documentElement
  if (elem.requestFullscreen) {
    elem.requestFullscreen().catch(err => {
      console.warn('无法重新进入全屏:', err)
    })
  } else if ((elem as any).webkitRequestFullscreen) {
    (elem as any).webkitRequestFullscreen()
  } else if ((elem as any).msRequestFullscreen) {
    (elem as any).msRequestFullscreen()
  }
}

onMounted(() => {
  console.log('=== ExamLayout 已挂载 ===')

  // 监听全屏状态变化
  document.addEventListener('fullscreenchange', handleFullscreenChange)
  document.addEventListener('webkitfullscreenchange', handleFullscreenChange)
  document.addEventListener('mozfullscreenchange', handleFullscreenChange)
  document.addEventListener('MSFullscreenChange', handleFullscreenChange)

  document.addEventListener('contextmenu', preventDefaultBehaviors)
  document.addEventListener('copy', preventDefaultBehaviors)
  document.addEventListener('cut', preventDefaultBehaviors)
  document.addEventListener('paste', preventDefaultBehaviors)

  document.addEventListener('keydown', (e: KeyboardEvent) => {
    if (e.key === 'F12' ||
        (e.ctrlKey && e.shiftKey && e.key === 'I') ||
        (e.ctrlKey && e.key === 'u') ||
        (e.ctrlKey && e.key === 'U') ||
        (e.ctrlKey && e.key === 's') ||
        (e.ctrlKey && e.key === 'S') ||
        (e.altKey && e.key === 'Tab')) {
      e.preventDefault()
      e.stopPropagation()
      return false
    }
  })

  window.addEventListener('beforeunload', (e) => {
    e.preventDefault()
  })
})

onBeforeUnmount(() => {
  console.log('=== ExamLayout 即将卸载 ===')

  // 移除全屏监听
  document.removeEventListener('fullscreenchange', handleFullscreenChange)
  document.removeEventListener('webkitfullscreenchange', handleFullscreenChange)
  document.removeEventListener('mozfullscreenchange', handleFullscreenChange)
  document.removeEventListener('MSFullscreenChange', handleFullscreenChange)

  document.removeEventListener('contextmenu', preventDefaultBehaviors)
  document.removeEventListener('copy', preventDefaultBehaviors)
  document.removeEventListener('cut', preventDefaultBehaviors)
  document.removeEventListener('paste', preventDefaultBehaviors)

  window.removeEventListener('beforeunload', () => {})

  // 只有在确实处于全屏状态时才退出
  if (document.fullscreenElement || (document as any).webkitFullscreenElement) {
    if (document.exitFullscreen) {
      document.exitFullscreen().catch(err => {
        console.warn('无法退出全屏模式:', err)
      })
    } else if ((document as any).webkitExitFullscreen) {
      (document as any).webkitExitFullscreen()
    }
  }
})
</script>

<template>
  <div class="exam-layout">
    <router-view />
  </div>
</template>

<style scoped>
.exam-layout {
  width: 100%;
  min-height: 100vh;
  background-color: #f5f7fa;
}
</style>