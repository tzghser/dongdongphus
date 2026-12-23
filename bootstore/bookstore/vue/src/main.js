import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import '@/assets/css/global.css'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import { normalizeImageUrls } from '@/utils/imageUrls.js'

try {
  const storedUser = localStorage.getItem('bookstore')
  if (storedUser) {
    const user = JSON.parse(storedUser)
    normalizeImageUrls(user)
    localStorage.setItem('bookstore', JSON.stringify(user))
  }
} catch {
  localStorage.removeItem('bookstore')
}

const app = createApp(App)

app.use(router)
app.use(ElementPlus, { locale: zhCn })
app.mount('#app')

import * as ElementPlusIconsVue from '@element-plus/icons-vue'

for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
    app.component(key, component)
}
