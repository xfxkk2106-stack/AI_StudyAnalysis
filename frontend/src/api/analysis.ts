import request from '@/utils/request'
import type { ApiResponse, AnalysisTask, AnalysisResult, AnalysisStatus, PageResult } from '@/types'

// 上传文件并自动分析
export function uploadAndAnalyze(formData: FormData) {
  return request.post<ApiResponse<{ taskId: string; status: string; fileUrls: string[]; createTime: string }>>('/analysis/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
    timeout: 30000,
  })
}

// 查询分析状态
export function getAnalysisStatus(taskId: string) {
  return request.get<ApiResponse<AnalysisStatus>>(`/analysis/status/${taskId}`)
}

// 获取分析结果
export function getAnalysisResult(taskId: string) {
  return request.get<ApiResponse<AnalysisResult>>(`/analysis/result/${taskId}`)
}

// 获取分析历史列表
export function getAnalysisList(params: {
  page?: number
  size?: number
  subject?: string
  grade?: string
  status?: string
  analysisType?: string
  startDate?: string
  endDate?: string
  keyword?: string
}) {
  return request.get<ApiResponse<PageResult<AnalysisTask>>>('/analysis/list', { params })
}

// 删除分析记录
export function deleteAnalysis(taskId: string) {
  return request.delete<ApiResponse<void>>(`/analysis/${taskId}`)
}

// 重新分析
export function retryAnalysis(taskId: string) {
  return request.post<ApiResponse<{ taskId: string; status: string }>>(`/analysis/${taskId}/retry`)
}

// 导出PDF
export function exportPdf(taskId: string, params?: { includeImages?: boolean; includeDetails?: boolean }) {
  return request.get(`/export/pdf/${taskId}`, {
    params,
    responseType: 'blob',
  })
}

// 导出Excel
export function exportExcel(taskId: string) {
  return request.get(`/export/excel/${taskId}`, {
    responseType: 'blob',
  })
}

// 导出Word
export function exportWord(taskId: string) {
  return request.get(`/export/word/${taskId}`, {
    responseType: 'blob',
  })
}
