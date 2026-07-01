<template>
  <div class="project-page">
    <!-- 顶部导航栏 -->
    <header class="nav-bar">
      <div class="nav-inner">
        <div class="nav-left">
          <span class="nav-title">AI漫剧</span>
        </div>
        <div class="nav-right">
          <!-- 未登录 -->
          <template v-if="!userStore.isLoggedIn">
            <button class="apple-btn apple-btn-ghost" @click="showLoginDialog = true">登录</button>
            <button class="apple-btn apple-btn-primary" @click="openRegister">注册</button>
          </template>
          <!-- 已登录 -->
          <template v-else>
            <div class="nav-user">
              <el-icon :size="18"><User /></el-icon>
              <span>{{ userStore.nickname || userStore.username }}</span>
            </div>
            <button class="apple-btn apple-btn-ghost nav-setting" @click="showApiKeyDialog = true">
              <el-icon :size="16"><Setting /></el-icon>
              设置Key
            </button>
            <button class="apple-btn apple-btn-ghost nav-logout" @click="handleLogout">
              <el-icon :size="16"><SwitchButton /></el-icon>
              退出
            </button>
          </template>
        </div>
      </div>
    </header>

    <!-- ========== 未登录：Landing 页 ========== -->
    <template v-if="!userStore.isLoggedIn">
      <main class="landing-page" :style="{ backgroundImage: `url(${landingBg})` }">
        <div class="landing-hero">
          <h1 class="hero-title">AI漫剧生成平台</h1>
          <p class="hero-subtitle">
            一键将故事文本转化为 AI 驱动的漫画视频 · 智能角色提取 · 分镜拆分 · 三视图生成 · 视频合成
          </p>
          <div class="hero-actions">
            <button class="apple-btn apple-btn-primary hero-btn" @click="openRegister">
              <el-icon :size="18"><Plus /></el-icon>
              免费注册
            </button>
            <button class="apple-btn apple-btn-secondary hero-btn" @click="showLoginDialog = true">
              已有账号，去登录
            </button>
          </div>
        </div>

        <div class="landing-footer-text">
          接入 22 家 AI 厂商 · 文本 / 图片 / 视频独立配置 · 全程 AI 驱动
        </div>
      </main>
    </template>

    <!-- ========== 已登录：项目列表 ========== -->
    <template v-else>
      <main class="page-content">
        <!-- 标题区 -->
        <div class="content-header">
          <div class="header-text">
            <h1 class="page-title">我的项目</h1>
            <p class="page-subtitle">管理您的 AI 漫剧项目</p>
          </div>
          <div class="header-actions">
            <div class="search-box">
              <el-icon class="search-icon"><Search /></el-icon>
              <el-input
                v-model="searchQuery"
                placeholder="搜索项目..."
                class="search-input"
                size="large"
                clearable
              />
            </div>
            <button class="apple-btn apple-btn-primary create-btn" @click="showCreateDialog = true">
              <el-icon><Plus /></el-icon>
              创建项目
            </button>
          </div>
        </div>

        <!-- 加载状态 -->
        <div v-if="loading" class="state-panel">
          <el-icon :size="32" class="state-icon is-loading-spin"><Loading /></el-icon>
          <p class="state-text">加载中...</p>
        </div>

        <!-- 空状态 -->
        <div v-else-if="filteredProjects.length === 0 && !searchQuery" class="state-panel">
          <el-icon :size="64" class="state-icon-empty"><FolderOpened /></el-icon>
          <p class="state-title">还没有任何项目</p>
          <p class="state-desc">创建您的第一个 AI 漫剧项目，开启创作之旅</p>
          <button class="apple-btn apple-btn-primary" @click="showCreateDialog = true">
            <el-icon><Plus /></el-icon>
            创建第一个项目
          </button>
        </div>

        <!-- 搜索无结果 -->
        <div v-else-if="filteredProjects.length === 0" class="state-panel">
          <el-icon :size="48" class="state-icon-empty"><Search /></el-icon>
          <p class="state-title">未找到匹配的项目</p>
          <p class="state-desc">试试其他关键词</p>
        </div>

        <!-- 项目卡片网格 -->
        <div v-else class="project-grid">
          <div
            v-for="project in filteredProjects"
            :key="project.id"
            class="apple-card project-card"
            @click="goToProject(project.id)"
          >
            <div class="card-cover">
              <el-image
                v-if="project.coverUrl"
                :src="project.coverUrl"
                fit="cover"
                class="cover-image"
              >
                <template #error>
                  <div class="cover-placeholder">
                    <span class="cover-placeholder-emoji">🎬</span>
                  </div>
                </template>
              </el-image>
              <div v-else class="cover-placeholder">
                <span class="cover-placeholder-emoji">🎬</span>
              </div>
              <span class="card-status" :class="statusClass(project.status)">{{ statusLabel(project.status) }}</span>
            </div>
            <div class="card-body">
              <span class="card-style-label">{{ project.styleLabel || project.style }}</span>
              <h3 class="card-title">{{ project.title }}</h3>
              <p class="card-desc">{{ project.description || '暂无描述' }}</p>
              <div class="card-stats" v-if="project.chapterCount > 0">
                <div class="stat-item">
                  <span class="stat-num">{{ project.chapterCount }}</span>
                  <span class="stat-label">章节</span>
                </div>
                <div class="stat-item">
                  <span class="stat-num">{{ project.sceneCount || 0 }}</span>
                  <span class="stat-label">分镜</span>
                </div>
                <div class="stat-item">
                  <span class="stat-num">{{ project.completedVideos || 0 }}</span>
                  <span class="stat-label">视频</span>
                </div>
              </div>
              <div v-if="project.sceneCount > 0" class="card-progress">
                <el-progress
                  :percentage="Math.round((project.completedVideos || 0) / project.sceneCount * 100)"
                  :stroke-width="3"
                  :color="progressColor(project)"
                />
              </div>
              <div class="card-footer">
                <div class="card-meta-left">
                  <span class="card-time">{{ formatTime(project.createTime) }}</span>
                </div>
                <button class="apple-btn apple-btn-danger card-delete" @click.stop="handleDelete(project)">
                  <el-icon :size="16"><Delete /></el-icon>
                </button>
              </div>
            </div>
          </div>
        </div>
      </main>
    </template>

    <!-- ═══════════ 登录/注册弹窗 ═══════════ -->
    <el-dialog
      v-model="showLoginDialog"
      :title="authTab === 'login' ? '欢迎回来' : '创建账号'"
      width="440px"
      destroy-on-close
      class="apple-dialog auth-dialog"
    >
      <!-- Tab 切换 -->
      <div class="auth-tabs">
        <button class="auth-tab" :class="{ active: authTab === 'login' }" @click="switchAuthTab('login')">
          登录
        </button>
        <button class="auth-tab" :class="{ active: authTab === 'register' }" @click="switchAuthTab('register')">
          注册
        </button>
      </div>

      <!-- 登录表单 -->
      <form v-if="authTab === 'login'" class="auth-form" @submit.prevent="handleLogin">
        <div class="form-group">
          <label class="form-label">用户名</label>
          <el-input v-model="loginForm.username" placeholder="请输入用户名"
            :prefix-icon="User" class="apple-input-el" size="large" clearable />
        </div>
        <div class="form-group">
          <label class="form-label">密码</label>
          <el-input v-model="loginForm.password" type="password" show-password
            placeholder="请输入密码" :prefix-icon="Lock" class="apple-input-el" size="large" />
        </div>
        <button type="submit" class="apple-btn apple-btn-primary auth-submit" :disabled="loginLoading">
          <el-icon v-if="loginLoading" class="is-loading-spin"><Loading /></el-icon>
          {{ loginLoading ? '登录中...' : '登录' }}
        </button>
        <p class="auth-switch-text">
          还没有账号？
          <span class="auth-switch-link" @click="switchAuthTab('register')">立即注册</span>
        </p>
      </form>

      <!-- 注册表单 -->
      <form v-if="authTab === 'register'" class="auth-form" @submit.prevent="handleRegister">
        <div class="form-group">
          <label class="form-label">用户名 <span class="form-required">*</span></label>
          <el-input v-model="registerForm.username" placeholder="4-20个字符，字母开头"
            :prefix-icon="User" class="apple-input-el" size="large" clearable
            :class="{ 'input-error': regErrors.username }"
            @input="clearRegError('username')" />
          <p v-if="regErrors.username" class="form-error-text">{{ regErrors.username }}</p>
        </div>
        <div class="form-group">
          <label class="form-label">密码 <span class="form-required">*</span></label>
          <el-input v-model="registerForm.password" type="password" show-password
            placeholder="至少 6 位，建议包含字母和数字"
            :prefix-icon="Lock" class="apple-input-el" size="large"
            :class="{ 'input-error': regErrors.password }"
            @input="onPasswordInput" />
          <p v-if="regErrors.password" class="form-error-text">{{ regErrors.password }}</p>
          <!-- 密码强度指示 -->
          <div v-if="registerForm.password" class="password-strength">
            <div class="strength-bar">
              <div class="strength-fill" :style="{ width: passwordStrengthPct + '%' }"
                :class="'strength-' + passwordStrengthLevel"></div>
            </div>
            <span class="strength-label" :class="'text-' + passwordStrengthLevel">
              {{ passwordStrengthText }}
            </span>
          </div>
        </div>
        <div class="form-group">
          <label class="form-label">确认密码 <span class="form-required">*</span></label>
          <el-input v-model="registerForm.confirmPassword" type="password" show-password
            placeholder="再次输入密码" :prefix-icon="Lock" class="apple-input-el" size="large"
            :class="{ 'input-error': regErrors.confirmPassword }"
            @input="clearRegError('confirmPassword')" />
          <p v-if="regErrors.confirmPassword" class="form-error-text">{{ regErrors.confirmPassword }}</p>
        </div>
        <button type="submit" class="apple-btn apple-btn-primary auth-submit" :disabled="registerLoading">
          <el-icon v-if="registerLoading" class="is-loading-spin"><Loading /></el-icon>
          {{ registerLoading ? '注册中...' : '注册' }}
        </button>
        <p class="auth-switch-text">
          已有账号？
          <span class="auth-switch-link" @click="switchAuthTab('login')">去登录</span>
        </p>
      </form>
    </el-dialog>

    <!-- 创建对话框 -->
    <el-dialog v-model="showCreateDialog" title="创建新项目" width="520px" destroy-on-close class="apple-dialog">
      <el-form ref="createFormRef" :model="createForm" :rules="createRules" label-position="top" size="large">
        <el-form-item label="项目标题" prop="title">
          <el-input v-model="createForm.title" placeholder="请输入项目标题" />
        </el-form-item>
        <el-form-item label="项目描述" prop="description">
          <el-input v-model="createForm.description" type="textarea" :rows="2" placeholder="请输入项目描述（可选）" />
        </el-form-item>
        <el-form-item label="风格" prop="style">
          <el-select v-model="createForm.style" placeholder="选择漫画风格" style="width: 100%">
            <el-option v-for="s in styleOptions" :key="s.code" :label="s.label" :value="s.code" />
          </el-select>
        </el-form-item>
        <el-form-item label="剧情大纲" prop="outline">
          <el-input v-model="createForm.outline" type="textarea" :rows="5" placeholder="请输入剧情大纲，描述故事的主要情节..." />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <button class="apple-btn apple-btn-secondary" @click="showCreateDialog = false">取消</button>
          <button class="apple-btn apple-btn-primary" :disabled="creating" @click="handleCreate">
            <el-icon v-if="creating" class="is-loading-spin"><Loading /></el-icon>
            {{ creating ? '创建中...' : '创建项目' }}
          </button>
        </div>
      </template>
    </el-dialog>

    <!-- AI 配置对话框 -->
    <el-dialog v-model="showApiKeyDialog" title="AI 配置" width="600px" destroy-on-close class="apple-dialog" @opened="onConfigDialogOpen">
      <div class="config-sections">
        <el-alert v-if="!hasSavedKey" title="三个分类各自独立配置，每个厂商需自己的 API Key"
          type="warning" :closable="false" show-icon style="margin-bottom:14px" />
        <el-alert v-if="textHasKey || imageHasKey || videoHasKey"
          title="检测到已保存的 Key（脱敏显示），修改厂商或模型后需重新保存"
          type="success" :closable="false" show-icon style="margin-bottom:14px" />

        <div class="config-category">
          <span class="cat-badge cat-badge-text">文本生成</span>
          <span class="cat-desc">AI 解析角色 + 拆分分镜（14 家厂商可选）</span>
        </div>
        <div class="config-field">
          <label class="field-label">API Key <span style="color:var(--apple-red)">*</span>
            <span v-if="textHasKey" class="key-saved-tag">已保存</span>
          </label>
          <el-input v-model="configForm.textKey" type="password" show-password
            :placeholder="textPlaceholder" size="large" clearable />
        </div>
        <div class="config-field">
          <label class="field-label">厂商</label>
          <el-select v-model="configForm.textProvider" filterable placeholder="搜索厂商"
            style="width:100%" @change="onProviderChange('TEXT')">
            <el-option v-for="p in textProviders" :key="p.code"
              :label="p.name + '  ' + p.nameEn" :value="p.code" />
          </el-select>
        </div>
        <div v-if="selectedTextProv" class="config-field" style="margin-bottom:0">
          <label class="field-label">模型</label>
          <el-select v-model="configForm.textModel" filterable allow-create
            placeholder="选择或输入模型名" style="width:100%">
            <el-option v-for="m in selectedTextProv.models" :key="m" :label="m" :value="m" />
          </el-select>
        </div>

        <div class="config-category">
          <span class="cat-badge cat-badge-image">图片生成</span>
          <span class="cat-desc">角色三视图（目前仅智谱 CogView-4 可用）</span>
        </div>
        <div class="config-field">
          <label class="field-label">API Key <span style="color:var(--apple-red)">*</span>
            <span v-if="imageHasKey" class="key-saved-tag">已保存</span>
          </label>
          <el-input v-model="configForm.imageKey" type="password" show-password
            :placeholder="imagePlaceholder" size="large" clearable />
        </div>
        <div class="config-field">
          <label class="field-label">厂商</label>
          <el-select v-model="configForm.imageProvider" filterable placeholder="搜索厂商"
            style="width:100%" @change="onProviderChange('IMAGE')">
            <el-option v-for="p in imageProviders" :key="p.code"
              :label="p.name + '  ' + p.nameEn" :value="p.code" />
          </el-select>
        </div>
        <div v-if="selectedImageProv" class="config-field" style="margin-bottom:0">
          <label class="field-label">模型</label>
          <el-select v-model="configForm.imageModel" filterable allow-create
            placeholder="选择或输入模型名" style="width:100%">
            <el-option v-for="m in selectedImageProv.models" :key="m" :label="m" :value="m" />
          </el-select>
        </div>

        <div class="config-category">
          <span class="cat-badge cat-badge-video">视频生成</span>
          <span class="cat-desc">逐分镜视频（目前仅智谱 CogVideoX 可用）</span>
        </div>
        <div class="config-field">
          <label class="field-label">API Key <span style="color:var(--apple-red)">*</span>
            <span v-if="videoHasKey" class="key-saved-tag">已保存</span>
          </label>
          <el-input v-model="configForm.videoKey" type="password" show-password
            :placeholder="videoPlaceholder" size="large" clearable />
        </div>
        <div class="config-field">
          <label class="field-label">厂商</label>
          <el-select v-model="configForm.videoProvider" filterable placeholder="搜索厂商"
            style="width:100%" @change="onProviderChange('VIDEO')">
            <el-option v-for="p in videoProviders" :key="p.code"
              :label="p.name + '  ' + p.nameEn" :value="p.code" />
          </el-select>
        </div>
        <div v-if="selectedVideoProv" class="config-field" style="margin-bottom:0">
          <label class="field-label">模型</label>
          <el-select v-model="configForm.videoModel" filterable allow-create
            placeholder="选择或输入模型名" style="width:100%">
            <el-option v-for="m in selectedVideoProv.models" :key="m" :label="m" :value="m" />
          </el-select>
        </div>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <button class="apple-btn apple-btn-secondary" @click="showApiKeyDialog = false">关闭</button>
          <button class="apple-btn apple-btn-primary" @click="saveConfig">保存配置</button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { listProjects, createProject, deleteProject } from '@/api/project'
import { getStyleOptions } from '@/api/generation'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  User, SwitchButton, Plus, FolderOpened, Loading, Delete, Search, Setting,
  Lock
} from '@element-plus/icons-vue'
import { getProviders } from '@/api/auth'
import wallpaper1 from '@/assets/images/12fb4cce6ec0c9f7d765c745725431fe.jpg'
import wallpaper2 from '@/assets/images/1e0fbd9af8755c27b9cfe2ace6d41021.jpg'
import wallpaper3 from '@/assets/images/5ace208443d08f2519979de0538baa24.jpg'
import wallpaper4 from '@/assets/images/5c98314a469b8d8fe389cd8f4888be65.jpg'
import wallpaper5 from '@/assets/images/94674db827693f303bba3303b03893af.jpg'
import wallpaper6 from '@/assets/images/f5ad93e2234cc78ff9c657195024a1fb.jpg'

const wallpapers = [wallpaper1, wallpaper2, wallpaper3, wallpaper4, wallpaper5, wallpaper6]
const landingBg = wallpapers[Math.floor(Math.random() * wallpapers.length)]

const router = useRouter()
const userStore = useUserStore()

// ===== 登录/注册弹窗 =====
const showLoginDialog = ref(false)
const authTab = ref('login')
const loginLoading = ref(false)
const registerLoading = ref(false)

const loginForm = reactive({ username: '', password: '' })
const registerForm = reactive({ username: '', password: '', confirmPassword: '' })

// 注册表单实时错误提示
const regErrors = reactive({ username: '', password: '', confirmPassword: '' })

const clearRegError = (field) => { regErrors[field] = '' }

const switchAuthTab = (tab) => {
  authTab.value = tab
  Object.keys(regErrors).forEach(k => regErrors[k] = '')
}

const openRegister = () => {
  authTab.value = 'register'
  showLoginDialog.value = true
}

// 密码强度
const passwordStrengthPct = computed(() => {
  const pwd = registerForm.password
  if (!pwd) return 0
  let score = Math.min(pwd.length * 15, 60)
  if (/[a-z]/.test(pwd) && /[A-Z]/.test(pwd)) score += 10
  if (/\d/.test(pwd)) score += 10
  if (/[^a-zA-Z0-9]/.test(pwd)) score += 10
  if (/[a-zA-Z]/.test(pwd) && /\d/.test(pwd) && pwd.length >= 8) score += 10
  return Math.min(score, 100)
})

const passwordStrengthLevel = computed(() => {
  const pct = passwordStrengthPct.value
  if (pct >= 80) return 'strong'
  if (pct >= 50) return 'medium'
  if (pct > 0) return 'weak'
  return ''
})

const passwordStrengthText = computed(() => {
  const map = { strong: '强', medium: '中', weak: '弱' }
  return map[passwordStrengthLevel.value] || ''
})

const onPasswordInput = () => {
  regErrors.password = ''
  if (registerForm.confirmPassword && registerForm.password !== registerForm.confirmPassword) {
    regErrors.confirmPassword = '两次输入的密码不一致'
  } else {
    regErrors.confirmPassword = ''
  }
}

const validateRegister = () => {
  let valid = true
  Object.keys(regErrors).forEach(k => regErrors[k] = '')

  if (!registerForm.username.trim()) {
    regErrors.username = '请输入用户名'; valid = false
  } else if (!/^[a-zA-Z]/.test(registerForm.username)) {
    regErrors.username = '用户名需以字母开头'; valid = false
  } else if (registerForm.username.length < 4 || registerForm.username.length > 20) {
    regErrors.username = '用户名需 4-20 个字符'; valid = false
  }

  if (!registerForm.password) {
    regErrors.password = '请输入密码'; valid = false
  } else if (registerForm.password.length < 6) {
    regErrors.password = '密码至少 6 位'; valid = false
  }

  if (registerForm.password !== registerForm.confirmPassword) {
    regErrors.confirmPassword = '两次输入的密码不一致'; valid = false
  }
  if (!registerForm.confirmPassword) {
    regErrors.confirmPassword = '请确认密码'; valid = false
  }

  return valid
}

const handleLogin = async () => {
  if (!loginForm.username.trim()) { ElMessage.warning('请输入用户名'); return }
  if (!loginForm.password) { ElMessage.warning('请输入密码'); return }
  loginLoading.value = true
  try {
    await userStore.login(loginForm.username, loginForm.password)
    loginForm.username = ''; loginForm.password = ''
    showLoginDialog.value = false
    fetchProjects()
  } catch (e) { /* store shows error */ }
  finally { loginLoading.value = false }
}

const handleRegister = async () => {
  if (!validateRegister()) return
  registerLoading.value = true
  try {
    await userStore.register(registerForm.username, registerForm.password)
    registerForm.username = ''
    registerForm.password = ''; registerForm.confirmPassword = ''
    showLoginDialog.value = false
    fetchProjects()
  } catch (e) { /* store shows error */ }
  finally { registerLoading.value = false }
}

// ===== 项目列表 =====
const projects = ref([])
const loading = ref(false)
const showCreateDialog = ref(false)
const creating = ref(false)
const createFormRef = ref(null)
const searchQuery = ref('')
const showApiKeyDialog = ref(false)
const hasSavedKey = ref(false)
const textHasKey = ref(false)
const imageHasKey = ref(false)
const videoHasKey = ref(false)
const configForm = reactive({
  textKey: '', textProvider: 'zhipu', textBaseUrl: '', textModel: '',
  imageKey: '', imageProvider: 'zhipu-img', imageModel: '',
  videoKey: '', videoProvider: 'zhipu-video', videoModel: ''
})
const styleOptions = ref([])
const textProviders = ref([])
const imageProviders = ref([])
const videoProviders = ref([])

const findProv = (list, code) => list.value.find(p => p.code === code)
const selectedTextProv = computed(() => findProv(textProviders, configForm.textProvider))
const selectedImageProv = computed(() => findProv(imageProviders, configForm.imageProvider))
const selectedVideoProv = computed(() => findProv(videoProviders, configForm.videoProvider))

const textPlaceholder = computed(() => {
  const p = selectedTextProv.value; return p ? `粘贴 ${p.name} 的 API Key` : '粘贴文本厂商 API Key'
})
const imagePlaceholder = computed(() => {
  const p = selectedImageProv.value; return p ? `粘贴 ${p.name} 的 API Key` : '粘贴图片厂商 API Key'
})
const videoPlaceholder = computed(() => {
  const p = selectedVideoProv.value; return p ? `粘贴 ${p.name} 的 API Key` : '粘贴视频厂商 API Key'
})

const statusMap = { DRAFT: '草稿', GENERATING: '生成中', COMPLETED: '已完成', FAILED: '失败' }
const statusClassMap = { DRAFT: 'apple-tag-draft', GENERATING: 'apple-tag-generating', COMPLETED: 'apple-tag-completed', FAILED: 'apple-tag-failed' }
const statusLabel = (status) => statusMap[status] || '草稿'
const statusClass = (status) => statusClassMap[status] || 'apple-tag-draft'

const progressColor = (project) => {
  const pct = project.sceneCount > 0 ? (project.completedVideos || 0) / project.sceneCount : 0
  if (pct >= 1) return '#34C759'
  if (pct >= 0.5) return '#FF9500'
  return '#007AFF'
}

const createForm = reactive({ title: '', description: '', style: 'japanese', outline: '' })
const createRules = {
  title: [{ required: true, message: '请输入项目标题', trigger: 'blur' }],
  style: [{ required: true, message: '请选择风格', trigger: 'change' }],
  outline: [{ required: true, message: '请输入剧情大纲', trigger: 'blur' }]
}

const filteredProjects = computed(() => {
  if (!searchQuery.value.trim()) return projects.value
  const q = searchQuery.value.toLowerCase()
  return projects.value.filter(p =>
    p.title?.toLowerCase().includes(q) ||
    p.description?.toLowerCase().includes(q) ||
    p.style?.toLowerCase().includes(q)
  )
})

const formatTime = (time) => {
  if (!time) return ''
  const d = new Date(time)
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

const fetchProjects = async () => {
  loading.value = true
  try {
    const res = await listProjects()
    projects.value = res.data || []
  } catch (e) {
    // silently fail for unauthenticated users
  } finally {
    loading.value = false
  }
}

const handleCreate = async () => {
  if (!createFormRef.value) return
  await createFormRef.value.validate(async (valid) => {
    if (!valid) return
    creating.value = true
    try {
      await createProject({ ...createForm })
      ElMessage.success('项目创建成功')
      showCreateDialog.value = false
      createForm.title = ''; createForm.description = ''
      createForm.style = 'japanese'; createForm.outline = ''
      await fetchProjects()
    } catch (e) { ElMessage.error('创建项目失败') }
    finally { creating.value = false }
  })
}

const handleDelete = async (project) => {
  try {
    await ElMessageBox.confirm(`确定要删除项目「${project.title}」吗？此操作不可恢复。`, '确认删除', {
      confirmButtonText: '确定删除', cancelButtonText: '取消', type: 'warning'
    })
    await deleteProject(project.id)
    ElMessage.success('删除成功')
    await fetchProjects()
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') ElMessage.error('删除失败')
  }
}

const goToProject = (id) => { router.push(`/project/${id}`) }

const handleLogout = () => {
  userStore.logout()
  router.push('/')
}

const onConfigDialogOpen = async () => {
  await userStore.fetchApiConfig()
  const c = userStore.apiConfig
  hasSavedKey.value = c.hasKey
  textHasKey.value = c.textHasKey; imageHasKey.value = c.imageHasKey; videoHasKey.value = c.videoHasKey
  configForm.textKey = ''; configForm.textProvider = c.textProvider || 'zhipu'
  configForm.textBaseUrl = c.textBaseUrl || ''; configForm.textModel = c.textModel || ''
  configForm.imageKey = ''; configForm.imageProvider = c.imageProvider || 'zhipu-img'
  configForm.imageModel = c.imageModel || ''
  configForm.videoKey = ''; configForm.videoProvider = c.videoProvider || 'zhipu-video'
  configForm.videoModel = c.videoModel || ''
}

const onProviderChange = (cat) => {
  if (cat === 'TEXT') { const prov = findProv(textProviders, configForm.textProvider); if (prov) configForm.textModel = prov.defaultModel }
  else if (cat === 'IMAGE') { const prov = findProv(imageProviders, configForm.imageProvider); if (prov) configForm.imageModel = prov.defaultModel }
  else { const prov = findProv(videoProviders, configForm.videoProvider); if (prov) configForm.videoModel = prov.defaultModel }
}

const saveConfig = async () => {
  const data = {}
  if (configForm.textKey.trim()) data.textKey = configForm.textKey.trim()
  if (configForm.imageKey.trim()) data.imageKey = configForm.imageKey.trim()
  if (configForm.videoKey.trim()) data.videoKey = configForm.videoKey.trim()
  data.textProvider = configForm.textProvider
  if (configForm.textBaseUrl.trim()) data.textBaseUrl = configForm.textBaseUrl.trim()
  if (configForm.textModel.trim()) data.textModel = configForm.textModel.trim()
  data.imageProvider = configForm.imageProvider
  if (configForm.imageModel.trim()) data.imageModel = configForm.imageModel.trim()
  data.videoProvider = configForm.videoProvider
  if (configForm.videoModel.trim()) data.videoModel = configForm.videoModel.trim()
  try {
    await userStore.saveApiConfig(data)
    hasSavedKey.value = true
    textHasKey.value = !!configForm.textKey.trim()
    imageHasKey.value = !!configForm.imageKey.trim()
    videoHasKey.value = !!configForm.videoKey.trim()
    showApiKeyDialog.value = false
  } catch (e) { /* */ }
}

// 监听已登录状态，自动拉取项目列表
watch(() => userStore.isLoggedIn, (val) => {
  if (val) fetchProjects()
})

onMounted(async () => {
  if (userStore.isLoggedIn) {
    fetchProjects()
    await userStore.fetchApiConfig()
    const c = userStore.apiConfig
    hasSavedKey.value = c.hasKey
    textHasKey.value = c.textHasKey; imageHasKey.value = c.imageHasKey; videoHasKey.value = c.videoHasKey
  }
  try { const res = await getStyleOptions(); styleOptions.value = res.data || [] } catch (e) { /* */ }
  try {
    const res = await getProviders()
    if (res.data) {
      textProviders.value = res.data.TEXT || []
      imageProviders.value = res.data.IMAGE || []
      videoProviders.value = res.data.VIDEO || []
    }
  } catch (e) { /* */ }
})
</script>

<style scoped>
.project-page {
  min-height: 100vh;
  background: var(--bg-primary);
}

/* ===== 导航栏 ===== */
.nav-bar {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  z-index: 100;
  background: rgba(255, 255, 255, 0.6);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  border-bottom: 1px solid rgba(0, 0, 0, 0.08);
}

.nav-inner {
  max-width: 1300px;
  margin: 0 auto;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 var(--space-6);
  height: 56px;
}

.nav-left {
  display: flex;
  align-items: center;
  gap: var(--space-2);
}

.nav-logo {
  color: var(--apple-blue);
}

.nav-title {
  font-size: 18px;
  font-weight: 600;
  color: var(--text-primary);
  letter-spacing: -0.01em;
}

.nav-right {
  display: flex;
  align-items: center;
  gap: var(--space-3);
}

.nav-user {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  font-size: 13px;
  color: var(--text-secondary);
  padding: 4px 10px;
  background: #f5f5f5;
  border-radius: 6px;
}

.nav-logout {
  font-size: 14px !important;
  padding: 6px 14px !important;
}

/* ===== Landing 页 ===== */
.landing-page {
  position: fixed;
  inset: 0;
  z-index: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background-size: cover;
  background-position: center;
  background-repeat: no-repeat;
}

.landing-page::before {
  content: '';
  position: absolute;
  inset: 0;
  background: rgba(255, 255, 255, 0.25);
  backdrop-filter: blur(2px);
  -webkit-backdrop-filter: blur(2px);
}

.landing-hero {
  text-align: center;
  padding: 120px var(--space-6) 80px;
  max-width: 600px;
  position: relative;
  z-index: 1;
}

.hero-title {
  font-size: 36px;
  font-weight: 700;
  color: #000;
  letter-spacing: -0.02em;
  margin-bottom: var(--space-4);
}

.hero-subtitle {
  font-size: 14px;
  color: #000;
  line-height: 1.7;
  margin-bottom: var(--space-8);
}

.hero-actions {
  display: flex;
  gap: var(--space-3);
  justify-content: center;
  flex-wrap: wrap;
}

.hero-btn {
  font-size: 15px !important;
  padding: 10px 24px !important;
  font-weight: 500;
}

.landing-footer-text {
  padding: var(--space-6) var(--space-6);
  font-size: 12px;
  color: #000;
  text-align: center;
  position: relative;
  z-index: 1;
}

/* ===== 登录/注册弹窗 ===== */
.auth-dialog :deep(.el-dialog__header) {
  padding-bottom: 4px !important;
}

.auth-tabs {
  display: flex;
  margin-bottom: var(--space-5);
  border-bottom: 1px solid #eee;
}

.auth-tab {
  flex: 1;
  padding: var(--space-3) 0;
  font-size: 15px;
  font-weight: 500;
  color: var(--text-tertiary);
  background: none;
  border: none;
  cursor: pointer;
  transition: color 0.2s;
  font-family: var(--font-sans);
  border-bottom: 2px solid transparent;
  margin-bottom: -1px;
}

.auth-tab:hover {
  color: var(--text-secondary);
}

.auth-tab.active {
  color: var(--apple-blue);
  font-weight: 600;
  border-bottom-color: var(--apple-blue);
}

.auth-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}

.auth-submit {
  width: 100%;
  height: 46px;
  font-size: 16px;
  font-weight: 600;
  margin-top: var(--space-2);
}

.auth-switch-text {
  text-align: center;
  font-size: 13px;
  color: var(--text-tertiary);
  margin-top: var(--space-2);
}

.auth-switch-link {
  color: var(--apple-blue);
  font-weight: 500;
  cursor: pointer;
  transition: opacity 0.2s;
}

.auth-switch-link:hover {
  opacity: 0.7;
}

/* 注册表单错误 */
.form-required {
  color: var(--apple-red);
}

.form-error-text {
  font-size: 12px;
  color: var(--apple-red);
  margin-top: 2px;
  padding-left: 2px;
}

.input-error :deep(.el-input__wrapper) {
  box-shadow: 0 0 0 1px var(--apple-red) inset !important;
}

/* 密码强度指示 */
.password-strength {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  margin-top: 4px;
}

.strength-bar {
  flex: 1;
  height: 3px;
  background: var(--border-color);
  border-radius: 2px;
  overflow: hidden;
}

.strength-fill {
  height: 100%;
  border-radius: 2px;
  transition: width 0.3s ease, background 0.3s ease;
}

.strength-weak {
  background: var(--apple-red);
}

.strength-medium {
  background: var(--apple-orange);
}

.strength-strong {
  background: var(--apple-green);
}

.strength-label {
  font-size: 11px;
  font-weight: 600;
}

.text-weak {
  color: var(--apple-red);
}

.text-medium {
  color: var(--apple-orange);
}

.text-strong {
  color: var(--apple-green);
}

/* ===== 项目列表 ===== */
.page-content {
  max-width: 1300px;
  margin: 0 auto;
  padding: 88px var(--space-6) var(--space-12);
}

.content-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: var(--space-8);
  gap: var(--space-6);
}

.header-text {
  flex-shrink: 0;
}

.page-title {
  font-size: 28px;
  font-weight: 700;
  color: var(--text-primary);
  margin-bottom: var(--space-1);
  letter-spacing: -0.02em;
}

.page-subtitle {
  font-size: 14px;
  color: var(--text-secondary);
}

.header-actions {
  display: flex;
  align-items: center;
  gap: var(--space-3);
}

.search-box {
  position: relative;
  flex-shrink: 0;
}

.search-icon {
  position: absolute;
  left: 14px;
  top: 50%;
  transform: translateY(-50%);
  color: var(--text-tertiary);
  z-index: 1;
  font-size: 16px;
}

.search-input {
  width: 240px;
}

.search-input :deep(.el-input__wrapper) {
  padding-left: 36px !important;
}

.create-btn {
  white-space: nowrap;
}

.state-panel {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: var(--space-16) var(--space-6);
  text-align: center;
  gap: var(--space-3);
}

.state-icon {
  color: var(--text-tertiary);
}

.state-icon-empty {
  color: var(--text-placeholder);
}

.state-text {
  font-size: 15px;
  color: var(--text-secondary);
}

.state-title {
  font-size: 18px;
  font-weight: 600;
  color: var(--text-primary);
  margin-top: var(--space-2);
}

.state-desc {
  font-size: 14px;
  color: var(--text-secondary);
  margin-bottom: var(--space-2);
}

/* ===== 项目卡片 ===== */
.project-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: var(--space-5);
}

.project-card {
  cursor: pointer;
  overflow: hidden;
  padding: 0;
  display: flex;
  flex-direction: column;
  border: 1px solid #eee;
  border-radius: 8px;
  box-shadow: none;
  transition: transform 0.2s, border-color 0.2s;
}

.project-card:hover {
  transform: translateY(-1px);
  border-color: #ddd;
}

.card-cover {
  position: relative;
  height: 150px;
  overflow: hidden;
  background: var(--bg-tertiary);
}

.cover-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.cover-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #1a1a2e;
  color: var(--text-placeholder);
}

.cover-placeholder-emoji {
  font-size: 48px;
  opacity: 0.6;
}

.card-status {
  position: absolute;
  top: 8px;
  right: 8px;
  padding: 2px 8px;
  font-size: 11px;
  font-weight: 500;
  border-radius: 4px;
}

.card-status.apple-tag-draft {
  background: #f2f2f7;
  color: #8E8E93;
}

.card-status.apple-tag-generating {
  background: rgba(0, 122, 255, 0.1);
  color: var(--apple-blue);
}

.card-status.apple-tag-completed {
  background: rgba(52, 199, 89, 0.1);
  color: var(--apple-green);
}

.card-status.apple-tag-failed {
  background: rgba(255, 59, 48, 0.1);
  color: var(--apple-red);
}

.card-body {
  padding: var(--space-3) var(--space-4);
  flex: 1;
  display: flex;
  flex-direction: column;
}

.card-style-label {
  font-size: 11px;
  color: var(--text-tertiary);
  margin-bottom: 2px;
}

.card-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--text-primary);
  margin-bottom: var(--space-1);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.card-desc {
  font-size: 12px;
  color: var(--text-secondary);
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  min-height: 36px;
  margin-bottom: var(--space-3);
  flex: 1;
}

.card-stats {
  display: flex;
  gap: var(--space-4);
  padding: var(--space-2) 0;
  border-top: 1px solid var(--border-color);
  border-bottom: 1px solid var(--border-color);
  margin-bottom: var(--space-2);
}

.stat-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 1px;
}

.stat-num {
  font-size: 15px;
  font-weight: 600;
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}

.stat-label {
  font-size: 10px;
  color: var(--text-tertiary);
  font-weight: 500;
}

.card-progress {
  margin-bottom: var(--space-2);
}

.card-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.card-meta-left {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  overflow: hidden;
}

.card-time {
  font-size: 11px;
  color: var(--text-tertiary);
  white-space: nowrap;
}

.card-delete {
  padding: 4px 8px !important;
  font-size: 13px !important;
  flex-shrink: 0;
}

/* ===== AI 配置面板 ===== */
.config-sections {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.config-category {
  display: flex;
  align-items: baseline;
  gap: 10px;
  border-top: 1px solid var(--border-color);
  padding-top: 12px;
  margin-top: 2px;
}

.cat-badge {
  font-size: 11px;
  font-weight: 600;
  padding: 2px 8px;
  border-radius: 4px;
  white-space: nowrap;
  flex-shrink: 0;
}

.cat-badge-text {
  background: #EBF5FF;
  color: #007AFF;
}

.cat-badge-image {
  background: #F0E6FF;
  color: #AF52DE;
}

.cat-badge-video {
  background: #FFF0E6;
  color: #FF9500;
}

.cat-desc {
  font-size: 12px;
  color: var(--text-tertiary);
}

.config-field {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.field-label {
  font-size: 13px;
  font-weight: 500;
  color: var(--text-secondary);
}

.key-saved-tag {
  display: inline-block;
  font-size: 10px;
  font-weight: 600;
  color: #34C759;
  background: #E8F8ED;
  padding: 1px 6px;
  border-radius: 4px;
  margin-left: 6px;
  vertical-align: middle;
}

/* ===== 对话框 ===== */
.apple-dialog :deep(.el-dialog) {
  border-radius: 8px !important;
  box-shadow: 0 4px 24px rgba(0, 0, 0, 0.08) !important;
  overflow: hidden;
}

.apple-dialog :deep(.el-dialog__header) {
  padding: var(--space-6) var(--space-6) var(--space-2) !important;
  margin-right: 0;
}

.apple-dialog :deep(.el-dialog__title) {
  font-size: 18px !important;
  font-weight: 600 !important;
  color: var(--text-primary) !important;
}

.apple-dialog :deep(.el-dialog__body) {
  padding: var(--space-3) var(--space-6) var(--space-6) !important;
}

.apple-dialog :deep(.el-dialog__footer) {
  padding: 0 !important;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-6);
  border-top: 1px solid #eee;
}

/* 全局动画 */
.is-loading-spin {
  animation: spin 1s linear infinite;
}

@keyframes spin {
  from {
    transform: rotate(0deg);
  }
  to {
    transform: rotate(360deg);
  }
}

/* ===== 响应式 ===== */
@media (max-width: 768px) {
  .hero-title {
    font-size: 28px;
  }
  .hero-actions {
    flex-direction: column;
    align-items: center;
  }
  .hero-btn {
    width: 100%;
    max-width: 300px;
  }
  .content-header {
    flex-direction: column;
    align-items: stretch;
  }
  .header-actions {
    flex-direction: column;
    align-items: stretch;
  }
  .search-input {
    width: 100%;
  }
  .project-grid {
    grid-template-columns: 1fr;
  }
  .nav-inner {
    padding: 0 var(--space-4);
  }
  .nav-title {
    font-size: 16px;
  }
}
</style>
