import { defineStore } from 'pinia'
import { login as loginApi, register as registerApi, getApiConfig, saveApiConfig } from '@/api/auth'
import { ElMessage } from 'element-plus'

export const useUserStore = defineStore('user', {
  state: () => ({
    user: JSON.parse(localStorage.getItem('user') || 'null'),
    token: localStorage.getItem('token') || '',
    apiConfig: {
      hasKey: false,
      // 文本
      textKey: '', textHasKey: false, textProvider: 'zhipu', textBaseUrl: '', textModel: '',
      // 图片
      imageKey: '', imageHasKey: false, imageProvider: 'zhipu-img', imageModel: '',
      // 视频
      videoKey: '', videoHasKey: false, videoProvider: 'zhipu-video', videoModel: ''
    }
  }),

  getters: {
    isLoggedIn: (state) => !!state.token,
    username: (state) => state.user?.username || '',
    nickname: (state) => state.user?.nickname || '',
    hasApiKey: (state) => state.apiConfig.hasKey
  },

  actions: {
    async login(username, password) {
      const res = await loginApi(username, password)
      if (res.code === 200) {
        this.token = res.data.token; this.user = res.data.user
        localStorage.setItem('token', res.data.token)
        localStorage.setItem('user', JSON.stringify(res.data.user))
        ElMessage.success('登录成功')
        return res.data
      } else { ElMessage.error(res.message || '登录失败'); throw new Error(res.message) }
    },
    async register(username, password) {
      const res = await registerApi(username, password)
      if (res.code === 200) {
        const lr = await loginApi(username, password)
        if (lr.code === 200) {
          this.token = lr.data.token; this.user = lr.data.user
          localStorage.setItem('token', lr.data.token)
          localStorage.setItem('user', JSON.stringify(lr.data.user))
        }
        ElMessage.success('注册成功')
        return lr.data
      } else { ElMessage.error(res.message || '注册失败'); throw new Error(res.message) }
    },
    async fetchApiConfig() {
      try {
        const res = await getApiConfig()
        if (res.code === 200) {
          const d = res.data
          this.apiConfig = {
            hasKey: d.hasKey === true || d.hasKey === 'true',
            textKey: d.textKey || '', textHasKey: d.textHasKey === true,
            textProvider: d.textProvider || 'zhipu', textBaseUrl: d.textBaseUrl || '', textModel: d.textModel || '',
            imageKey: d.imageKey || '', imageHasKey: d.imageHasKey === true,
            imageProvider: d.imageProvider || 'zhipu-img', imageModel: d.imageModel || '',
            videoKey: d.videoKey || '', videoHasKey: d.videoHasKey === true,
            videoProvider: d.videoProvider || 'zhipu-video', videoModel: d.videoModel || ''
          }
        }
      } catch (e) { /* ignore */ }
    },
    async saveApiConfig(data) {
      const res = await saveApiConfig(data)
      if (res.code === 200) { await this.fetchApiConfig(); ElMessage.success('AI 配置已保存') }
      else { ElMessage.error(res.message || '保存失败'); throw new Error(res.message) }
    },
    logout() {
      this.token = ''; this.user = null
      this.apiConfig = { hasKey: false,
        textKey: '', textHasKey: false, textProvider: 'zhipu', textBaseUrl: '', textModel: '',
        imageKey: '', imageHasKey: false, imageProvider: 'zhipu-img', imageModel: '',
        videoKey: '', videoHasKey: false, videoProvider: 'zhipu-video', videoModel: '' }
      localStorage.removeItem('token'); localStorage.removeItem('user')
    }
  }
})
