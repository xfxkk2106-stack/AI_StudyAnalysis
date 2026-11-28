<template>
  <div class="system-config-container">
    <el-card class="config-card glass-card" v-loading="loading">
      <template #header>
        <div class="card-header">
          <span>向量检索配置</span>
        </div>
      </template>

      <el-form label-position="top">
        <el-form-item label="Top K（相似案例返回数量）">
          <el-input-number
            v-model="topK"
            :min="1"
            :max="50"
            :step="1"
            controls-position="right"
          />
          <div class="form-tip">向量检索时返回的相似教学案例数量，范围 1-50</div>
        </el-form-item>

        <el-button type="primary" :loading="saving" @click="handleSave" class="save-btn">
          保存配置
        </el-button>
      </el-form>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { getSystemConfig, updateSystemConfig } from '@/api/admin'
import { ElMessage } from 'element-plus'

const loading = ref(false)
const saving = ref(false)
const topK = ref(5)

const fetchConfig = async () => {
  loading.value = true
  try {
    const { data } = await getSystemConfig()
    if (Array.isArray(data)) {
      const topKItem = data.find((item: any) => item.configKey === 'vector_search_top_k')
      if (topKItem) {
        topK.value = parseInt(topKItem.configValue) || 5
      }
    }
  } catch {
    // handled by interceptor
  } finally {
    loading.value = false
  }
}

const handleSave = async () => {
  saving.value = true
  try {
    await updateSystemConfig({
      vector_search_top_k: String(topK.value),
    })
    ElMessage.success('配置保存成功')
  } catch {
    // handled by interceptor
  } finally {
    saving.value = false
  }
}

onMounted(fetchConfig)
</script>

<style scoped lang="scss">
.system-config-container {
  max-width: 600px;
}

.config-card {
  :deep(.el-card__header) {
    padding: 16px 24px;
    font-weight: 600;
  }
}

.card-header {
  font-size: 15px;
  color: var(--text-primary);
}

.form-tip {
  font-size: 12px;
  color: var(--text-muted);
  margin-top: 8px;
}

.save-btn {
  margin-top: 16px;
  border-radius: 10px;
  background: var(--accent-gradient) !important;
  border: none !important;
  color: white !important;

  &:hover {
    box-shadow: 0 4px 16px rgba(59, 130, 246, 0.3);
  }
}
</style>
