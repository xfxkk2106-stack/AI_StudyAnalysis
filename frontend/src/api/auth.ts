import request from '@/utils/request'
import type { ApiResponse, LoginForm, RegisterForm, LoginResult, CaptchaData } from '@/types'

// 获取图形验证码
export function getCaptcha() {
  return request.get<ApiResponse<CaptchaData>>('/auth/captcha')
}

// 用户注册
export function register(data: RegisterForm) {
  return request.post<ApiResponse<{ userId: number }>>('/auth/register', data)
}

// 用户登录
export function login(data: LoginForm) {
  return request.post<ApiResponse<LoginResult>>('/auth/login', data)
}

// 刷新Token
export function refreshToken(refreshToken: string) {
  return request.post<ApiResponse<{ accessToken: string; refreshToken: string; expiresIn: number }>>('/auth/refresh', { refreshToken })
}

// 退出登录
export function logout() {
  return request.post<ApiResponse<void>>('/auth/logout')
}
