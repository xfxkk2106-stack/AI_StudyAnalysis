import { createRouter, createWebHistory } from 'vue-router'
import type { RouteRecordRaw } from 'vue-router'

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/auth/LoginView.vue'),
    meta: { requiresAuth: false },
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/auth/RegisterView.vue'),
    meta: { requiresAuth: false },
  },
  {
    path: '/',
    component: () => import('@/views/MainLayout.vue'),
    meta: { requiresAuth: true },
    children: [
      {
        path: '',
        redirect: '/home',
      },
      {
        path: 'home',
        name: 'Home',
        component: () => import('@/views/HomeView.vue'),
      },
      {
        path: 'analysis/upload',
        name: 'AnalysisUpload',
        component: () => import('@/views/analysis/UploadView.vue'),
      },
      {
        path: 'analysis/result/:taskId',
        name: 'AnalysisResult',
        component: () => import('@/views/analysis/ResultView.vue'),
      },
      {
        path: 'analysis/history',
        name: 'AnalysisHistory',
        component: () => import('@/views/analysis/HistoryView.vue'),
      },
      {
        path: 'profile',
        name: 'Profile',
        component: () => import('@/views/profile/ProfileView.vue'),
      },
    ],
  },
  {
    path: '/admin',
    component: () => import('@/views/admin/AdminLayout.vue'),
    meta: { requiresAuth: true, requiresAdmin: true },
    children: [
      {
        path: '',
        name: 'AdminDashboard',
        component: () => import('@/views/admin/DashboardView.vue'),
      },
      {
        path: 'ai-config',
        name: 'AiConfig',
        component: () => import('@/views/admin/AiConfigView.vue'),
      },
      {
        path: 'skill',
        name: 'PromptManagement',
        component: () => import('@/views/admin/SkillView.vue'),
      },
      {
        path: 'minio-config',
        name: 'MinioConfig',
        component: () => import('@/views/admin/MinioConfigView.vue'),
      },
      {
        path: 'system-config',
        name: 'SystemConfig',
        component: () => import('@/views/admin/SystemConfigView.vue'),
      },
      {
        path: 'case',
        name: 'CaseManagement',
        component: () => import('@/views/admin/CaseManageView.vue'),
      },
      {
        path: 'user',
        name: 'UserManagement',
        component: () => import('@/views/admin/UserView.vue'),
      },
    ],
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

// 路由守卫
router.beforeEach((to, _from, next) => {
  const token = localStorage.getItem('accessToken')
  const requiresAuth = to.meta.requiresAuth !== false

  if (requiresAuth && !token) {
    next('/login')
  } else if (to.path === '/login' && token) {
    next('/')
  } else {
    next()
  }
})

export default router
