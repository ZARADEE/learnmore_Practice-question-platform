<template>
  <el-container class="layout-container">
    <el-aside width="220px" class="layout-aside">
      <div class="logo">
        <h3>刷题平台</h3>
      </div>
      <el-menu
        :default-active="activeMenu"
        router
        background-color="#304156"
        text-color="#bfcbd9"
        active-text-color="#409eff"
      >
        <el-menu-item index="/">
          <el-icon><HomeFilled /></el-icon>
          <span>学习首页</span>
        </el-menu-item>
        <el-menu-item index="/practice">
          <el-icon><EditPen /></el-icon>
          <span>开始刷题</span>
        </el-menu-item>
        <el-menu-item index="/exams">
          <el-icon><Reading /></el-icon>
          <span>在线考试</span>
        </el-menu-item>
        <el-menu-item index="/wrong-book">
          <el-icon><Document /></el-icon>
          <span>错题本</span>
        </el-menu-item>
        <el-menu-item index="/my-scores">
          <el-icon><DataAnalysis /></el-icon>
          <span>我的成绩</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container class="layout-content">
      <el-header class="layout-header">
        <div class="header-right">
          <span class="welcome">{{ authStore.realName }}</span>
          <el-dropdown @command="handleCommand">
            <el-avatar :size="36">{{ authStore.realName?.charAt(0) }}</el-avatar>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="layout-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { DataAnalysis, Document, EditPen, HomeFilled, Reading } from '@element-plus/icons-vue'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const activeMenu = computed(() => {
  if (route.path.startsWith('/practice')) return '/practice'
  if (route.path.startsWith('/exams')) return '/exams'
  if (route.path.startsWith('/wrong-book')) return '/wrong-book'
  if (route.path.startsWith('/my-scores')) return '/my-scores'
  return '/'
})

function handleCommand(command: string) {
  if (command === 'logout') {
    authStore.logout()
    router.push('/login')
  }
}
</script>

<style scoped>
.layout-container {
  min-height: 100vh;
  background: #f5f7fa;
}

.layout-aside {
  position: fixed;
  top: 0;
  left: 0;
  bottom: 0;
  width: 220px !important;
  overflow-y: auto;
  background-color: #304156;
  z-index: 1000;
}

.layout-content {
  min-height: 100vh;
  width: calc(100% - 220px);
  margin-left: 220px;
}

.logo {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
}

.logo h3 {
  margin: 0;
}

.layout-header {
  position: sticky;
  top: 0;
  background: rgba(255, 255, 255, 0.96);
  border-bottom: 1px solid #e6e6e6;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  backdrop-filter: blur(10px);
  z-index: 10;
}

.layout-main {
  background: #f5f7fa;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.welcome {
  font-size: 14px;
  color: #606266;
}

@media (max-width: 900px) {
  .layout-container {
    flex-direction: column;
  }

  .layout-aside {
    position: static;
    width: 100% !important;
    overflow-y: visible;
  }

  .layout-content {
    width: 100%;
    margin-left: 0;
    min-height: auto;
  }
}
</style>
