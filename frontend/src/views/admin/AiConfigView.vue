<template>
  <div class="ai-config-container">
    <el-tabs v-model="activeTab" @tab-change="handleTabChange">
      <el-tab-pane label="视觉模型" name="VISION">
        <div class="tab-header">
          <div class="strategy-buttons">
            <span class="strategy-label">策略：</span>
            <el-button :type="visionStrategy === 'DEFAULT_FIRST' ? 'primary' : 'default'" size="small" @click="setStrategy('VISION', 'DEFAULT_FIRST')">默认优先</el-button>
            <el-button :type="visionStrategy === 'RANDOM' ? 'primary' : 'default'" size="small" @click="setStrategy('VISION', 'RANDOM')">随机分配</el-button>
          </div>
          <el-button type="primary" size="small" @click="showDialog()">新增配置</el-button>
        </div>
        <div class="table-card glass-card">
          <el-table :data="visionList" v-loading="loading" stripe>
            <el-table-column prop="name" label="配置名称" />
            <el-table-column prop="provider" label="服务商" width="100" />
            <el-table-column prop="model" label="模型" width="140" />
            <el-table-column label="API Key" width="130">
              <template #default="{ row }">{{ row.apiKey }}</template>
            </el-table-column>
            <el-table-column label="状态" width="70">
              <template #default="{ row }">
                <span class="status-dot" :class="row.status === 1 ? 'on' : 'off'"></span>
              </template>
            </el-table-column>
            <el-table-column label="默认" width="60">
              <template #default="{ row }">
                <span v-if="row.isDefault" class="default-badge">是</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="200" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" link size="small" @click="showDialog(row)">编辑</el-button>
                <el-button type="success" link size="small" @click="handleTest(row.id)">测试</el-button>
                <el-button type="danger" link size="small" @click="handleDelete(row.id)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-tab-pane>

      <el-tab-pane label="分析模型" name="ANALYSIS">
        <div class="tab-header">
          <div class="strategy-buttons">
            <span class="strategy-label">策略：</span>
            <el-button :type="analysisStrategy === 'DEFAULT_FIRST' ? 'primary' : 'default'" size="small" @click="setStrategy('ANALYSIS', 'DEFAULT_FIRST')">默认优先</el-button>
            <el-button :type="analysisStrategy === 'RANDOM' ? 'primary' : 'default'" size="small" @click="setStrategy('ANALYSIS', 'RANDOM')">随机分配</el-button>
          </div>
          <el-button type="primary" size="small" @click="showDialog()">新增配置</el-button>
        </div>
        <div class="table-card glass-card">
          <el-table :data="analysisList" v-loading="loading" stripe>
            <el-table-column prop="name" label="配置名称" />
            <el-table-column prop="provider" label="服务商" width="100" />
            <el-table-column prop="model" label="模型" width="140" />
            <el-table-column label="API Key" width="130">
              <template #default="{ row }">{{ row.apiKey }}</template>
            </el-table-column>
            <el-table-column label="状态" width="70">
              <template #default="{ row }">
                <span class="status-dot" :class="row.status === 1 ? 'on' : 'off'"></span>
              </template>
            </el-table-column>
            <el-table-column label="默认" width="60">
              <template #default="{ row }">
                <span v-if="row.isDefault" class="default-badge">是</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="200" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" link size="small" @click="showDialog(row)">编辑</el-button>
                <el-button type="success" link size="small" @click="handleTest(row.id)">测试</el-button>
                <el-button type="danger" link size="small" @click="handleDelete(row.id)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑配置' : '新增配置'" width="500px">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="配置名称" prop="name">
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item label="配置类别" prop="configCategory">
          <el-radio-group v-model="form.configCategory">
            <el-radio-button value="VISION">视觉模型</el-radio-button>
            <el-radio-button value="ANALYSIS">分析模型</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="服务商" prop="provider">
          <el-select v-model="form.provider" style="width: 100%">
            <el-option label="OpenAI" value="OPENAI" />
            <el-option label="百度文心" value="BAIDU" />
            <el-option label="智谱GLM" value="ZHIPU" />
            <el-option label="自定义" value="CUSTOM" />
          </el-select>
        </el-form-item>
        <el-form-item label="API Key" prop="apiKey">
          <el-input v-model="form.apiKey" type="password" show-password />
        </el-form-item>
        <el-form-item label="API地址" prop="apiUrl">
          <el-input v-model="form.apiUrl" />
        </el-form-item>
        <el-form-item label="模型名称" prop="model">
          <el-input v-model="form.model" />
        </el-form-item>
        <el-form-item label="最大Token">
          <el-input-number v-model="form.maxTokens" :min="100" :max="32000" style="width: 100%" />
        </el-form-item>
        <el-form-item label="温度">
          <el-slider v-model="form.temperature" :min="0" :max="2" :step="0.1" show-input />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" />
        </el-form-item>
        <el-form-item label="支持多模态">
          <el-switch v-model="form.supportsVision" :active-value="1" :inactive-value="0" />
          <span class="switch-hint">勾选后可分析图片</span>
        </el-form-item>
        <el-form-item label="支持流式输出">
          <el-switch v-model="form.supportsStreaming" :active-value="1" :inactive-value="0" />
        </el-form-item>
        <el-form-item label="设为默认">
          <el-switch v-model="form.isDefault" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { getAiConfigList, createAiConfig, updateAiConfig, deleteAiConfig, testAiConfig, updateCategoryStrategy } from '@/api/admin'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import type { AiConfig, AiConfigForm } from '@/types'

const loading = ref(false)
const submitLoading = ref(false)
const dialogVisible = ref(false)
const isEdit = ref(false)
const editId = ref(0)
const allConfigs = ref<AiConfig[]>([])
const formRef = ref<FormInstance>()
const activeTab = ref('VISION')

const visionStrategy = ref('DEFAULT_FIRST')
const analysisStrategy = ref('DEFAULT_FIRST')

const visionList = computed(() => allConfigs.value.filter((c: AiConfig) => c.configCategory === 'VISION'))
const analysisList = computed(() => allConfigs.value.filter((c: AiConfig) => c.configCategory === 'ANALYSIS'))

const form = reactive<AiConfigForm>({
  name: '', provider: 'OPENAI', apiKey: '', apiUrl: '', model: '',
  maxTokens: 4000, temperature: 0.7, timeout: 60, supportsVision: 0, supportsStreaming: 0,
  status: 1, isDefault: false, configCategory: 'VISION', selectionStrategy: 'DEFAULT_FIRST',
})

const rules: FormRules = {
  name: [{ required: true, message: '请输入配置名称', trigger: 'blur' }],
  provider: [{ required: true, message: '请选择服务商', trigger: 'change' }],
  apiKey: [{ required: true, message: '请输入API Key', trigger: 'blur' }],
  apiUrl: [{ required: true, message: '请输入API地址', trigger: 'blur' }],
  model: [{ required: true, message: '请输入模型名称', trigger: 'blur' }],
}

const fetchData = async () => {
  loading.value = true
  try {
    const { data } = await getAiConfigList()
    allConfigs.value = data.records || data
    updateStrategyFromConfigs()
  } catch { /* handled */ } finally { loading.value = false }
}

const updateStrategyFromConfigs = () => {
  const visionConfig = allConfigs.value.find((c: AiConfig) => c.configCategory === 'VISION')
  const analysisConfig = allConfigs.value.find((c: AiConfig) => c.configCategory === 'ANALYSIS')
  if (visionConfig) visionStrategy.value = visionConfig.selectionStrategy || 'DEFAULT_FIRST'
  if (analysisConfig) analysisStrategy.value = analysisConfig.selectionStrategy || 'DEFAULT_FIRST'
}

const handleTabChange = () => fetchData()

const setStrategy = async (category: string, strategy: string) => {
  try {
    await updateCategoryStrategy(category, strategy)
    if (category === 'VISION') visionStrategy.value = strategy
    else analysisStrategy.value = strategy
    allConfigs.value.forEach((c: AiConfig) => { if (c.configCategory === category) c.selectionStrategy = strategy })
    ElMessage.success('策略更新成功')
  } catch { /* handled */ }
}

const showDialog = (row?: AiConfig) => {
  isEdit.value = !!row
  editId.value = row?.id || 0
  if (row) Object.assign(form, row)
  else Object.assign(form, {
    name: '', provider: 'OPENAI', apiKey: '', apiUrl: '', model: '',
    maxTokens: 4000, temperature: 0.7, timeout: 60, supportsVision: 0, supportsStreaming: 0,
    status: 1, isDefault: false, configCategory: activeTab.value, selectionStrategy: 'DEFAULT_FIRST',
  })
  dialogVisible.value = true
}

const handleSubmit = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    submitLoading.value = true
    try {
      if (isEdit.value) await updateAiConfig(editId.value, form)
      else await createAiConfig(form)
      ElMessage.success(isEdit.value ? '修改成功' : '新增成功')
      dialogVisible.value = false
      fetchData()
    } catch { /* handled */ } finally { submitLoading.value = false }
  })
}

const handleTest = async (id: number) => {
  try {
    const { data } = await testAiConfig(id)
    ElMessage.success(`连接成功，响应时间: ${data.latency}ms`)
  } catch { /* handled */ }
}

const handleDelete = async (id: number) => {
  try {
    await ElMessageBox.confirm('确定要删除这个配置吗？', '确认删除', { type: 'warning' })
    await deleteAiConfig(id)
    ElMessage.success('删除成功')
    fetchData()
  } catch { /* cancelled */ }
}

onMounted(() => fetchData())
</script>

<style scoped lang="scss">
.tab-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.strategy-buttons {
  display: flex;
  align-items: center;
  gap: 8px;

  .strategy-label {
    font-size: 13px;
    color: var(--text-secondary);
  }
}

.table-card {
  padding: 12px;
}

.status-dot {
  display: inline-block;
  width: 8px;
  height: 8px;
  border-radius: 50%;

  &.on { background: var(--success-color); box-shadow: 0 0 8px rgba(16, 185, 129, 0.4); }
  &.off { background: rgba(148, 163, 184, 0.3); }
}

.default-badge {
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 6px;
  background: rgba(16, 185, 129, 0.1);
  color: var(--success-color);
}

.switch-hint {
  margin-left: 8px;
  font-size: 12px;
  color: var(--text-muted);
}
</style>
