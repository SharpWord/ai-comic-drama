<template>
  <div class="project-detail">
    <!-- 顶部导航 -->
    <div class="detail-header">
      <el-button text @click="$router.push('/projects')" class="back-btn">
        <el-icon><ArrowLeft /></el-icon>
        <span>返回</span>
      </el-button>
      <div class="header-info" v-if="project">
        <h1>{{ project.title }}</h1>
        <p class="header-desc">{{ project.description || '暂无项目描述' }}</p>
        <p v-if="project.outline" class="header-outline">{{ project.outline }}</p>
      </div>
      <el-tag :type="statusTagType" effect="light" round>{{ project?.status || 'DRAFT' }}</el-tag>
    </div>

    <!-- Tab导航 -->
    <el-tabs v-model="activeTab" class="detail-tabs" @tab-change="onTabChange">
      <el-tab-pane name="parse">
        <template #label>
          <span class="tab-label">解析</span>
        </template>
      </el-tab-pane>

      <el-tab-pane name="characters">
        <template #label>
          <span class="tab-label">角色</span>
        </template>
      </el-tab-pane>

      <el-tab-pane name="storyboard">
        <template #label>
          <span class="tab-label">分镜</span>
        </template>
      </el-tab-pane>

      <el-tab-pane name="video">
        <template #label>
          <span class="tab-label">视频</span>
        </template>
      </el-tab-pane>

      <el-tab-pane name="showcase">
        <template #label>
          <span class="tab-label">成果</span>
        </template>
      </el-tab-pane>
    </el-tabs>

    <!-- ===== Tab 1: 故事解析 ===== -->
    <div v-if="activeTab === 'parse'" class="tab-content animate-fade-in-up">
      <div class="section-header">
        <el-select v-model="selectedChapterId" placeholder="选择目标章节" style="width: 280px" @change="onChapterSelect">
          <el-option v-for="ch in chapters" :key="ch.id" :label="ch.title" :value="ch.id" />
        </el-select>
        <el-button v-if="selectedChapterId" type="primary" @click="showCreateChapter=false" style="margin-left:12px">
          使用此章节
        </el-button>
        <el-button text type="primary" @click="showCreateChapter=!showCreateChapter" style="margin-left:8px">
          + 新建章节
        </el-button>
      </div>
      <div v-if="showCreateChapter" class="apple-card" style="margin-top:12px; padding:16px">
        <el-input v-model="newChapterTitle" placeholder="章节标题" style="width:200px;margin-right:12px" />
        <el-button type="primary" size="small" @click="handleCreateChapter" :loading="creatingChapter">创建</el-button>
      </div>

      <div class="story-input-section apple-card animate-fade-in-up">
        <div class="section-label">
          <span>粘贴故事文本，AI 自动解析角色与分镜</span>
        </div>
        <el-input
          v-model="storyText"
          type="textarea"
          :rows="8"
          placeholder="在此粘贴故事文本…&#10;&#10;例如：&#10;林尘是青云宗外门弟子。宗门考核之日，他在后山发现一枚上古玉佩。玉佩入手的瞬间，修为突破至筑基期。玄清真人认定玉佩与灭门惨案有关，要将他拿下。林尘逃亡途中救下灵狐苏灵儿，苏灵儿自称妖族公主。"
          class="story-textarea"
        />
        <div class="story-actions">
          <span class="char-count">{{ storyText.length }} 字</span>
          <el-button type="primary" size="large" @click="handleParseStory" :loading="parsing" :disabled="!storyText.trim() || !selectedChapterId">
            <el-icon><MagicStick /></el-icon>
            <span>AI 解析角色与分镜</span>
          </el-button>
        </div>
        <div v-if="parseProgress > 0 && parseProgress < 100" class="parse-progress">
          <el-progress :percentage="parseProgress" :stroke-width="6" :color="'#667eea'" />
          <p class="progress-msg">{{ parseStatusMsg }}</p>
        </div>
      </div>

      <div v-if="characters.length > 0" class="char-preview-section apple-card animate-fade-in-up">
        <div class="section-label">AI 识别的角色 ({{ characters.length }})</div>
        <div class="char-grid">
          <div v-for="ch in characters" :key="ch.id" class="char-card-mini">
            <div class="char-avatar-mini" :style="{ background: characterColor(ch.role) }">
              {{ ch.name?.charAt(0) }}
            </div>
            <div class="char-info-mini">
              <strong>{{ ch.name }}</strong>
              <span class="char-role-tag" :class="'role-' + (ch.role || '')">{{ ch.role }}</span>
              <small>{{ ch.personality }}</small>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- ===== Tab 2: 人物形象 ===== -->
    <div v-if="activeTab === 'characters'" class="tab-content animate-fade-in-up">
      <div v-if="!selectedChapterId" class="empty-hint apple-card">
        <p>请先在"故事解析"中粘贴故事文本并 AI 解析，生成角色后再进入此页面。</p>
      </div>
      <div v-else>
        <div class="section-header">
          <span class="section-title">角色总览 ({{ characters.length }})</span>
          <el-button type="primary" @click="handleGenerateAllCharImages" :loading="genAllCharLoading">
            <el-icon><PictureFilled /></el-icon> 批量生成三视图
          </el-button>
        </div>

        <div class="char-images-grid">
          <div v-for="ch in characters" :key="ch.id" class="char-image-card apple-card">
            <div class="three-view-container" v-if="ch.avatarUrl">
              <div v-for="view in ['front','side','back']" :key="view" class="view-item">
                <img :src="getCharViewUrl(ch, view)" :alt="view" class="view-img" @error="onImgError" />
                <span class="view-label">{{ view === 'front' ? '正面' : view === 'side' ? '侧面' : '背面' }}</span>
              </div>
            </div>
            <div v-else class="three-view-placeholder">
              <div class="placeholder-icon">&#x25A1;</div>
              <p>点击下方按钮生成三视图</p>
            </div>

            <div class="char-card-footer">
              <div class="char-card-name">{{ ch.name }} <small>【{{ ch.role }}】</small></div>
              <div class="char-card-meta">{{ ch.gender }} · {{ ch.age }}</div>
              <el-button
                type="primary"
                size="small"
                :loading="ch._generating"
                @click="handleGenerateCharImage(ch)"
                style="margin-top:8px"
              >
                {{ ch.avatarUrl ? '重新生成' : '生成三视图' }}
              </el-button>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- ===== Tab 3: 分镜编辑 ===== -->
    <div v-if="activeTab === 'storyboard'" class="tab-content animate-fade-in-up">
      <div v-if="!selectedChapterId || scenes.length === 0" class="empty-hint apple-card">
        <div class="section-header">
          <el-select v-model="selectedChapterId" placeholder="选择章节" style="width: 280px" @change="onChapterSelect">
            <el-option v-for="ch in chapters" :key="ch.id" :label="ch.title" :value="ch.id" />
          </el-select>
        </div>
        <p v-if="!selectedChapterId" style="margin-top:12px">请选择或创建章节。</p>
        <p v-else>该章节暂无分镜，请先在"故事解析"中 AI 解析。</p>
      </div>
      <div v-else>
        <div class="section-header">
          <el-select v-model="selectedChapterId" placeholder="切换章节" style="width: 280px" @change="onChapterSelect">
            <el-option v-for="ch in chapters" :key="ch.id" :label="ch.title" :value="ch.id" />
          </el-select>
          <span class="section-title" style="margin-left:16px">分镜列表 ({{ scenes.length }})</span>
          <el-button type="primary" size="small" @click="handleAddScene">
            <el-icon><Plus /></el-icon> 添加分镜
          </el-button>
        </div>

        <div class="scene-editor-list">
          <div v-for="(scene, idx) in scenes" :key="scene.id || idx" class="scene-editor-card apple-card" :class="{ 'editing': scene._editing }">
            <div class="scene-editor-header" @click="scene._editing = !scene._editing">
              <div class="scene-order-badge">#{{ scene.sceneOrder || idx + 1 }}</div>
              <div class="scene-header-preview">
                <strong>{{ scene.characterName || '未指定角色' }}</strong>
                <span class="dialogue-preview">{{ (scene.dialogue || scene.narration || '点击编辑...').substring(0, 40) }}{{ (scene.dialogue || '').length > 40 ? '...' : '' }}</span>
              </div>
              <div class="scene-header-actions">
                <el-button text size="small" type="danger" @click.stop="handleDeleteScene(idx)">
                  <el-icon><Delete /></el-icon>
                </el-button>
                <el-icon class="expand-icon" :class="{ rotated: scene._editing }"><ArrowDown /></el-icon>
              </div>
            </div>

            <div v-if="scene._editing" class="scene-editor-body">
              <div class="edit-row">
                <label>分镜序号</label>
                <el-input-number v-model="scene.sceneOrder" :min="1" size="small" style="width:100px" />
              </div>
              <div class="edit-row">
                <label>角色名称</label>
                <el-input v-model="scene.characterName" size="small" placeholder="如：林尘" />
              </div>
              <div class="edit-row">
                <label>场景描述</label>
                <el-input v-model="scene.sceneDescription" type="textarea" :rows="2" size="small" placeholder="场景画面描述..." />
              </div>
              <div class="edit-row">
                <label>对白</label>
                <el-input v-model="scene.dialogue" type="textarea" :rows="2" size="small" placeholder="角色对话内容..." />
              </div>
              <div class="edit-row">
                <label>旁白</label>
                <el-input v-model="scene.narration" type="textarea" :rows="2" size="small" placeholder="旁白叙述..." />
              </div>
              <div class="edit-row">
                <label>持续时间(秒)</label>
                <el-input-number v-model="scene.duration" :min="1" :max="30" :step="0.5" size="small" />
              </div>
              <div class="edit-row">
                <label>画面提示词</label>
                <el-input v-model="scene.imagePrompt" type="textarea" :rows="2" size="small" placeholder="AI 生成画面的 prompt..." />
              </div>
              <div class="edit-actions">
                <el-button size="small" @click="scene._editing = false">取消</el-button>
                <el-button size="small" type="primary" @click="handleSaveScene(scene, idx)" :loading="scene._saving">保存</el-button>
              </div>
            </div>
          </div>
        </div>

        <div class="scene-batch-actions apple-card">
          <el-button type="primary" @click="handleSaveAllScenes" :loading="savingAllScenes">
            <el-icon><Check /></el-icon> 保存全部分镜
          </el-button>
        </div>
      </div>
    </div>

    <!-- ===== Tab 4: 视频生成 ===== -->
    <div v-if="activeTab === 'video'" class="tab-content animate-fade-in-up">
      <div class="section-header">
        <el-select v-model="selectedChapterId" placeholder="选择章节" style="width: 280px" @change="onChapterSelect">
          <el-option v-for="ch in chapters" :key="ch.id" :label="ch.title" :value="ch.id" />
        </el-select>
      </div>

      <div v-if="!selectedChapterId" class="empty-hint apple-card">
        <p>请先在上方选择一个章节。</p>
      </div>
      <div v-else>
        <div class="section-header">
          <span class="section-title">分镜视频生成</span>
          <el-button type="primary" @click="handleGenerateAllSceneVideos" :loading="genAllVideoLoading">
            <el-icon><VideoPlay /></el-icon> 一键生成所有分镜视频
          </el-button>
        </div>

        <div class="scene-video-grid" v-if="scenes.length > 0">
          <div v-for="scene in scenes" :key="scene.id" class="scene-video-card apple-card">
            <div class="scene-video-header">
              <span class="scene-num">分镜 #{{ scene.sceneOrder }}</span>
              <span class="scene-char">{{ scene.characterName }}</span>
              <el-tag v-if="scene.status === 'COMPLETED'" type="success" size="small">已完成</el-tag>
              <el-tag v-else-if="scene.status === 'GENERATING' || scene._genVideo" type="warning" size="small">生成中</el-tag>
              <el-tag v-else type="info" size="small">待生成</el-tag>
            </div>

            <div v-if="scene.videoUrl" class="scene-video-player">
              <video :src="scene.videoUrl" controls preload="metadata" style="width:100%;max-height:240px;border-radius:8px;background:#000" />
            </div>
            <div v-else class="scene-video-placeholder">
              <span>{{ scene._genVideo ? '正在生成视频...' : '未生成视频' }}</span>
            </div>

            <div class="scene-video-text">
              <p><strong>对白：</strong>{{ scene.dialogue || '—' }}</p>
              <p><strong>旁白：</strong>{{ scene.narration || '—' }}</p>
            </div>

            <div class="scene-video-actions">
              <el-button
                v-if="!scene.videoUrl"
                size="small"
                type="primary"
                :loading="scene._genVideo"
                @click="handleGenerateSceneVideo(scene)"
              >
                生成此分镜视频
              </el-button>
              <el-button v-else size="small" @click="handleRegenSceneVideo(scene)" :loading="scene._genVideo">
                重新生成
              </el-button>
            </div>
          </div>
        </div>

        <div class="final-video-section apple-card" style="margin-top:24px">
          <div class="section-label" style="display:flex;align-items:center;justify-content:space-between">
            <span>合成最终视频</span>
            <el-button
              type="success"
              :loading="composingVideo"
              :disabled="!scenes.some(s => s.videoUrl)"
              @click="handleComposeChapterVideo"
            >
              <el-icon><VideoPlay /></el-icon> {{ composingVideo ? '合成中...' : '合成最终视频' }}
            </el-button>
          </div>
          <div v-if="!ffmpegAvailable" style="color:#e67e22;font-size:13px;margin-top:8px">
            服务器未安装 FFmpeg，请运行 <code>winget install ffmpeg</code> 后重启后端
          </div>
          <div v-if="chapterVideoUrl" class="video-player-wrap" style="margin-top:12px">
            <video :src="chapterVideoUrl" controls class="final-video" preload="metadata" />
            <div class="video-download-row">
              <a :href="chapterVideoUrl" download class="apple-btn">下载视频</a>
            </div>
          </div>
          <div v-else-if="!scenes.some(s => s.videoUrl)" style="font-size:13px;color:var(--text-secondary)">
            请先生成分镜视频，再合成最终视频。
          </div>
          <div v-else style="font-size:13px;color:var(--text-secondary)">
            分镜视频已就绪，点击上方"合成最终视频"按钮开始合成。
          </div>
        </div>
      </div>
    </div>

    <!-- ===== Tab 5: 成果展示 ===== -->
    <div v-if="activeTab === 'showcase'" class="tab-content animate-fade-in-up">
      <div class="section-header">
        <span class="section-title">成果展示</span>
        <el-button @click="fetchShowcase" :loading="showcaseLoading">
          <el-icon><Refresh /></el-icon> 刷新
        </el-button>
      </div>

      <div v-if="showcaseData?.characters?.length" class="showcase-section apple-card">
        <h3>角色形象 ({{ showcaseData.characters.length }})</h3>
        <div class="showcase-char-grid">
          <div v-for="ch in showcaseData.characters" :key="ch.id" class="showcase-char-card">
            <div v-if="ch.avatarUrl" class="showcase-three-view">
              <img v-for="view in ['front','side','back']" :key="view"
                :src="getCharViewUrl(ch, view)"
                class="showcase-view-img"
                @error="onImgError"
              />
            </div>
            <div class="showcase-char-info">
              <strong>{{ ch.name }}</strong>
              <span class="role-tag">{{ ch.role }}</span>
              <small>{{ ch.personality }}</small>
            </div>
          </div>
        </div>
      </div>

      <div v-if="showcaseData?.chapters?.length" v-for="chap in showcaseData.chapters" :key="chap.chapter.id"
           class="showcase-section apple-card">
        <h3>{{ chap.chapter.title }}
          <el-tag size="small" type="success" v-if="chap.completedVideos > 0">
            {{ chap.completedVideos }}/{{ chap.sceneCount }} 视频已生成
          </el-tag>
        </h3>
        <div v-if="chap.chapter.videoUrl" class="showcase-video">
          <video :src="chap.chapter.videoUrl" controls style="width:100%;max-width:640px;border-radius:8px" />
        </div>
        <div class="showcase-scenes">
          <div v-for="s in chap.scenes" :key="s.id" class="showcase-scene-item">
            <span class="scene-num">#{{ s.sceneOrder }}</span>
            <span class="scene-char">{{ s.characterName }}</span>
            <span class="scene-dialogue">{{ (s.dialogue || s.narration || '').substring(0, 50) }}</span>
            <video v-if="s.videoUrl" :src="s.videoUrl" controls
              style="width:200px;height:auto;border-radius:6px;margin-left:auto" />
            <el-tag v-else size="small" type="info">待生成</el-tag>
          </div>
        </div>
      </div>

      <div v-if="!showcaseData || (!showcaseData.characters?.length && !showcaseData.chapters?.length)"
           class="empty-hint apple-card">
        <p>暂无成果数据。请先在"故事解析"中生成角色和分镜。</p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, onUnmounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ArrowLeft, ArrowDown, Edit, User, VideoCamera, VideoPlay, PictureFilled,
  MagicStick, Plus, Delete, Check, Refresh
} from '@element-plus/icons-vue'
import { getProject } from '@/api/project'
import { listChapters, createChapter } from '@/api/chapter'
import { listScenes, createScene, updateScene, deleteScene, batchSaveScenes } from '@/api/storyboard'
import {
  parseStory, getTask, getProjectCharacters,
  generateCharacterImage, generateAllCharacterImages,
  generateSceneVideo, generateAllSceneVideos,
  getShowcase, startFullGeneration,
  composeChapterVideo, checkFfmpeg
} from '@/api/generation'

const route = useRoute()
const projectId = computed(() => route.params.id)

// 基础数据
const project = ref(null)
const chapters = ref([])
const scenes = ref([])
const characters = ref([])

// Tab状态
const activeTab = ref('parse')

// 章节
const selectedChapterId = ref(null)
const showCreateChapter = ref(false)
const newChapterTitle = ref('')
const creatingChapter = ref(false)

// 故事解析
const storyText = ref('')
const parsing = ref(false)
const parseProgress = ref(0)
const parseStatusMsg = ref('')

// 人物形象
const genAllCharLoading = ref(false)

// 分镜编辑
const savingAllScenes = ref(false)

// 视频生成
const genAllVideoLoading = ref(false)
const chapterVideoUrl = ref('')
const composingVideo = ref(false)
const ffmpegAvailable = ref(false)
const composePollTimer = ref(null)

// 成果展示
const showcaseData = ref(null)
const showcaseLoading = ref(false)

// WebSocket
let ws = null

// 状态标签类型
const statusTagType = computed(() => {
  const s = project.value?.status
  if (s === 'COMPLETED') return 'success'
  if (s === 'GENERATING') return 'warning'
  if (s === 'FAILED') return 'danger'
  return 'info'
})

// 工具函数
const characterColor = (role) => {
  const map = { '主角': '#667eea', '反派': '#e74c3c', '配角': '#f39c12', '长者': '#27ae60' }
  return map[role] || '#8e44ad'
}

const getCharViewUrl = (ch, view) => {
  if (!ch.avatarUrl) return ''
  try {
    const urls = JSON.parse(ch.avatarUrl)
    return urls[view] || ''
  } catch {
    return ch.avatarUrl
  }
}

const onImgError = (e) => {
  e.target.style.display = 'none'
}

// 加载数据
const fetchProject = async () => {
  try {
    const res = await getProject(projectId.value)
    project.value = res.data
  } catch (e) { ElMessage.error('加载项目失败') }
}

const fetchChapters = async () => {
  try {
    const res = await listChapters(projectId.value)
    chapters.value = res.data || []
    if (chapters.value.length > 0 && !selectedChapterId.value) {
      selectedChapterId.value = chapters.value[0].id
    }
  } catch (e) { /* ignore */ }
}

const fetchScenes = async (chapterId) => {
  if (!chapterId) return
  try {
    const res = await listScenes(chapterId)
    const newScenes = (res.data || []).map(s => {
      // 保留现有编辑和保存状态
      const existing = scenes.value.find(es => es.id === s.id)
      return {
        ...s,
        _editing: existing ? existing._editing : false,
        _saving: existing ? existing._saving : false,
        _genVideo: existing ? existing._genVideo : false
      }
    })
    scenes.value = newScenes
  } catch (e) { /* ignore */ }
}

const fetchCharacters = async () => {
  try {
    const res = await getProjectCharacters(projectId.value)
    characters.value = (res.data || []).map(c => ({ ...c, _generating: false }))
  } catch (e) { characters.value = [] }
}

const onChapterSelect = async (chId) => {
  await fetchScenes(chId)
}

const handleCreateChapter = async () => {
  if (!newChapterTitle.value.trim()) return
  creatingChapter.value = true
  try {
    await createChapter({ projectId: projectId.value, title: newChapterTitle.value })
    ElMessage.success('章节创建成功')
    newChapterTitle.value = ''
    showCreateChapter.value = false
    await fetchChapters()
  } catch (e) {
    ElMessage.error('创建失败')
  } finally { creatingChapter.value = false }
}

// ===== 故事解析 =====
const handleParseStory = async () => {
  if (!storyText.value.trim()) return
  if (!selectedChapterId.value) { ElMessage.warning('请选择或创建章节'); return }
  parsing.value = true
  parseProgress.value = 0
  parseStatusMsg.value = '正在启动 AI 解析...'
  try {
    const res = await parseStory(selectedChapterId.value, storyText.value, projectId.value)
    const taskId = res.data?.id
    if (!taskId) { ElMessage.error('启动失败'); parsing.value = false; return }
    ElMessage.success('AI 解析任务已启动')

    await pollTask(taskId, (task) => {
      parseProgress.value = task.totalSteps > 0 ? Math.round(task.completedSteps / task.totalSteps * 100) : 0
      parseStatusMsg.value = task.errorMsg || '解析中...'
    })

    await fetchCharacters()
    await fetchScenes(selectedChapterId.value)
    ElMessage.success(`解析完成！${characters.value.length} 个角色，${scenes.value.length} 个分镜`)
  } catch (e) {
    ElMessage.error('AI 解析失败: ' + (e?.message || ''))
  } finally { parsing.value = false }
}

// ===== 人物形象 =====
const handleGenerateCharImage = async (ch) => {
  ch._generating = true
  try {
    await generateCharacterImage(ch.id, projectId.value)
    ElMessage.success(`${ch.name} 三视图生成任务已启动（约需25秒）`)
    // 轮询检查人物是否生成完成（最多等60秒）
    let waited = 0
    const checkInterval = setInterval(async () => {
      waited += 5000
      await fetchCharacters()
      const updated = characters.value.find(c => c.id === ch.id)
      if (updated && updated.status === 'COMPLETED') {
        clearInterval(checkInterval)
        ch._generating = false
        ElMessage.success(`${ch.name} 三视图生成完成`)
      } else if (waited >= 60000) {
        clearInterval(checkInterval)
        ch._generating = false
        ElMessage.warning(`${ch.name} 生成超时，请稍后查看`)
      }
    }, 5000)
  } catch (e) {
    ch._generating = false
    ElMessage.error('生成失败: ' + (e?.message || ''))
  }
}

const handleGenerateAllCharImages = async () => {
  genAllCharLoading.value = true
  try {
    await generateAllCharacterImages(projectId.value)
    ElMessage.success('批量生成任务已启动（每个约需25秒）')
    setTimeout(async () => {
      await fetchCharacters()
      genAllCharLoading.value = false
    }, 35000)
  } catch (e) { genAllCharLoading.value = false; ElMessage.error('生成失败') }
}

// ===== 分镜编辑 =====
const handleAddScene = async () => {
  const maxOrder = Math.max(0, ...scenes.value.map(s => s.sceneOrder || 0))
  const newScene = {
    chapterId: selectedChapterId.value,
    sceneOrder: maxOrder + 1,
    characterName: '',
    dialogue: '',
    narration: '',
    sceneDescription: '',
    imagePrompt: '',
    duration: 5.0,
    status: 'PENDING',
    _editing: true,
    _saving: false,
    _genVideo: false
  }
  try {
    const res = await createScene(newScene)
    scenes.value.push({ ...res.data, _editing: true, _saving: false, _genVideo: false })
    ElMessage.success('新分镜已添加')
  } catch (e) { ElMessage.error('添加失败') }
}

const handleSaveScene = async (scene, idx) => {
  scene._saving = true
  try {
    await updateScene(scene.id, {
      sceneOrder: scene.sceneOrder,
      characterName: scene.characterName,
      dialogue: scene.dialogue,
      narration: scene.narration,
      sceneDescription: scene.sceneDescription,
      imagePrompt: scene.imagePrompt,
      duration: scene.duration
    })
    scene._editing = false
    ElMessage.success('分镜已保存')
  } catch (e) { ElMessage.error('保存失败') }
  finally { scene._saving = false }
}

const handleDeleteScene = async (idx) => {
  try {
    await ElMessageBox.confirm('确定删除此分镜？', '确认', { type: 'warning' })
  } catch { return }
  const scene = scenes.value[idx]
  if (!scene.id) { scenes.value.splice(idx, 1); return }
  try {
    await deleteScene(scene.id)
    scenes.value.splice(idx, 1)
    ElMessage.success('分镜已删除')
  } catch (e) { ElMessage.error('删除失败') }
}

const handleSaveAllScenes = async () => {
  savingAllScenes.value = true
  try {
    const cleaned = scenes.value.map(s => ({
      id: s.id,
      sceneOrder: s.sceneOrder,
      characterName: s.characterName,
      dialogue: s.dialogue,
      narration: s.narration,
      sceneDescription: s.sceneDescription,
      imagePrompt: s.imagePrompt,
      duration: s.duration,
      status: s.status
    }))
    await batchSaveScenes(selectedChapterId.value, cleaned)
    ElMessage.success('全部分镜已保存')
    await fetchScenes(selectedChapterId.value)
  } catch (e) { ElMessage.error('保存失败: ' + (e?.message || '')) }
  finally { savingAllScenes.value = false }
}

// ===== 视频生成 =====
const handleGenerateSceneVideo = async (scene) => {
  scene._genVideo = true
  try {
    await generateSceneVideo(scene.id, projectId.value)
    ElMessage.success(`分镜 #${scene.sceneOrder} 视频生成已启动（约需30-40秒）`)
    // 轮询检查视频是否完成（最多等90秒）
    let waited = 0
    const checkInterval = setInterval(async () => {
      waited += 5000
      const res = await listScenes(selectedChapterId.value)
      const updated = (res.data || []).find(s => s.id === scene.id)
      // 保留编辑状态
      const existing = scenes.value.find(es => es.id === scene.id)
      if (existing) existing._genVideo = waited < 90000
      if (updated && updated.videoUrl) {
        clearInterval(checkInterval)
        scene.videoUrl = updated.videoUrl
        scene.status = updated.status
        scene._genVideo = false
        ElMessage.success(`分镜 #${scene.sceneOrder} 视频生成完成`)
      } else if (waited >= 90000) {
        clearInterval(checkInterval)
        scene._genVideo = false
        ElMessage.warning(`分镜 #${scene.sceneOrder} 生成超时，请稍后查看`)
      }
    }, 5000)
  } catch (e) { scene._genVideo = false; ElMessage.error('生成失败: ' + (e?.message || '')) }
}

const handleRegenSceneVideo = async (scene) => {
  scene._genVideo = true
  try {
    await generateSceneVideo(scene.id, projectId.value)
    ElMessage.success(`分镜 #${scene.sceneOrder} 视频重新生成已启动`)
    let waited = 0
    const checkInterval = setInterval(async () => {
      waited += 5000
      const res = await listScenes(selectedChapterId.value)
      const updated = (res.data || []).find(s => s.id === scene.id)
      if (updated && updated.videoUrl) {
        clearInterval(checkInterval)
        scene.videoUrl = updated.videoUrl
        scene.status = updated.status
        scene._genVideo = false
      } else if (waited >= 90000) {
        clearInterval(checkInterval)
        scene._genVideo = false
      }
    }, 5000)
  } catch (e) { scene._genVideo = false }
}

const handleGenerateAllSceneVideos = async () => {
  genAllVideoLoading.value = true
  try {
    await generateAllSceneVideos(selectedChapterId.value, projectId.value)
    ElMessage.success('批量视频生成已启动（每个约需30-40秒）')
    setTimeout(async () => {
      await fetchScenes(selectedChapterId.value)
      genAllVideoLoading.value = false
    }, 45000)
  } catch (e) { genAllVideoLoading.value = false; ElMessage.error('生成失败') }
}

// ===== 合成最终视频 =====
const handleComposeChapterVideo = async () => {
  if (!ffmpegAvailable.value) {
    ElMessage.warning('服务器未安装 FFmpeg，无法合成视频')
    return
  }
  composingVideo.value = true
  try {
    await composeChapterVideo(selectedChapterId.value)
    ElMessage.success('视频合成已启动（约需10-20秒）')
    // 轮询检查合成是否完成
    let waited = 0
    composePollTimer.value = setInterval(async () => {
      waited += 3000
      await fetchChapters()
      const ch = chapters.value.find(c => c.id === selectedChapterId.value)
      if (ch?.videoUrl) {
        clearInterval(composePollTimer.value)
        chapterVideoUrl.value = ch.videoUrl
        composingVideo.value = false
        ElMessage.success('最终视频合成完成')
      } else if (waited >= 60000) {
        clearInterval(composePollTimer.value)
        composingVideo.value = false
        ElMessage.warning('合成超时，请稍后刷新查看')
      }
    }, 3000)
  } catch (e) {
    composingVideo.value = false
    ElMessage.error('合成失败: ' + (e?.message || ''))
  }
}

// ===== 成果展示 =====
const fetchShowcase = async () => {
  showcaseLoading.value = true
  try {
    const res = await getShowcase(projectId.value)
    showcaseData.value = res.data
  } catch (e) { ElMessage.error('加载失败') }
  finally { showcaseLoading.value = false }
}

// ===== 轮询任务 =====
const pollTask = (taskId, onProgress) => {
  return new Promise((resolve, reject) => {
    let attempts = 0
    const maxAttempts = 60
    const interval = setInterval(async () => {
      attempts++
      try {
        const res = await getTask(taskId)
        const task = res.data
        if (onProgress) onProgress(task)
        if (task.status === 'COMPLETED') { clearInterval(interval); resolve(task) }
        else if (task.status === 'FAILED') { clearInterval(interval); reject(new Error(task.errorMsg || '失败')) }
        else if (attempts >= maxAttempts) { clearInterval(interval); reject(new Error('超时')) }
      } catch { if (attempts >= maxAttempts) { clearInterval(interval); reject(new Error('查询超时')) } }
    }, 2000)
  })
}

// WebSocket
const connectWebSocket = () => {
  try {
    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
    ws = new WebSocket(`${protocol}//localhost:8080/ws/progress/${projectId.value}`)
    ws.onmessage = (event) => {
      try {
        const data = JSON.parse(event.data)
        if (data.type === 'character_image_done') {
          fetchCharacters()
          ElMessage.success('角色三视图已生成')
        } else if (data.type === 'character_image_failed') {
          ElMessage.error(data.error || '角色三视图生成失败')
        } else if (data.type === 'scene_video_done') {
          // 只刷新视频URL，保留编辑状态
          fetchScenes(selectedChapterId.value)
        } else if (data.type === 'scene_video_failed') {
          ElMessage.error(data.error || '分镜视频生成失败')
        } else if (data.type === 'parse_complete') {
          // 解析完成时完全刷新（编辑状态不重要，因为刚生成）
          fetchCharacters()
          fetchScenes(data.chapterId || selectedChapterId.value)
        }
      } catch { /* ignore */ }
    }
  } catch { /* ignore */ }
}

const onTabChange = (tab) => {
  if (tab === 'characters' || tab === 'parse') fetchCharacters()
  if (tab === 'storyboard' || tab === 'video') { if (selectedChapterId.value) fetchScenes(selectedChapterId.value) }
  if (tab === 'showcase') fetchShowcase()
  if (tab === 'video') {
    const ch = chapters.value.find(c => c.id === selectedChapterId.value)
    chapterVideoUrl.value = ch?.videoUrl || ''
    checkFfmpeg().then(r => { ffmpegAvailable.value = r?.available ?? false }).catch(() => {})
  }
}

onMounted(async () => {
  await fetchProject()
  await fetchChapters()
  await fetchCharacters()
  if (selectedChapterId.value) await fetchScenes(selectedChapterId.value)
  connectWebSocket()
  checkFfmpeg().then(r => { ffmpegAvailable.value = r?.available ?? false }).catch(() => {})
})

onUnmounted(() => {
  if (ws) { ws.close(); ws = null }
  if (composePollTimer.value) { clearInterval(composePollTimer.value) }
})
</script>

<style scoped>
.project-detail {
  max-width: 1100px;
  margin: 0 auto;
  padding: var(--space-6);
}

/* Top nav */
.detail-header {
  display: flex;
  align-items: center;
  gap: var(--space-4);
  padding: var(--space-3) var(--space-5);
  margin-bottom: var(--space-5);
  background: var(--bg-secondary);
  border: 1px solid var(--border-light);
  border-radius: var(--radius-md);
}
.header-info h1 { font-size: 18px; font-weight: 600; }
.header-desc { font-size: 12px; color: var(--text-secondary); margin-top: 2px; }
.back-btn { gap: 4px; font-size: 13px; color: var(--text-secondary); }

/* Tabs — clean, minimal */
.detail-tabs { margin-bottom: var(--space-3); }
.tab-label { font-size: 13px; font-weight: 500; }

/* Cards */
.apple-card {
  background: var(--bg-secondary);
  border: 1px solid var(--border-light);
  border-radius: var(--radius-md);
  padding: var(--space-5);
  margin-bottom: var(--space-3);
}
.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.section-title { font-size: 14px; font-weight: 600; }
.section-label { font-size: 14px; font-weight: 600; margin-bottom: var(--space-3); }
.empty-hint { text-align: center; padding: 40px; color: var(--text-secondary); font-size: 13px; }

/* Story parse */
.story-textarea :deep(textarea) { font-size: 14px; line-height: 1.6; border-radius: var(--radius-sm); }
.story-actions { display: flex; align-items: center; justify-content: space-between; margin-top: var(--space-3); }
.char-count { font-size: 12px; color: var(--text-tertiary); }
.parse-progress { margin-top: var(--space-3); }
.progress-msg { font-size: 12px; color: var(--text-secondary); margin-top: 2px; }

.char-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(200px, 1fr)); gap: var(--space-2); margin-top: var(--space-3); }
.char-card-mini { display: flex; align-items: center; gap: 10px; padding: 10px; border-radius: var(--radius-sm); background: var(--bg-tertiary); }
.char-avatar-mini { width: 38px; height: 38px; border-radius: 50%; display: flex; align-items: center; justify-content: center; color: #fff; font-weight: 600; font-size: 16px; flex-shrink: 0; }
.char-info-mini { display: flex; flex-direction: column; gap: 1px; font-size: 12px; }
.char-role-tag { font-size: 10px; padding: 1px 5px; border-radius: 3px; background: #e8e8ed; color: var(--text-tertiary); }
.role-主角 { background: #111; color: #fff; }
.role-反派 { background: #ffe8e6; color: var(--apple-red); }

/* Character images */
.char-images-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(280px, 1fr)); gap: var(--space-3); }
.char-image-card { text-align: center; }
.three-view-container { display: flex; gap: 6px; justify-content: center; margin-bottom: var(--space-3); }
.view-item { display: flex; flex-direction: column; align-items: center; gap: 2px; }
.view-img { width: 120px; height: 170px; object-fit: cover; border-radius: var(--radius-sm); background: #1a1a2e; }
.view-label { font-size: 10px; color: var(--text-tertiary); }
.three-view-placeholder { padding: 32px 16px; background: var(--bg-tertiary); border-radius: var(--radius-sm); color: var(--text-tertiary); margin-bottom: var(--space-3); font-size: 13px; }
.placeholder-icon { font-size: 36px; margin-bottom: 6px; }
.char-card-footer { margin-top: 6px; }
.char-card-name { font-size: 14px; font-weight: 600; }
.char-card-meta { font-size: 11px; color: var(--text-secondary); margin-top: 1px; }

/* Storyboard editor */
.scene-editor-list { display: flex; flex-direction: column; gap: var(--space-2); }
.scene-editor-card { padding: 0; overflow: hidden; }
.scene-editor-header { display: flex; align-items: center; gap: 10px; padding: 12px var(--space-4); cursor: pointer; user-select: none; }
.scene-editor-header:hover { background: var(--bg-tertiary); }
.scene-order-badge { width: 28px; height: 28px; border-radius: 50%; background: var(--text-primary); color: #fff; display: flex; align-items: center; justify-content: center; font-size: 12px; font-weight: 700; flex-shrink: 0; }
.scene-header-preview { flex: 1; min-width: 0; }
.scene-header-preview strong { font-size: 13px; }
.dialogue-preview { font-size: 11px; color: var(--text-secondary); margin-left: 6px; }
.scene-header-actions { display: flex; align-items: center; gap: 2px; }
.expand-icon { transition: transform 0.2s; color: var(--text-tertiary); }
.expand-icon.rotated { transform: rotate(180deg); }
.scene-editor-body { padding: 0 var(--space-4) var(--space-4); border-top: 1px solid var(--border-light); }
.edit-row { display: flex; align-items: flex-start; gap: 10px; margin-top: 10px; }
.edit-row label { width: 80px; font-size: 12px; color: var(--text-secondary); flex-shrink: 0; padding-top: 4px; }
.edit-row .el-input, .edit-row .el-input-number { flex: 1; }
.edit-actions { display: flex; justify-content: flex-end; gap: 6px; margin-top: 12px; }
.scene-batch-actions { display: flex; justify-content: center; padding: var(--space-3); margin-top: var(--space-3); }

/* Scene video */
.scene-video-grid { display: flex; flex-direction: column; gap: var(--space-3); margin-top: var(--space-3); }
.scene-video-card { padding: var(--space-4); }
.scene-video-header { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; }
.scene-num { font-weight: 600; font-size: 13px; }
.scene-char { font-size: 13px; }
.scene-video-placeholder { width: 100%; height: 140px; background: var(--bg-tertiary); border-radius: var(--radius-sm); display: flex; align-items: center; justify-content: center; font-size: 12px; color: var(--text-secondary); }
.scene-video-text { margin: 6px 0; font-size: 12px; color: var(--text-secondary); }
.scene-video-actions { margin-top: 6px; }

/* Final video */
.final-video { width: 100%; max-width: 640px; border-radius: var(--radius-sm); background: #000; }
.video-download-row { margin-top: var(--space-3); }

/* Showcase */
.showcase-section { margin-top: var(--space-3); }
.showcase-section h3 { font-size: 14px; margin: 0 0 var(--space-3); display: flex; align-items: center; gap: 6px; }
.showcase-char-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(220px, 1fr)); gap: var(--space-3); }
.showcase-char-card { text-align: center; padding: var(--space-3); background: var(--bg-tertiary); border-radius: var(--radius-sm); }
.showcase-three-view { display: flex; gap: 4px; justify-content: center; margin-bottom: 6px; }
.showcase-view-img { width: 80px; height: 115px; object-fit: cover; border-radius: 4px; background: #1a1a2e; }
.showcase-char-info { display: flex; flex-direction: column; gap: 1px; font-size: 12px; }
.showcase-char-info .role-tag { font-size: 10px; padding: 1px 4px; border-radius: 3px; background: #111; color: #fff; }
.showcase-video { margin-bottom: var(--space-3); }
.showcase-scenes { display: flex; flex-direction: column; gap: 6px; }
.showcase-scene-item { display: flex; align-items: center; gap: 8px; padding: 8px 12px; background: var(--bg-tertiary); border-radius: var(--radius-sm); }
.scene-num { font-weight: 600; width: 32px; font-size: 13px; }
.scene-char { width: 70px; font-size: 12px; }
.scene-dialogue { flex: 1; font-size: 11px; color: var(--text-secondary); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }

/* Animation */
.animate-fade-in-up { animation: fadeInUp 0.25s ease-out both; }
@keyframes fadeInUp { from { opacity: 0; transform: translateY(6px); } to { opacity: 1; transform: translateY(0); } }

/* Dialog */
.apple-dialog :deep(.el-dialog) { border-radius: var(--radius-md) !important; overflow: hidden; }
.apple-dialog :deep(.el-dialog__header) { padding: var(--space-4) var(--space-5) var(--space-2) !important; }
.apple-dialog :deep(.el-dialog__title) { font-size: 17px !important; font-weight: 600 !important; }
.apple-dialog :deep(.el-dialog__body) { padding: var(--space-2) var(--space-5) var(--space-5) !important; }
.apple-dialog :deep(.el-dialog__footer) { padding: 0 !important; }
.dialog-footer { display: flex; justify-content: flex-end; gap: var(--space-2); padding: var(--space-3) var(--space-5); border-top: 1px solid var(--border-light); }
</style>
