import assert from 'node:assert/strict'
import fs from 'node:fs'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..')
const read = relative => fs.readFileSync(path.join(root, relative), 'utf8')

const records = read('src/views/patient/Records.vue')
assert.match(
  records,
  /api\.getPatientRecords\(\)/,
  'The patient records page must use the patient-scoped records endpoint'
)
assert.doesNotMatch(
  records,
  /api\.getAllRecords\(\)/,
  'The patient records page must not call the doctor-only records endpoint'
)

const dashboard = read('src/views/Dashboard.vue')
for (const method of ['getPatientRecords', 'getMyReferrals', 'getMyAuthorizations']) {
  assert.match(
    dashboard,
    new RegExp(`api\\.${method}\\(\\)`),
    `The patient dashboard must derive its metrics from ${method}`
  )
}

const referrals = read('src/views/patient/Referrals.vue')
assert.match(
  referrals,
  /getStatusPresentation/,
  'Patient referral statuses must use the shared workflow status presentation'
)

console.log('Patient data access contract passed.')
