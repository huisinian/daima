import { defineConfig } from 'vite'
import uni from '@dcloudio/vite-plugin-uni'
import { cpSync, existsSync } from 'node:fs'
import { resolve } from 'node:path'

function copyStaticAssets() {
  return {
    name: 'copy-mini-program-static-assets',
    writeBundle(options) {
      if (!options.dir) return
      const source = resolve(process.cwd(), 'src/static')
      if (existsSync(source)) cpSync(source, resolve(options.dir, 'static'), { recursive: true })
    }
  }
}

export default defineConfig({ plugins: [uni(), copyStaticAssets()] })
