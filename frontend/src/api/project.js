import api from './index'

export function listProjects() {
  return api.get('/api/projects')
}

export function createProject(data) {
  return api.post('/api/projects', data)
}

export function getProject(id) {
  return api.get(`/api/projects/${id}`)
}

export function updateProject(id, data) {
  return api.put(`/api/projects/${id}`, data)
}

export function deleteProject(id) {
  return api.delete(`/api/projects/${id}`)
}
