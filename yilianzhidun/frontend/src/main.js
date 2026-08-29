import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import zhCn from 'element-plus/dist/locale/zh-cn.mjs'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import App from './App.vue'
import router from './router'
import { useUserStore } from './store/user'
import './styles/tokens.css'
import './styles/product-ui.css'
import './styles/main.css'

const app = createApp(App)
const pinia = createPinia()

app.use(pinia)

// 初始化store（必须在router之前）
const userStore = useUserStore()
userStore.initFromStorage()

app.use(router)
app.use(ElementPlus, { locale: zhCn })

for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(key, component)
}

app.mount('#app')
