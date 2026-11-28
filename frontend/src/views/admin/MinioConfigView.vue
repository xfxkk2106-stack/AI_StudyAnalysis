<template>
  <div class="minio-config-container">
    <div class="config-card glass-card">
      <div class="card-header">
        <h3>Minio 对象存储配置</h3>
        <el-button type="primary" size="small" @click="handleTest">测试连接</el-button>
      </div>

      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" style="max-width: 520px" v-loading="loading">
        <el-form-item label="服务地址" prop="endpoint">
          <el-input v-model="form.endpoint" placeholder="http://minio-server:9000" />
        </el-form-item>
        <el-form-item label="Access Key" prop="accessKey">
          <el-input v-model="form.accessKey" type="password" show-password />
        </el-form-item>
        <el-form-item label="Secret Key" prop="secretKey">
          <el-input v-model="form.secretKey" type="password" show-password />
        </el-form-item>
        <el-form-item label="存储桶名称" prop="bucketName">
          <el-input v-model="form.bucketName" />
        </el-form-item>
        <el-form-item label="区域">
          <el-input v-model="form.region" placeholder="us-east-1" />
        </el-form-item>
        <el-button type="primary" :loading="submitLoading" @click="handleSubmit">保存配置</el-button>
      </el-form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { getMinioConfig, updateMinioConfig, testMinioConfig } from '@/api/admin'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'

const loading = ref(false)
const submitLoading = ref(false)
const formRef = ref<FormInstance>()

const form = reactive({
  endpoint: '', accessKey: '', secretKey: '', bucketName: '', region: 'us-east-1',
})

const rules: FormRules = {
  endpoint: [{ required: true, message: '请输入服务地址', trigger: 'blur' }],
  accessKey: [{ required: true, message: '请输入Access Key', trigger: 'blur' }],
  secretKey: [{ required: true, message: '请输入Secret Key', trigger: 'blur' }],
  bucketName: [{ required: true, message: '请输入存储桶名称', trigger: 'blur' }],
}

const fetchData = async () => {
  loading.value = true
  try {
    const { data } = await getMinioConfig()
    Object.assign(form, data)
  } catch { /* handled */ } finally { loading.value = false }
}

const handleSubmit = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    submitLoading.value = true
    try {
      await updateMinioConfig(form)
      ElMessage.success('保存成功')
    } catch { /* handled */ } finally { submitLoading.value = false }
  })
}

const handleTest = async () => {
  try {
    const { data } = await testMinioConfig(form)
    if (data.bucketExists) ElMessage.success('连接成功，存储桶已存在')
    else if (data.bucketCreated) ElMessage.success('连接成功，已自动创建存储桶')
    else ElMessage.success('连接成功')
  } catch { /* handled */ }
}

onMounted(() => fetchData())
</script>

<style scoped lang="scss">
.minio-config-container {
  max-width: 700px;
}

.config-card {
  padding: 28px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;

  h3 {
    font-size: 16px;
    font-weight: 600;
    color: var(--text-primary);
  }
}
</style>
