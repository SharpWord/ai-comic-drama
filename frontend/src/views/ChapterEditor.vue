<template>
  <div class="chapter-editor-page">
    <!-- 顶部导航栏 -->
    <header class="editor-navbar">
      <div class="navbar-left">
        <button class="apple-btn apple-btn-ghost back-btn" @click="goBack">
          <el-icon :size="18"><ArrowLeft /></el-icon>
          <span>返回项目详情</span>
        </button>
        <span class="navbar-divider"></span>
        <h1 class="navbar-title">{{ chapter?.title || '章节编辑' }}</h1>
      </div>
    </header>

    <!-- 主体内容 -->
    <main class="editor-main" v-loading="loading">
      <!-- 空状态 -->
      <div v-if="scenes.length === 0 && !loading" class="empty-state animate-fade-in-up">
        <div class="empty-icon">
          <el-icon :size="56"><PictureFilled /></el-icon>
        </div>
        <h2 class="empty-title">该章节暂无分镜数据</h2>
        <p class="empty-sub">请先在项目详情页添加分镜数据</p>
      </div>

      <!-- 分镜编辑卡片列表 -->
      <div v-else class="scenes-editor-list">
        <article
          v-for="(scene, index) in scenes"
          :key="scene.id"
          class="scene-editor-card animate-fade-in-up"
          :style="{ animationDelay: `${index * 0.08}s` }"
        >
          <!-- 卡片头部 -->
          <div class="card-header">
            <span class="scene-label">分镜 #{{ scene.sceneOrder }}</span>
          </div>

          <!-- 卡片主体：左图右表单 -->
          <div class="card-body">
            <!-- 左侧：分镜图片预览 -->
            <div class="preview-col">
              <div class="preview-image-wrap">
                <el-image
                  v-if="scene.imageUrl"
                  :src="scene.imageUrl"
                  fit="cover"
                  class="preview-image"
                >
                  <template #error>
                    <div class="preview-placeholder">
                      <el-icon :size="36"><PictureFilled /></el-icon>
                      <span>暂无图片</span>
                    </div>
                  </template>
                </el-image>
                <div v-else class="preview-placeholder">
                  <el-icon :size="36"><PictureFilled /></el-icon>
                  <span>暂无图片</span>
                </div>
              </div>

              <!-- 音频播放器 -->
              <div v-if="scene.audioUrl" class="audio-section">
                <span class="audio-label">
                  <el-icon :size="14"><Headset /></el-icon>
                  音频
                </span>
                <audio :src="scene.audioUrl" controls class="audio-player" />
              </div>
            </div>

            <!-- 右侧：表单区 -->
            <div class="form-col">
              <div class="apple-form-group">
                <label class="form-label">场景描述</label>
                <textarea
                  v-model="sceneEditMap[scene.id].sceneDescription"
                  class="apple-input apple-textarea"
                  rows="3"
                  placeholder="描述该分镜的场景内容..."
                ></textarea>
              </div>

              <div class="apple-form-group">
                <label class="form-label">角色名称</label>
                <input
                  v-model="sceneEditMap[scene.id].characterName"
                  class="apple-input"
                  type="text"
                  placeholder="输入该分镜出现的角色"
                />
              </div>

              <div class="apple-form-group">
                <label class="form-label">对话</label>
                <textarea
                  v-model="sceneEditMap[scene.id].dialogue"
                  class="apple-input apple-textarea"
                  rows="2"
                  placeholder="输入角色对话..."
                ></textarea>
              </div>

              <div class="apple-form-group">
                <label class="form-label">旁白</label>
                <textarea
                  v-model="sceneEditMap[scene.id].narration"
                  class="apple-input apple-textarea"
                  rows="2"
                  placeholder="输入旁白..."
                ></textarea>
              </div>

              <div class="apple-form-group">
                <label class="form-label">时长（秒）</label>
                <el-input-number
                  v-model="sceneEditMap[scene.id].duration"
                  :min="1"
                  :max="300"
                  :step="1"
                  controls-position="right"
                  class="apple-input-number"
                />
              </div>
            </div>
          </div>

          <!-- 卡片底部 -->
          <div class="card-footer">
            <span v-if="scene.imagePrompt" class="prompt-hint">
              AI提示词：{{ scene.imagePrompt.substring(0, 60) }}{{ scene.imagePrompt.length > 60 ? '...' : '' }}
            </span>
            <span v-else></span>
            <button
              class="apple-btn apple-btn-primary save-btn"
              :class="{ 'is-loading': savingMap[scene.id] }"
              @click="saveScene(scene, index)"
            >
              <el-icon v-if="!savingMap[scene.id]"><Check /></el-icon>
              <span>{{ savingMap[scene.id] ? '保存中...' : '保存分镜' }}</span>
            </button>
          </div>
        </article>
      </div>
    </main>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { listChapters } from '@/api/chapter'
import { listScenes, updateScene } from '@/api/storyboard'
import { ElMessage } from 'element-plus'
import {
  ArrowLeft,
  User,
  PictureFilled,
  Headset,
  Check
} from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const projectId = route.params.id
const chapterId = route.params.chapterId

const chapter = ref(null)
const scenes = ref([])
const loading = ref(false)
const sceneEditMap = reactive({})
const savingMap = reactive({})
const formRefs = ref({})

const statusMap = {
  DRAFT: '草稿',
  GENERATING: '生成中',
  COMPLETED: '已完成',
  FAILED: '失败'
}

const statusTagType = (status) => {
  const map = { DRAFT: 'info', GENERATING: 'warning', COMPLETED: 'success', FAILED: 'danger' }
  return map[status] || 'info'
}

const statusTagAppleClass = (status) => {
  const map = {
    DRAFT: 'apple-tag-draft',
    GENERATING: 'apple-tag-generating',
    COMPLETED: 'apple-tag-completed',
    FAILED: 'apple-tag-failed'
  }
  return map[status] || 'apple-tag-draft'
}

const setFormRef = (index, el) => {
  if (el) formRefs.value[index] = el
}

const initSceneEditMap = () => {
  scenes.value.forEach(scene => {
    sceneEditMap[scene.id] = {
      sceneDescription: scene.sceneDescription || '',
      characterName: scene.characterName || '',
      dialogue: scene.dialogue || '',
      narration: scene.narration || '',
      duration: scene.duration || 5
    }
  })
}

const fetchData = async () => {
  loading.value = true
  try {
    const chaptersRes = await listChapters(projectId)
    const chapters = chaptersRes.data || []
    chapter.value = chapters.find(c => String(c.id) === String(chapterId)) || null

    const scenesRes = await listScenes(chapterId)
    scenes.value = scenesRes.data || []
    initSceneEditMap()
  } catch (e) {
    ElMessage.error('加载数据失败')
  } finally {
    loading.value = false
  }
}

const saveScene = async (scene, index) => {
  savingMap[scene.id] = true
  try {
    const editData = sceneEditMap[scene.id]
    await updateScene(scene.id, {
      sceneDescription: editData.sceneDescription,
      characterName: editData.characterName,
      dialogue: editData.dialogue,
      narration: editData.narration,
      duration: editData.duration
    })
    ElMessage.success(`分镜 #${scene.sceneOrder} 保存成功`)
  } catch (e) {
    ElMessage.error(`分镜 #${scene.sceneOrder} 保存失败`)
  } finally {
    savingMap[scene.id] = false
  }
}

const goBack = () => {
  router.push(`/project/${projectId}`)
}

onMounted(() => {
  fetchData()
})
</script>

<style scoped>
.chapter-editor-page {
  min-height: 100vh;
  background: var(--bg-primary);
}

/* Navbar — flat */
.editor-navbar {
  position: sticky;
  top: 0;
  z-index: 100;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: var(--space-3) var(--space-6);
  height: 52px;
  background: var(--bg-secondary);
  border-bottom: 1px solid var(--border-light);
}

.navbar-left {
  display: flex;
  align-items: center;
  gap: var(--space-3);
}

.back-btn {
  font-size: 13px;
  padding: 5px 10px;
  gap: 4px;
  color: var(--text-secondary);
  background: none;
  border: 1px solid var(--border-color);
  border-radius: var(--radius-sm);
  cursor: pointer;
  display: flex;
  align-items: center;
  font-family: var(--font-sans);
}

.back-btn:hover {
  background: var(--bg-tertiary);
}

.navbar-divider {
  width: 1px;
  height: 20px;
  background: var(--border-light);
}

.navbar-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--text-primary);
}

/* Main content */
.editor-main {
  max-width: 860px;
  margin: 0 auto;
  padding: var(--space-6) var(--space-6) var(--space-12);
}

/* Empty state */
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 80px var(--space-5);
  gap: var(--space-2);
}

.empty-icon {
  width: 88px;
  height: 88px;
  border-radius: 50%;
  background: var(--bg-tertiary);
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--text-placeholder);
  margin-bottom: var(--space-3);
}

.empty-title {
  font-size: 17px;
  font-weight: 600;
  color: var(--text-secondary);
}

.empty-sub {
  font-size: 13px;
  color: var(--text-tertiary);
  margin-top: 1px;
}

/* Scene editor list */
.scenes-editor-list {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}

/* Single scene card */
.scene-editor-card {
  background: var(--bg-secondary);
  border: 1px solid var(--border-light);
  border-radius: var(--radius-md);
  overflow: hidden;
  padding: 0;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: var(--space-4) var(--space-5);
  border-bottom: 1px solid var(--border-light);
}

.scene-label {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
}

.card-body {
  display: flex;
  gap: var(--space-5);
  padding: var(--space-5);
}

/* Preview column */
.preview-col {
  width: 220px;
  flex-shrink: 0;
}

.preview-image-wrap {
  width: 220px;
  height: 220px;
  border-radius: var(--radius-sm);
  overflow: hidden;
  background: var(--bg-tertiary);
}

.preview-image {
  width: 100%;
  height: 100%;
}

.preview-image :deep(img) {
  object-fit: cover;
}

.preview-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: var(--text-placeholder);
  gap: var(--space-2);
  font-size: 12px;
  background: var(--bg-tertiary);
}

.audio-section {
  margin-top: var(--space-2);
  padding: var(--space-2);
  background: var(--bg-tertiary);
  border-radius: var(--radius-xs);
}

.audio-label {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 11px;
  font-weight: 500;
  color: var(--text-secondary);
  margin-bottom: var(--space-1);
}

.audio-player {
  width: 100%;
  height: 26px;
  border-radius: var(--radius-xs);
}

/* Form column */
.form-col {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
}

.apple-form-group {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
}

.form-label {
  font-size: 12px;
  font-weight: 500;
  color: var(--text-secondary);
}

.apple-textarea {
  resize: vertical;
  line-height: 1.6;
  min-height: auto;
}

.apple-input-number {
  width: 100%;
}

.apple-input-number :deep(.el-input__wrapper) {
  border-radius: var(--radius-sm) !important;
}

/* Card footer */
.card-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: var(--space-3) var(--space-5);
  border-top: 1px solid var(--border-light);
}

.prompt-hint {
  font-size: 11px;
  color: var(--text-tertiary);
  max-width: 420px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.save-btn {
  font-size: 13px;
  padding: 7px 16px;
}

.save-btn.is-loading {
  opacity: 0.7;
  pointer-events: none;
}
</style>
