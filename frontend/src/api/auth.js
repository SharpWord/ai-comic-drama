import api from './index'

export function login(username, password) {
  return api.post('/api/auth/login', { username, password })
}

export function register(username, password) {
  return api.post('/api/auth/register', { username, password })
}

export function getApiConfig() {
  return api.get('/api/users/config')
}

export function saveApiConfig(data) {
  return api.put('/api/users/config', data)
}

export function getProviders() {
  return api.get('/api/generation/providers')
}
