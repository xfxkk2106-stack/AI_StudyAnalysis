<template>
  <div class="login-container">
    <!-- 背景光效 -->
    <div class="bg-glow"></div>
    <div class="bg-glow secondary"></div>

    <div class="login-card">
      <div class="card-header">
        <div class="logo-mark">AI</div>
        <h1 class="title">学情分析系统</h1>
        <p class="subtitle">智能分析，精准提升</p>
      </div>

      <el-form ref="formRef" :model="form" :rules="rules" label-width="0" size="large">
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="用户名" prefix-icon="User" />
        </el-form-item>

        <el-form-item prop="password">
          <el-input v-model="form.password" type="password" placeholder="密码" prefix-icon="Lock" show-password />
        </el-form-item>

        <el-form-item prop="captchaCode">
          <div class="captcha-row">
            <el-input v-model="form.captchaCode" placeholder="验证码" prefix-icon="Picture" />
            <img v-if="captchaImage" :src="captchaImage" class="captcha-img" @click="refreshCaptcha" />
            <div v-else class="captcha-img captcha-loading" @click="refreshCaptcha">...</div>
          </div>
        </el-form-item>

        <el-form-item>
          <el-button class="login-btn" :loading="loading" @click="handleLogin">
            {{ loading ? '登录中...' : '登 录' }}
          </el-button>
        </el-form-item>

        <div class="form-footer">
          <span>还没有账号？</span>
          <router-link to="/register">立即注册</router-link>
        </div>
      </el-form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { getCaptcha } from '@/api/auth'
import type { FormInstance, FormRules } from 'element-plus'

const router = useRouter()
const userStore = useUserStore()

const formRef = ref<FormInstance>()
const loading = ref(false)
const captchaImage = ref('')

const form = reactive({
  username: '',
  password: '',
  captchaId: '',
  captchaCode: '',
})

const rules: FormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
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

const handleLogin = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    loading.value = true
    try {
      const result = await userStore.login(form)
      if (result.role === 'ADMIN') {
        router.push('/admin')
      } else {
        router.push('/')
      }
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
.login-container {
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
  background: radial-gradient(circle, rgba(59, 130, 246, 0.1) 0%, transparent 70%);
  top: -150px;
  right: -100px;
  pointer-events: none;
  animation: float 8s ease-in-out infinite;

  &.secondary {
    background: radial-gradient(circle, rgba(6, 182, 212, 0.08) 0%, transparent 70%);
    top: auto;
    bottom: -150px;
    right: auto;
    left: -100px;
    animation-delay: -4s;
  }
}

@keyframes float {
  0%, 100% { transform: translate(0, 0); }
  50% { transform: translate(30px, -30px); }
}

.login-card {
  width: 100%;
  max-width: 400px;
  background: rgba(255, 255, 255, 0.75);
  backdrop-filter: blur(30px);
  -webkit-backdrop-filter: blur(30px);
  border: 1px solid rgba(59, 130, 246, 0.12);
  border-radius: 24px;
  padding: 40px 36px;
  position: relative;
  z-index: 1;
  box-shadow: 0 8px 40px rgba(59, 130, 246, 0.1);
}

.card-header {
  text-align: center;
  margin-bottom: 36px;
}

.logo-mark {
  width: 56px;
  height: 56px;
  border-radius: 16px;
  background: var(--accent-gradient);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-weight: 800;
  font-size: 20px;
  color: white;
  margin-bottom: 16px;
  letter-spacing: -1px;
  box-shadow: 0 8px 32px rgba(59, 130, 246, 0.25);
}

.title {
  font-size: 26px;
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
  letter-spacing: 2px;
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

.login-btn {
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
    transition: color 0.2s;

    &:hover {
      color: var(--accent-secondary);
    }
  }
}
</style>
