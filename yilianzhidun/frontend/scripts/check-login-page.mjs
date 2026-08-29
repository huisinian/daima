import fs from 'node:fs'
import path from 'node:path'
import process from 'node:process'

const file = path.resolve('src/views/Login.vue')
const source = fs.readFileSync(file, 'utf8')
const required = [
  '可信急救转诊智能体',
  'AI 分析病情',
  '急救患者',
  '智能推荐医院',
  '可信病历交接',
  '转诊追踪',
  'patient1',
  'doctor1',
  'supervisor1',
  'nurse1',
  'vital-grid',
  'ecg-wave',
  'hospital-network'
]

const forbidden = ['#667eea', '#764ba2', '#a78bfa', 'v1.0.0', '医疗隐私计算']
const failures = []

for (const token of required) {
  if (!source.includes(token)) failures.push(`missing: ${token}`)
}
for (const token of forbidden) {
  if (source.includes(token)) failures.push(`forbidden: ${token}`)
}
if (!/min-height\s*:\s*100dvh/.test(source)) failures.push('missing: min-height 100dvh')
if (!/prefers-reduced-motion\s*:\s*reduce/.test(source)) failures.push('missing: reduced motion fallback')

if (failures.length) {
  console.error(`Login page contract failed:\n${failures.map(item => `- ${item}`).join('\n')}`)
  process.exit(1)
}

console.log('Login page contract passed.')
