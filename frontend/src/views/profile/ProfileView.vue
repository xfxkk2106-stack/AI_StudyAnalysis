<template>
  <div class="profile-container">
    <div class="page-header">
      <h2>个人中心</h2>
    </div>

    <el-tabs v-model="activeTab">
      <el-tab-pane label="个人信息" name="info">
        <div class="form-card glass-card">
          <el-form ref="infoFormRef" :model="infoForm" :rules="infoRules" label-position="top" style="max-width: 480px">
            <el-form-item label="用户名">
              <el-input :value="userStore.userInfo?.username" disabled />
            </el-form-item>
            <el-form-item label="真实姓名" prop="realName">
              <el-input v-model="infoForm.realName" />
            </el-form-item>
            <el-form-item label="手机号" prop="phone">
              <el-input v-model="infoForm.phone" />
            </el-form-item>
            <el-form-item label="邮箱" prop="email">
              <el-input v-model="infoForm.email" />
            </el-form-item>
            <el-button type="primary" :loading="infoLoading" @click="handleUpdateInfo">保存修改</el-button>
          </el-form>
        </div>
      </el-tab-pane>

      <el-tab-pane label="修改密码" name="password">
        <div class="form-card glass-card">
          <el-form ref="pwdFormRef" :model="pwdForm" :rules="pwdRules" label-position="top" style="max-width: 480px">
            <el-form-item label="原密码" prop="oldPassword">
              <el-input v-model="pwdForm.oldPassword" type="password" show-password />
            </el-form-item>
            <el-form-item label="新密码" prop="newPassword">
              <el-input v-model="pwdForm.newPassword" type="password" show-password />
            </el-form-item>
            <el-form-item label="确认密码" prop="confirmNewPassword">
              <el-input v-model="pwdForm.confirmNewPassword" type="password" show-password />
            </el-form-item>
            <el-button type="primary" :loading="pwdLoading" @click="handleUpdatePassword">修改密码</el-button>
          </el-form>
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useUserStore } from '@/stores/user'
import { updateUserInfo, updatePassword } from '@/api/user'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'

const userStore = useUserStore()

const activeTab = ref('info')
const infoFormRef = ref<FormInstance>()
const pwdFormRef = ref<FormInstance>()
const infoLoading = ref(false)
const pwdLoading = ref(false)

const infoForm = reactive({ realName: '', phone: '', email: '' })
const pwdForm = reactive({ oldPassword: '', newPassword: '', confirmNewPassword: '' })

const infoRules: FormRules = {
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
}

const validateConfirmPassword = (_rule: any, value: string, callback: any) => {
  if (value !== pwdForm.newPassword) callback(new Error('两次输入的密码不一致'))
  else callback()
}

const pwdRules: FormRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 8, max: 20, message: '密码长度为8-20位', trigger: 'blur' },
  ],
  confirmNewPassword: [
    { required: true, message: '请确认新密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' },
  ],
}

const handleUpdateInfo = async () => {
  if (!infoFormRef.value) return
  await infoFormRef.value.validate(async (valid) => {
    if (!valid) return
    infoLoading.value = true
    try {
      await updateUserInfo(infoForm)
      await userStore.fetchUserInfo()
      ElMessage.success('修改成功')
    } catch { /* handled */ } finally { infoLoading.value = false }
  })
}

const handleUpdatePassword = async () => {
  if (!pwdFormRef.value) return
  await pwdFormRef.value.validate(async (valid) => {
    if (!valid) return
    pwdLoading.value = true
    try {
      await updatePassword(pwdForm)
      ElMessage.success('密码修改成功，请重新登录')
      await userStore.logout()
    } catch { /* handled */ } finally { pwdLoading.value = false }
  })
}

onMounted(() => {
  if (userStore.userInfo) {
    infoForm.realName = userStore.userInfo.realName
    infoForm.phone = userStore.userInfo.phone
    infoForm.email = userStore.userInfo.email
  }
})
</script>

<style scoped lang="scss">
.profile-container {
  max-width: 700px;
  margin: 0 auto;
}

.form-card {
  padding: 28px;
  max-width: 540px;
}
</style>
