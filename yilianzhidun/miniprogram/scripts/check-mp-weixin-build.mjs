import { readFileSync, existsSync, readdirSync, statSync } from 'node:fs'
import { resolve, dirname, relative, extname } from 'node:path'
import { fileURLToPath } from 'node:url'

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..')
const dist = resolve(root, 'dist/build/mp-weixin')
const failures = []
const check = (name, ok, detail = '') => { if (!ok) failures.push(`${name}${detail ? `: ${detail}` : ''}`) }

check('dist exists', existsSync(dist), dist)
const appJsonPath = resolve(dist, 'app.json')
check('app.json exists', existsSync(appJsonPath))
const app = existsSync(appJsonPath) ? JSON.parse(readFileSync(appJsonPath, 'utf8')) : {}

const REQUIRED_PAGES = [
  'pages/login/index',
  'pages/workbench/index',
  'pages/tasks/index',
  'pages/messages/index',
  'pages/profile/index',
  'pages/referral/detail',
  'pages/module/index'
]
for (const page of REQUIRED_PAGES) {
  check(`page compiled: ${page}`, (app.pages || []).includes(page))
  check(`page js: ${page}`, existsSync(resolve(dist, `${page}.js`)))
  check(`page wxml: ${page}`, existsSync(resolve(dist, `${page}.wxml`)))
}
check('tabBar: four items', Array.isArray(app.tabBar?.list) && app.tabBar.list.length === 4)
for (const item of app.tabBar?.list || []) {
  check(`tab icon: ${item.iconPath}`, existsSync(resolve(dist, item.iconPath)))
  check(`tab selected icon: ${item.selectedIconPath}`, existsSync(resolve(dist, item.selectedIconPath)))
}
check('logo exists', existsSync(resolve(dist, 'static/logo.png')))

const projectConfigPath = resolve(dist, 'project.config.json')
check('project.config.json exists', existsSync(projectConfigPath))
if (existsSync(projectConfigPath)) {
  const cfg = JSON.parse(readFileSync(projectConfigPath, 'utf8'))
  check('project urlCheck disabled', cfg.setting?.urlCheck === false)
  check('project appid tourist/test', /touristappid|^$/.test(cfg.appid || ''), String(cfg.appid))
}

const walk = (dir) => readdirSync(dir).flatMap((name) => {
  const full = resolve(dir, name)
  return statSync(full).isDirectory() ? walk(full) : [full]
})
if (existsSync(dist)) {
  const files = walk(dist)
  const textFiles = files.filter((f) => ['.js', '.json', '.wxml', '.wxss'].includes(extname(f)))
  for (const f of textFiles) {
    const rel = relative(dist, f)
    check(`no env file: ${rel}`, !/\.env/.test(rel))
    const text = readFileSync(f, 'utf8')
    check(`no private key: ${rel}`, !text.includes('PRIVATE KEY'))
    check(`no sk- secret: ${rel}`, !/sk-[A-Za-z0-9]{16,}/.test(text))
  }
}

if (failures.length) {
  console.error('MP-WEIXIN ARTIFACT FAILED')
  for (const f of failures) console.error(`  - ${f}`)
  process.exit(1)
}
console.log('MP-WEIXIN ARTIFACT PASSED')
