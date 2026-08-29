import assert from 'node:assert/strict'
import fs from 'node:fs'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

const root=path.resolve(path.dirname(fileURLToPath(import.meta.url)),'..')
const read=file=>fs.readFileSync(path.join(root,file),'utf8')
const dashboard=read('src/views/Dashboard.vue')

for(const anchor of ['patient-home','doctor-home','nurse-home','admin-home','supervisor-home']){
  assert.match(dashboard,new RegExp(`class="[^"]*${anchor}`),`Dashboard is missing ${anchor}`)
}
for(const copy of ['下一步行动','AI 病情分析','转诊交接任务','待审批转诊','审计与异常']){
  assert.match(dashboard,new RegExp(copy),`Dashboard is missing role objective: ${copy}`)
}
assert.doesNotMatch(dashboard,/welcome-banner|#7ea6ff|#a78bfa/i,'Legacy generic dashboard styling must be removed')
const cockpit=read('src/views/AICockpit.vue')
for(const copy of ['急救患者','AI 病情分析','智能推荐医院','可信病历交接','转诊追踪','立即呼叫 120','人工确认']){
  assert.ok(cockpit.includes(copy),`AI cockpit is missing ${copy}`)
}
assert.ok(cockpit.includes('aria-live="assertive"'),'Emergency risk warning must be announced')
assert.ok(cockpit.includes('确认采用该建议'),'AI recommendation must require explicit human confirmation')
console.log('Core product pages contract passed.')
