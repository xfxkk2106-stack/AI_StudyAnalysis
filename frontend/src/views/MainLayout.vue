<template>
  <div class="main-layout">
    <!-- 桌面端侧边栏 -->
    <aside class="sidebar" :class="{ collapsed: sidebarCollapsed }">
      <div class="sidebar-logo">
        <div class="logo-icon">AI</div>
        <span class="logo-text" v-show="!sidebarCollapsed">学情分析</span>
      </div>

      <nav class="sidebar-nav">
        <router-link
          v-for="item in menuItems"
          :key="item.path"
          :to="item.path"
          class="nav-item"
          :class="{ active: isActive(item.path) }"
        >
          <el-icon :size="20"><component :is="item.icon" /></el-icon>
          <span class="nav-label" v-show="!sidebarCollapsed">{{ item.label }}</span>
        </router-link>
      </nav>

      <div class="sidebar-footer">
        <div class="user-card" @click="showUserMenu = !showUserMenu">
          <div class="user-avatar">{{ userInitial }}</div>
          <div class="user-info" v-show="!sidebarCollapsed">
            <div class="user-name">{{ userStore.userInfo?.realName || userStore.userInfo?.username }}</div>
            <div class="user-role">{{ userStore.userInfo?.role === 'ADMIN' ? '管理员' : '用户' }}</div>
          </div>
        </div>
        <div class="user-menu" v-if="showUserMenu">
          <div class="menu-item" @click="$router.push('/profile'); showUserMenu = false">
            <el-icon><User /></el-icon>个人中心
          </div>
          <div class="menu-item danger" @click="handleLogout">
            <el-icon><SwitchButton /></el-icon>退出登录
          </div>
        </div>
      </div>
    </aside>

    <!-- 主内容区 -->
    <main class="main-content">
      <router-view />
    </main>

    <!-- 移动端底部导航 -->
    <nav class="mobile-nav">
      <router-link
        v-for="item in mobileMenuItems"
        :key="item.path"
        :to="item.path"
        class="mobile-nav-item"
        :class="{ active: isActive(item.path) }"
      >
        <el-icon :size="22"><component :is="item.icon" /></el-icon>
        <span>{{ item.label }}</span>
      </router-link>
    </nav>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRoute } from 'vue-router'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const userStore = useUserStore()

const sidebarCollapsed = ref(false)
const showUserMenu = ref(false)
const isMobile = ref(window.innerWidth < 768)

const menuItems = computed(() => {
  const items = [
    { path: '/home', label: '首页', icon: 'HomeFilled' },
    { path: '/analysis/upload', label: '上传分析', icon: 'Upload' },
    { path: '/analysis/history', label: '历史记录', icon: 'Document' },
    { path: '/profile', label: '个人中心', icon: 'User' },
  ]
  if (userStore.userInfo?.role === 'ADMIN') {
    items.push({ path: '/admin', label: '管理后台', icon: 'Setting' })
  }
  return items
})

const mobileMenuItems = computed(() => {
  const items = [
    { path: '/home', label: '首页', icon: 'HomeFilled' },
    { path: '/analysis/upload', label: '上传', icon: 'Upload' },
    { path: '/analysis/history', label: '历史', icon: 'Document' },
    { path: '/profile', label: '我的', icon: 'User' },
  ]
  if (userStore.userInfo?.role === 'ADMIN') {
    items.push({ path: '/admin', label: '管理', icon: 'Setting' })
  }
  return items
})

const userInitial = computed(() => {
  const name = userStore.userInfo?.realName || userStore.userInfo?.username || '?'
  return name.charAt(0).toUpperCase()
})

const isActive = (path: string) => {
  if (path === '/home') return route.path === '/home' || route.path === '/'
  return route.path.startsWith(path)
}

const handleLogout = async () => {
  showUserMenu.value = false
  await userStore.logout()
}

const handleResize = () => {
  isMobile.value = window.innerWidth < 768
}

const handleClickOutside = (e: MouseEvent) => {
  const target = e.target as HTMLElement
  if (!target.closest('.sidebar-footer')) {
    showUserMenu.value = false
  }
}

onMounted(async () => {
  if (userStore.isLoggedIn) {
    await userStore.fetchUserInfo()
  }
  window.addEventListener('resize', handleResize)
  document.addEventListener('click', handleClickOutside)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  document.removeEventListener('click', handleClickOutside)
})
</script>

<style scoped lang="scss">
.main-layout {
  display: flex;
  height: 100vh;
  overflow: hidden;
  background: var(--bg-deep);
}

// ===== 侧边栏 =====
.sidebar {
  width: 240px;
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: rgba(255, 255, 255, 0.6);
  backdrop-filter: blur(30px);
  -webkit-backdrop-filter: blur(30px);
  border-right: 1px solid var(--glass-border);
  position: relative;
  z-index: 50;
  transition: width 0.3s ease;
  flex-shrink: 0;

  &.collapsed {
    width: 72px;
  }
}

.sidebar-logo {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 24px 20px;
  border-bottom: 1px solid rgba(59, 130, 246, 0.08);

  .logo-icon {
    width: 40px;
    height: 40px;
    border-radius: 12px;
    background: var(--accent-gradient);
    display: flex;
    align-items: center;
    justify-content: center;
    font-weight: 800;
    font-size: 16px;
    color: white;
    flex-shrink: 0;
    letter-spacing: -1px;
  }

  .logo-text {
    font-size: 18px;
    font-weight: 700;
    background: var(--accent-gradient);
    -webkit-background-clip: text;
    -webkit-text-fill-color: transparent;
    background-clip: text;
    white-space: nowrap;
  }
}

.sidebar-nav {
  flex: 1;
  padding: 12px 8px;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  border-radius: 12px;
  color: var(--text-secondary);
  text-decoration: none;
  font-size: 14px;
  font-weight: 500;
  transition: all 0.25s ease;
  position: relative;

  &:hover {
    background: rgba(59, 130, 246, 0.06);
    color: var(--text-primary);
  }

  &.active {
    background: rgba(59, 130, 246, 0.1);
    color: var(--accent-primary);

    &::before {
      content: '';
      position: absolute;
      left: 0;
      top: 50%;
      transform: translateY(-50%);
      width: 3px;
      height: 24px;
      background: var(--accent-gradient);
      border-radius: 0 3px 3px 0;
    }
  }
}

// ===== 侧边栏底部用户区 =====
.sidebar-footer {
  padding: 12px 8px 16px;
  position: relative;
  border-top: 1px solid rgba(59, 130, 246, 0.08);
}

.user-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 12px;
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.25s ease;

  &:hover {
    background: rgba(59, 130, 246, 0.06);
  }
}

.user-avatar {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  background: var(--accent-gradient);
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 700;
  font-size: 14px;
  color: white;
  flex-shrink: 0;
}

.user-info {
  overflow: hidden;

  .user-name {
    font-size: 13px;
    font-weight: 600;
    color: var(--text-primary);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .user-role {
    font-size: 11px;
    color: var(--text-muted);
    margin-top: 2px;
  }
}

.user-menu {
  position: absolute;
  bottom: 100%;
  left: 8px;
  right: 8px;
  margin-bottom: 8px;
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(20px);
  border: 1px solid var(--glass-border);
  border-radius: 12px;
  padding: 6px;
  z-index: 100;
  box-shadow: 0 8px 32px rgba(59, 130, 246, 0.12);

  .menu-item {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 10px 14px;
    border-radius: 8px;
    font-size: 13px;
    color: var(--text-secondary);
    cursor: pointer;
    transition: all 0.2s;

    &:hover {
      background: rgba(59, 130, 246, 0.06);
      color: var(--text-primary);
    }

    &.danger {
      color: var(--danger-color);

      &:hover {
        background: rgba(239, 68, 68, 0.06);
      }
    }
  }
}

// ===== 主内容区 =====
.main-content {
  flex: 1;
  overflow-y: auto;
  padding: 32px;
  min-width: 0;
}

// ===== 移动端底部导航 =====
.mobile-nav {
  display: none;
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  height: 64px;
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  border-top: 1px solid var(--glass-border);
  z-index: 200;
  justify-content: space-around;
  align-items: center;
  padding: 0 8px;
  padding-bottom: env(safe-area-inset-bottom, 0);
}

.mobile-nav-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 3px;
  padding: 8px 12px;
  border-radius: 12px;
  color: var(--text-muted);
  text-decoration: none;
  font-size: 10px;
  font-weight: 500;
  transition: all 0.25s ease;
  min-width: 56px;

  &.active {
    color: var(--accent-primary);

    .el-icon {
      transform: scale(1.1);
    }
  }
}

// ===== 响应式 =====
@media (max-width: 768px) {
  .sidebar {
    display: none;
  }

  .main-content {
    padding: 16px;
    padding-bottom: 80px;
    width: 100%;
  }

  .mobile-nav {
    display: flex;
  }
}
</style>
