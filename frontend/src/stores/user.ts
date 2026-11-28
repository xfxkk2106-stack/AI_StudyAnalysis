import { defineStore } from 'pinia'
import { ref } from 'vue'
import { login as loginApi, logout as logoutApi, refreshToken as refreshTokenApi } from '@/api/auth'
import { getUserInfo } from '@/api/user'
import type { LoginForm, LoginResult, UserInfo } from '@/types'
import router from '@/router'

export const useUserStore = defineStore('user', () => {
  const token = ref<string>(localStorage.getItem('accessToken') || '')
  const refreshTokenValue = ref<string>(localStorage.getItem('refreshToken') || '')
  const userInfo = ref<UserInfo | null>(null)
  const isLoggedIn = ref(!!token.value)

  // 登录
  async function login(form: LoginForm): Promise<LoginResult> {
    const { data } = await loginApi(form)
    token.value = data.accessToken
    refreshTokenValue.value = data.refreshToken
    localStorage.setItem('accessToken', data.accessToken)
    localStorage.setItem('refreshToken', data.refreshToken)
    isLoggedIn.value = true
    userInfo.value = {
      userId: data.userId,
      username: data.username,
      realName: data.realName,
      phone: '',
      email: '',
      role: data.role,
      createTime: '',
    }
    return data
  }

  // 获取用户信息
  async function fetchUserInfo() {
    const { data } = await getUserInfo()
    userInfo.value = data
  }

  // 退出登录
  async function logout() {
    try {
      await logoutApi()
    } catch {
      // ignore error
    }
    token.value = ''
    refreshTokenValue.value = ''
    userInfo.value = null
    isLoggedIn.value = false
    localStorage.removeItem('accessToken')
    localStorage.removeItem('refreshToken')
    router.push('/login')
  }

  // 刷新Token
  async function refresh() {
    const { data } = await refreshTokenApi(refreshTokenValue.value)
    token.value = data.accessToken
    refreshTokenValue.value = data.refreshToken
    localStorage.setItem('accessToken', data.accessToken)
    localStorage.setItem('refreshToken', data.refreshToken)
  }

  return {
    token,
    refreshTokenValue,
    userInfo,
    isLoggedIn,
    login,
    fetchUserInfo,
    logout,
    refresh,
  }
})
