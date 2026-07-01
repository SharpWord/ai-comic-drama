<template>
  <div class="login-page">
    <!-- 左侧品牌区 -->
    <div class="brand-panel animate-fade-in-up" :style="{ backgroundImage: `url(${brandBg})` }">
      <div class="brand-content">
        <div class="brand-icon">
          <el-icon :size="64"><PictureFilled /></el-icon>
        </div>
        <h1 class="brand-title">AI漫剧</h1>
        <p class="brand-subtitle">创造属于你的漫剧世界</p>
        <div class="brand-dots">
          <span class="dot"></span>
          <span class="dot"></span>
          <span class="dot"></span>
        </div>
      </div>
    </div>

    <!-- 右侧表单区 -->
    <div class="form-panel">
      <div class="form-card glass">
        <!-- 自定义 Tab 切换 -->
        <div class="form-tabs">
          <button
            class="tab-item"
            :class="{ active: activeTab === 'login' }"
            @click="activeTab = 'login'"
          >
            登录
          </button>
          <button
            class="tab-item"
            :class="{ active: activeTab === 'register' }"
            @click="activeTab = 'register'"
          >
            注册
          </button>
          <div class="tab-indicator" :class="{ right: activeTab === 'register' }"></div>
        </div>

        <!-- 登录表单 -->
        <form
          v-show="activeTab === 'login'"
          class="form-body animate-fade-in-up"
          @submit.prevent="handleLogin"
        >
          <div class="form-group">
            <label class="form-label">用户名</label>
            <el-input
              v-model="loginForm.username"
              placeholder="请输入用户名"
              :prefix-icon="User"
              class="apple-input-el"
              size="large"
            />
          </div>
          <div class="form-group">
            <label class="form-label">密码</label>
            <el-input
              v-model="loginForm.password"
              type="password"
              placeholder="请输入密码"
              :prefix-icon="Lock"
              show-password
              class="apple-input-el"
              size="large"
            />
          </div>
          <button
            type="submit"
            class="apple-btn apple-btn-primary form-submit"
            :disabled="loginLoading"
          >
            <el-icon v-if="loginLoading" class="is-loading"><Loading /></el-icon>
            {{ loginLoading ? '登录中...' : '登录' }}
          </button>
        </form>

        <!-- 注册表单 -->
        <form
          v-show="activeTab === 'register'"
          class="form-body animate-fade-in-up"
          @submit.prevent="handleRegister"
        >
          <div class="form-group">
            <label class="form-label">用户名</label>
            <el-input
              v-model="registerForm.username"
              placeholder="请输入用户名"
              :prefix-icon="User"
              class="apple-input-el"
              size="large"
            />
          </div>
          <div class="form-group">
            <label class="form-label">昵称</label>
            <el-input
              v-model="registerForm.nickname"
              placeholder="请输入昵称"
              :prefix-icon="UserFilled"
              class="apple-input-el"
              size="large"
            />
          </div>
          <div class="form-group">
            <label class="form-label">密码</label>
            <el-input
              v-model="registerForm.password"
              type="password"
              placeholder="请输入密码（至少6位）"
              :prefix-icon="Lock"
              show-password
              class="apple-input-el"
              size="large"
            />
          </div>
          <div class="form-group">
            <label class="form-label">确认密码</label>
            <el-input
              v-model="registerForm.confirmPassword"
              type="password"
              placeholder="请确认密码"
              :prefix-icon="Lock"
              show-password
              class="apple-input-el"
              size="large"
            />
          </div>
          <button
            type="submit"
            class="apple-btn apple-btn-primary form-submit"
            :disabled="registerLoading"
          >
            <el-icon v-if="registerLoading" class="is-loading"><Loading /></el-icon>
            {{ registerLoading ? '注册中...' : '注册' }}
          </button>
        </form>

        <p class="form-footer-text">© 2025 AI漫剧生成平台 · 智能创作 · 无限可能</p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { User, Lock, PictureFilled, UserFilled, Loading } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import wallpaper1 from '@/assets/images/12fb4cce6ec0c9f7d765c745725431fe.jpg'
import wallpaper2 from '@/assets/images/1e0fbd9af8755c27b9cfe2ace6d41021.jpg'
import wallpaper3 from '@/assets/images/5ace208443d08f2519979de0538baa24.jpg'
import wallpaper4 from '@/assets/images/5c98314a469b8d8fe389cd8f4888be65.jpg'
import wallpaper5 from '@/assets/images/94674db827693f303bba3303b03893af.jpg'
import wallpaper6 from '@/assets/images/f5ad93e2234cc78ff9c657195024a1fb.jpg'

const wallpapers = [wallpaper1, wallpaper2, wallpaper3, wallpaper4, wallpaper5, wallpaper6]
const brandBg = wallpapers[Math.floor(Math.random() * wallpapers.length)]

const router = useRouter()
const userStore = useUserStore()

const activeTab = ref('login')
const loginLoading = ref(false)
const registerLoading = ref(false)

const loginForm = reactive({
  username: '',
  password: ''
})

const registerForm = reactive({
  username: '',
  nickname: '',
  password: '',
  confirmPassword: ''
})

const handleLogin = async () => {
  if (!loginForm.username.trim()) {
    ElMessage.warning('请输入用户名')
    return
  }
  if (!loginForm.password) {
    ElMessage.warning('请输入密码')
    return
  }
  loginLoading.value = true
  try {
    await userStore.login(loginForm.username, loginForm.password)
    router.push('/projects')
  } catch (e) {
    // error shown by store
  } finally {
    loginLoading.value = false
  }
}

const handleRegister = async () => {
  if (!registerForm.username.trim()) {
    ElMessage.warning('请输入用户名')
    return
  }
  if (!registerForm.nickname.trim()) {
    ElMessage.warning('请输入昵称')
    return
  }
  if (!registerForm.password) {
    ElMessage.warning('请输入密码')
    return
  }
  if (registerForm.password.length < 6) {
    ElMessage.warning('密码长度至少6位')
    return
  }
  if (registerForm.password !== registerForm.confirmPassword) {
    ElMessage.warning('两次输入的密码不一致')
    return
  }
  registerLoading.value = true
  try {
    await userStore.register(
      registerForm.username,
      registerForm.password,
      registerForm.nickname
    )
    router.push('/projects')
  } catch (e) {
    // error shown by store
  } finally {
    registerLoading.value = false
  }
}
</script>

<style scoped>
.login-page {
  display: flex;
  min-height: 100vh;
  background: var(--bg-primary);
}

/* ===== 左侧品牌区 ===== */
.brand-panel {
  flex: 0 0 40%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #E8F0FE 0%, #F0E6F6 50%, #FCE4EC 100%);
  background-size: cover;
  background-position: center;
  background-repeat: no-repeat;
  position: relative;
  overflow: hidden;
}

.brand-panel::before {
  content: '';
  position: absolute;
  inset: 0;
  background: rgba(255, 255, 255, 0.2);
  z-index: 0;
}

.brand-panel::after {
  content: '';
  position: absolute;
  width: 500px;
  height: 500px;
  border-radius: 50%;
  background: rgba(0, 122, 255, 0.04);
  top: -100px;
  right: -150px;
  z-index: 0;
}

.brand-content {
  text-align: center;
  position: relative;
  z-index: 1;
}

.brand-icon {
  color: var(--apple-blue);
  margin-bottom: var(--space-6);
  animation: floatIcon 3s ease-in-out infinite;
}

@keyframes floatIcon {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-8px); }
}

.brand-title {
  font-size: 48px;
  font-weight: 800;
  color: #000;
  letter-spacing: -0.02em;
  margin-bottom: var(--space-3);
}

.brand-subtitle {
  font-size: 17px;
  color: #000;
  line-height: 1.6;
  letter-spacing: 0.02em;
  margin-bottom: var(--space-10);
}

.brand-dots {
  display: flex;
  gap: var(--space-2);
  justify-content: center;
}

.brand-dots .dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--apple-blue);
  opacity: 0.3;
}

.brand-dots .dot:nth-child(2) {
  opacity: 0.6;
}

.brand-dots .dot:nth-child(3) {
  opacity: 1;
}

/* ===== 右侧表单区 ===== */
.form-panel {
  flex: 0 0 60%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--bg-primary);
  padding: var(--space-10);
}

.form-card {
  width: 100%;
  max-width: 420px;
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(20px) saturate(180%);
  -webkit-backdrop-filter: blur(20px) saturate(180%);
  border-radius: var(--radius-xl);
  padding: var(--space-10) var(--space-8);
  box-shadow: var(--shadow-glass);
  border: 1px solid var(--border-color);
}

/* ===== 自定义 Tab 切换 ===== */
.form-tabs {
  position: relative;
  display: flex;
  margin-bottom: var(--space-8);
}

.tab-item {
  flex: 1;
  padding: var(--space-3) 0;
  font-size: 17px;
  font-weight: 500;
  color: #000;
  background: none;
  border: none;
  cursor: pointer;
  transition: color var(--transition-normal);
  font-family: var(--font-sans);
  -webkit-tap-highlight-color: transparent;
}

.tab-item:hover {
  color: var(--text-secondary);
}

.tab-item.active {
  color: var(--apple-blue);
  font-weight: 600;
}

.tab-indicator {
  position: absolute;
  bottom: 0;
  left: 0;
  width: 50%;
  height: 2px;
  background: var(--apple-blue);
  border-radius: 1px;
  transition: transform var(--transition-normal);
}

.tab-indicator.right {
  transform: translateX(100%);
}

/* ===== 表单 ===== */
.form-body {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}

.form-label {
  font-size: 14px;
  font-weight: 500;
  color: var(--text-secondary);
  padding-left: 2px;
}

/* Element Plus 输入框 Apple 风格覆盖 */
.apple-input-el :deep(.el-input__wrapper) {
  background: var(--bg-tertiary) !important;
  border-radius: var(--radius-sm) !important;
  box-shadow: 0 0 0 1px var(--border-color) inset !important;
  padding: 2px 14px !important;
  transition: all var(--transition-fast) !important;
}

.apple-input-el :deep(.el-input__wrapper:hover) {
  box-shadow: 0 0 0 1px var(--border-color-strong) inset !important;
}

.apple-input-el :deep(.el-input.is-focus .el-input__wrapper) {
  box-shadow: 0 0 0 2px rgba(0, 122, 255, 0.25) inset !important;
  background: var(--bg-secondary) !important;
}

.apple-input-el :deep(.el-input__inner) {
  font-size: 15px !important;
  font-family: var(--font-sans) !important;
  color: var(--text-primary) !important;
}

.apple-input-el :deep(.el-input__inner::placeholder) {
  color: var(--text-placeholder) !important;
}

.apple-input-el :deep(.el-input__prefix-inner) {
  color: var(--text-tertiary) !important;
}

.form-submit {
  width: 100%;
  height: 48px;
  font-size: 17px;
  font-weight: 600;
  margin-top: var(--space-2);
  letter-spacing: 0.04em;
}

.form-footer-text {
  text-align: center;
  margin-top: var(--space-8);
  font-size: 12px;
  color: var(--text-tertiary);
}

/* Loading 旋转动画 */
.is-loading {
  animation: spin 1s linear infinite;
}

@keyframes spin {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

/* 响应式 */
@media (max-width: 768px) {
  .login-page {
    flex-direction: column;
  }

  .brand-panel {
    flex: 0 0 auto;
    padding: var(--space-12) var(--space-6) var(--space-8);
  }

  .brand-title {
    font-size: 36px;
  }

  .brand-icon {
    margin-bottom: var(--space-4);
  }

  .brand-icon :deep(.el-icon) {
    font-size: 48px !important;
  }

  .form-panel {
    flex: 1;
    padding: var(--space-6);
  }

  .form-card {
    padding: var(--space-8) var(--space-6);
  }
}
</style>
