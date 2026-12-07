// 与 PC 端共用同一套接口
export const BASE_URL = 'https://your-domain.com' // TODO: 改成你已备案的 HTTPS 域名

function request({ url, method = 'GET', data, loading = false }) {
  if (loading) uni.showLoading({ title: '加载中', mask: true })
  return new Promise((resolve, reject) => {
    uni.request({
      url: BASE_URL + url,
      method,
      data,
      header: { 'Content-Type': 'application/json' },
      success: (res) => {
        if (res.statusCode >= 200 && res.statusCode < 300) {
          resolve(res.data)
        } else {
          const msg = (res.data && res.data.message) || '请求失败 ' + res.statusCode
          uni.showToast({ title: msg, icon: 'none' })
          reject(res)
        }
      },
      fail: (err) => {
        uni.showToast({ title: '网络错误', icon: 'none' })
        reject(err)
      },
      complete: () => loading && uni.hideLoading()
    })
  })
}

/** 上传图片，返回 { url } */
export function uploadImage(filePath) {
  return new Promise((resolve, reject) => {
    uni.uploadFile({
      url: BASE_URL + '/api/upload',
      filePath,
      name: 'file',
      success: (res) => {
        if (res.statusCode === 200) {
          resolve(JSON.parse(res.data))
        } else {
          uni.showToast({ title: '上传失败', icon: 'none' })
          reject(res)
        }
      },
      fail: reject
    })
  })
}

export const api = {
  listProducts: (params) => request({ url: '/api/products', data: params }),
  getProduct: (id) => request({ url: `/api/products/${id}` }),
  createProduct: (data) => request({ url: '/api/products', method: 'POST', data }),
  updateProduct: (id, data) => request({ url: `/api/products/${id}`, method: 'PUT', data }),
  deleteProduct: (id) => request({ url: `/api/products/${id}`, method: 'DELETE' }),
  categories: () => request({ url: '/api/products/categories' }),
  priceHistory: (id) => request({ url: `/api/products/${id}/prices` }),
  recordPrice: (id, data) => request({ url: `/api/products/${id}/prices`, method: 'POST', data })
}
