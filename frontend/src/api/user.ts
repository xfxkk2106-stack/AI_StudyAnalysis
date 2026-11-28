import request from '@/utils/request'
import type { ApiResponse, UserInfo } from '@/types'

// 获取用户信息
export function getUserInfo() {
  return request.get<ApiResponse<UserInfo>>('/user/info')
}

// 修改个人信息
export function updateUserInfo(data: { realName: string; phone?: string; email?: string }) {
  return request.put<ApiResponse<void>>('/user/info', data)
}

// 修改密码
export function updatePassword(data: { oldPassword: string; newPassword: string; confirmNewPassword: string }) {
  return request.put<ApiResponse<void>>('/user/password', data)
}
