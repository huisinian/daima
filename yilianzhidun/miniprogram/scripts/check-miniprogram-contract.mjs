import { readFileSync, existsSync } from 'node:fs'
import { resolve, dirname } from 'node:path'
import { fileURLToPath } from 'node:url'

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..')
const src = resolve(root, 'src')
const failures = []
const read = (p) => {
  if (!existsSync(p)) { failures.push(`missing file: ${p}`); return '' }
  return readFileSync(p, 'utf8')
}
const check = (name, ok, detail = '') => {
  if (!ok) failures.push(`${name}${detail ? `: ${detail}` : ''}`)
}

const ROLES = ['PATIENT', 'DOCTOR', 'NURSE', 'HOSPITAL_ADMIN', 'DEPARTMENT_ADMIN', 'SUPERVISOR']
const REQUIRED_PAGES = [
  'pages/login/index',
  'pages/register/index',
  'pages/workbench/index',
  'pages/tasks/index',
  'pages/messages/index',
  'pages/profile/index',
  'pages/referral/detail',
  'pages/care/home',
  'pages/care/track',
  'pages/care/health',
  'pages/care/upload',
  'pages/care/appoint',
  'pages/care/voucher',
  'pages/emergency/index',
  'pages/module/index'
]
const REQUIRED_API = [
  'login', 'register', 'myReferrals', 'pendingReferrals', 'referralHistory', 'referralAction',
  'confirmReception', 'myRecords', 'allRecords', 'myAuthorizations', 'pendingStaff', 'hospitals', 'myLogs',
  'nurseTasks', 'traceRequests', 'createReferral', 'recommendReferral', 'allDepartments', 'allHospitals',
  'approveDepartment', 'approveHospital', 'approveStaff', 'assignStaff', 'dashboardMonitor',
  'dashboardStats', 'supervisorLogs', 'supervisorUsers', 'transactions', 'traceRequest',
  'approveTrace', 'executeTrace', 'contracts', 'appointments', 'callAppointment',
  'finishAppointment', 'inpatientList', 'inpatientOrders', 'nursingRecords',
  'createInpatientOrder', 'nurseOrders', 'nurseNursing', 'createNursing', 'executeOrder',
  'completeOrder', 'lookupPatient', 'doctorRing', 'doctorSignatures', 'aiQuestion', 'aiChat',
  'aiDraft', 'analyzeEmergency', 'recommendEmergency', 'generateEmergencyReport', 'createAuthorization',
  'revokeAuthorization', 'changePassword', 'requestViewRecord', 'viewMyRecord', 'getRecordSignature',
  'attachments', 'uploadAttachment', 'downloadAttachment', 'deleteAttachment'
]

const rolesText = read(resolve(src, 'config/roles.js'))
const apiText = read(resolve(src, 'api/index.js'))
const httpText = read(resolve(src, 'api/http.js'))
const pagesJson = existsSync(resolve(src, 'pages.json')) ? JSON.parse(read(resolve(src, 'pages.json'))) : {}
const manifestJson = existsSync(resolve(src, 'manifest.json')) ? JSON.parse(read(resolve(src, 'manifest.json'))) : {}
const workbenchPage = read(resolve(src, 'pages/workbench/index.vue'))
const careHome = read(resolve(src, 'components/CareHome.vue'))
const tasksPage = read(resolve(src, 'pages/tasks/index.vue'))
const modulePage = read(resolve(src, 'pages/module/index.vue'))

for (const role of ROLES) {
  check(`roles config: ${role}`, new RegExp(`\\b${role}\\s*:`).test(rolesText))
  check(`workbench entries: ${role}`, new RegExp(`\\b${role}\\s*:\\s*\\[`).test(rolesText))
}
check('task actions: HOSPITAL_ADMIN', rolesText.includes('HOSPITAL_ADMIN:{SUBMITTED:[[\'HOSPITAL_APPROVE\''))
check('task actions: DEPARTMENT_ADMIN', rolesText.includes('DEPARTMENT_ADMIN:{HOSPITAL_APPROVED:'))
check('task actions: DOCTOR', rolesText.includes('DOCTOR:{DEPARTMENT_APPROVED:'))
check('task actions: PATIENT', rolesText.includes('PATIENT:{SUBMITTED:'))

for (const method of REQUIRED_API) check(`api layer: ${method}`, apiText.includes(`${method}:`))

for (const page of REQUIRED_PAGES) check(`page registered: ${page}`, (pagesJson.pages || []).some((p) => p.path === page))
check('tabBar: four items', Array.isArray(pagesJson.tabBar?.list) && pagesJson.tabBar.list.length === 4)
check('manifest: urlCheck disabled', manifestJson?.['mp-weixin']?.setting?.urlCheck === false)

check('http: 401 clears token', httpText.includes('removeStorageSync(\'token\')'))
check('http: 401 clears user', httpText.includes('removeStorageSync(\'user\')'))
check('http: 401 reLaunch login', httpText.includes('reLaunch({ url: \'/pages/login/index\' })'))
check('http: non-2xx throws', httpText.includes('statusCode >= 400'))
check('http: errors throw instead of empty', httpText.includes('reject(new Error(') || httpText.includes('throw new Error'))

for (const [name, text] of [['workbench', workbenchPage], ['tasks', tasksPage], ['module', modulePage]]) {
  check(`${name}: loadError state`, /\bloadError\b/.test(text))
  check(`${name}: loadError rendered`, /v-if="loadError"/.test(text))
  check(`${name}: error caught`, /\bcatch\s*\(/.test(text))
}

check('module: AI disclaimer', modulePage.includes('不构成诊断或治疗建议'))
check('module: emergency 120 guidance', modulePage.includes('立即拨打 120') || modulePage.includes('立即拨打120'))
check('module: multi-turn chat', modulePage.includes('aiChat') || modulePage.includes('chatMessages'))
check('module: reception confirm', modulePage.includes('confirmReception'))
check('module: referral recommend', modulePage.includes('recommendReferral') || modulePage.includes('previewHospitals'))
check('workbench: patient safety banner', careHome.includes('立即拨打 120'))
check('workbench: emergency route', workbenchPage.includes("/pages/emergency/index"))
const emergencyPage = read(resolve(src, 'pages/emergency/index.vue'))
check('emergency page: analyze API', emergencyPage.includes('analyzeEmergency'))
check('emergency page: recommend API', emergencyPage.includes('recommendEmergency'))
check('emergency page: report API', emergencyPage.includes('generateEmergencyReport'))
check('emergency page: report DTO fields', emergencyPage.includes('aiAssessment') && emergencyPage.includes('handoffFacts'))
check('emergency page: 120 guidance', emergencyPage.includes('立即拨打 120') || emergencyPage.includes('立即拨打120'))
check('roles: doctor ring entry', rolesText.includes("['环签名','ring']") || rolesText.includes('ring'))
check('roles: reception entry', rolesText.includes("['接诊确认','reception']") || rolesText.includes('reception'))
check('login: register entry', read(resolve(src, 'pages/login/index.vue')).includes('register'))

if (failures.length) {
  console.error('MINIPROGRAM CONTRACT FAILED')
  for (const f of failures) console.error(`  - ${f}`)
  process.exit(1)
}
console.log('MINIPROGRAM CONTRACT PASSED')
