import request from '@/utils/request'
import type { ApiResponse, AiConfig, AiConfigForm, Skill, SkillForm, MinioConfig, MinioConfigForm, PageResult, UserInfo, OverviewStats, TrendItem, SubjectDistribution, CommonIssue, QuestionCase, CaseForm } from '@/types'

// ==================== AI配置管理 ====================
export function getAiConfigList(params?: { category?: string; keyword?: string }) {
  return request.get<ApiResponse<AiConfig[]>>('/admin/ai-config', { params })
}

export function createAiConfig(data: AiConfigForm) {
  return request.post<ApiResponse<void>>('/admin/ai-config', data)
}

export function updateAiConfig(id: number, data: AiConfigForm) {
  return request.put<ApiResponse<void>>(`/admin/ai-config/${id}`, data)
}

export function deleteAiConfig(id: number) {
  return request.delete<ApiResponse<void>>(`/admin/ai-config/${id}`)
}

export function testAiConfig(id: number) {
  return request.post<ApiResponse<{ latency: number; modelInfo: string; provider: string; supportsVision: boolean; supportsStreaming: boolean }>>(`/admin/ai-config/${id}/test`)
}

export function updateCategoryStrategy(category: string, strategy: string) {
  return request.put<ApiResponse<void>>(`/admin/ai-config/strategy/${category}`, null, { params: { strategy } })
}

// ==================== Prompt管理 ====================
export function getSkillList() {
  return request.get<ApiResponse<Skill[]>>('/admin/skill')
}

export function getSkillDetail(id: number) {
  return request.get<ApiResponse<Skill>>(`/admin/skill/${id}`)
}

export function createSkill(data: SkillForm) {
  return request.post<ApiResponse<void>>('/admin/skill', data)
}

export function updateSkill(id: number, data: SkillForm) {
  return request.put<ApiResponse<void>>(`/admin/skill/${id}`, data)
}

export function deleteSkill(id: number) {
  return request.delete<ApiResponse<void>>(`/admin/skill/${id}`)
}

// ==================== Minio配置管理 ====================
export function getMinioConfig() {
  return request.get<ApiResponse<MinioConfig>>('/admin/minio-config')
}

export function updateMinioConfig(data: MinioConfigForm) {
  return request.put<ApiResponse<void>>('/admin/minio-config', data)
}

export function testMinioConfig(data: MinioConfigForm) {
  return request.post<ApiResponse<{ bucketExists: boolean; bucketCreated: boolean }>>('/admin/minio-config/test', data)
}

// ==================== 系统配置 ====================
export function getSystemConfig() {
  return request.get<ApiResponse<{ id: number; configKey: string; configValue: string; description: string }[]>>('/admin/system-config')
}

export function updateSystemConfig(configs: Record<string, string>) {
  return request.put<ApiResponse<void>>('/admin/system-config', configs)
}

// ==================== 用户管理 ====================
export function getUserList(params: { pageNum?: number; pageSize?: number; keyword?: string; role?: string; status?: number }) {
  return request.get<ApiResponse<PageResult<UserInfo>>>('/admin/user/list', { params })
}

export function updateUserStatus(userId: number, status: number) {
  return request.put<ApiResponse<void>>(`/admin/user/${userId}/status`, { status })
}

export function resetUserPassword(userId: number) {
  return request.post<ApiResponse<{ newPassword: string }>>(`/admin/user/${userId}/reset-password`)
}

export function deleteUser(userId: number) {
  return request.delete<ApiResponse<void>>(`/admin/user/${userId}`)
}

// ==================== 统计数据 ====================
export function getOverviewStats() {
  return request.get<ApiResponse<OverviewStats>>('/statistics/overview')
}

export function getAnalysisTrend(params: { startDate?: string; endDate?: string; granularity?: string }) {
  return request.get<ApiResponse<TrendItem[]>>('/statistics/trend', { params })
}

export function getSubjectDistribution() {
  return request.get<ApiResponse<SubjectDistribution[]>>('/statistics/subject-distribution')
}

export function getCommonIssues() {
  return request.get<ApiResponse<CommonIssue[]>>('/statistics/common-issues')
}

// ==================== 教学案例管理 ====================
export function getCaseList(params?: { pageNum?: number; pageSize?: number; keyword?: string; subject?: string; difficulty?: string; questionType?: string }) {
  return request.get<ApiResponse<PageResult<QuestionCase>>>('/admin/case', { params })
}

export function getCaseDetail(id: string) {
  return request.get<ApiResponse<QuestionCase>>(`/admin/case/${id}`)
}

export function createCase(data: CaseForm) {
  return request.post<ApiResponse<{ id: string }>>('/admin/case', data)
}

export function updateCase(id: string, data: CaseForm) {
  return request.put<ApiResponse<void>>(`/admin/case/${id}`, data)
}

export function deleteCase(id: string) {
  return request.delete<ApiResponse<void>>(`/admin/case/${id}`)
}

export function batchDeleteCases(ids: string[]) {
  return request.post<ApiResponse<void>>('/admin/case/batch-delete', ids)
}

export function importCases(file: File) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post<ApiResponse<{ successCount: number; failCount: number; errors: string[] }>>('/admin/case/import', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
}

export function exportCases(params?: { subject?: string; difficulty?: string; questionType?: string }) {
  return request.post('/admin/case/export', null, {
    params,
    responseType: 'blob',
  })
}
