import api from './index'

export function startGeneration(chapterId) {
  return api.post(`/api/generation/start/${chapterId}`)
}

export function parseStory(chapterId, storyText, projectId) {
  return api.post(`/api/generation/parse/${chapterId}`, { storyText, projectId: String(projectId) })
}

export function startFullGeneration(chapterId, storyText, projectId) {
  return api.post(`/api/generation/full-start/${chapterId}`, { storyText, projectId: String(projectId) })
}

// 人物形象生成
export function generateCharacterImage(characterId, projectId) {
  return api.post(`/api/generation/character/${characterId}/image`, { projectId: String(projectId) })
}

export function generateAllCharacterImages(projectId) {
  return api.post(`/api/generation/characters/${projectId}/images`, {})
}

// 逐分镜视频
export function generateSceneVideo(sceneId, projectId) {
  return api.post(`/api/generation/scene/${sceneId}/video`, { projectId: String(projectId) })
}

export function generateAllSceneVideos(chapterId, projectId) {
  return api.post(`/api/generation/scenes/${chapterId}/videos`, { projectId: String(projectId) })
}

// 合成最终视频
export function composeChapterVideo(chapterId) {
  return api.post(`/api/generation/chapter/${chapterId}/compose`)
}

export function checkFfmpeg() {
  return api.get('/api/generation/ffmpeg/status')
}

// 成果展示
export function getShowcase(projectId) {
  return api.get(`/api/generation/showcase/${projectId}`)
}

// 通用
export function getTask(taskId) {
  return api.get(`/api/generation/task/${taskId}`)
}

export function getProjectTasks(projectId) {
  return api.get(`/api/generation/project/${projectId}/tasks`)
}

export function getProjectCharacters(projectId) {
  return api.get(`/api/generation/characters/${projectId}`)
}

// 风格预设
export function getStyleOptions() {
  return api.get('/api/generation/styles')
}
