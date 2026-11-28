<template>
  <div class="upload-container">
    <div class="page-header">
      <h2>上传分析</h2>
      <p>上传试卷或题目图片，AI将自动进行分析</p>
    </div>

    <div class="upload-card glass-card">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="任务标题" prop="title">
          <el-input v-model="form.title" placeholder="如：数学期中试卷" />
        </el-form-item>

        <div class="form-row">
          <el-form-item label="学科">
            <el-select v-model="form.subject" placeholder="选择学科" clearable style="width: 100%">
              <el-option label="数学" value="数学" />
              <el-option label="语文" value="语文" />
              <el-option label="英语" value="英语" />
              <el-option label="物理" value="物理" />
              <el-option label="化学" value="化学" />
              <el-option label="生物" value="生物" />
              <el-option label="历史" value="历史" />
              <el-option label="地理" value="地理" />
              <el-option label="政治" value="政治" />
            </el-select>
          </el-form-item>

          <el-form-item label="年级">
            <el-select v-model="form.grade" placeholder="选择年级" clearable style="width: 100%">
              <el-option label="一年级" value="一年级" />
              <el-option label="二年级" value="二年级" />
              <el-option label="三年级" value="三年级" />
              <el-option label="四年级" value="四年级" />
              <el-option label="五年级" value="五年级" />
              <el-option label="六年级" value="六年级" />
              <el-option label="初一" value="初一" />
              <el-option label="初二" value="初二" />
              <el-option label="初三" value="初三" />
              <el-option label="高一" value="高一" />
              <el-option label="高二" value="高二" />
              <el-option label="高三" value="高三" />
            </el-select>
          </el-form-item>
        </div>

        <el-form-item label="补充说明">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="选填" />
        </el-form-item>

        <el-form-item label="上传图片" prop="files">
          <el-upload
            ref="uploadRef"
            action="#"
            :auto-upload="false"
            :file-list="fileList"
            :on-change="handleFileChange"
            :on-remove="handleFileRemove"
            :before-upload="beforeUpload"
            list-type="picture-card"
            :limit="10"
            accept="image/*"
          >
            <el-icon><Plus /></el-icon>
            <template #tip>
              <div class="upload-tip">支持 jpg/png/webp/bmp，单文件 10MB，最多 10 张</div>
            </template>
          </el-upload>
        </el-form-item>

        <el-button class="submit-btn" :loading="loading" @click="handleSubmit" size="large">
          {{ loading ? '正在上传...' : '开始分析' }}
        </el-button>
      </el-form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { uploadAndAnalyze } from '@/api/analysis'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules, UploadFile } from 'element-plus'

const router = useRouter()

const formRef = ref<FormInstance>()
const loading = ref(false)

const form = reactive({
  title: '',
  subject: '',
  grade: '',
  description: '',
  files: [] as File[],
})

const fileList = ref<UploadFile[]>([])

const rules: FormRules = {
  title: [{ required: true, message: '请输入任务标题', trigger: 'blur' }],
}

const beforeUpload = (file: File) => {
  const isImage = file.type.startsWith('image/')
  const isLt10M = file.size / 1024 / 1024 < 10
  if (!isImage) { ElMessage.error('只能上传图片文件!'); return false }
  if (!isLt10M) { ElMessage.error('文件大小不能超过10MB!'); return false }
  return true
}

const handleFileChange = (file: UploadFile) => {
  if (file.raw) form.files.push(file.raw)
}

const handleFileRemove = (file: UploadFile) => {
  const index = form.files.findIndex(f => f.name === file.name)
  if (index > -1) form.files.splice(index, 1)
}

const handleSubmit = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    if (form.files.length === 0) { ElMessage.error('请至少上传一张图片'); return }

    loading.value = true
    try {
      const formData = new FormData()
      form.files.forEach(file => formData.append('files', file))
      formData.append('title', form.title)
      if (form.subject) formData.append('subject', form.subject)
      if (form.grade) formData.append('grade', form.grade)
      if (form.description) formData.append('description', form.description)

      await uploadAndAnalyze(formData)
      ElMessage.success('上传成功，正在后台分析')
      router.push('/analysis/history')
    } catch {
      // error handled by interceptor
    } finally {
      loading.value = false
    }
  })
}
</script>

<style scoped lang="scss">
.upload-container {
  max-width: 720px;
  margin: 0 auto;
}

.upload-card {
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

.upload-tip {
  font-size: 12px;
  color: var(--text-muted);
  margin-top: 8px;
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
  .upload-card {
    padding: 20px;
  }

  .form-row {
    grid-template-columns: 1fr;
  }
}
</style>
