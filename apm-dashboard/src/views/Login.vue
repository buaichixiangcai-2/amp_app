<template>
  <div class="login-container">
    <div class="login-card">
      <div class="card-header">
        <svg width="40" height="40" viewBox="0 0 40 40" fill="none">
          <rect width="40" height="40" rx="12" fill="url(#lg)"/>
          <path d="M12 20h16M20 12v16M14 14l12 12M26 14l-12 12" stroke="#fff" stroke-width="2" stroke-linecap="round" opacity="0.9"/>
          <defs><linearGradient id="lg" x1="0" y1="0" x2="40" y2="40"><stop stop-color="#3b82f6"/><stop offset="1" stop-color="#6366f1"/></linearGradient></defs>
        </svg>
        <h2>APM Lite</h2>
        <p class="subtitle">{{ isRegister ? '创建新账号' : '登录到性能监控平台' }}</p>
      </div>

      <!-- 登录表单 -->
      <el-form v-if="!isRegister" :model="loginForm" @submit.prevent="handleLogin" ref="loginFormRef" :rules="loginRules" class="login-form">
        <el-form-item prop="username">
          <el-input v-model="loginForm.username" placeholder="用户名" :prefix-icon="User" size="large" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="loginForm.password" type="password" placeholder="密码" :prefix-icon="Lock" size="large" show-password @keyup.enter="handleLogin" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="loading" @click="handleLogin" size="large" class="login-btn">
            {{ loading ? '登录中...' : '登录' }}
          </el-button>
        </el-form-item>
      </el-form>

      <!-- 注册表单 -->
      <el-form v-else :model="registerForm" @submit.prevent="handleRegister" ref="registerFormRef" :rules="registerRules" class="login-form">
        <el-form-item prop="username">
          <el-input v-model="registerForm.username" placeholder="用户名" :prefix-icon="User" size="large" />
        </el-form-item>
        <el-form-item prop="email">
          <el-input v-model="registerForm.email" placeholder="邮箱（选填）" :prefix-icon="Message" size="large" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="registerForm.password" type="password" placeholder="密码（至少 6 位）" :prefix-icon="Lock" size="large" show-password />
        </el-form-item>
        <el-form-item prop="confirmPassword">
          <el-input v-model="registerForm.confirmPassword" type="password" placeholder="确认密码" :prefix-icon="Lock" size="large" show-password @keyup.enter="handleRegister" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="loading" @click="handleRegister" size="large" class="login-btn">
            {{ loading ? '注册中...' : '注册' }}
          </el-button>
        </el-form-item>
      </el-form>

      <div class="switch-mode">
        <template v-if="isRegister">
          已有账号？<a href="#" @click.prevent="isRegister = false">返回登录</a>
        </template>
        <template v-else>
          没有账号？<a href="#" @click.prevent="isRegister = true">注册新账号</a>
        </template>
      </div>

      <p v-if="!isRegister" class="footer-hint">默认账号 admin / admin123</p>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { User, Lock, Message } from '@element-plus/icons-vue'
import { ElNotification } from 'element-plus'
import api from '../utils/api'
import { STORAGE_KEYS } from '../utils/constants'

const router = useRouter()
const loading = ref(false)
const isRegister = ref(false)
const loginFormRef = ref()
const registerFormRef = ref()

const loginForm = reactive({ username: '', password: '' })
const registerForm = reactive({ username: '', email: '', password: '', confirmPassword: '' })

const loginRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const validateConfirmPassword = (rule, value, callback) => {
  if (value !== registerForm.password) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const registerRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 20, message: '用户名长度 3-20 个字符', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码至少 6 位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }
  ]
}

const handleLogin = async () => {
  try { await loginFormRef.value.validate() } catch { return }
  loading.value = true
  try {
    const data = await api.post('/auth/login', loginForm)
    localStorage.setItem(STORAGE_KEYS.ACCESS_TOKEN, data.accessToken)
    localStorage.setItem(STORAGE_KEYS.REFRESH_TOKEN, data.refreshToken)
    localStorage.setItem(STORAGE_KEYS.USERNAME, data.user.username)
    ElNotification({ title: '登录成功', message: '欢迎回来！', type: 'success', duration: 2000 })
    router.push('/dashboard')
  } catch (error) {
    // 拦截器已处理 ElMessage，这里额外弹一个明显的通知
    const msg = error?.response?.data?.msg || error?.message || '用户名或密码错误'
    ElNotification({
      title: '登录失败',
      message: msg,
      type: 'error',
      duration: 4000
    })
  } finally { loading.value = false }
}

const handleRegister = async () => {
  try { await registerFormRef.value.validate() } catch { return }
  loading.value = true
  try {
    await api.post('/auth/register', {
      username: registerForm.username,
      password: registerForm.password,
      email: registerForm.email || undefined
    })
    ElNotification({ title: '注册成功', message: '账号已创建，请登录', type: 'success', duration: 3000 })
    isRegister.value = false
    loginForm.username = registerForm.username
    loginForm.password = ''
  } catch (error) {
    const msg = error?.response?.data?.msg || error?.message || '注册失败'
    ElNotification({ title: '注册失败', message: msg, type: 'error', duration: 4000 })
  } finally { loading.value = false }
}
</script>

<style scoped>
.login-container {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 100vh;
  background: var(--apm-bg);
  padding: 24px;
}

.login-card {
  width: 100%;
  max-width: 380px;
  background: var(--apm-bg-card);
  border: 1px solid var(--apm-border-light);
  border-radius: var(--apm-radius-lg);
  box-shadow: var(--apm-shadow-lg);
  padding: 44px 36px 32px;
  animation: card-enter 0.5s cubic-bezier(0.16, 1, 0.3, 1);
}

@keyframes card-enter {
  from { opacity: 0; transform: translateY(16px) scale(0.98); }
  to { opacity: 1; transform: translateY(0) scale(1); }
}

.card-header {
  text-align: center;
  margin-bottom: 32px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 14px;
}

.card-header h2 {
  font-size: 22px;
  font-weight: 700;
  color: var(--apm-text-primary);
  letter-spacing: -0.02em;
}

.subtitle {
  font-size: 13px;
  color: var(--apm-text-muted);
}

.login-form :deep(.el-input__wrapper) {
  border-radius: var(--apm-radius-sm);
  box-shadow: 0 0 0 1px var(--apm-border) !important;
  padding: 4px 12px;
  transition: var(--apm-transition);
}

.login-form :deep(.el-input__wrapper:hover) {
  box-shadow: 0 0 0 1px var(--apm-text-muted) !important;
}

.login-form :deep(.el-input__wrapper.is-focus) {
  box-shadow: 0 0 0 2px var(--apm-primary) !important;
}

.login-form :deep(.el-input__inner) {
  font-size: 14px;
}

.login-btn {
  width: 100%;
  height: 42px;
  font-size: 14px;
  font-weight: 600;
  border-radius: var(--apm-radius-sm);
}

.switch-mode {
  text-align: center;
  margin-top: 16px;
  font-size: 13px;
  color: var(--apm-text-muted);
}

.switch-mode a {
  color: var(--apm-primary);
  text-decoration: none;
  font-weight: 500;
}

.switch-mode a:hover {
  text-decoration: underline;
}

.footer-hint {
  text-align: center;
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid var(--apm-border-light);
  font-size: 12px;
  color: var(--apm-text-muted);
}
</style>
