<template>
  <div class="result-container" v-loading="loading">
    <div class="page-header" v-if="result">
      <div class="header-left">
        <h2>{{ result.title }}</h2>
        <div class="meta">
          <span class="meta-tag">{{ result.subject }}</span>
          <span class="meta-tag">{{ result.grade }}</span>
          <span class="meta-tag accent">{{ getAnalysisTypeText(result.analysisType) }}</span>
        </div>
      </div>
      <div class="header-right">
        <el-dropdown @command="handleExport">
          <el-button type="primary" size="small">
            导出 <el-icon class="el-icon--right"><ArrowDown /></el-icon>
          </el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="pdf">导出PDF</el-dropdown-item>
              <el-dropdown-item command="excel">导出Excel</el-dropdown-item>
              <el-dropdown-item command="word">导出Word</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </div>

    <template v-if="result">
      <!-- 纯文本结果 -->
      <div v-if="result.result && result.result.content" class="content-card glass-card">
        <h3 class="card-title">分析结果</h3>
        <div class="markdown-content" v-html="renderMarkdown(result.result.content)"></div>
      </div>

      <template v-if="result.summary">
        <!-- 总评 -->
        <div class="summary-card glass-card">
          <div class="card-title-row">
            <h3 class="card-title">分析总评</h3>
            <span class="level-badge" :class="getLevelClass(result.summary.level)">{{ result.summary.level }}</span>
          </div>
          <div class="summary-content">
            <div class="score-section">
              <div class="score-circle">
                <span class="score">{{ result.summary.actualScore }}</span>
                <span class="total">/{{ result.summary.totalScore }}</span>
              </div>
              <div class="score-rate">{{ result.summary.scoreRate }}</div>
            </div>
            <div class="comment-section">
              <p>{{ result.summary.overallComment }}</p>
            </div>
          </div>
        </div>

        <!-- 问题分析 -->
        <div class="issues-card glass-card">
          <h3 class="card-title">问题分析</h3>
          <div class="issues-list">
            <div v-for="issue in result.issueAnalysis" :key="issue.type" class="issue-item">
              <div class="issue-header">
                <span class="issue-type">{{ issue.typeName }}</span>
                <span class="severity-badge" :class="issue.severity.toLowerCase()">{{ getSeverityText(issue.severity) }}</span>
              </div>
              <p class="issue-desc">{{ issue.description }}</p>
              <div class="issue-questions">
                <span class="label">涉及题目：</span>
                <span v-for="q in issue.affectedQuestions" :key="q" class="q-tag">{{ q }}</span>
              </div>
              <p class="issue-suggestion">{{ issue.suggestion }}</p>
            </div>
          </div>
        </div>

        <!-- 手写识别结果 -->
        <div v-if="result.handwritingRecognition" class="handwriting-card glass-card">
          <h3 class="card-title">手写识别结果</h3>
          <div class="quality-score">
            <span>书写质量</span>
            <el-progress :percentage="result.handwritingRecognition.legibilityScore" :color="getQualityColor(result.handwritingRecognition.legibilityScore)" />
          </div>
          <div class="recognized-list">
            <div v-for="item in result.handwritingRecognition.recognizedContent" :key="item.questionNo" class="recognized-item">
              <h4>第{{ item.questionNo }}题</h4>
              <p>识别：{{ item.recognizedText }}</p>
              <p>置信度：{{ (item.confidence * 100).toFixed(1) }}%</p>
            </div>
          </div>
        </div>

        <!-- 题目详情 -->
        <div class="questions-card glass-card">
          <h3 class="card-title">题目详情</h3>
          <el-table :data="result.questionDetails" stripe>
            <el-table-column prop="questionNo" label="题号" width="70" />
            <el-table-column prop="content" label="题目" show-overflow-tooltip />
            <el-table-column prop="studentAnswer" label="答案" width="100" />
            <el-table-column prop="correctAnswer" label="正确" width="100" />
            <el-table-column label="得分" width="90">
              <template #default="{ row }">
                <span :style="{ color: row.isCorrect ? 'var(--success-color)' : 'var(--danger-color)' }">
                  {{ row.score }}/{{ row.fullScore }}
                </span>
              </template>
            </el-table-column>
            <el-table-column prop="analysis" label="分析" show-overflow-tooltip />
          </el-table>
        </div>

        <!-- 知识点分析 -->
        <div class="knowledge-card glass-card">
          <h3 class="card-title">知识点掌握情况</h3>
          <div class="knowledge-list">
            <div v-for="kp in result.knowledgePointAnalysis" :key="kp.knowledgePoint" class="knowledge-item">
              <div class="kp-header">
                <span class="kp-name">{{ kp.knowledgePoint }}</span>
                <span class="mastery-badge" :class="getMasteryClass(kp.masteryLevel)">{{ kp.masteryLevelText }}</span>
              </div>
              <el-progress :percentage="kp.masteryLevel * 100" :color="getMasteryColor(kp.masteryLevel)" :show-text="false" :stroke-width="6" />
              <p class="kp-suggestion">{{ kp.suggestion }}</p>
            </div>
          </div>
        </div>

        <!-- 提升计划 -->
        <div class="improvement-card glass-card">
          <h3 class="card-title">提升计划</h3>
          <div class="improvement-content">
            <div class="plan-section">
              <h4>短期计划</h4>
              <ul><li v-for="(item, i) in result.improvementPlan.shortTerm" :key="i">{{ item }}</li></ul>
            </div>
            <div class="plan-section">
              <h4>长期计划</h4>
              <ul><li v-for="(item, i) in result.improvementPlan.longTerm" :key="i">{{ item }}</li></ul>
            </div>
            <div class="plan-section">
              <h4>推荐资源</h4>
              <ul><li v-for="(item, i) in result.improvementPlan.recommendedResources" :key="i">{{ item }}</li></ul>
            </div>
          </div>
        </div>

        <!-- AI信息 -->
        <div class="ai-info" v-if="result.aiModel">
          <span>模型：{{ result.aiModel }}</span>
          <span v-if="result.tokenUsage">Token：{{ result.tokenUsage.totalTokens }}</span>
        </div>
      </template>
    </template>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { getAnalysisResult, exportPdf, exportExcel, exportWord } from '@/api/analysis'
import { ElMessage } from 'element-plus'
import type { AnalysisResult } from '@/types'

const route = useRoute()
const loading = ref(true)
const result = ref<AnalysisResult | null>(null)

const renderMarkdown = (text: string) => {
  if (!text) return ''
  return text
    .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
    .replace(/^### (.*$)/gm, '<h3>$1</h3>')
    .replace(/^## (.*$)/gm, '<h2>$1</h2>')
    .replace(/^# (.*$)/gm, '<h1>$1</h1>')
    .replace(/\*\*(.*?)\*\*/g, '<strong>$1</strong>')
    .replace(/\*(.*?)\*/g, '<em>$1</em>')
    .replace(/`(.*?)`/g, '<code>$1</code>')
    .replace(/^\s*[-*] (.*$)/gm, '<li>$1</li>')
    .replace(/(<li>.*<\/li>)/s, '<ul>$1</ul>')
    .replace(/\n\n/g, '</p><p>').replace(/\n/g, '<br>')
}

const getAnalysisTypeText = (type: string) => {
  const map: Record<string, string> = { EXAM: '整张试卷', SINGLE: '单题分析', HANDWRITING: '手写识别' }
  return map[type] || type
}

const getLevelClass = (level: string) => {
  const map: Record<string, string> = { '优秀': 'excellent', '良好': 'good', '一般': 'fair', '较差': 'poor' }
  return map[level] || ''
}

const getSeverityText = (severity: string) => {
  const map: Record<string, string> = { HIGH: '严重', MEDIUM: '中等', LOW: '轻微' }
  return map[severity] || severity
}

const getMasteryClass = (level: number) => {
  if (level >= 0.8) return 'high'
  if (level >= 0.6) return 'medium'
  return 'low'
}

const getMasteryColor = (level: number) => {
  if (level >= 0.8) return '#34d399'
  if (level >= 0.6) return '#fbbf24'
  return '#f87171'
}

const getQualityColor = (score: number) => {
  if (score >= 80) return '#34d399'
  if (score >= 60) return '#fbbf24'
  return '#f87171'
}

const handleExport = async (type: string) => {
  const taskId = route.params.taskId as string
  try {
    let response
    if (type === 'pdf') response = await exportPdf(taskId)
    else if (type === 'excel') response = await exportExcel(taskId)
    else response = await exportWord(taskId)

    const blob = new Blob([response.data])
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `分析报告_${taskId}.${type === 'pdf' ? 'pdf' : type === 'excel' ? 'xlsx' : 'docx'}`
    link.click()
    window.URL.revokeObjectURL(url)
    ElMessage.success('导出成功')
  } catch { ElMessage.error('导出失败') }
}

onMounted(async () => {
  const taskId = route.params.taskId as string
  try {
    const { data } = await getAnalysisResult(taskId)
    result.value = data
  } catch { ElMessage.error('获取分析结果失败') }
  finally { loading.value = false }
})
</script>

<style scoped lang="scss">
.result-container {
  max-width: 900px;
  margin: 0 auto;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 24px;

  .header-left h2 {
    font-size: 24px;
    font-weight: 700;
    color: var(--text-primary);
    margin-bottom: 10px;
  }

  .meta {
    display: flex;
    gap: 8px;
    flex-wrap: wrap;
  }
}

.meta-tag {
  font-size: 12px;
  padding: 4px 12px;
  border-radius: 20px;
  background: rgba(59, 130, 246, 0.06);
  color: var(--text-secondary);
  border: 1px solid rgba(59, 130, 246, 0.1);

  &.accent {
    background: rgba(59, 130, 246, 0.1);
    color: var(--accent-primary);
    border-color: rgba(59, 130, 246, 0.15);
  }
}

.card-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--text-primary);
  margin-bottom: 16px;
}

.card-title-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

// ===== 总评 =====
.summary-card {
  padding: 28px;
  margin-bottom: 16px;
}

.level-badge {
  font-size: 12px;
  padding: 4px 14px;
  border-radius: 20px;
  font-weight: 500;

  &.excellent { background: rgba(52, 211, 153, 0.15); color: var(--success-color); }
  &.good { background: rgba(99, 102, 241, 0.15); color: var(--accent-primary); }
  &.fair { background: rgba(251, 191, 36, 0.15); color: var(--warning-color); }
  &.poor { background: rgba(248, 113, 113, 0.15); color: var(--danger-color); }
}

.summary-content {
  display: flex;
  gap: 32px;
}

.score-section {
  text-align: center;
  flex-shrink: 0;

  .score-circle .score {
    font-size: 48px;
    font-weight: 800;
    background: var(--accent-gradient);
    -webkit-background-clip: text;
    -webkit-text-fill-color: transparent;
    background-clip: text;
  }

  .score-circle .total {
    font-size: 20px;
    color: var(--text-muted);
  }

  .score-rate {
    font-size: 14px;
    color: var(--text-secondary);
    margin-top: 4px;
  }
}

.comment-section {
  flex: 1;

  p {
    font-size: 14px;
    line-height: 1.8;
    color: var(--text-secondary);
  }
}

// ===== 问题分析 =====
.issues-card {
  padding: 24px;
  margin-bottom: 16px;
}

.issue-item {
  padding: 16px;
  background: rgba(59, 130, 246, 0.03);
  border: 1px solid rgba(59, 130, 246, 0.06);
  border-radius: 12px;
  margin-bottom: 12px;

  &:last-child { margin-bottom: 0; }
}

.issue-header {
  display: flex;
  gap: 8px;
  align-items: center;
  margin-bottom: 10px;
}

.issue-type {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
}

.severity-badge {
  font-size: 11px;
  padding: 2px 10px;
  border-radius: 20px;

  &.high { background: rgba(248, 113, 113, 0.15); color: var(--danger-color); }
  &.medium { background: rgba(251, 191, 36, 0.15); color: var(--warning-color); }
  &.low { background: rgba(148, 163, 184, 0.12); color: var(--text-muted); }
}

.issue-desc { font-size: 13px; color: var(--text-secondary); margin-bottom: 10px; }

.issue-questions {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
  margin-bottom: 10px;
  font-size: 12px;
  color: var(--text-muted);

  .q-tag {
    padding: 2px 8px;
    background: rgba(59, 130, 246, 0.06);
    border-radius: 6px;
    font-size: 11px;
  }
}

.issue-suggestion {
  font-size: 13px;
  color: var(--accent-primary);
}

// ===== 手写识别 =====
.handwriting-card {
  padding: 24px;
  margin-bottom: 16px;
}

.quality-score {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 20px;

  span {
    white-space: nowrap;
    font-size: 13px;
    color: var(--text-secondary);
  }
}

.recognized-item {
  padding: 12px;
  background: rgba(59, 130, 246, 0.03);
  border: 1px solid rgba(59, 130, 246, 0.06);
  border-radius: 10px;
  margin-bottom: 10px;

  h4 { font-size: 13px; color: var(--text-primary); margin-bottom: 4px; }
  p { font-size: 12px; color: var(--text-secondary); }
}

// ===== 题目详情 =====
.questions-card {
  padding: 24px;
  margin-bottom: 16px;
}

// ===== 知识点 =====
.knowledge-card {
  padding: 24px;
  margin-bottom: 16px;
}

.knowledge-item {
  padding: 14px;
  background: rgba(59, 130, 246, 0.03);
  border: 1px solid rgba(59, 130, 246, 0.06);
  border-radius: 12px;
  margin-bottom: 12px;

  &:last-child { margin-bottom: 0; }
}

.kp-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.kp-name {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
}

.mastery-badge {
  font-size: 11px;
  padding: 2px 10px;
  border-radius: 20px;

  &.high { background: rgba(52, 211, 153, 0.15); color: var(--success-color); }
  &.medium { background: rgba(251, 191, 36, 0.15); color: var(--warning-color); }
  &.low { background: rgba(248, 113, 113, 0.15); color: var(--danger-color); }
}

.kp-suggestion {
  margin-top: 8px;
  font-size: 12px;
  color: var(--text-muted);
}

// ===== 提升计划 =====
.improvement-card {
  padding: 24px;
  margin-bottom: 16px;
}

.plan-section {
  margin-bottom: 20px;

  &:last-child { margin-bottom: 0; }

  h4 {
    font-size: 14px;
    font-weight: 600;
    color: var(--text-primary);
    margin-bottom: 10px;
  }

  ul {
    padding-left: 16px;

    li {
      font-size: 13px;
      color: var(--text-secondary);
      line-height: 2;
    }
  }
}

// ===== AI信息 =====
.ai-info {
  text-align: center;
  font-size: 11px;
  color: var(--text-muted);
  padding: 12px;

  span { margin: 0 10px; }
}

// ===== Markdown内容 =====
.content-card {
  padding: 24px;
  margin-bottom: 16px;
}

.markdown-content {
  font-size: 14px;
  line-height: 1.8;
  color: var(--text-secondary);

  :deep(h1), :deep(h2), :deep(h3) {
    margin: 16px 0 8px;
    color: var(--text-primary);
  }
  :deep(h1) { font-size: 20px; }
  :deep(h2) { font-size: 18px; }
  :deep(h3) { font-size: 16px; }
  :deep(strong) { color: var(--accent-primary); }
  :deep(ul), :deep(ol) { padding-left: 20px; margin: 8px 0; }
  :deep(li) { line-height: 2; }
  :deep(code) {
    background: rgba(255, 255, 255, 0.06);
    padding: 2px 6px;
    border-radius: 4px;
    font-size: 13px;
  }
}

// ===== 响应式 =====
@media (max-width: 768px) {
  .page-header {
    flex-direction: column;
    gap: 12px;
  }

  .summary-content {
    flex-direction: column;
  }

  .score-section .score-circle .score {
    font-size: 36px;
  }
}
</style>
