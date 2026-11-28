<template>
  <div class="dashboard-container">
    <el-row :gutter="16" class="stat-cards">
      <el-col :xs="12" :sm="6">
        <div class="stat-card glass-card">
          <div class="stat-icon indigo"><el-icon :size="24"><User /></el-icon></div>
          <div class="stat-value">{{ stats.totalUsers }}</div>
          <div class="stat-label">总用户数</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="6">
        <div class="stat-card glass-card">
          <div class="stat-icon cyan"><el-icon :size="24"><Document /></el-icon></div>
          <div class="stat-value">{{ stats.totalAnalyses }}</div>
          <div class="stat-label">总分析次数</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="6">
        <div class="stat-card glass-card">
          <div class="stat-icon amber"><el-icon :size="24"><TrendCharts /></el-icon></div>
          <div class="stat-value">{{ stats.todayAnalyses }}</div>
          <div class="stat-label">今日分析</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="6">
        <div class="stat-card glass-card">
          <div class="stat-icon rose"><el-icon :size="24"><Coin /></el-icon></div>
          <div class="stat-value">{{ formatNumber(stats.tokenUsage?.totalTokens || 0) }}</div>
          <div class="stat-label">Token使用量</div>
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="chart-row">
      <el-col :xs="24" :sm="16">
        <div class="chart-card glass-card">
          <h3 class="card-title">分析趋势</h3>
          <div ref="trendChartRef" class="chart-container"></div>
        </div>
      </el-col>
      <el-col :xs="24" :sm="8">
        <div class="chart-card glass-card">
          <h3 class="card-title">学科分布</h3>
          <div ref="subjectChartRef" class="chart-container"></div>
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="16">
      <el-col :span="24">
        <div class="chart-card glass-card">
          <h3 class="card-title">常见问题分布</h3>
          <div ref="issueChartRef" class="chart-container"></div>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, onUnmounted } from 'vue'
import * as echarts from 'echarts'
import { getOverviewStats, getAnalysisTrend, getSubjectDistribution, getCommonIssues } from '@/api/admin'
import type { OverviewStats, TrendItem, SubjectDistribution, CommonIssue } from '@/types'

const stats = reactive<OverviewStats>({
  totalUsers: 0, totalAnalyses: 0, todayAnalyses: 0, activeUsers: 0, avgAnalysisTime: 0,
  tokenUsage: { inputTokens: 0, outputTokens: 0, totalTokens: 0 },
})

const trendChartRef = ref<HTMLElement>()
const subjectChartRef = ref<HTMLElement>()
const issueChartRef = ref<HTMLElement>()

let trendChart: echarts.ECharts | null = null
let subjectChart: echarts.ECharts | null = null
let issueChart: echarts.ECharts | null = null

const formatNumber = (num: number) => {
  if (num >= 1000000) return (num / 1000000).toFixed(1) + 'M'
  if (num >= 1000) return (num / 1000).toFixed(1) + 'K'
  return num.toString()
}

const chartTheme = {
  textColor: '#64748b',
  axisLine: 'rgba(59,130,246,0.1)',
  splitLine: 'rgba(59,130,246,0.06)',
}

const initTrendChart = (data: TrendItem[]) => {
  if (!trendChartRef.value) return
  trendChart = echarts.init(trendChartRef.value)
  trendChart.setOption({
    tooltip: { trigger: 'axis', backgroundColor: 'rgba(255,255,255,0.95)', borderColor: 'rgba(59,130,246,0.1)', textStyle: { color: '#1e293b' }, extraCssText: 'box-shadow: 0 4px 20px rgba(59,130,246,0.12);' },
    xAxis: { type: 'category', data: data.map(d => d.date), axisLine: { lineStyle: { color: chartTheme.axisLine } }, axisLabel: { color: chartTheme.textColor } },
    yAxis: { type: 'value', axisLine: { show: false }, splitLine: { lineStyle: { color: chartTheme.splitLine } }, axisLabel: { color: chartTheme.textColor } },
    series: [{
      name: '分析次数', type: 'line', smooth: true, data: data.map(d => d.count),
      lineStyle: { color: '#3B82F6', width: 2 },
      areaStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [{ offset: 0, color: 'rgba(59,130,246,0.2)' }, { offset: 1, color: 'rgba(59,130,246,0)' }]) },
      itemStyle: { color: '#3B82F6' },
    }],
    grid: { left: '3%', right: '4%', bottom: '3%', top: '10%', containLabel: true },
  })
}

const initSubjectChart = (data: SubjectDistribution[]) => {
  if (!subjectChartRef.value) return
  subjectChart = echarts.init(subjectChartRef.value)
  subjectChart.setOption({
    tooltip: { trigger: 'item', backgroundColor: 'rgba(255,255,255,0.95)', borderColor: 'rgba(59,130,246,0.1)', textStyle: { color: '#1e293b' }, extraCssText: 'box-shadow: 0 4px 20px rgba(59,130,246,0.12);' },
    series: [{
      type: 'pie', radius: ['45%', '72%'],
      data: data.map(d => ({ name: d.subject, value: d.count })),
      label: { color: chartTheme.textColor, fontSize: 11 },
      itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
    }],
    color: ['#3B82F6', '#06b6d4', '#10b981', '#f59e0b', '#ef4444', '#8b5cf6', '#ec4899', '#38bdf8', '#f97316'],
  })
}

const initIssueChart = (data: CommonIssue[]) => {
  if (!issueChartRef.value) return
  issueChart = echarts.init(issueChartRef.value)
  issueChart.setOption({
    tooltip: { trigger: 'axis', backgroundColor: 'rgba(255,255,255,0.95)', borderColor: 'rgba(59,130,246,0.1)', textStyle: { color: '#1e293b' }, extraCssText: 'box-shadow: 0 4px 20px rgba(59,130,246,0.12);' },
    xAxis: { type: 'category', data: data.map(d => d.typeName), axisLine: { lineStyle: { color: chartTheme.axisLine } }, axisLabel: { color: chartTheme.textColor } },
    yAxis: { type: 'value', axisLine: { show: false }, splitLine: { lineStyle: { color: chartTheme.splitLine } }, axisLabel: { color: chartTheme.textColor } },
    series: [{
      name: '出现次数', type: 'bar', data: data.map(d => d.count), barWidth: '50%',
      itemStyle: {
        borderRadius: [6, 6, 0, 0],
        color: (params: any) => {
          const colors = ['#3B82F6', '#06b6d4', '#10b981', '#f59e0b', '#ef4444']
          return colors[params.dataIndex % colors.length]
        },
      },
    }],
    grid: { left: '3%', right: '4%', bottom: '3%', top: '10%', containLabel: true },
  })
}

const handleResize = () => {
  trendChart?.resize()
  subjectChart?.resize()
  issueChart?.resize()
}

onMounted(async () => {
  try {
    const [statsRes, trendRes, subjectRes, issueRes] = await Promise.all([
      getOverviewStats(), getAnalysisTrend({ granularity: 'DAY' }), getSubjectDistribution(), getCommonIssues(),
    ])
    Object.assign(stats, statsRes.data)
    initTrendChart(trendRes.data)
    initSubjectChart(subjectRes.data)
    initIssueChart(issueRes.data)
  } catch { /* handled */ }
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  trendChart?.dispose(); subjectChart?.dispose(); issueChart?.dispose()
})
</script>

<style scoped lang="scss">
.dashboard-container {
  .stat-cards { margin-bottom: 16px; }
  .chart-row { margin-bottom: 16px; }
}

.stat-card {
  padding: 20px;
  text-align: center;
  margin-bottom: 16px;
}

.stat-icon {
  width: 48px;
  height: 48px;
  border-radius: 14px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 12px;

  &.indigo { background: rgba(59, 130, 246, 0.1); color: var(--accent-primary); }
  &.cyan { background: rgba(6, 182, 212, 0.1); color: var(--accent-secondary); }
  &.amber { background: rgba(245, 158, 11, 0.1); color: var(--warning-color); }
  &.rose { background: rgba(239, 68, 68, 0.1); color: var(--danger-color); }
}

.stat-value {
  font-size: 28px;
  font-weight: 800;
  color: var(--text-primary);
  margin-bottom: 4px;
}

.stat-label {
  font-size: 12px;
  color: var(--text-muted);
}

.chart-card {
  padding: 20px;
  margin-bottom: 16px;
}

.card-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--text-primary);
  margin-bottom: 16px;
}

.chart-container {
  height: 280px;
}

@media (max-width: 768px) {
  .stat-value { font-size: 22px; }
  .chart-container { height: 220px; }
}
</style>
