<template>
  <div class="case-container">
    <div class="table-card glass-card">
      <!-- 筛选栏 + 操作按钮 -->
      <div class="card-header">
        <div class="header-top">
          <el-form :inline="true" :model="filterForm" class="filter-form">
            <el-form-item label="关键词">
              <el-input v-model="filterForm.keyword" placeholder="语义文本" clearable size="small" style="width: 180px" />
            </el-form-item>
            <el-form-item label="学科">
              <el-select v-model="filterForm.subject" placeholder="全部" clearable size="small" style="width: 100px">
                <el-option label="数学" value="数学" />
                <el-option label="英语" value="英语" />
                <el-option label="政治" value="政治" />
                <el-option label="计算机" value="计算机" />
              </el-select>
            </el-form-item>
            <el-form-item label="难度">
              <el-select v-model="filterForm.difficulty" placeholder="全部" clearable size="small" style="width: 90px">
                <el-option label="容易" value="easy" />
                <el-option label="中等" value="medium" />
                <el-option label="困难" value="hard" />
              </el-select>
            </el-form-item>
            <el-form-item label="题型">
              <el-select v-model="filterForm.questionType" placeholder="全部" clearable size="small" style="width: 100px">
                <el-option label="选择" value="选择" />
                <el-option label="填空" value="填空" />
                <el-option label="计算" value="计算" />
                <el-option label="证明" value="证明" />
                <el-option label="简答" value="简答" />
                <el-option label="论述" value="论述" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" size="small" @click="handleSearch">查询</el-button>
              <el-button size="small" @click="handleReset">重置</el-button>
            </el-form-item>
          </el-form>
        </div>
        <div class="header-actions">
          <el-button type="primary" size="small" @click="showDialog()">
            <el-icon><Plus /></el-icon>新增案例
          </el-button>
          <el-button size="small" @click="showImportDialog">
            <el-icon><Upload /></el-icon>批量导入
          </el-button>
          <el-button size="small" @click="handleExport">
            <el-icon><Download /></el-icon>批量导出
          </el-button>
          <el-button type="danger" size="small" :disabled="selectedIds.length === 0" @click="handleBatchDelete">
            <el-icon><Delete /></el-icon>批量删除 ({{ selectedIds.length }})
          </el-button>
        </div>
      </div>

      <!-- 数据表格 -->
      <el-table :data="caseList" v-loading="loading" stripe @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="45" />
        <el-table-column prop="subject" label="学科" width="80" />
        <el-table-column prop="questionType" label="题型" width="80" />
        <el-table-column label="难度" width="80">
          <template #default="{ row }">
            <span class="difficulty-tag" :class="row.difficulty">
              {{ difficultyMap[row.difficulty] || row.difficulty }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="document" label="语义文本" min-width="200" show-overflow-tooltip />
        <el-table-column label="知识点" min-width="120">
          <template #default="{ row }">
            <el-tag v-for="t in (row.topics || []).slice(0, 3)" :key="t" size="small" class="topic-tag">{{ t }}</el-tag>
            <el-tag v-if="(row.topics || []).length > 3" size="small" type="info">+{{ row.topics.length - 3 }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="错因标签" min-width="120">
          <template #default="{ row }">
            <el-tag v-for="e in (row.possibleErrors || []).slice(0, 2)" :key="e" size="small" type="danger" class="topic-tag">{{ e }}</el-tag>
            <el-tag v-if="(row.possibleErrors || []).length > 2" size="small" type="info">+{{ row.possibleErrors.length - 2 }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="source" label="来源" width="100" />
        <el-table-column prop="createdAt" label="创建时间" width="160" />
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link size="small" @click="showDialog(row)">编辑</el-button>
            <el-button type="danger" link size="small" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <div class="pagination">
        <el-pagination
          v-model:current-page="pagination.page"
          v-model:page-size="pagination.size"
          :total="pagination.total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          @current-change="fetchData"
          @size-change="handleSizeChange"
        />
      </div>
    </div>

    <!-- 新增/编辑对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑案例' : '新增案例'"
      width="640px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="语义文本（题目+学生答案+错因）" prop="document">
          <el-input v-model="form.document" type="textarea" :rows="4" placeholder="如：求函数f(x)=x²+2x的导数，学生答案2x+1，错因：常数项求导错误" />
        </el-form-item>

        <div class="form-row">
          <el-form-item label="学科" prop="subject">
            <el-select v-model="form.subject" placeholder="选择学科" style="width: 100%">
              <el-option label="数学" value="数学" />
              <el-option label="英语" value="英语" />
              <el-option label="政治" value="政治" />
              <el-option label="计算机" value="计算机" />
            </el-select>
          </el-form-item>

          <el-form-item label="题型" prop="questionType">
            <el-select v-model="form.questionType" placeholder="选择题型" style="width: 100%">
              <el-option label="选择" value="选择" />
              <el-option label="填空" value="填空" />
              <el-option label="计算" value="计算" />
              <el-option label="证明" value="证明" />
              <el-option label="简答" value="简答" />
              <el-option label="论述" value="论述" />
            </el-select>
          </el-form-item>
        </div>

        <el-form-item label="难度" prop="difficulty">
          <el-radio-group v-model="form.difficulty">
            <el-radio-button value="easy">容易</el-radio-button>
            <el-radio-button value="medium">中等</el-radio-button>
            <el-radio-button value="hard">困难</el-radio-button>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="知识点" prop="topics">
          <div class="tag-input-wrapper">
            <el-tag
              v-for="(tag, index) in form.topics"
              :key="index"
              closable
              @close="form.topics.splice(index, 1)"
              class="tag-item"
            >
              {{ tag }}
            </el-tag>
            <el-input
              v-if="topicInputVisible"
              ref="topicInputRef"
              v-model="topicInputValue"
              size="small"
              @keyup.enter="addTopic"
              @blur="addTopic"
              class="tag-input"
            />
            <el-button v-else size="small" @click="showTopicInput" class="add-tag-btn">+ 添加知识点</el-button>
          </div>
        </el-form-item>

        <el-form-item label="错因标签">
          <div class="tag-input-wrapper">
            <el-tag
              v-for="(tag, index) in form.possibleErrors"
              :key="index"
              closable
              @close="form.possibleErrors.splice(index, 1)"
              type="danger"
              class="tag-item"
            >
              {{ tag }}
            </el-tag>
            <el-input
              v-if="errorInputVisible"
              ref="errorInputRef"
              v-model="errorInputValue"
              size="small"
              @keyup.enter="addError"
              @blur="addError"
              class="tag-input"
            />
            <el-button v-else size="small" @click="showErrorInput" class="add-tag-btn">+ 添加错因</el-button>
          </div>
        </el-form-item>

        <el-form-item label="来源">
          <el-input v-model="form.source" placeholder="如：管理员录入、教师标注" />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="handleSubmit">
          {{ isEdit ? '保存修改' : '创建案例' }}
        </el-button>
      </template>
    </el-dialog>

    <!-- 批量导入对话框 -->
    <el-dialog v-model="importDialogVisible" title="批量导入教学案例" width="480px" destroy-on-close>
      <div class="import-content">
        <p class="import-tip">请上传 Excel 文件，格式要求：</p>
        <ul class="import-format">
          <li>第1列：ID（可留空，自动生成）</li>
          <li>第2列：语义文本（必填）</li>
          <li>第3列：学科（必填）</li>
          <li>第4列：知识点（逗号分隔）</li>
          <li>第5列：题型</li>
          <li>第6列：难度（easy/medium/hard）</li>
          <li>第7列：错因标签（逗号分隔）</li>
          <li>第8列：来源</li>
        </ul>
        <el-upload
          ref="uploadRef"
          :auto-upload="false"
          :limit="1"
          accept=".xlsx,.xls"
          :on-change="handleFileChange"
          :on-exceed="() => ElMessage.warning('只能上传一个文件')"
          drag
        >
          <el-icon class="upload-icon"><Upload /></el-icon>
          <div class="upload-text">将文件拖到此处，或<em>点击上传</em></div>
          <template #tip>
            <div class="upload-tip">仅支持 .xlsx / .xls 格式</div>
          </template>
        </el-upload>
      </div>
      <template #footer>
        <el-button @click="importDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="importLoading" @click="handleImport">开始导入</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, nextTick } from 'vue'
import { getCaseList, createCase, updateCase, deleteCase, batchDeleteCases, importCases, exportCases } from '@/api/admin'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules, InputInstance, UploadFile } from 'element-plus'
import type { QuestionCase, CaseForm } from '@/types'

const loading = ref(false)
const submitLoading = ref(false)
const importLoading = ref(false)
const caseList = ref<QuestionCase[]>([])
const selectedIds = ref<string[]>([])

const difficultyMap: Record<string, string> = { easy: '容易', medium: '中等', hard: '困难' }

const filterForm = reactive({ keyword: '', subject: '', difficulty: '', questionType: '' })
const pagination = reactive({ page: 1, size: 10, total: 0 })

// --- 数据加载 ---
const fetchData = async () => {
  loading.value = true
  try {
    const { data } = await getCaseList({
      pageNum: pagination.page,
      pageSize: pagination.size,
      ...filterForm,
    })
    caseList.value = data.records
    pagination.total = data.total
  } catch { /* handled */ } finally { loading.value = false }
}

const handleSearch = () => { pagination.page = 1; fetchData() }
const handleReset = () => {
  Object.assign(filterForm, { keyword: '', subject: '', difficulty: '', questionType: '' })
  handleSearch()
}
const handleSizeChange = () => { pagination.page = 1; fetchData() }

// --- 多选 ---
const handleSelectionChange = (rows: QuestionCase[]) => {
  selectedIds.value = rows.map(r => r.id)
}

// --- 新增/编辑对话框 ---
const dialogVisible = ref(false)
const isEdit = ref(false)
const editId = ref('')
const formRef = ref<FormInstance>()

const defaultForm = (): CaseForm => ({
  document: '',
  subject: '',
  topics: [],
  questionType: '',
  difficulty: 'medium',
  possibleErrors: [],
  source: '',
})

const form = reactive<CaseForm>(defaultForm())

const rules: FormRules = {
  document: [{ required: true, message: '请输入语义文本', trigger: 'blur' }],
  subject: [{ required: true, message: '请选择学科', trigger: 'change' }],
  questionType: [{ required: true, message: '请选择题型', trigger: 'change' }],
  difficulty: [{ required: true, message: '请选择难度', trigger: 'change' }],
  topics: [{ type: 'array', required: true, min: 1, message: '请至少添加一个知识点', trigger: 'change' }],
}

const showDialog = (row?: QuestionCase) => {
  if (row) {
    isEdit.value = true
    editId.value = row.id
    Object.assign(form, {
      document: row.document,
      subject: row.subject,
      topics: [...(row.topics || [])],
      questionType: row.questionType,
      difficulty: row.difficulty,
      possibleErrors: [...(row.possibleErrors || [])],
      source: row.source,
    })
  } else {
    isEdit.value = false
    editId.value = ''
    Object.assign(form, defaultForm())
  }
  dialogVisible.value = true
}

const handleSubmit = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    submitLoading.value = true
    try {
      if (isEdit.value) {
        await updateCase(editId.value, form)
        ElMessage.success('案例更新成功')
      } else {
        await createCase(form)
        ElMessage.success('案例创建成功')
      }
      dialogVisible.value = false
      fetchData()
    } catch { /* handled */ } finally { submitLoading.value = false }
  })
}

// --- 知识点标签输入 ---
const topicInputVisible = ref(false)
const topicInputValue = ref('')
const topicInputRef = ref<InputInstance>()

const showTopicInput = () => {
  topicInputVisible.value = true
  nextTick(() => topicInputRef.value?.focus())
}

const addTopic = () => {
  const val = topicInputValue.value.trim()
  if (val && !form.topics.includes(val)) {
    form.topics.push(val)
  }
  topicInputVisible.value = false
  topicInputValue.value = ''
}

// --- 错因标签输入 ---
const errorInputVisible = ref(false)
const errorInputValue = ref('')
const errorInputRef = ref<InputInstance>()

const showErrorInput = () => {
  errorInputVisible.value = true
  nextTick(() => errorInputRef.value?.focus())
}

const addError = () => {
  const val = errorInputValue.value.trim()
  if (val && !form.possibleErrors.includes(val)) {
    form.possibleErrors.push(val)
  }
  errorInputVisible.value = false
  errorInputValue.value = ''
}

// --- 删除 ---
const handleDelete = async (row: QuestionCase) => {
  try {
    await ElMessageBox.confirm('确定要删除该案例吗？删除后将同步移除向量索引。', '确认删除', { type: 'warning' })
    await deleteCase(row.id)
    ElMessage.success('案例删除成功')
    fetchData()
  } catch { /* cancelled */ }
}

// --- 批量删除 ---
const handleBatchDelete = async () => {
  try {
    await ElMessageBox.confirm(`确定要删除选中的 ${selectedIds.value.length} 条案例吗？`, '确认批量删除', { type: 'warning' })
    await batchDeleteCases(selectedIds.value)
    ElMessage.success('批量删除成功')
    fetchData()
  } catch { /* cancelled */ }
}

// --- 批量导入 ---
const importDialogVisible = ref(false)
const importFile = ref<File | null>(null)

const showImportDialog = () => {
  importFile.value = null
  importDialogVisible.value = true
}

const handleFileChange = (file: UploadFile) => {
  importFile.value = file.raw || null
}

const handleImport = async () => {
  if (!importFile.value) {
    ElMessage.warning('请选择要导入的文件')
    return
  }
  importLoading.value = true
  try {
    const { data } = await importCases(importFile.value)
    ElMessage.success(`导入完成，成功 ${data.successCount} 条，失败 ${data.failCount} 条`)
    importDialogVisible.value = false
    fetchData()
  } catch { /* handled */ } finally { importLoading.value = false }
}

// --- 批量导出 ---
const handleExport = async () => {
  try {
    const response = await exportCases(filterForm)
    const blob = new Blob([response.data])
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = '教学案例.xlsx'
    link.click()
    window.URL.revokeObjectURL(url)
    ElMessage.success('导出成功')
  } catch { /* handled */ }
}

onMounted(() => fetchData())
</script>

<style scoped lang="scss">
.case-container {
  width: 100%;
}

.table-card {
  padding: 16px;
}

.card-header {
  margin-bottom: 16px;

  .header-top {
    margin-bottom: 12px;
  }

  .header-actions {
    display: flex;
    gap: 8px;
    flex-wrap: wrap;
  }
}

.filter-form {
  :deep(.el-form-item) {
    margin-bottom: 8px;
  }
}

.difficulty-tag {
  font-size: 12px;
  padding: 2px 8px;
  border-radius: 10px;
  font-weight: 500;

  &.easy { background: rgba(34, 197, 94, 0.1); color: #16a34a; }
  &.medium { background: rgba(234, 179, 8, 0.1); color: #ca8a04; }
  &.hard { background: rgba(239, 68, 68, 0.1); color: #dc2626; }
}

.topic-tag {
  margin-right: 4px;
  margin-bottom: 2px;
}

.pagination {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}

.form-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.tag-input-wrapper {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
}

.tag-item {
  border-radius: 8px;
}

.tag-input {
  width: 120px;
}

.add-tag-btn {
  border-radius: 8px;
  border-style: dashed;
}

.import-content {
  .import-tip {
    font-size: 14px;
    color: var(--text-secondary);
    margin-bottom: 8px;
  }

  .import-format {
    font-size: 13px;
    color: var(--text-secondary);
    margin-bottom: 16px;
    padding-left: 20px;

    li {
      margin-bottom: 4px;
    }
  }

  .upload-icon {
    font-size: 40px;
    color: var(--text-tertiary);
    margin-bottom: 8px;
  }

  .upload-text {
    font-size: 14px;
    color: var(--text-secondary);

    em {
      color: var(--accent-primary);
      font-style: normal;
    }
  }

  .upload-tip {
    font-size: 12px;
    color: var(--text-tertiary);
  }
}
</style>
