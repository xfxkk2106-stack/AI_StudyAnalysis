import request from '@/utils/request'
import type { ApiResponse } from '@/types'

export interface CaseForm {
  document: string
  subject: string
  topics: string[]
  questionType: string
  difficulty: string
  possibleErrors: string[]
}

export function insertCase(data: CaseForm) {
  return request.post<ApiResponse<{ id: string }>>('/case/insert', data)
}
