export const baseUrl = import.meta.env.VITE_API_BASE_URL || '/api'

export function request(options) {
  const token = uni.getStorageSync('token')
  return new Promise((resolve, reject) => {
    uni.request({
      ...options,
      url: `${baseUrl}${options.url}`,
      header: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}), ...(options.header || {}) },
      success(response) {
        if (response.statusCode === 401) {
          uni.removeStorageSync('token'); uni.removeStorageSync('user')
          uni.reLaunch({ url: '/pages/login/index' })
          return reject(new Error('登录已失效'))
        }
        if (response.statusCode >= 400 || response.data?.code !== 200) {
          const message = response.data?.message || `请求失败（${response.statusCode}）`
          uni.showToast({ title: message, icon: 'none' }); return reject(new Error(message))
        }
        resolve(response.data.data)
      },
      fail(error) { uni.showToast({ title: '网络连接失败', icon: 'none' }); reject(error) }
    })
  })
}

export function uploadFile({ url, filePath, name = 'file', formData = {} }) {
  const token = uni.getStorageSync('token')
  return new Promise((resolve, reject) => uni.uploadFile({
    url: `${baseUrl}${url}`, filePath, name, formData,
    header: token ? { Authorization: `Bearer ${token}` } : {},
    success(response) {
      let body
      try { body = JSON.parse(response.data) } catch (_) { return reject(new Error('上传响应格式异常')) }
      if (response.statusCode >= 400 || body.code !== 200) {
        const message = body.message || `上传失败（${response.statusCode}）`; uni.showToast({ title: message, icon: 'none' }); return reject(new Error(message))
      }
      resolve(body.data)
    },
    fail(error) { uni.showToast({ title: '文件上传失败', icon: 'none' }); reject(error) }
  }))
}

export function downloadFile(url) {
  const token = uni.getStorageSync('token')
  return new Promise((resolve, reject) => uni.downloadFile({
    url: `${baseUrl}${url}`, header: token ? { Authorization: `Bearer ${token}` } : {},
    success(response) { response.statusCode === 200 ? resolve(response.tempFilePath) : reject(new Error(`下载失败（${response.statusCode}）`)) },
    fail(error) { uni.showToast({ title: '文件下载失败', icon: 'none' }); reject(error) }
  }))
}
