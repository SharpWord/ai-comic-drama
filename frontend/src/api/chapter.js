import api from './index'

export function listChapters(projectId) {
  return api.get(`/api/chapters/project/${projectId}`)
}

export function createChapter(data) {
  return api.post('/api/chapters', data)
}

export function updateChapter(id, data) {
  return api.put(`/api/chapters/${id}`, data)
}

export function deleteChapter(id) {
  return api.delete(`/api/chapters/${id}`)
}
