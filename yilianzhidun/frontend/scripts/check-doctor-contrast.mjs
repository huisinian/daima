import { chromium } from 'file:///C:/Users/huisinian/.cache/codex-runtimes/codex-primary-runtime/dependencies/node/node_modules/playwright/index.mjs'

const base = process.env.FRONTEND_PREVIEW_URL || 'http://127.0.0.1:4173'
const routes = [
  {
    path: '/doctor/records',
    selectors: ['.page-title', '.page-desc']
  },
  {
    path: '/doctor/referral-create',
    selectors: ['.page-title', '.page-desc', '.card-title', '.el-form-item__label', '.notice-title', '.notice-desc']
  }
]

function assert(condition, message) {
  if (!condition) throw new Error(message)
}

const browser = await chromium.launch({ headless: true, executablePath: 'C:/Program Files/Google/Chrome/Application/chrome.exe' })

try {
  const context = await browser.newContext({ viewport: { width: 1600, height: 1000 } })
  await context.addInitScript(() => {
    localStorage.setItem('token', 'contrast-test-token')
    localStorage.setItem('user', JSON.stringify({ userId: 2, username: 'doctor1', realName: '李医生', role: 'DOCTOR' }))
  })
  const page = await context.newPage()
  await page.route('**/api/**', async (route) => {
    await route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ code: 200, data: [] }) })
  })

  for (const entry of routes) {
    await page.goto(`${base}${entry.path}`, { waitUntil: 'networkidle' })
    for (const selector of entry.selectors) {
      const count = await page.locator(selector).count()
      assert(count > 0, `${entry.path}: missing ${selector}`)
      for (let index = 0; index < count; index += 1) {
        const sample = await page.locator(selector).nth(index).evaluate((element) => {
          const parse = (value) => {
            const match = value.match(/rgba?\(([^)]+)\)/)
            if (!match) return null
            const parts = match[1].split(',').map(Number)
            return { r: parts[0], g: parts[1], b: parts[2], a: parts.length > 3 ? parts[3] : 1 }
          }
          const luminance = ({ r, g, b }) => [r, g, b]
            .map((value) => {
              const normalized = value / 255
              return normalized <= 0.03928 ? normalized / 12.92 : ((normalized + 0.055) / 1.055) ** 2.4
            })
            .reduce((sum, value, channel) => sum + value * [0.2126, 0.7152, 0.0722][channel], 0)
          const findBackground = () => {
            let node = element
            while (node) {
              const background = parse(getComputedStyle(node).backgroundColor)
              if (background && background.a >= 0.95) return background
              node = node.parentElement
            }
            return { r: 255, g: 255, b: 255, a: 1 }
          }
          const style = getComputedStyle(element)
          const foreground = parse(style.color)
          const background = findBackground()
          const lighter = Math.max(luminance(foreground), luminance(background))
          const darker = Math.min(luminance(foreground), luminance(background))
          return {
            text: element.textContent.trim().replace(/\s+/g, ' ').slice(0, 80),
            color: style.color,
            background: `rgb(${background.r}, ${background.g}, ${background.b})`,
            ratio: Number(((lighter + 0.05) / (darker + 0.05)).toFixed(2)),
            fontSize: Number.parseFloat(style.fontSize),
            fontWeight: Number(style.fontWeight) || 400
          }
        })
        const largeText = sample.fontSize >= 24 || (sample.fontSize >= 18.66 && sample.fontWeight >= 700)
        const threshold = largeText ? 3 : 4.5
        assert(sample.ratio >= threshold, `${entry.path} ${selector} “${sample.text}” contrast ${sample.ratio}:1 (${sample.color} on ${sample.background}), expected >= ${threshold}:1`)
      }
    }
  }
  console.log('DOCTOR_CONTRAST_CHECK_OK')
} finally {
  await browser.close()
}
