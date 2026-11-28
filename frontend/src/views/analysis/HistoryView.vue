<template>
  <div class="history-container">
    <div class="page-header">
      <h2>分析历史</h2>
    </div>

    <!-- 筛选条件 -->
    <div class="filter-card glass-card">
      <el-form :inline="true" :model="filterForm">
        <el-form-item label="学科">
          <el-select v-model="filterForm.subject" placeholder="全部" clearable>
            <el-option label="数学" value="数学" />
            <el-option label="语文" value="语文" />
            <el-option label="英语" value="英语" />
            <el-option label="物理" value="物理" />
            <el-option label="化学" value="化学" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="filterForm.status" placeholder="全部" clearable>
            <el-option label="已完成" value="COMPLETED" />
            <el-option label="分析中" value="RUNNING" />
            <el-option label="待处理" value="PENDING" />
            <el-option label="失败" value="FAILED" />
          </el-select>
        </el-form-item>
        <el-form-item label="关键词">
          <el-input v-model="filterForm.keyword" placeholder="搜索标题" clearable />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="fetchData">查询</el-button>
          <el-button @click="resetFilter">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 列表 -->
    <div class="list-card glass-card">
      <el-table :data="tableData" v-loading="loading" stripe>
        <el-table-column prop="title" label="标题" min-width="150" show-overflow-tooltip />
        <el-table-column prop="subject" label="学科" width="80" />
        <el-table-column prop="grade" label="年级" width="80" />
        <el-table-column label="类型" width="100">
          <template #default="{ row }">{{ getAnalysisTypeText(row.analysisType) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <span class="status-badge" :class="getStatusClass(row.status)">{{ getStatusText(row.status) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="score" label="得分" width="80" />
        <el-table-column prop="createTime" label="时间" width="160" />
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button class="view-btn" type="primary" size="small" @click="viewResult(row.taskId)">查看</el-button>
            <el-button type="danger" link @click="handleDelete(row.taskId)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination">
        <el-pagination
          v-model:current-page="pagination.page"
          v-model:page-size="pagination.size"
          :page-sizes="[10, 20, 50]"
          :total="pagination.total"
          layout="total, sizes, prev, pager, next"
          @size-change="fetchData"
          @current-change="fetchData"
        />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { getAnalysisList, deleteAnalysis } from '@/api/analysis'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { AnalysisTask } from '@/types'

const router = useRouter()
const loading = ref(false)
const tableData = ref<AnalysisTask[]>([])

const filterForm = reactive({ subject: '', status: '', keyword: '' })
const pagination = reactive({ page: 1, size: 10, total: 0 })

let pollTimer: ReturnType<typeof setInterval> | null = null

const getAnalysisTypeText = (type: string) => {
  const map: Record<string, string> = { EXAM: '整张试卷', SINGLE: '单题分析', HANDWRITING: '手写识别' }
  return map[type] || type
}

const getStatusClass = (status: string) => {
  const map: Record<string, string> = {
    COMPLETED: 'success',
    RUNNING: 'warning',
    PROCESSING: 'warning',
    FAILED: 'danger',
    PENDING: 'info',
  }
  return map[status] || 'info'
}

const getStatusText = (status: string) => {
  const map: Record<string, string> = {
    COMPLETED: '已完成',
    RUNNING: '分析中',
    PROCESSING: '分析中',
    FAILED: '失败',
    PENDING: '待处理',
  }
  return map[status] || status
}

const hasActiveTasks = () => {
  return tableData.value.some(
    (t) => t.status === 'PENDING' || t.status === 'RUNNING' || t.status === 'PROCESSING'
  )
}

const startPolling = () => {
  stopPolling()
  pollTimer = setInterval(() => {
    if (hasActiveTasks()) {
      fetchData()
    } else {
      stopPolling()
    }
  }, 5000)
}

const stopPolling = () => {
  if (pollTimer) {
    clearInterval(pollTimer)
    pollTimer = null
  }
}

const fetchData = async () => {
  loading.value = true
  try {
    const { data } = await getAnalysisList({ page: pagination.page, size: pagination.size, ...filterForm })
    tableData.value = data.records
    pagination.total = data.total
    if (hasActiveTasks()) {
      startPolling()
    }
  } catch { /* handled */ } finally { loading.value = false }
}

const resetFilter = () => {
  filterForm.subject = ''
  filterForm.status = ''
  filterForm.keyword = ''
  pagination.page = 1
  fetchData()
}

const viewResult = (taskId: string) => router.push(`/analysis/result/${taskId}`)

const handleDelete = async (taskId: string) => {
  try {
    await ElMessageBox.confirm('确定要删除这条记录吗？', '确认删除', { type: 'warning' })
    await deleteAnalysis(taskId)
    ElMessage.success('删除成功')
    fetchData()
  } catch { /* cancelled */ }
}

onMounted(() => fetchData())
onUnmounted(() => stopPolling())
</script>

<style scoped lang="scss">
.history-container {
  max-width: 1200px;
  margin: 0 auto;
}

.filter-card {
  padding: 20px;
  margin-bottom: 16px;

  :deep(.el-form-item__label) {
    color: var(--text-secondary);
  }
}

.list-card {
  padding: 16px;
}

.status-badge {
  font-size: 11px;
  padding: 3px 10px;
  border-radius: 20px;
  font-weight: 500;

  &.success { background: rgba(16, 185, 129, 0.1); color: var(--success-color); }
  &.warning { background: rgba(245, 158, 11, 0.1); color: var(--warning-color); }
  &.danger { background: rgba(239, 68, 68, 0.1); color: var(--danger-color); }
  &.info { background: rgba(148, 163, 184, 0.12); color: var(--text-muted); }
}

.view-btn {
  color: #fff !important;
  background: var(--accent-primary) !important;
  border-color: var(--accent-primary) !important;
  border-radius: 8px;

  &:hover {
    opacity: 0.85;
  }
}

.pagination {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}

@media (max-width: 768px) {
  .filter-card {
    :deep(.el-form-item) {
      margin-bottom: 10px;
    }
  }
}
</style>
