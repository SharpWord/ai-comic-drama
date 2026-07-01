import api from './index'

export function listScenes(chapterId) {
  return api.get(`/api/storyboard/chapter/${chapterId}`)
}

export function createScene(data) {
  return api.post('/api/storyboard/scene', data)
}

export function updateScene(id, data) {
  return api.put(`/api/storyboard/${id}`, data)
}

export function deleteScene(id) {
  return api.delete(`/api/storyboard/scene/${id}`)
}

export function reorderScenes(scenes) {
  return api.put('/api/storyboard/reorder', scenes)
}

export function batchSaveScenes(chapterId, scenes) {
  return api.post(`/api/storyboard/batch/${chapterId}`, scenes)
}
