<template>
  <div class="case-container">
    <div class="page-header">
      <h2>教学案例录入</h2>
      <p>填写教学案例信息，提交后存入向量数据库用于检索</p>
    </div>

    <div class="case-card glass-card">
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
          <el-radio-group v-model="form.difficulty" class="difficulty-group">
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
              @close="removeTopic(index)"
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
              @close="removeError(index)"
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

        <el-button class="submit-btn" :loading="loading" @click="handleSubmit" size="large">
          {{ loading ? '正在提交...' : '提交案例' }}
        </el-button>
      </el-form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, nextTick } from 'vue'
import { insertCase } from '@/api/case'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules, InputInstance } from 'element-plus'

const formRef = ref<FormInstance>()
const loading = ref(false)

const form = reactive({
  document: '',
  subject: '',
  topics: [] as string[],
  questionType: '',
  difficulty: '',
  possibleErrors: [] as string[],
})

const rules: FormRules = {
  document: [{ required: true, message: '请输入语义文本', trigger: 'blur' }],
  subject: [{ required: true, message: '请选择学科', trigger: 'change' }],
  questionType: [{ required: true, message: '请选择题型', trigger: 'change' }],
  difficulty: [{ required: true, message: '请选择难度', trigger: 'change' }],
  topics: [{ type: 'array', required: true, min: 1, message: '请至少添加一个知识点', trigger: 'change' }],
}

// 知识点标签输入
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

const removeTopic = (index: number) => {
  form.topics.splice(index, 1)
}

// 错因标签输入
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

const removeError = (index: number) => {
  form.possibleErrors.splice(index, 1)
}

const handleSubmit = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    loading.value = true
    try {
      const { data } = await insertCase(form)
      ElMessage.success(`案例提交成功，ID: ${data.id}`)
      formRef.value?.resetFields()
      form.topics = []
      form.possibleErrors = []
    } catch {
      // handled by interceptor
    } finally {
      loading.value = false
    }
  })
}
</script>

<style scoped lang="scss">
.case-container {
  max-width: 720px;
  margin: 0 auto;
}

.case-card {
  padding: 32px;

  :deep(.el-form-item__label) {
    color: var(--text-secondary);
    font-weight: 500;
  }
}

.form-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.difficulty-group {
  :deep(.el-radio-button__inner) {
    border-radius: 10px !important;
    border: 1px solid rgba(59, 130, 246, 0.15) !important;
    margin-right: 8px;
    padding: 8px 20px;
  }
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

.submit-btn {
  width: 100%;
  height: 48px;
  font-size: 15px;
  font-weight: 600;
  border-radius: 14px;
  margin-top: 8px;
  background: var(--accent-gradient) !important;
  border: none !important;
  color: white !important;

  &:hover {
    box-shadow: 0 8px 32px rgba(59, 130, 246, 0.3);
  }
}

@media (max-width: 768px) {
  .case-card {
    padding: 20px;
  }

  .form-row {
    grid-template-columns: 1fr;
  }
}
</style>
