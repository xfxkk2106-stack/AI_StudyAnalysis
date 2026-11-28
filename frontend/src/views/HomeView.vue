<template>
  <div class="home-container">
    <!-- 欢迎区域 -->
    <div class="welcome-section">
      <h1 class="welcome-title">
        <span class="gradient-text">AI学情分析</span>
      </h1>
      <p class="welcome-desc">上传试卷或题目，AI智能分析学习情况，精准定位薄弱环节</p>
    </div>

    <!-- 功能卡片 -->
    <div class="feature-cards">
      <div class="feature-card" @click="$router.push('/analysis/upload')">
        <div class="card-glow"></div>
        <div class="card-icon">
          <el-icon :size="28"><Upload /></el-icon>
        </div>
        <h3>上传分析</h3>
        <p>上传试卷图片，AI自动分析</p>
      </div>

      <div class="feature-card" @click="$router.push('/analysis/history')">
        <div class="card-glow"></div>
        <div class="card-icon cyan">
          <el-icon :size="28"><Document /></el-icon>
        </div>
        <h3>历史记录</h3>
        <p>查看历史分析结果</p>
      </div>

      <div class="feature-card" @click="$router.push('/profile')">
        <div class="card-glow"></div>
        <div class="card-icon amber">
          <el-icon :size="28"><User /></el-icon>
        </div>
        <h3>个人中心</h3>
        <p>管理个人信息</p>
      </div>
    </div>

    <!-- 最近分析 -->
    <div class="recent-section" v-if="recentTasks.length > 0">
      <h3 class="section-title">最近分析</h3>
      <div class="recent-list">
        <div
          v-for="task in recentTasks"
          :key="task.taskId"
          class="recent-item"
          @click="$router.push(`/analysis/result/${task.taskId}`)"
        >
          <div class="item-left">
            <div class="item-title">{{ task.title }}</div>
            <div class="item-meta">
              <span>{{ task.subject }}</span>
              <span class="dot">-</span>
              <span>{{ task.grade }}</span>
            </div>
          </div>
          <div class="item-right">
            <span class="status-badge" :class="getStatusClass(task.status)">
              {{ getStatusText(task.status) }}
            </span>
            <span class="item-time">{{ formatTime(task.createTime) }}</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { getAnalysisList } from '@/api/analysis'
import type { AnalysisTask } from '@/types'

const recentTasks = ref<AnalysisTask[]>([])

const getStatusClass = (status: string) => {
  const map: Record<string, string> = {
    COMPLETED: 'success',
    PROCESSING: 'warning',
    FAILED: 'danger',
    PENDING: 'info',
  }
  return map[status] || 'info'
}

const getStatusText = (status: string) => {
  const map: Record<string, string> = {
    COMPLETED: '已完成',
    PROCESSING: '分析中',
    FAILED: '失败',
    PENDING: '待处理',
  }
  return map[status] || status
}

const formatTime = (time: string) => {
  if (!time) return ''
  const d = new Date(time)
  return `${d.getMonth() + 1}/${d.getDate()} ${d.getHours().toString().padStart(2, '0')}:${d.getMinutes().toString().padStart(2, '0')}`
}

onMounted(async () => {
  try {
    const { data } = await getAnalysisList({ page: 1, size: 5 })
    recentTasks.value = data.records
  } catch {
    // ignore
  }
})
</script>

<style scoped lang="scss">
.home-container {
  max-width: 900px;
  margin: 0 auto;
}

// ===== 欢迎区域 =====
.welcome-section {
  text-align: center;
  padding: 48px 20px 40px;
}

.welcome-title {
  font-size: 42px;
  font-weight: 800;
  letter-spacing: -1px;
  margin-bottom: 12px;
}

.welcome-desc {
  font-size: 15px;
  color: var(--text-secondary);
  max-width: 400px;
  margin: 0 auto;
  line-height: 1.6;
}

// ===== 功能卡片 =====
.feature-cards {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
  margin-bottom: 40px;
}

.feature-card {
  position: relative;
  background: var(--glass-bg);
  backdrop-filter: blur(var(--glass-blur));
  -webkit-backdrop-filter: blur(var(--glass-blur));
  border: 1px solid var(--glass-border);
  border-radius: 20px;
  padding: 28px 24px;
  cursor: pointer;
  transition: all 0.35s ease;
  overflow: hidden;

  &:hover {
    border-color: var(--glass-border-hover);
    transform: translateY(-4px);

    .card-glow {
      opacity: 1;
    }
  }

  .card-glow {
    position: absolute;
    top: -50%;
    left: -50%;
    width: 200%;
    height: 200%;
    background: radial-gradient(circle at center, rgba(59, 130, 246, 0.06) 0%, transparent 50%);
    opacity: 0;
    transition: opacity 0.5s ease;
    pointer-events: none;
  }
}

.card-icon {
  width: 48px;
  height: 48px;
  border-radius: 14px;
  background: rgba(59, 130, 246, 0.1);
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--accent-primary);
  margin-bottom: 16px;

  &.cyan {
    background: rgba(6, 182, 212, 0.1);
    color: var(--accent-secondary);
  }

  &.amber {
    background: rgba(245, 158, 11, 0.1);
    color: var(--warning-color);
  }
}

.feature-card h3 {
  font-size: 17px;
  font-weight: 600;
  color: var(--text-primary);
  margin-bottom: 6px;
}

.feature-card p {
  font-size: 13px;
  color: var(--text-secondary);
}

// ===== 最近分析 =====
.section-title {
  font-size: 18px;
  font-weight: 600;
  color: var(--text-primary);
  margin-bottom: 16px;
}

.recent-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.recent-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px;
  background: var(--glass-bg);
  border: 1px solid var(--glass-border);
  border-radius: 14px;
  cursor: pointer;
  transition: all 0.25s ease;

  &:hover {
    background: var(--glass-bg-hover);
    border-color: var(--glass-border-hover);
  }
}

.item-left {
  .item-title {
    font-size: 14px;
    font-weight: 500;
    color: var(--text-primary);
    margin-bottom: 4px;
  }

  .item-meta {
    font-size: 12px;
    color: var(--text-muted);

    .dot {
      margin: 0 6px;
    }
  }
}

.item-right {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-shrink: 0;
}

.status-badge {
  font-size: 11px;
  padding: 3px 10px;
  border-radius: 20px;
  font-weight: 500;

  &.success {
    background: rgba(16, 185, 129, 0.1);
    color: var(--success-color);
  }

  &.warning {
    background: rgba(245, 158, 11, 0.1);
    color: var(--warning-color);
  }

  &.danger {
    background: rgba(239, 68, 68, 0.1);
    color: var(--danger-color);
  }

  &.info {
    background: rgba(148, 163, 184, 0.12);
    color: var(--text-muted);
  }
}

.item-time {
  font-size: 12px;
  color: var(--text-muted);
  white-space: nowrap;
}

// ===== 响应式 =====
@media (max-width: 768px) {
  .welcome-section {
    padding: 32px 16px 28px;
  }

  .welcome-title {
    font-size: 30px;
  }

  .welcome-desc {
    font-size: 13px;
  }

  .feature-cards {
    grid-template-columns: 1fr;
    gap: 12px;
  }

  .feature-card {
    display: flex;
    align-items: center;
    gap: 16px;
    padding: 20px;

    .card-icon {
      margin-bottom: 0;
      flex-shrink: 0;
    }

    h3 {
      font-size: 15px;
      margin-bottom: 2px;
    }
  }

  .recent-item {
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
  }

  .item-right {
    width: 100%;
    justify-content: space-between;
  }
}
</style>
