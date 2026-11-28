<template>
  <div class="prompt-container">
    <el-tabs v-model="activeTab">
      <el-tab-pane label="视觉大模型Prompt" name="VISION">
        <div class="tab-header">
          <p class="tab-desc">调用视觉大模型时使用的提示词模板</p>
          <el-button type="primary" size="small" @click="showDialog('VISION')">新增Prompt</el-button>
        </div>
        <div class="table-card glass-card">
          <el-table :data="visionList" v-loading="loading" stripe>
            <el-table-column prop="name" label="名称" />
            <el-table-column prop="description" label="描述" show-overflow-tooltip />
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
            <el-table-column prop="updateTime" label="更新时间" width="160" />
            <el-table-column label="操作" width="180" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" link size="small" @click="showDialog(undefined, row)">编辑</el-button>
                <el-button type="info" link size="small" @click="viewContent(row)">查看</el-button>
                <el-button type="danger" link size="small" @click="handleDelete(row.id)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-tab-pane>

      <el-tab-pane label="初次分析Prompt" name="INITIAL_ANALYSIS">
        <div class="tab-header">
          <p class="tab-desc">阶段2：识别学科、知识点和错因时使用的提示词模板</p>
          <el-button type="primary" size="small" @click="showDialog('INITIAL_ANALYSIS')">新增Prompt</el-button>
        </div>
        <div class="table-card glass-card">
          <el-table :data="initialAnalysisList" v-loading="loading" stripe>
            <el-table-column prop="name" label="名称" />
            <el-table-column prop="description" label="描述" show-overflow-tooltip />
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
            <el-table-column prop="updateTime" label="更新时间" width="160" />
            <el-table-column label="操作" width="180" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" link size="small" @click="showDialog(undefined, row)">编辑</el-button>
                <el-button type="info" link size="small" @click="viewContent(row)">查看</el-button>
                <el-button type="danger" link size="small" @click="handleDelete(row.id)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-tab-pane>

      <el-tab-pane label="最终分析Prompt" name="FINAL_ANALYSIS">
        <div class="tab-header">
          <p class="tab-desc">阶段4：结合相似案例生成最终报告时使用的提示词模板</p>
          <el-button type="primary" size="small" @click="showDialog('FINAL_ANALYSIS')">新增Prompt</el-button>
        </div>
        <div class="table-card glass-card">
          <el-table :data="finalAnalysisList" v-loading="loading" stripe>
            <el-table-column prop="name" label="名称" />
            <el-table-column prop="description" label="描述" show-overflow-tooltip />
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
            <el-table-column prop="updateTime" label="更新时间" width="160" />
            <el-table-column label="操作" width="180" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" link size="small" @click="showDialog(undefined, row)">编辑</el-button>
                <el-button type="info" link size="small" @click="viewContent(row)">查看</el-button>
                <el-button type="danger" link size="small" @click="handleDelete(row.id)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 新增/编辑对话框 -->
    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑Prompt' : '新增Prompt'" width="600px">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="名称" prop="name"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="描述" prop="description"><el-input v-model="form.description" /></el-form-item>
        <el-form-item label="分类" prop="category">
          <el-select v-model="form.category" style="width: 100%">
            <el-option label="视觉大模型Prompt" value="VISION" />
            <el-option label="初次分析Prompt" value="INITIAL_ANALYSIS" />
            <el-option label="最终分析Prompt" value="FINAL_ANALYSIS" />
          </el-select>
        </el-form-item>
        <el-form-item label="提示词内容" prop="content">
          <el-input v-model="form.content" type="textarea" :rows="10" placeholder="支持 {{variable}} 变量语法" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" />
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

    <!-- 查看内容对话框 -->
    <el-dialog v-model="contentDialogVisible" title="Prompt内容" width="600px">
      <pre class="prompt-content">{{ viewContentText }}</pre>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { getSkillList, createSkill, updateSkill, deleteSkill } from '@/api/admin'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import type { Skill, SkillForm } from '@/types'

const loading = ref(false)
const submitLoading = ref(false)
const dialogVisible = ref(false)
const contentDialogVisible = ref(false)
const isEdit = ref(false)
const editId = ref(0)
const allSkills = ref<Skill[]>([])
const viewContentText = ref('')
const formRef = ref<FormInstance>()
const activeTab = ref('VISION')

const visionList = computed(() => allSkills.value.filter((s: Skill) => s.category === 'VISION'))
const initialAnalysisList = computed(() => allSkills.value.filter((s: Skill) => s.category === 'INITIAL_ANALYSIS'))
const finalAnalysisList = computed(() => allSkills.value.filter((s: Skill) => s.category === 'FINAL_ANALYSIS'))

const form = reactive<SkillForm>({
  name: '', description: '', content: '', category: 'VISION', status: 1, isDefault: false,
})

const rules: FormRules = {
  name: [{ required: true, message: '请输入名称', trigger: 'blur' }],
  description: [{ required: true, message: '请输入描述', trigger: 'blur' }],
  category: [{ required: true, message: '请选择分类', trigger: 'change' }],
  content: [{ required: true, message: '请输入提示词内容', trigger: 'blur' }],
}

const fetchData = async () => {
  loading.value = true
  try {
    const { data } = await getSkillList()
    allSkills.value = data.records || data
  } catch { /* handled */ } finally { loading.value = false }
}

const showDialog = (category?: string, row?: Skill) => {
  isEdit.value = !!row
  editId.value = row?.id || 0
  if (row) {
    Object.assign(form, row)
  } else {
    Object.assign(form, {
      name: '', description: '', content: '',
      category: category || activeTab.value,
      status: 1, isDefault: false,
    })
  }
  dialogVisible.value = true
}

const viewContent = (row: Skill) => {
  viewContentText.value = row.content
  contentDialogVisible.value = true
}

const handleSubmit = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    submitLoading.value = true
    try {
      if (isEdit.value) await updateSkill(editId.value, form)
      else await createSkill(form)
      ElMessage.success(isEdit.value ? '修改成功' : '新增成功')
      dialogVisible.value = false
      fetchData()
    } catch { /* handled */ } finally { submitLoading.value = false }
  })
}

const handleDelete = async (id: number) => {
  try {
    await ElMessageBox.confirm('确定要删除这个Prompt吗？', '确认删除', { type: 'warning' })
    await deleteSkill(id)
    ElMessage.success('删除成功')
    fetchData()
  } catch { /* cancelled */ }
}

onMounted(() => fetchData())
</script>

<style scoped lang="scss">
.prompt-container {
  :deep(.el-tabs__header) {
    margin-bottom: 0;
  }
}

.tab-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;

  .tab-desc {
    font-size: 13px;
    color: var(--text-muted);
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

.prompt-content {
  white-space: pre-wrap;
  word-break: break-all;
  font-family: 'SF Mono', 'Fira Code', monospace;
  font-size: 13px;
  line-height: 1.7;
  max-height: 400px;
  overflow-y: auto;
  background: rgba(59, 130, 246, 0.04);
  padding: 16px;
  border-radius: 10px;
  color: var(--text-secondary);
}
</style>
