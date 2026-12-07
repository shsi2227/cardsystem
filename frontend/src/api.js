import axios from 'axios'
import { ElMessage } from 'element-plus'
import { getToken, clearAuth } from './utils/auth'

const request = axios.create({ baseURL: '/api', timeout: 20000 })

// 请求拦截：自动附加 token
request.interceptors.request.use((config) => {
  const token = getToken()
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

// 响应拦截：统一错误提示，401 清登录态
request.interceptors.response.use(
  (res) => res.data,
  (err) => {
    if (err.response?.status === 401) {
      clearAuth()
      window.location.reload()
    }
    const msg = err.response?.data?.message || err.message || '请求失败'
    ElMessage.error(msg)
    return Promise.reject(err)
  }
)

export default {
  // 认证
  login: (data) => request.post('/auth/login', data),
  me: () => request.get('/auth/me'),

  // 物品
  listProducts: (params) => request.get('/products', { params }),
  getProduct: (id) => request.get(`/products/${id}`),
  createProduct: (data) => request.post('/products', data),
  updateProduct: (id, data) => request.put(`/products/${id}`, data),
  deleteProduct: (id) => request.delete(`/products/${id}`),
  categories: () => request.get('/products/categories'),

  // 价格
  recordPrice: (id, data) => request.post(`/products/${id}/prices`, data),
  priceHistory: (id) => request.get(`/products/${id}/prices`),
  deletePrice: (id, recordId) => request.delete(`/products/${id}/prices/${recordId}`),

  // 上传（走 request 实例以携带 token）
  upload: (file) => {
    const fd = new FormData()
    fd.append('file', file)
    return request.post('/upload', fd)
  },

  // 用户管理
  listUsers: () => request.get('/sys/users'),
  createUser: (data) => request.post('/sys/users', data),
  updateUser: (id, data) => request.put(`/sys/users/${id}`, data),
  resetPassword: (id, data) => request.post(`/sys/users/${id}/reset-password`, data),
  deleteUser: (id) => request.delete(`/sys/users/${id}`),

  // 角色管理
  listRoles: () => request.get('/sys/roles'),
  createRole: (data) => request.post('/sys/roles', data),
  updateRole: (id, data) => request.put(`/sys/roles/${id}`, data),
  deleteRole: (id) => request.delete(`/sys/roles/${id}`),
  listMenus: () => request.get('/sys/menus')
}
