<template>
  <div class="register-container">
    <div class="bg-glow"></div>
    <div class="bg-glow secondary"></div>

    <div class="register-card">
      <div class="card-header">
        <div class="logo-mark">AI</div>
        <h1 class="title">创建账号</h1>
        <p class="subtitle">开始你的学情分析之旅</p>
      </div>

      <el-form ref="formRef" :model="form" :rules="rules" label-width="0" size="large">
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="用户名 (4-20位)" prefix-icon="User" />
        </el-form-item>

        <el-form-item prop="realName">
          <el-input v-model="form.realName" placeholder="真实姓名" prefix-icon="UserFilled" />
        </el-form-item>

        <el-form-item prop="password">
          <el-input v-model="form.password" type="password" placeholder="密码 (8-20位)" prefix-icon="Lock" show-password />
        </el-form-item>

        <el-form-item prop="confirmPassword">
          <el-input v-model="form.confirmPassword" type="password" placeholder="确认密码" prefix-icon="Lock" show-password />
        </el-form-item>

        <el-form-item prop="phone">
          <el-input v-model="form.phone" placeholder="手机号 (选填)" prefix-icon="Phone" />
        </el-form-item>

        <el-form-item prop="email">
          <el-input v-model="form.email" placeholder="邮箱 (选填)" prefix-icon="Message" />
        </el-form-item>

        <el-form-item prop="captchaCode">
          <div class="captcha-row">
            <el-input v-model="form.captchaCode" placeholder="验证码" prefix-icon="Picture" />
            <img v-if="captchaImage" :src="captchaImage" class="captcha-img" @click="refreshCaptcha" />
            <div v-else class="captcha-img captcha-loading" @click="refreshCaptcha">...</div>
          </div>
        </el-form-item>

        <el-form-item>
          <el-button class="register-btn" :loading="loading" @click="handleRegister">
            {{ loading ? '注册中...' : '注 册' }}
          </el-button>
        </el-form-item>

        <div class="form-footer">
          <span>已有账号？</span>
          <router-link to="/login">立即登录</router-link>
        </div>
      </el-form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { getCaptcha, register } from '@/api/auth'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'

const router = useRouter()

const formRef = ref<FormInstance>()
const loading = ref(false)
const captchaImage = ref('')

const form = reactive({
  username: '',
  realName: '',
  password: '',
  confirmPassword: '',
  phone: '',
  email: '',
  captchaId: '',
  captchaCode: '',
})

const validateConfirmPassword = (_rule: any, value: string, callback: any) => {
  if (value !== form.password) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const rules: FormRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 4, max: 20, message: '用户名长度为4-20位', trigger: 'blur' },
  ],
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 8, max: 20, message: '密码长度为8-20位', trigger: 'blur' },
  ],
  confirmPassword: [
    { required: true, message: '请确认密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' },
  ],
  captchaCode: [{ required: true, message: '请输入验证码', trigger: 'blur' }],
}

const refreshCaptcha = async () => {
  try {
    const { data } = await getCaptcha()
    form.captchaId = data.captchaId
    captchaImage.value = `data:image/png;base64,${data.captchaImage}`
  } catch {
    // ignore
  }
}

const handleRegister = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    loading.value = true
    try {
      await register(form)
      ElMessage.success('注册成功，请登录')
      router.push('/login')
    } catch {
      refreshCaptcha()
    } finally {
      loading.value = false
    }
  })
}

onMounted(() => {
  refreshCaptcha()
})
</script>

<style scoped lang="scss">
.register-container {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--bg-deep);
  padding: 20px;
  position: relative;
  overflow: hidden;
}

.bg-glow {
  position: absolute;
  width: 500px;
  height: 500px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(6, 182, 212, 0.08) 0%, transparent 70%);
  top: -150px;
  left: -100px;
  pointer-events: none;
  animation: float 8s ease-in-out infinite;

  &.secondary {
    background: radial-gradient(circle, rgba(59, 130, 246, 0.08) 0%, transparent 70%);
    top: auto;
    bottom: -150px;
    left: auto;
    right: -100px;
    animation-delay: -4s;
  }
}

@keyframes float {
  0%, 100% { transform: translate(0, 0); }
  50% { transform: translate(30px, -30px); }
}

.register-card {
  width: 100%;
  max-width: 420px;
  background: rgba(255, 255, 255, 0.75);
  backdrop-filter: blur(30px);
  -webkit-backdrop-filter: blur(30px);
  border: 1px solid rgba(59, 130, 246, 0.12);
  border-radius: 24px;
  padding: 36px 32px;
  position: relative;
  z-index: 1;
  box-shadow: 0 8px 40px rgba(59, 130, 246, 0.1);
}

.card-header {
  text-align: center;
  margin-bottom: 30px;
}

.logo-mark {
  width: 52px;
  height: 52px;
  border-radius: 14px;
  background: var(--accent-gradient);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-weight: 800;
  font-size: 18px;
  color: white;
  margin-bottom: 14px;
  letter-spacing: -1px;
  box-shadow: 0 8px 32px rgba(59, 130, 246, 0.25);
}

.title {
  font-size: 24px;
  font-weight: 700;
  background: var(--accent-gradient);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  margin-bottom: 6px;
}

.subtitle {
  font-size: 13px;
  color: var(--text-muted);
}

.captcha-row {
  display: flex;
  gap: 12px;
  width: 100%;

  .captcha-img {
    height: 40px;
    min-width: 120px;
    cursor: pointer;
    border-radius: 10px;
    border: 1px solid rgba(59, 130, 246, 0.12);
    object-fit: cover;
  }

  .captcha-loading {
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 12px;
    color: var(--text-muted);
    background: rgba(59, 130, 246, 0.04);
  }
}

.register-btn {
  width: 100%;
  height: 46px;
  font-size: 15px;
  font-weight: 600;
  border-radius: 12px;
  background: var(--accent-gradient) !important;
  border: none !important;
  color: white !important;
  letter-spacing: 2px;
  transition: all 0.3s ease;

  &:hover {
    box-shadow: 0 8px 32px rgba(59, 130, 246, 0.35);
    transform: translateY(-1px);
  }
}

.form-footer {
  text-align: center;
  font-size: 13px;
  color: var(--text-muted);
  margin-top: 8px;

  a {
    color: var(--accent-primary);
    text-decoration: none;
    font-weight: 500;
    margin-left: 4px;

    &:hover {
      color: var(--accent-secondary);
    }
  }
}
</style>
