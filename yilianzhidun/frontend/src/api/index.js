import axios from 'axios'
import { ElMessage } from 'element-plus'

// 创建axios实例
const api = axios.create({
  baseURL: '/api',
  timeout: 15000,
  withCredentials: false
})

// 请求拦截器：安全处理token
api.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
}, error => {
  console.error('请求错误:', error)
  return Promise.reject(error)
})

// 响应拦截器：统一错误处理
api.interceptors.response.use(
  response => {
    const data = response.data
    return data
  },
  error => {
    if (!error.response) {
      ElMessage.error('网络连接失败，请检查后端服务是否启动')
      return Promise.reject(error)
    }

    // 处理401未授权
    if (error.response.status === 401) {
      ElMessage.warning('登录已过期，请重新登录')
      localStorage.removeItem('token')
      localStorage.removeItem('user')
      window.location.href = '/login'
      return Promise.reject(error)
    }

    // 服务重启后内存会话丢失时，接口常整体 403；清会话并回到登录页
    if (error.response.status === 403) {
      ElMessage.warning('登录状态已失效，请重新登录')
      localStorage.removeItem('token')
      localStorage.removeItem('user')
      if (!location.pathname.includes('/login')) {
        window.location.href = '/login'
      }
      return Promise.reject(error)
    }

    const message = error.response?.data?.message || `请求失败 (${error.response.status})`
    ElMessage.error(message)

    return Promise.reject(error)
  }
)

export default {
  login: (data) => api.post('/auth/login', data),
  register: (data) => api.post('/auth/register', data),
  signChallenge: (data) => api.post('/auth/sign', data),

  uploadRecord: (data) => api.post('/records/upload', data),
  requestViewRecord: (recordId) => api.post(`/records/${recordId}/request`),
  verifyFace: (sessionId, data) => api.post(`/records/verify-face?sessionId=${sessionId}`, data),
  scanAuth: (sessionId, data) => api.post(`/records/scan-auth?sessionId=${sessionId}`, data),
  getPatientRecords: () => api.get('/records/my'),
  getOwnRecordContent: (recordId) => api.get(`/records/${recordId}/content`),
  getAllRecords: () => api.get('/records/all'),
  getRecordSignature: (recordId) => api.get(`/records/${recordId}/signature`),

  createReferral: (data) => api.post('/referrals/create', data),
  previewReferral: (data) => api.post('/referrals/recommend', data),
  acceptReferral: (orderNo) => api.post(`/referrals/accept/${orderNo}`),
  getMyReferrals: () => api.get('/referrals/my'),
  getPendingReferrals: () => api.get('/referrals/pending'),
  transitionReferral: (orderId, data) => api.post(`/referrals/${orderId}/actions`, data),
  getReferralHistory: (orderId) => api.get(`/referrals/${orderId}/history`),
  confirmReferralReception: (orderId, data) => api.post(`/referrals/${orderId}/reception`, data),

  getApprovedHospitals: () => api.get('/organization/hospitals'),
  getAllHospitals: () => api.get('/organization/hospitals/all'),
  createHospital: (data) => api.post('/organization/hospitals', data),
  approveHospital: (id, approved) => api.post(`/organization/hospitals/${id}/approval`, { approved }),
  getDepartments: (hospitalId) => api.get(`/organization/hospitals/${hospitalId}/departments`),
  getAllDepartments: () => api.get('/organization/departments/all'),
  createDepartment: (data) => api.post('/organization/departments', data),
  approveDepartment: (id, approved) => api.post(`/organization/departments/${id}/approval`, { approved }),
  getPendingStaff: () => api.get('/organization/staff/pending'),
  assignStaff: (userId, data) => api.post(`/organization/staff/${userId}/assignment`, data),
  approveStaff: (userId, data) => api.post(`/organization/staff/${userId}/approval`, data),

  getTransactions: () => api.get('/supervisor/transactions'),
  getLogs: () => api.get('/supervisor/logs'),
  traceSignature: (logId) => api.get(`/supervisor/trace/${logId}`),

  medicalQA: (question) => api.post('/ai/qa', { question }),
  chat: (messages) => api.post('/ai/qa', { messages }),
  generateSummary: (content) => api.post('/ai/summary', { content }),
  generateDraft: (complaint) => api.post('/ai/draft', { complaint }),
  analyzeEmergency: (data) => api.post('/ai/emergency/analyze', data),
  recommendEmergency: (data) => api.post('/ai/emergency/recommend', data),
  generateEmergencyReport: (data) => api.post('/ai/emergency/report', data),
  getEmergencyCockpit: () => api.get('/ai/emergency/cockpit'),

  getHospitals: () => api.get('/hospitals'),

  getDashboardStats: () => api.get('/dashboard/stats'),
  getMonitorStats: () => api.get('/dashboard/monitor'),

  registerFace: (data) => api.post('/face/register', data),
  verifyFaceDirect: (data) => api.post('/face/verify', data),

  // 修改密码 / 个人审计日志
  changePassword: (data) => api.post('/auth/change-password', data),
  getMyLogs: () => api.get('/logs/my'),

  // 病历授权
  createAuthorization: (data) => api.post('/authorizations/create', data),
  revokeAuthorization: (id) => api.post(`/authorizations/${id}/revoke`),
  getMyAuthorizations: () => api.get('/authorizations/my'),

  // 医生：预约叫号
  getTodayAppointments: () => api.get('/appointments/today'),
  callAppointment: (id) => api.post(`/appointments/${id}/call`),
  finishAppointment: (id) => api.post(`/appointments/${id}/finish`),

  // 护士：住院医嘱 / 护理
  getInpatients: () => api.get('/inpatient/list'),
  createInpatientOrder: (data) => api.post('/inpatient/order', data),
  getInpatientOrders: (patientId) => api.get(`/inpatient/orders/${patientId}`),
  getNursingRecords: (patientId) => api.get(`/inpatient/nursing/${patientId}`),

  // 护士工作台
  getNurseStats: () => api.get('/nurse/stats'),
  getNurseTasks: () => api.get('/nurse/tasks'),
  lookupPatient: (params) => api.get('/nurse/patient/lookup', { params }),
  nurseVerifyFace: (data) => api.post('/nurse/verify-face', data),
  getNurseInpatients: () => api.get('/nurse/inpatients'),
  getNurseOrders: (patientId) => api.get(`/nurse/orders/${patientId}`),
  getNurseNursingRecords: (patientId) => api.get(`/nurse/nursing/${patientId}`),
  createNursingRecord: (data) => api.post('/nurse/nursing', data),
  executeOrder: (orderId) => api.put(`/nurse/order/${orderId}/execute`),
  completeOrder: (orderId) => api.put(`/nurse/order/${orderId}/complete`),
  getNurseReferrals: (patientId) => api.get(`/nurse/referrals/${patientId}`),
  getNurseAuthorizations: (patientId) => api.get(`/nurse/authorizations/${patientId}`),

  // 医生：TLRS 环签名管理
  getRingSet: () => api.get('/doctor/ring'),
  getMySignatures: () => api.get('/doctor/signatures'),

  // 监管：溯源双人审批
  submitTraceRequest: (data) => api.post('/supervisor/trace-request', data),
  getTraceRequests: () => api.get('/supervisor/trace-requests'),
  approveTraceRequest: (id) => api.post(`/supervisor/trace-request/${id}/approve`),
  executeTrace: (id) => api.post(`/supervisor/trace-request/${id}/execute`),
  checkLinkability: (data) => api.post('/supervisor/linkability', data),

  // 监管：全域用户管理
  getAllUsers: () => api.get('/supervisor/users'),
  toggleUser: (id) => api.post(`/supervisor/users/${id}/toggle`),

  // 监管：区块链管理
  getContracts: () => api.get('/supervisor/contracts'),
  compareHash: (data) => api.post('/supervisor/compare-hash', data),
  batchVerify: () => api.post('/supervisor/batch-verify'),

  // 性能基准
  getBenchmark: () => api.get('/benchmark/run')
}
