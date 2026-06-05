<template>
  <div class="immersive-layout">
    <!-- 极细顶部导航 -->
    <header class="top-bar">
      <div class="top-bar-inner">
        <!-- Logo -->
        <router-link to="/dashboard" class="logo-link">
          <svg width="24" height="24" viewBox="0 0 28 28" fill="none">
            <rect width="28" height="28" rx="7" fill="url(#g)"/>
            <path d="M8 14h12M14 8v12M10 10l8 8M18 10l-8 8" stroke="#fff" stroke-width="1.5" stroke-linecap="round" opacity="0.9"/>
            <defs><linearGradient id="g" x1="0" y1="0" x2="28" y2="28"><stop stop-color="#3b82f6"/><stop offset="1" stop-color="#6366f1"/></linearGradient></defs>
          </svg>
          <span class="logo-text">APM Lite</span>
        </router-link>

        <!-- 主导航 -->
        <nav class="main-nav">
          <router-link
            v-for="item in navItems"
            :key="item.path"
            :to="item.path"
            :class="['nav-item', { active: isActive(item.path) }]"
          >
            {{ item.label }}
          </router-link>
        </nav>

        <!-- 右侧 -->
        <div class="top-bar-right">
          <el-dropdown @command="handleAdmin" trigger="click">
            <div class="settings-btn" :class="{ active: isAdminPage }">
              <el-icon :size="18"><Setting /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="/alerts">
                  <el-icon><Bell /></el-icon>告警规则
                </el-dropdown-item>
                <el-dropdown-item command="/users">
                  <el-icon><User /></el-icon>用户管理
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>

          <div class="divider"></div>

          <el-dropdown @command="handleCommand" trigger="click">
            <div class="user-btn">
              <div class="avatar">{{ username.charAt(0).toUpperCase() }}</div>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item disabled>
                  <span style="font-weight:600">{{ username }}</span>
                </el-dropdown-item>
                <el-dropdown-item divided command="logout">
                  <el-icon><SwitchButton /></el-icon>退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </header>

    <!-- 页面内容 -->
    <main class="page-content">
      <router-view v-slot="{ Component }">
        <transition name="page-fade" mode="out-in">
          <component :is="Component" />
        </transition>
      </router-view>
    </main>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Setting, Bell, User, SwitchButton } from '@element-plus/icons-vue'
import { STORAGE_KEYS } from '../utils/constants'

const route = useRoute()
const router = useRouter()

const navItems = [
  { path: '/dashboard', label: '大盘' },
  { path: '/apps', label: '应用' },
  { path: '/endpoints', label: '接口' },
  { path: '/errors', label: '错误' },
  { path: '/topology', label: '拓扑' }
]

const username = computed(() => localStorage.getItem(STORAGE_KEYS.USERNAME) || 'Admin')
const isAdminPage = computed(() => ['/alerts', '/users'].includes(route.path))

const isActive = (path) => route.path === path

const handleAdmin = (path) => {
  router.push(path)
}

const handleCommand = (cmd) => {
  if (cmd === 'logout') {
    localStorage.removeItem(STORAGE_KEYS.ACCESS_TOKEN)
    localStorage.removeItem(STORAGE_KEYS.REFRESH_TOKEN)
    localStorage.removeItem(STORAGE_KEYS.USERNAME)
    router.push('/login')
  }
}
</script>

<style scoped>
.immersive-layout {
  min-height: 100vh;
  background: var(--apm-bg);
  display: flex;
  flex-direction: column;
}

/* ========== Top Bar ========== */
.top-bar {
  position: sticky;
  top: 0;
  z-index: 100;
  background: rgba(255, 255, 255, 0.8);
  backdrop-filter: blur(16px) saturate(180%);
  -webkit-backdrop-filter: blur(16px) saturate(180%);
  border-bottom: 1px solid rgba(0, 0, 0, 0.06);
  height: 48px;
}

.top-bar-inner {
  max-width: 1200px;
  margin: 0 auto;
  height: 100%;
  display: flex;
  align-items: center;
  padding: 0 24px;
  gap: 32px;
}

/* Logo */
.logo-link {
  display: flex;
  align-items: center;
  gap: 10px;
  text-decoration: none;
  flex-shrink: 0;
}

.logo-text {
  font-size: 15px;
  font-weight: 700;
  color: var(--apm-text-primary);
  letter-spacing: -0.02em;
}

/* Main Nav */
.main-nav {
  display: flex;
  align-items: center;
  gap: 4px;
  flex: 1;
}

.nav-item {
  padding: 6px 14px;
  font-size: 13px;
  font-weight: 500;
  color: var(--apm-text-secondary);
  text-decoration: none;
  border-radius: 6px;
  transition: var(--apm-transition-fast);
  position: relative;
}

.nav-item:hover {
  color: var(--apm-text-primary);
  background: rgba(0, 0, 0, 0.03);
}

.nav-item.active {
  color: var(--apm-text-primary);
  font-weight: 600;
}

.nav-item.active::after {
  content: '';
  position: absolute;
  bottom: -12px;
  left: 50%;
  transform: translateX(-50%);
  width: 16px;
  height: 2px;
  background: var(--apm-primary);
  border-radius: 1px;
}

/* Right Side */
.top-bar-right {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
}

.settings-btn {
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 8px;
  cursor: pointer;
  color: var(--apm-text-muted);
  transition: var(--apm-transition-fast);
}

.settings-btn:hover,
.settings-btn.active {
  color: var(--apm-text-primary);
  background: rgba(0, 0, 0, 0.04);
}

.divider {
  width: 1px;
  height: 20px;
  background: var(--apm-border);
  margin: 0 4px;
}

.user-btn {
  display: flex;
  align-items: center;
  cursor: pointer;
  padding: 2px;
  border-radius: 8px;
  transition: var(--apm-transition-fast);
}

.user-btn:hover {
  background: rgba(0, 0, 0, 0.04);
}

.avatar {
  width: 28px;
  height: 28px;
  border-radius: 8px;
  background: var(--apm-primary-gradient);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 700;
}

/* ========== Page Content ========== */
.page-content {
  flex: 1;
  max-width: 1200px;
  width: 100%;
  margin: 0 auto;
  padding: 24px 24px 48px;
}

/* ========== Page Transition ========== */
.page-fade-enter-active,
.page-fade-leave-active {
  transition: opacity 0.2s ease, transform 0.2s ease;
}
.page-fade-enter-from {
  opacity: 0;
  transform: translateY(6px);
}
.page-fade-leave-to {
  opacity: 0;
  transform: translateY(-4px);
}
</style>
