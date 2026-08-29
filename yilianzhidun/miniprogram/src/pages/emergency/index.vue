<template>
  <view class="page agent">
    <view class="hero">
      <view class="hero-top">
        <view class="live"><view class="pulse"></view>急救转诊医疗智能体</view>
        <view class="mode">辅助模式 · 人工确认</view>
      </view>
      <view class="hero-title">先分诊，再推荐，后交接</view>
      <view class="hero-sub">识别高危信号、给出医院候选并生成交接草稿。AI 不能替代 120 与医务人员判断。</view>
      <view class="steps">
        <view :class="['step', step>=1 && 'on']"><text>1</text>病情分析</view>
        <view class="line"></view>
        <view :class="['step', step>=2 && 'on']"><text>2</text>医院推荐</view>
        <view class="line"></view>
        <view :class="['step', step>=3 && 'on']"><text>3</text>交接报告</view>
      </view>
    </view>

    <view v-if="loadError" class="err">{{ loadError }}</view>

    <view class="panel">
      <view class="panel-title">病情输入</view>
      <view class="chips">
        <view v-for="chip in chips" :key="chip.label" class="chip" @click="applyChip(chip)">{{ chip.label }}</view>
      </view>
      <view class="field">
        <view class="label">患者主诉</view>
        <textarea v-model="form.chiefComplaint" maxlength="1000" placeholder="例如：突发胸痛 20 分钟，伴大汗、呼吸困难" />
      </view>
      <view class="grid2">
        <view class="field">
          <view class="label">血氧 SpO₂</view>
          <input v-model="form.spo2" placeholder="如 92%" />
        </view>
        <view class="field">
          <view class="label">收缩压</view>
          <input v-model="form.systolicBloodPressure" type="number" placeholder="如 85" />
        </view>
      </view>
      <view class="field">
        <view class="label">急症类别</view>
        <picker :range="categories" @change="onCategory">
          <view class="picker">{{ form.emergencyCategory || '选择急症类别' }}</view>
        </picker>
      </view>
      <button class="cta" :loading="analyzing" @click="analyze">开始辅助分析</button>
    </view>

    <view v-if="analysis" class="panel result">
      <view :class="['risk', analysis.call120 ? 'critical' : 'watch']">
        <view>
          <view class="risk-kicker">辅助分诊等级</view>
          <view class="risk-value">{{ analysis.triageLevel }} 级 · {{ analysis.risk }}</view>
        </view>
        <view class="risk-action">{{ analysis.call120 ? '立即拨打 120' : '尽快人工评估' }}</view>
      </view>

      <view class="block">
        <view class="block-title">分析依据</view>
        <view class="row">建议科室：{{ analysis.departmentHint || '急诊医学科' }}</view>
        <view v-if="analysis.redFlags?.length" class="flags">
          <text v-for="flag in analysis.redFlags" :key="flag">{{ flag }}</text>
        </view>
      </view>

      <view class="block">
        <view class="block-title">建议动作</view>
        <view v-for="action in analysis.recommendedActions || []" :key="action" class="action">
          <view class="tick">✓</view>
          <text>{{ action }}</text>
        </view>
      </view>

      <view v-if="isDoctor" class="actions">
        <button class="ghost" :loading="recommending" @click="recommend">推荐接收医院</button>
        <button class="solid" :loading="reporting" :disabled="!canReport" @click="makeReport">生成交接报告</button>
      </view>
      <view v-else class="role-tip">
        {{ isNurse ? '护士可完成辅助分析；医院推荐与交接报告请由接诊医生确认生成。' : '患者可完成辅助分诊分析。医院推荐与交接报告由医生在急救智能体中继续完成。' }}
      </view>
    </view>

    <view v-if="hospitals.length" class="panel">
      <view class="panel-title">R-NSGA-III 推荐候选</view>
      <view class="hint">算法给出 Top 候选，最终接收能力须由医务人员确认。</view>
      <view
        v-for="(h, idx) in hospitals"
        :key="h.id || idx"
        :class="['hospital', selectedHospital?.id === h.id && 'picked']"
        @click="selectHospital(h)"
      >
        <view class="rank">{{ h.rank || idx + 1 }}</view>
        <view class="hospital-body">
          <view class="name">{{ h.name }}</view>
          <view class="desc">{{ h.explanation || '综合专科匹配、候诊压力与可达性形成候选' }}</view>
          <view class="meta">
            <text>{{ h.specialties || '综合急诊' }}</text>
            <text v-if="h.waitingCount != null">候诊 {{ h.waitingCount }}</text>
            <text v-if="h.cureRate != null">救治 {{ formatRate(h.cureRate) }}</text>
          </view>
        </view>
        <view class="pick-mark">{{ selectedHospital?.id === h.id ? '已选' : '选用' }}</view>
      </view>
    </view>

    <view v-if="report" class="panel report">
      <view class="panel-title">交接报告草稿</view>
      <view class="status">状态：{{ report.status || '待人工确认' }}</view>
      <view class="report-body">{{ report.report }}</view>
      <view v-if="report.confirmationChecklist?.length" class="checklist">
        <view class="block-title">确认清单</view>
        <view v-for="item in report.confirmationChecklist" :key="item" class="action">
          <view class="tick">✓</view>
          <text>{{ item }}</text>
        </view>
      </view>
      <button class="ghost" @click="copyReport">复制报告文本</button>
    </view>

    <view class="disclaimer">
      {{ analysis?.disclaimer || 'AI 结果仅用于急救转诊辅助，不构成诊断或治疗意见；如有胸痛、呼吸困难、意识障碍等症状，请立即拨打 120。' }}
    </view>
  </view>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { api } from '../../api'
import { useAuthStore } from '../../stores/auth'

const auth = useAuthStore()
const isDoctor = computed(() => auth.role === 'DOCTOR')
const isNurse = computed(() => auth.role === 'NURSE')
const analyzing = ref(false)
const recommending = ref(false)
const reporting = ref(false)
const loadError = ref('')
const analysis = ref(null)
const hospitals = ref([])
const selectedHospital = ref(null)
const report = ref(null)

const categories = ['胸痛', '卒中', '创伤', '呼吸急症', '急诊医学']
const chips = [
  { label: '胸痛', chiefComplaint: '突发胸痛，伴压迫感', spo2: '94%', systolicBloodPressure: '90', emergencyCategory: '胸痛' },
  { label: '发热', chiefComplaint: '持续发热伴乏力，体温偏高', spo2: '97%', systolicBloodPressure: '118', emergencyCategory: '急诊医学' },
  { label: '头晕', chiefComplaint: '头晕伴站立不稳，近期加重', spo2: '96%', systolicBloodPressure: '140', emergencyCategory: '急诊医学' },
  { label: '胸痛大汗', chiefComplaint: '突发胸痛 20 分钟，伴大汗、呼吸困难', spo2: '92%', systolicBloodPressure: '85', emergencyCategory: '胸痛' },
  { label: '偏瘫失语', chiefComplaint: '突发左侧肢体无力、言语不清 1 小时', spo2: '96%', systolicBloodPressure: '168', emergencyCategory: '卒中' }
]

const form = reactive({
  chiefComplaint: '',
  spo2: '',
  systolicBloodPressure: '',
  emergencyCategory: '急诊医学'
})

const step = computed(() => {
  if (report.value) return 3
  if (hospitals.value.length) return 2
  if (analysis.value) return 1
  return 0
})

const canReport = computed(() => !!analysis.value)

onShow(() => {
  if (!auth.loggedIn) uni.reLaunch({ url: '/pages/login/index' })
})

function applyChip(chip) {
  form.chiefComplaint = chip.chiefComplaint
  form.spo2 = chip.spo2
  form.systolicBloodPressure = chip.systolicBloodPressure
  form.emergencyCategory = chip.emergencyCategory
}

function onCategory(e) {
  form.emergencyCategory = categories[Number(e.detail.value)]
}

function vitalsPayload() {
  const vitals = {}
  if (form.spo2) vitals.spo2 = String(form.spo2)
  if (form.systolicBloodPressure) vitals.systolicBloodPressure = String(form.systolicBloodPressure)
  return vitals
}

function assessmentPayload() {
  return {
    chiefComplaint: form.chiefComplaint.trim(),
    emergencyCategory: form.emergencyCategory || '急诊医学',
    vitals: vitalsPayload(),
    gpsLatitude: 31.86,
    gpsLongitude: 117.28
  }
}

function formatRate(v) {
  const n = Number(v)
  if (Number.isNaN(n)) return v
  return n <= 1 ? `${Math.round(n * 100)}%` : `${n}%`
}

async function analyze() {
  if (!form.chiefComplaint.trim()) {
    return uni.showToast({ title: '请先填写主诉', icon: 'none' })
  }
  analyzing.value = true
  loadError.value = ''
  report.value = null
  hospitals.value = []
  selectedHospital.value = null
  try {
    analysis.value = await api.analyzeEmergency(assessmentPayload())
    if (analysis.value?.call120) {
      uni.showModal({
        title: '发现高危信号',
        content: '请立即拨打 120，并由医务人员接管。不要等待 AI 结果。',
        showCancel: false
      })
    }
  } catch (e) {
    analysis.value = null
    loadError.value = e?.message || '分析失败，请确认后端已启动'
  } finally {
    analyzing.value = false
  }
}

async function recommend() {
  if (!analysis.value) return
  recommending.value = true
  loadError.value = ''
  try {
    const data = await api.recommendEmergency(assessmentPayload())
    const list = data?.recommended || data || []
    hospitals.value = Array.isArray(list) ? list : []
    if (!hospitals.value.length) {
      uni.showToast({ title: '暂无推荐医院', icon: 'none' })
    } else {
      selectedHospital.value = hospitals.value[0]
    }
  } catch (e) {
    hospitals.value = []
    loadError.value = e?.message || '推荐失败'
  } finally {
    recommending.value = false
  }
}

function selectHospital(h) {
  selectedHospital.value = h
  uni.showToast({ title: `已选用 ${h.name}`, icon: 'none' })
}

async function makeReport() {
  if (!analysis.value) return
  reporting.value = true
  loadError.value = ''
  try {
    const facts = [
      ...(analysis.value.redFlags || []).map(x => `红旗症状：${x}`),
      `分诊等级：${analysis.value.triageLevel}（${analysis.value.risk}）`,
      `建议科室：${analysis.value.departmentHint || '急诊医学科'}`
    ]
    report.value = await api.generateEmergencyReport({
      chiefComplaint: form.chiefComplaint.trim(),
      aiAssessment: `${analysis.value.triageLevel}级 ${analysis.value.risk}；科室建议 ${analysis.value.departmentHint || '急诊医学科'}`,
      selectedHospital: selectedHospital.value?.name || '待选定',
      handoffFacts: facts,
      vitals: vitalsPayload()
    })
  } catch (e) {
    report.value = null
    loadError.value = e?.message || '报告生成失败'
  } finally {
    reporting.value = false
  }
}

function copyReport() {
  const text = report.value?.report || ''
  if (!text) return
  uni.setClipboardData({ data: text })
}
</script>

<style scoped>
.agent { padding-bottom: 48rpx; }
.hero {
  position: relative;
  overflow: hidden;
  padding: 34rpx 30rpx 28rpx;
  margin-bottom: 22rpx;
  border-radius: 32rpx;
  color: #f4fffc;
  background:
    radial-gradient(420rpx 280rpx at 110% -20%, rgba(67,198,176,.28), transparent 60%),
    linear-gradient(145deg, #0b3f42 0%, #0c5f59 55%, #128978 100%);
  box-shadow: 0 22rpx 42rpx rgba(8,70,66,.22);
}
.hero-top { display:flex; justify-content:space-between; align-items:center; gap:16rpx; }
.live { display:flex; align-items:center; gap:12rpx; font-size:22rpx; color:rgba(244,255,252,.78); }
.pulse {
  width: 14rpx; height: 14rpx; border-radius: 50%; background: #4ad9b5;
  box-shadow: 0 0 0 8rpx rgba(74,217,181,.12);
  animation: pulse 1.6s ease-out infinite;
}
.mode {
  padding: 8rpx 16rpx; border-radius: 999rpx; font-size: 20rpx;
  background: rgba(244,255,252,.10); border: 1rpx solid rgba(244,255,252,.16);
}
.hero-title {
  margin-top: 22rpx; font-size: 42rpx; font-weight: 700; line-height: 1.25; letter-spacing: -.02em;
}
.hero-sub {
  margin-top: 12rpx; font-size: 24rpx; line-height: 1.65; color: rgba(244,255,252,.74);
}
.steps {
  display:flex; align-items:center; gap: 10rpx; margin-top: 28rpx;
}
.step {
  display:flex; align-items:center; gap: 8rpx; min-height: 48rpx; padding: 0 14rpx;
  border-radius: 999rpx; font-size: 20rpx; color: rgba(244,255,252,.55);
  background: rgba(244,255,252,.06); border: 1rpx solid rgba(244,255,252,.08);
}
.step text {
  width: 28rpx; height: 28rpx; border-radius: 50%; display:flex; align-items:center; justify-content:center;
  background: rgba(244,255,252,.12); font-size: 18rpx;
}
.step.on { color: #f4fffc; background: rgba(244,255,252,.14); border-color: rgba(244,255,252,.2); }
.step.on text { background: #43c6b0; color: #063832; font-weight: 700; }
.line { flex: 1; height: 2rpx; background: rgba(244,255,252,.14); }

.panel {
  background: #fbfefd; border: 1rpx solid rgba(23,94,84,.10); border-radius: 28rpx;
  padding: 28rpx; margin-bottom: 20rpx; box-shadow: 0 12rpx 32rpx rgba(20,78,70,.05);
}
.panel-title { font-size: 32rpx; font-weight: 700; color: #102b34; margin-bottom: 18rpx; }
.hint { margin: -8rpx 0 18rpx; color: #617982; font-size: 23rpx; line-height: 1.55; }
.chips { display:flex; flex-wrap:wrap; gap: 12rpx; margin-bottom: 18rpx; }
.chip {
  min-height: 56rpx; padding: 0 20rpx; border-radius: 999rpx; display:flex; align-items:center;
  background: #e8f8f3; color: #087c6e; font-size: 23rpx; font-weight: 500;
}
.field { margin-bottom: 18rpx; }
.label { margin: 0 0 10rpx 4rpx; font-size: 24rpx; color: #36545b; font-weight: 500; }
.grid2 { display:grid; grid-template-columns: 1fr 1fr; gap: 16rpx; }
.picker, textarea, input {
  width: 100%; box-sizing: border-box; background: #f5faf8; border: 1rpx solid rgba(28,105,94,.13);
  border-radius: 18rpx; color: #17313a; font-size: 27rpx;
}
.picker, input { min-height: 88rpx; padding: 0 24rpx; display:flex; align-items:center; }
textarea { min-height: 180rpx; padding: 22rpx 24rpx; }
.cta {
  margin-top: 8rpx; min-height: 92rpx; border-radius: 22rpx; color: #f8fffd; font-weight: 700;
  background: linear-gradient(135deg, #0d7c70, #20b8a3);
  box-shadow: 0 12rpx 26rpx rgba(13,124,112,.22);
}

.risk {
  display:flex; justify-content:space-between; align-items:center; gap: 16rpx;
  padding: 24rpx; border-radius: 22rpx; margin-bottom: 20rpx;
}
.critical { background: #f8e6e3; color: #8f302c; }
.watch { background: #f8edda; color: #8d581d; }
.risk-kicker { font-size: 22rpx; opacity: .75; }
.risk-value { margin-top: 6rpx; font-size: 34rpx; font-weight: 700; }
.risk-action { font-size: 22rpx; font-weight: 700; white-space: nowrap; }
.block { padding: 8rpx 0 18rpx; border-bottom: 1rpx solid rgba(23,94,84,.08); margin-bottom: 16rpx; }
.block:last-of-type { border-bottom: 0; margin-bottom: 0; }
.block-title { font-size: 26rpx; font-weight: 700; color: #17313a; margin-bottom: 12rpx; }
.row { color: #405d64; line-height: 1.6; }
.flags { display:flex; flex-wrap:wrap; gap: 10rpx; margin-top: 12rpx; }
.flags text {
  padding: 8rpx 14rpx; border-radius: 999rpx; background: #fff1f2; color: #b91c1c; font-size: 22rpx;
}
.action { display:flex; gap: 12rpx; align-items:flex-start; padding: 10rpx 0; color: #405d64; line-height: 1.55; }
.tick {
  width: 36rpx; height: 36rpx; border-radius: 12rpx; flex: none;
  display:flex; align-items:center; justify-content:center;
  background: #dff3ee; color: #087c70; font-size: 22rpx;
}
.actions { display:grid; grid-template-columns: 1fr 1fr; gap: 14rpx; margin-top: 18rpx; }
.role-tip {
  margin-top: 18rpx; padding: 18rpx 20rpx; border-radius: 18rpx;
  background: #eef7f4; color: #36545b; font-size: 23rpx; line-height: 1.6;
}
.ghost, .solid {
  min-height: 84rpx; margin: 0; border-radius: 20rpx; font-weight: 600;
}
.ghost { color: #087c70; background: #dff3ee; border: 1rpx solid rgba(8,124,112,.12); }
.solid { color: #f8fffd; background: linear-gradient(135deg, #0d7c70, #20b8a3); }
.solid[disabled] { opacity: .45; }

.hospital {
  display:flex; gap: 16rpx; align-items:flex-start; padding: 22rpx;
  border-radius: 22rpx; border: 1rpx solid rgba(23,94,84,.10); background: #f7fcfb; margin-bottom: 14rpx;
}
.hospital.picked { border-color: #0d7c70; box-shadow: 0 0 0 2rpx rgba(13,124,112,.14); background: #edfaf6; }
.rank {
  width: 52rpx; height: 52rpx; border-radius: 16rpx; flex: none;
  display:flex; align-items:center; justify-content:center;
  background: #173f43; color: #f4fffc; font-weight: 700;
}
.hospital-body { flex: 1; min-width: 0; }
.name { font-size: 30rpx; font-weight: 700; color: #17313a; }
.desc { margin-top: 8rpx; font-size: 23rpx; color: #617982; line-height: 1.55; }
.meta { display:flex; flex-wrap:wrap; gap: 12rpx; margin-top: 12rpx; }
.meta text {
  padding: 6rpx 12rpx; border-radius: 999rpx; background: rgba(13,124,112,.08); color: #087c70; font-size: 20rpx;
}
.pick-mark { color: #087c70; font-size: 22rpx; font-weight: 600; white-space: nowrap; }

.report .status { color: #087c70; font-size: 23rpx; margin-bottom: 14rpx; }
.report-body {
  white-space: pre-wrap; line-height: 1.75; color: #17313a; background: #f5faf8;
  border-radius: 18rpx; padding: 22rpx; border: 1rpx solid rgba(28,105,94,.10);
}
.checklist { margin-top: 18rpx; }

.disclaimer {
  margin-top: 8rpx; padding: 20rpx 22rpx; border-radius: 18rpx;
  background: #edf3f2; color: #617982; font-size: 22rpx; line-height: 1.65;
}
.err {
  margin-bottom: 16rpx; padding: 18rpx 20rpx; border-radius: 18rpx;
  background: #fff1f2; color: #b91c1c; font-size: 24rpx; line-height: 1.55;
}

@keyframes pulse {
  0% { box-shadow: 0 0 0 0 rgba(74,217,181,.28); }
  70% { box-shadow: 0 0 0 14rpx rgba(74,217,181,0); }
  100% { box-shadow: 0 0 0 0 rgba(74,217,181,0); }
}

@media (prefers-reduced-motion: reduce) {
  .pulse { animation: none; }
}
</style>
