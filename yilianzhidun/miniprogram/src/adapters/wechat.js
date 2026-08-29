const mode = import.meta.env.VITE_WECHAT_ADAPTER || 'mock'
export async function getWechatLoginCode() {
  if (mode === 'mock') return { mode:'mock', code:`mock-${Date.now()}` }
  const result = await uni.login({ provider:'weixin' })
  if (!result.code) throw new Error('微信登录凭证获取失败')
  return { mode:'official', code:result.code }
}
export function adapterStatus() { return mode === 'official' ? '正式微信适配器' : '模拟微信适配器' }
