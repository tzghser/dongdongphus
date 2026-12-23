import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router/index.js'
import { normalizeImageUrls } from './imageUrls.js'
const request = axios.create({ baseURL: import.meta.env.VITE_BASE_URL, timeout: 30000 })
const pending = new Set()
const expire = () => {
  localStorage.removeItem('bookstore')
  if (router.currentRoute.value.path !== '/login') { ElMessage.error('登录已失效，请重新登录'); router.replace('/login') }
}
request.interceptors.request.use(config => {
  let user = {}
  try { user = JSON.parse(localStorage.getItem('bookstore') || '{}') } catch { localStorage.removeItem('bookstore') }
  if (user.password) { delete user.password; localStorage.setItem('bookstore', JSON.stringify(user)) }
  config.headers.token = user.token || ''
  if (['post','put','delete','patch'].includes(config.method)) {
    const key = config.method + config.url + JSON.stringify(config.data)
    if (pending.has(key)) return Promise.reject(new Error('请勿重复提交'))
    pending.add(key); config.pendingKey = key
  }
  return config
})
request.interceptors.response.use(response => {
  pending.delete(response.config.pendingKey)
  const res = response.data
  normalizeImageUrls(res?.data)
  if (res?.code === '401') expire()
  if (res?.code === '403') ElMessage.error(res.msg || '没有操作权限')
  return res
}, error => {
  pending.delete(error.config?.pendingKey)
  const status = error.response?.status
  if (status === 401) expire()
  else ElMessage.error(status === 403 ? '没有操作权限' : status === 404 ? '未找到请求接口' : status >= 500 ? '服务暂时不可用，请稍后重试' : error.message === '请勿重复提交' ? error.message : error.code === 'ECONNABORTED' ? '请求超时，请稍后重试' : '网络连接失败，请检查网络和服务状态')
  return Promise.reject(error)
})
export default request
