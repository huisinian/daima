import assert from 'node:assert/strict'
import fs from 'node:fs'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..')
const read = relative => fs.readFileSync(path.join(root, relative), 'utf8')

const requiredFiles = [
  'src/styles/tokens.css',
  'src/styles/product-ui.css',
  'src/composables/useReducedMotion.js',
  'src/config/navigation.js',
  'src/utils/presentation.js',
  'src/components/product/PageHeader.vue',
  'src/components/product/MetricTile.vue',
  'src/components/product/StatusBadge.vue',
  'src/components/product/StatePanel.vue',
  'src/components/shell/StaffSidebar.vue',
  'src/components/shell/PatientHeader.vue',
  'src/components/shell/ProductTopbar.vue'
]

for (const file of requiredFiles) {
  assert.ok(fs.existsSync(path.join(root, file)), `Missing product UI foundation: ${file}`)
}

const tokens = read('src/styles/tokens.css')
const productUI = read('src/styles/product-ui.css')
const main = read('src/main.js')

for (const token of [
  '--med-page', '--med-surface', '--med-surface-muted', '--med-ink',
  '--med-ink-secondary', '--med-ink-muted', '--med-accent',
  '--med-accent-soft', '--med-warning', '--med-danger', '--med-ai',
  '--med-radius-card', '--med-radius-control', '--med-motion-fast', '--med-motion-base'
]) {
  assert.match(tokens, new RegExp(`${token}\\s*:`), `Missing semantic token: ${token}`)
}

assert.match(`${tokens}\n${productUI}`, /@media\s*\(prefers-reduced-motion:\s*reduce\)/,
  'Reduced-motion users must receive terminal UI states')
assert.doesNotMatch(`${tokens}\n${productUI}`, /#3b82f6|linear-gradient\([^)]*(?:#7ea6ff|#a78bfa)/i,
  'The product foundation must not reintroduce generic blue or AI-purple gradients')
assert.match(main, /styles\/tokens\.css/, 'The application must load semantic tokens')
assert.match(main, /styles\/product-ui\.css/, 'The application must load product primitives')

const layout = read('src/views/Layout.vue')
assert.match(layout, /userStore\.isPatient/, 'The authenticated shell must branch for patient users')
assert.match(layout, /class="patient-shell"/, 'Patients need a service-portal shell')
assert.match(layout, /class="staff-shell"/, 'Staff need an operational workspace shell')
assert.match(layout, /name="route-shift"[\s\S]*mode="out-in"/, 'Route changes need a controlled transition')
assert.match(layout, /userStore\.logout\(\)/, 'Logout must retain the authenticated store behavior')

const importModule = async relative => {
  const source = read(relative)
  return import(`data:text/javascript;base64,${Buffer.from(source).toString('base64')}`)
}
const { getNavigationGroups, getPageMeta } = await importModule('src/config/navigation.js')
const { getStatusPresentation, getRiskPresentation, getAdapterPresentation } = await importModule('src/utils/presentation.js')

const rolePaths = {
  PATIENT: ['/dashboard', '/patient/records', '/patient/referrals', '/patient/qrcode', '/patient/authorizations', '/patient/face-register', '/patient/profile'],
  DOCTOR: ['/dashboard', '/ai-cockpit', '/doctor/records', '/doctor/upload', '/doctor/referral-create', '/doctor/pending', '/doctor/appointments', '/doctor/inpatient', '/doctor/ring'],
  NURSE: ['/dashboard', '/ai-cockpit', '/nurse/tasks', '/nurse/patients', '/nurse/inpatient', '/nurse/coordination', '/nurse/logs'],
  HOSPITAL_ADMIN: ['/dashboard', '/ai-cockpit', '/organization/manage', '/organization/referrals'],
  DEPARTMENT_ADMIN: ['/dashboard', '/ai-cockpit', '/organization/referrals'],
  SUPERVISOR: ['/dashboard', '/ai-cockpit', '/supervisor/transactions', '/supervisor/logs', '/supervisor/trace', '/supervisor/users', '/supervisor/monitor', '/supervisor/blockchain', '/organization/manage']
}

for (const [role, expectedPaths] of Object.entries(rolePaths)) {
  const actual = getNavigationGroups(role).flatMap(group => group.items.map(item => item.path))
  assert.deepEqual(actual, expectedPaths, `${role} navigation must expose each permitted top-level route exactly once`)
  for (const routePath of actual) {
    assert.ok(getPageMeta(routePath).title, `${routePath} needs a page title`)
  }
}

for (const status of ['APPLIED', 'HOSPITAL_REVIEW', 'DEPARTMENT_REVIEW', 'ACCEPTED', 'RETURNED', 'SUPPLEMENT_REQUIRED', 'EXECUTING', 'COMPLETED', 'CANCELLED', 'TIMEOUT', 'REASSIGNED']) {
  const presentation = getStatusPresentation(status)
  assert.notEqual(presentation.label, status, `${status} needs a human-readable label`)
  assert.ok(presentation.tone && presentation.icon, `${status} needs non-color status semantics`)
}

assert.equal(getRiskPresentation('CRITICAL').tone, 'danger', 'Critical risk must use the danger semantic')
assert.match(getAdapterPresentation('MOCK').label, /模拟/, 'Mock adapters must be visibly labelled')

console.log('Product shell foundation contract passed.')
