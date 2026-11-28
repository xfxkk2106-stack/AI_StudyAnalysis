// API响应格式
export interface ApiResponse<T = any> {
  code: number
  message: string
  data: T
}

// 分页响应（MyBatis-Plus Page对象）
export interface PageResult<T> {
  total: number
  records: T[]
  page: number
  size: number
  pages: number
}

// 用户相关
export interface LoginForm {
  username: string
  password: string
  captchaId: string
  captchaCode: string
}

export interface RegisterForm {
  username: string
  password: string
  confirmPassword: string
  realName: string
  phone?: string
  email?: string
  captchaId: string
  captchaCode: string
}

export interface LoginResult {
  accessToken: string
  refreshToken: string
  expiresIn: number
  userId: number
  username: string
  realName: string
  role: 'USER' | 'ADMIN'
}

export interface UserInfo {
  userId: number
  username: string
  realName: string
  phone: string
  email: string
  role: 'USER' | 'ADMIN'
  createTime: string
}

export interface CaptchaData {
  captchaId: string
  captchaImage: string
}

// AI配置相关
export interface AiConfig {
  id: number
  name: string
  provider: 'OPENAI' | 'BAIDU' | 'ZHIPU' | 'CUSTOM'
  apiKey: string
  apiUrl: string
  model: string
  maxTokens: number
  temperature: number
  timeout: number
  supportsVision: boolean
  supportsStreaming: boolean
  status: number
  isDefault: boolean
  configCategory: string
  selectionStrategy: string
  createTime: string
}

export interface AiConfigForm {
  name: string
  provider: string
  apiKey: string
  apiUrl: string
  model: string
  maxTokens: number
  temperature: number
  timeout: number
  supportsVision: number
  supportsStreaming: number
  status: number
  isDefault: boolean
  configCategory: string
  selectionStrategy: string
}

// Prompt相关
export interface Skill {
  id: number
  name: string
  description: string
  content: string
  category: 'VISION' | 'INITIAL_ANALYSIS' | 'FINAL_ANALYSIS'
  status: number
  isDefault: boolean
  createTime: string
  updateTime: string
}

export interface SkillForm {
  name: string
  description: string
  content: string
  category: string
  status: number
  isDefault: boolean
}

// Minio配置相关
export interface MinioConfig {
  id: number
  endpoint: string
  accessKey: string
  secretKey: string
  bucketName: string
  region: string
  status: number
  createTime: string
}

export interface MinioConfigForm {
  endpoint: string
  accessKey: string
  secretKey: string
  bucketName: string
  region: string
}

// 分析任务相关
export interface AnalysisTask {
  taskId: string
  title: string
  subject: string
  grade: string
  analysisType: 'EXAM' | 'SINGLE' | 'HANDWRITING'
  status: 'PENDING' | 'PROCESSING' | 'COMPLETED' | 'FAILED'
  progress: number
  currentStep: string
  score: number
  issueCount: number
  fileCount: number
  createTime: string
}

export interface AnalysisResult {
  taskId: string
  title: string
  subject: string
  grade: string
  analysisType: string
  status: string
  createTime: string
  completeTime: string
  summary: AnalysisSummary
  issueAnalysis: IssueItem[]
  handwritingRecognition?: HandwritingRecognition
  questionDetails: QuestionDetail[]
  knowledgePointAnalysis: KnowledgePointItem[]
  improvementPlan: ImprovementPlan
  aiModel: string
  tokenUsage: TokenUsage
}

export interface AnalysisSummary {
  totalScore: number
  actualScore: number
  scoreRate: string
  level: string
  overallComment: string
}

export interface IssueItem {
  type: string
  typeName: string
  severity: 'HIGH' | 'MEDIUM' | 'LOW'
  description: string
  affectedQuestions: string[]
  suggestion: string
}

export interface HandwritingRecognition {
  overallQuality: string
  legibilityScore: number
  recognizedContent: RecognizedContent[]
}

export interface RecognizedContent {
  questionNo: string
  originalImage: string
  recognizedText: string
  confidence: number
  hasCorrection: boolean
}

export interface QuestionDetail {
  questionNo: string
  content: string
  studentAnswer: string
  correctAnswer: string
  isCorrect: boolean
  score: number
  fullScore: number
  analysis: string
  knowledgePoints: string[]
  issueType: string
}

export interface KnowledgePointItem {
  knowledgePoint: string
  masteryLevel: number
  masteryLevelText: string
  relatedQuestions: string[]
  suggestion: string
}

export interface ImprovementPlan {
  shortTerm: string[]
  longTerm: string[]
  recommendedResources: string[]
}

export interface TokenUsage {
  inputTokens: number
  outputTokens: number
  totalTokens: number
}

// 分析状态查询响应
export interface AnalysisStatus {
  taskId: string
  status: string
  progress: number
  currentStep: string
  errorMessage: string
  createTime: string
  startTime: string
  completeTime: string
}

// WebSocket消息
export interface WsMessage {
  type: 'PROGRESS' | 'COMPLETE' | 'ERROR' | 'PONG'
  taskId: string
  data: {
    progress?: number
    status?: string
    currentStep?: string
    message?: string
    resultUrl?: string
    errorCode?: number
  }
}

// 统计数据
export interface OverviewStats {
  totalUsers: number
  totalAnalyses: number
  todayAnalyses: number
  activeUsers: number
  avgAnalysisTime: number
  tokenUsage: TokenUsage
}

export interface TrendItem {
  date: string
  count: number
  avgScore: number
}

export interface SubjectDistribution {
  subject: string
  count: number
  percentage: number
}

export interface CommonIssue {
  issueType: string
  typeName: string
  count: number
  percentage: number
}

// 教学案例相关
export interface QuestionCase {
  id: string
  document: string
  subject: string
  topics: string[]
  questionType: string
  difficulty: string
  possibleErrors: string[]
  source: string
  createdAt: string
  updatedAt: string
}

export interface CaseForm {
  document: string
  subject: string
  topics: string[]
  questionType: string
  difficulty: string
  possibleErrors: string[]
  source?: string
}
