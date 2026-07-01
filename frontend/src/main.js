import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import {
  Plus, ArrowLeft, Edit, User, VideoCamera, VideoPlay,
  PictureFilled, MagicStick, Delete, Check, Refresh, Setting,
  Loading, InfoFilled, WarningFilled
} from '@element-plus/icons-vue'
import zhCn from 'element-plus/dist/locale/zh-cn.mjs'
import App from './App.vue'
import router from './router'

const app = createApp(App)

// 按需注册图标（仅注册实际使用的 15 个，替代全量 ~200 个图标注册）
const icons = {
  Plus, ArrowLeft, Edit, User, VideoCamera, VideoPlay,
  PictureFilled, MagicStick, Delete, Check, Refresh, Setting,
  Loading, InfoFilled, WarningFilled
}
for (const [key, component] of Object.entries(icons)) {
  app.component(key, component)
}

app.use(createPinia())
app.use(router)
app.use(ElementPlus, { locale: zhCn })
app.mount('#app')
