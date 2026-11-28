<template>
  <div class="admin-layout">
    <!-- 桌面端侧边栏 -->
    <aside class="sidebar">
      <div class="sidebar-logo">
        <router-link to="/home" class="back-link">
          <el-icon><Back /></el-icon>
        </router-link>
        <div class="logo-text">管理后台</div>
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
          <span class="nav-label">{{ item.label }}</span>
        </router-link>
      </nav>

      <div class="sidebar-footer">
        <div class="user-card">
          <div class="user-avatar">{{ userInitial }}</div>
          <div class="user-info">
            <div class="user-name">{{ userStore.userInfo?.realName }}</div>
            <div class="user-role">管理员</div>
          </div>
        </div>
        <div class="footer-actions">
          <router-link to="/home" class="action-btn">
            <el-icon><Back /></el-icon>返回前台
          </router-link>
          <div class="action-btn danger" @click="handleLogout">
            <el-icon><SwitchButton /></el-icon>退出
          </div>
        </div>
      </div>
    </aside>

    <!-- 移动端顶部导航 -->
    <div class="mobile-topbar">
      <router-link to="/home" class="topbar-back">
        <el-icon><Back /></el-icon>
      </router-link>
      <span class="topbar-title">{{ pageTitle }}</span>
      <el-dropdown trigger="click">
        <el-icon class="topbar-menu"><More /></el-icon>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item v-for="item in menuItems" :key="item.path">
              <router-link :to="item.path" class="dropdown-link">{{ item.label }}</router-link>
            </el-dropdown-item>
            <el-dropdown-item divided @click="handleLogout">退出登录</el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>

    <!-- 主内容区 -->
    <main class="main-content">
      <div class="content-header">
        <h2>{{ pageTitle }}</h2>
      </div>
      <router-view />
    </main>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const menuItems = [
  { path: '/admin', label: '数据概览', icon: 'DataBoard' },
  { path: '/admin/ai-config', label: 'AI配置', icon: 'Setting' },
  { path: '/admin/skill', label: 'Prompt管理', icon: 'Document' },
  { path: '/admin/case', label: '案例管理', icon: 'Collection' },
  { path: '/admin/minio-config', label: 'Minio配置', icon: 'FolderOpened' },
  { path: '/admin/system-config', label: '系统配置', icon: 'Tools' },
  { path: '/admin/user', label: '用户管理', icon: 'User' },
]

const userInitial = computed(() => {
  const name = userStore.userInfo?.realName || userStore.userInfo?.username || '?'
  return name.charAt(0).toUpperCase()
})

const pageTitle = computed(() => {
  const current = menuItems.find(item => isActive(item.path))
  return current?.label || '管理后台'
})

const isActive = (path: string) => {
  if (path === '/admin') return route.path === '/admin'
  return route.path.startsWith(path)
}

const handleLogout = async () => {
  await userStore.logout()
}
</script>

<style scoped lang="scss">
.admin-layout {
  display: flex;
  height: 100vh;
  overflow: hidden;
  background: var(--bg-deep);
}

// ===== 侧边栏 =====
.sidebar {
  width: 220px;
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: rgba(255, 255, 255, 0.6);
  backdrop-filter: blur(30px);
  -webkit-backdrop-filter: blur(30px);
  border-right: 1px solid var(--glass-border);
  flex-shrink: 0;
  z-index: 50;
}

.sidebar-logo {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 20px 16px;
  border-bottom: 1px solid rgba(59, 130, 246, 0.08);

  .back-link {
    width: 36px;
    height: 36px;
    border-radius: 10px;
    background: rgba(59, 130, 246, 0.06);
    display: flex;
    align-items: center;
    justify-content: center;
    color: var(--text-secondary);
    text-decoration: none;
    transition: all 0.25s;

    &:hover {
      background: rgba(59, 130, 246, 0.12);
      color: var(--text-primary);
    }
  }

  .logo-text {
    font-size: 16px;
    font-weight: 700;
    background: var(--accent-gradient);
    -webkit-background-clip: text;
    -webkit-text-fill-color: transparent;
    background-clip: text;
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
  padding: 11px 16px;
  border-radius: 12px;
  color: var(--text-secondary);
  text-decoration: none;
  font-size: 13px;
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

.sidebar-footer {
  padding: 12px 8px 16px;
  border-top: 1px solid rgba(59, 130, 246, 0.08);
}

.user-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 12px;
  margin-bottom: 8px;
}

.user-avatar {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: var(--accent-gradient);
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 700;
  font-size: 13px;
  color: white;
  flex-shrink: 0;
}

.user-info {
  .user-name {
    font-size: 13px;
    font-weight: 600;
    color: var(--text-primary);
  }

  .user-role {
    font-size: 11px;
    color: var(--text-muted);
    margin-top: 2px;
  }
}

.footer-actions {
  display: flex;
  gap: 6px;
}

.action-btn {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  padding: 8px;
  border-radius: 10px;
  font-size: 12px;
  color: var(--text-secondary);
  background: rgba(59, 130, 246, 0.04);
  text-decoration: none;
  cursor: pointer;
  transition: all 0.25s;

  &:hover {
    background: rgba(59, 130, 246, 0.08);
    color: var(--text-primary);
  }

  &.danger:hover {
    background: rgba(239, 68, 68, 0.06);
    color: var(--danger-color);
  }
}

// ===== 移动端顶部导航 =====
.mobile-topbar {
  display: none;
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  height: 56px;
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  border-bottom: 1px solid var(--glass-border);
  z-index: 200;
  align-items: center;
  justify-content: space-between;
  padding: 0 16px;
  padding-top: env(safe-area-inset-top, 0);

  .topbar-back {
    color: var(--text-secondary);
    text-decoration: none;
    padding: 8px;
  }

  .topbar-title {
    font-size: 16px;
    font-weight: 600;
    color: var(--text-primary);
  }

  .topbar-menu {
    color: var(--text-secondary);
    cursor: pointer;
    padding: 8px;
  }
}

.dropdown-link {
  color: inherit;
  text-decoration: none;
  display: block;
  width: 100%;
}

// ===== 主内容区 =====
.main-content {
  flex: 1;
  overflow-y: auto;
  padding: 32px;
  min-width: 0;
}

.content-header {
  margin-bottom: 24px;

  h2 {
    font-size: 24px;
    font-weight: 700;
    color: var(--text-primary);
    letter-spacing: -0.3px;
  }
}

// ===== 响应式 =====
@media (max-width: 768px) {
  .sidebar {
    display: none;
  }

  .mobile-topbar {
    display: flex;
  }

  .main-content {
    padding: 16px;
    padding-top: 72px;
    width: 100%;
  }

  .content-header {
    display: none;
  }
}
</style>
