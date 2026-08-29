import assert from 'node:assert/strict'
import fs from 'node:fs'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..')
const read = file => fs.readFileSync(path.join(root, file), 'utf8')
const index = read('index.html')
const product = read('src/styles/product-ui.css')
const tokens = read('src/styles/tokens.css')
const legacy = read('src/styles/main.css')
const dashboard = read('src/views/Dashboard.vue')

assert.doesNotMatch(index, /<html[^>]*class=["'][^"']*dark/i, 'Light product shell must not force Element Plus dark variables')
for (const token of ['--el-text-color-primary', '--el-text-color-regular', '--el-text-color-placeholder', '--el-bg-color']) {
  assert.ok(product.includes(token), `Product theme must explicitly define ${token}`)
}
for (const selector of ['.el-form-item__label', '.el-input__inner', '.el-textarea__inner', '.el-card']) {
  assert.ok(product.includes(selector), `Product theme must protect contrast for ${selector}`)
}
for (const [token, value] of [
  ['--med-page', '#f4f7f7'],
  ['--med-surface', '#ffffff'],
  ['--med-ink', '#172b36'],
  ['--med-ink-secondary', '#526672'],
  ['--med-ink-muted', '#6b7f89'],
  ['--med-accent', '#167d73'],
  ['--med-radius-control', '10px'],
  ['--med-radius-card', '14px']
]) {
  assert.match(tokens.toLowerCase(), new RegExp(`${token}:\\s*${value}`), `Design token ${token} must be ${value}`)
}
for (const selector of [
  '.el-input-number', '.el-form-item__error', '.el-select-dropdown', '.el-dropdown-menu',
  '.el-pagination', '.el-tag', '.el-message', '.el-empty__description', '.el-descriptions'
]) {
  assert.ok(product.includes(selector), `Product theme must include a readable ${selector} state`)
}
assert.ok(product.includes('@media (max-width: 768px)'), 'Forms and actions must adapt below 768px')
assert.ok(legacy.includes('.page-shell'), 'Legacy pages must share a readable content shell')
assert.ok(legacy.includes('.el-form'), 'Legacy form pages must receive consistent spacing and surface treatment')
for (const route of ['/doctor/records', '/doctor/upload', '/doctor/referral-create', '/doctor/pending', '/nurse/tasks', '/nurse/patients', '/nurse/inpatient', '/nurse/coordination', '/supervisor/transactions', '/supervisor/logs', '/supervisor/trace']) {
  assert.ok(dashboard.includes(route), `Dashboard must preserve original function entry ${route}`)
}
console.log('Visual safety and function-preservation contract passed.')
