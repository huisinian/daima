const statusMap = {
  APPLIED: ['已申请', 'info', 'DocumentAdd'],
  HOSPITAL_REVIEW: ['医院审核中', 'warning', 'OfficeBuilding'],
  DEPARTMENT_REVIEW: ['科室审核中', 'warning', 'FirstAidKit'],
  ACCEPTED: ['已接收', 'success', 'CircleCheck'],
  RETURNED: ['已退回', 'danger', 'RefreshLeft'],
  SUPPLEMENT_REQUIRED: ['待补充材料', 'warning', 'Warning'],
  EXECUTING: ['转诊执行中', 'info', 'Van'],
  COMPLETED: ['已完成', 'success', 'Select'],
  CANCELLED: ['已取消', 'neutral', 'CircleClose'],
  TIMEOUT: ['已超时', 'danger', 'Timer'],
  REASSIGNED: ['已改派', 'info', 'Switch']
}

const riskMap = {
  LOW: ['低风险', 'success', 'CircleCheck'],
  MEDIUM: ['需关注', 'warning', 'Warning'],
  HIGH: ['高风险', 'danger', 'WarningFilled'],
  CRITICAL: ['急症风险', 'danger', 'WarnTriangleFilled']
}

const adapterMap = {
  REAL: ['正式适配器', 'success', 'Connection'],
  MOCK: ['模拟适配器', 'warning', 'SetUp'],
  DISABLED: ['未启用', 'neutral', 'CircleClose'],
  ERROR: ['连接异常', 'danger', 'Warning']
}

const resolve = (map, value, fallbackLabel) => {
  const [label, tone, icon] = map[value] || [fallbackLabel || '未知状态', 'neutral', 'QuestionFilled']
  return { label, tone, icon }
}

export const getStatusPresentation = status => resolve(statusMap, status, status || '未知状态')
export const getRiskPresentation = risk => resolve(riskMap, risk, risk || '未评估')
export const getAdapterPresentation = mode => resolve(adapterMap, mode, mode || '未配置')

export function formatDateTime(value) {
  if (!value) return '暂无'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return '暂无'
  return new Intl.DateTimeFormat('zh-CN', { dateStyle: 'medium', timeStyle: 'short' }).format(date)
}
