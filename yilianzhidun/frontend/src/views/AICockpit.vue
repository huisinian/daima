<template>
  <div class="cockpit">
    <header class="hero">
      <div><span class="mode">● AI 辅助模式 · 医务人员最终确认</span><h1>可信急救转诊智能体</h1><p>急救患者 → AI 分析 → 智能推荐医院 → 可信病历交接 → 转诊追踪</p></div>
      <div class="live"><b>{{ cockpit.activeEmergency || 0 }}</b><span>进行中的急救转诊</span></div>
    </header>

    <nav class="flow" aria-label="急救转诊闭环">
      <div v-for="(step, index) in steps" :key="step.title" :class="{ active: index <= activeStep }"><i>{{ index + 1 }}</i><span><b>{{ step.title }}</b><small>{{ step.desc }}</small></span></div>
    </nav>

    <main class="grid">
      <section class="panel">
        <div class="title"><span><b>AI 病情分析</b><small>红旗症状由安全规则优先拦截</small></span><em>实时辅助</em></div>
        <el-form label-position="top">
          <el-form-item label="患者主诉"><el-input v-model="form.chiefComplaint" type="textarea" :rows="4" maxlength="1000" show-word-limit placeholder="描述症状、发生时间和变化；请勿填写身份证号" /></el-form-item>
          <div class="vitals"><el-form-item label="血氧 SpO₂"><el-input v-model="form.vitals.spo2" placeholder="例如 96%" /></el-form-item><el-form-item label="收缩压"><el-input v-model="form.vitals.systolicBloodPressure" placeholder="例如 120" /></el-form-item></div>
          <el-form-item label="急症类别"><el-input v-model="form.emergencyCategory" placeholder="例如 胸痛、卒中、创伤" /></el-form-item>
          <el-button type="primary" class="primary" :loading="analyzing" @click="analyze">开始 AI 辅助分析</el-button>
        </el-form>
      </section>

      <section class="panel result">
        <div class="title"><span><b>智能体运行流</b><small>每一步保留依据和人工确认点</small></span></div>
        <div v-if="!analysis" class="empty"><i></i><b>等待病情信息</b><span>填写主诉和生命体征后开始分析</span></div>
        <template v-else>
          <div :class="['risk', { danger: analysis.call120 }]" aria-live="assertive"><span><small>辅助分诊等级</small><b>{{ analysis.triageLevel }} 级 · {{ analysis.risk }}</b></span><strong>{{ analysis.call120 ? '立即呼叫 120' : '尽快人工评估' }}</strong></div>
          <div class="evidence"><b>分析依据</b><p v-if="analysis.redFlags?.length">检测到红旗症状：{{ analysis.redFlags.join('、') }}</p><p>建议科室：{{ analysis.departmentHint }}</p></div>
          <ul><li v-for="action in analysis.recommendedActions" :key="action">✓ {{ action }}</li></ul>
          <el-button v-if="isDoctor" class="secondary" :loading="recommending" @click="recommend">运行 R-NSGA-III 医院推荐</el-button>
        </template>
      </section>
    </main>

    <section v-if="recommendations.length" class="panel hospitals">
      <div class="title"><span><b>推荐医院与 AI 解释</b><small>综合专科匹配、候诊压力、历史质量和交通可达性</small></span><em>R-NSGA-III</em></div>
      <div class="hospital-grid"><article v-for="hospital in recommendations" :key="hospital.id"><i>{{ hospital.rank }}</i><div><b>{{ hospital.name }}</b><p>{{ hospital.explanation }}</p><small>待医生确认</small></div></article></div>
      <div class="human-confirm">
        <el-checkbox v-model="humanConfirmed">我已核对病情与推荐依据，确认采用该建议</el-checkbox>
        <small>AI 仅提供辅助信息；医院选择、诊疗和转诊决定由具备资质的医务人员负责。</small>
      </div>
      <div class="actions"><el-button type="primary" :disabled="!humanConfirmed" :loading="reporting" @click="generateReport">生成 AI 转诊报告草稿</el-button><el-button :disabled="!humanConfirmed" @click="goCreate">进入可信病历交接</el-button><el-button @click="goTrack">查看转诊追踪</el-button></div>
    </section>

    <section v-if="report" class="panel report">
      <div class="title"><span><b>AI 转诊报告草稿</b><small>仅供医务人员核对，确认后方可进入正式业务流程</small></span><em>待人工确认</em></div>
      <pre>{{ report.report || report.summary || report.content }}</pre>
      <div class="checklist"><span v-for="item in report.checklist || []" :key="item">□ {{ item }}</span></div>
    </section>

    <footer>{{ analysis?.disclaimer || cockpit.disclaimer || disclaimer }}</footer>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import api from '../api'
import { useUserStore } from '../store/user'

const router = useRouter(), store = useUserStore()
const cockpit = reactive({}), analysis = ref(null), recommendations = ref([]), report = ref(null)
const analyzing = ref(false), recommending = ref(false), reporting = ref(false), humanConfirmed = ref(false)
const form = reactive({ chiefComplaint: '', symptoms: [], vitals: { spo2: '', systolicBloodPressure: '' }, emergencyCategory: '', gpsLatitude: null, gpsLongitude: null })
const steps = [{ title: 'AI 病情分析', desc: '规则与模型协同' }, { title: '智能推荐医院', desc: '多目标优化' }, { title: '可信病历交接', desc: '国密加密与存证' }, { title: '转诊追踪', desc: '状态机全程审计' }]
const activeStep = computed(() => report.value ? 2 : recommendations.value.length ? 1 : analysis.value ? 0 : -1)
const isDoctor = computed(() => store.role === 'DOCTOR')
const disclaimer = 'AI 结果仅用于急救转诊辅助，不构成诊断或治疗意见；关键决策必须由有资质医务人员确认。'

onMounted(async () => { try { Object.assign(cockpit, (await api.getEmergencyCockpit()).data || {}) } catch { Object.assign(cockpit, { activeEmergency: 0, disclaimer }) } })
async function analyze() { if (!form.chiefComplaint.trim()) return ElMessage.warning('请先填写患者主诉'); analyzing.value = true; try { analysis.value = (await api.analyzeEmergency(form)).data; recommendations.value = []; report.value = null; humanConfirmed.value = false; if (analysis.value.call120) ElMessage.error('检测到高危信息，请立即拨打 120 并由医务人员接管') } finally { analyzing.value = false } }
async function recommend() { recommending.value = true; try { recommendations.value = (await api.recommendEmergency(form)).data?.recommended || []; if (!recommendations.value.length) ElMessage.warning('当前无合适候选医院，请人工调度') } finally { recommending.value = false } }
async function generateReport() { reporting.value = true; try { report.value = (await api.generateEmergencyReport({ chiefComplaint: form.chiefComplaint, aiAssessment: JSON.stringify(analysis.value), selectedHospital: recommendations.value[0]?.name, handoffFacts: analysis.value?.recommendedActions || [], vitals: form.vitals })).data; ElMessage.success('报告草稿已生成，请医务人员核对') } finally { reporting.value = false } }
function goCreate() { router.push('/doctor/referral-create') }
function goTrack() { router.push('/organization/referrals') }
</script>

<style scoped>
/* finesse · register=product+ai-console · A=deep-clinical-teal · B=700/400 · C=workflow-spine · D=feedback-only · E=clinical-instrument */
.cockpit{--ink:#142e34;--muted:#647b80;--panel:#fbfdfc;--line:rgba(18,81,74,.12);--teal:#087c70;--soft:#dff3ee;max-width:1480px;margin:auto;color:var(--ink)}.hero{min-height:160px;padding:30px 34px;border-radius:26px;background:#123d42;color:#f4fffc;display:flex;align-items:center;justify-content:space-between;box-shadow:0 24px 58px -34px rgba(8,63,61,.75)}.mode{font-size:13px;color:#9bcfc4}.hero h1{font-size:32px;margin:14px 0 8px;letter-spacing:-.03em}.hero p{color:#b4d4cf}.live{min-width:210px;padding:20px;border:1px solid #ffffff22;border-radius:18px;background:#ffffff0b}.live b,.live span{display:block}.live b{font-size:34px}.live span{font-size:12px;color:#b4d4cf}.flow{display:grid;grid-template-columns:repeat(4,1fr);margin:18px 0;border:1px solid var(--line);border-radius:18px;overflow:hidden}.flow>div{padding:16px;background:var(--panel);display:flex;gap:12px;border-right:1px solid var(--line)}.flow i{width:34px;height:34px;border-radius:11px;background:#e7efed;display:grid;place-items:center;font-style:normal}.flow .active i{background:var(--teal);color:white}.flow b,.flow small{display:block}.flow small,.title small{margin-top:4px;color:var(--muted)}.grid{display:grid;grid-template-columns:1fr 1.1fr;gap:18px}.panel{padding:24px;border:1px solid var(--line);border-radius:22px;background:var(--panel);box-shadow:0 18px 42px -34px rgba(16,68,63,.42)}.title{display:flex;justify-content:space-between;margin-bottom:22px}.title b,.title small{display:block}.title b{font-size:18px}.title em{height:max-content;padding:6px 10px;border-radius:20px;background:var(--soft);color:var(--teal);font-size:11px;font-style:normal}.vitals{display:grid;grid-template-columns:1fr 1fr;gap:14px}.primary,.secondary{width:100%;height:44px}.primary{background:var(--teal);border-color:var(--teal)}.secondary{color:var(--teal);background:var(--soft);border-color:#087c7040}.empty{min-height:330px;display:flex;flex-direction:column;align-items:center;justify-content:center;color:var(--muted)}.empty i{width:56px;height:56px;border-radius:20px;background:var(--soft);box-shadow:0 0 0 12px #087c700d}.empty b{margin:20px 0 6px;color:var(--ink)}.risk{padding:20px;border-radius:18px;background:#f8edda;color:#8d581d;display:flex;justify-content:space-between;align-items:center}.risk.danger{background:#f8e6e3;color:#8f302c}.risk b,.risk small{display:block}.risk b{font-size:22px}.evidence{padding:18px 0;border-bottom:1px solid var(--line)}.evidence p,li{color:var(--muted);font-size:13px}.result ul{padding:10px 0;list-style:none}.result li{padding:6px 0}.hospitals,.report{margin-top:18px}.hospital-grid{display:grid;grid-template-columns:repeat(3,1fr);gap:14px}.hospital-grid article{padding:18px;border:1px solid var(--line);border-radius:18px;background:#f5faf8;display:flex;gap:12px}.hospital-grid article>i{width:34px;height:34px;flex:none;border-radius:11px;background:#173f43;color:white;display:grid;place-items:center;font-style:normal}.hospital-grid p{color:var(--muted);font-size:12px;line-height:1.6}.hospital-grid small{color:var(--teal)}.actions{display:flex;gap:10px;margin-top:20px}.report pre{white-space:pre-wrap;font:14px/1.8 system-ui;color:#405b60}.checklist{display:flex;flex-wrap:wrap;gap:12px;color:var(--muted);font-size:12px}.cockpit>footer{margin:18px 4px;color:#71858a;font-size:12px}@media(max-width:900px){.grid,.hospital-grid{grid-template-columns:1fr}.flow{grid-template-columns:1fr 1fr}.live{display:none}.actions{flex-direction:column}}@media(prefers-reduced-motion:reduce){*{transition-duration:.01ms!important}}
.human-confirm{display:grid;gap:5px;margin-top:20px;padding:14px 16px;border:1px solid var(--line);border-radius:14px;background:#f7faf9}.human-confirm small{padding-left:24px;color:var(--muted);line-height:1.6}
</style>
