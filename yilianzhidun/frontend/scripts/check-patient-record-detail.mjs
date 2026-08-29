import fs from 'node:fs'
import path from 'node:path'

const root = process.cwd()
const read = (file) => fs.readFileSync(path.join(root, file), 'utf8')

const requireText = (file, text) => {
  if (!read(file).includes(text)) {
    throw new Error(`${file} missing ${text}`)
  }
}

requireText('src/router/index.js', "../views/patient/RecordsOwn.vue")
requireText('src/api/index.js', 'getOwnRecordContent')
requireText('src/views/patient/RecordsOwn.vue', '查看详情')
requireText('src/views/patient/RecordsOwn.vue', 'api.getOwnRecordContent')
requireText('index.html', '/assets/PatientNavDeep.css')

if (!fs.existsSync(path.join(root, 'public/assets/PatientNavDeep.css'))) {
  throw new Error('public/assets/PatientNavDeep.css missing')
}

console.log('patient record detail contract passed')
