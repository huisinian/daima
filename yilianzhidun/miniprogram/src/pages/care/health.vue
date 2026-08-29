<template>
  <view class="page health">
    <view class="hero">
      <view class="kicker">个人健康档案</view>
      <view class="name">{{ auth.user?.realName || '患者' }}</view>
      <view class="sub">病历、授权与转诊记录集中查看（仅本人可见）</view>
    </view>

    <view v-if="loadError" class="err">{{ loadError }}</view>

    <view class="section">
      <view class="section-title">档案概览</view>
      <view class="stats">
        <view class="stat"><b>{{ records.length }}</b><text>病历</text></view>
        <view class="stat"><b>{{ auths.length }}</b><text>授权</text></view>
        <view class="stat"><b>{{ referrals.length }}</b><text>转诊</text></view>
      </view>
    </view>

    <view class="section">
      <view class="section-title">近期病历</view>
      <view v-if="!records.length" class="empty">暂无病历数据</view>
      <view v-for="item in records" :key="item.id" class="row" @click="openRecord(item)">
        <view class="row-main">
          <b>{{ typeLabel(item.recordType) }}</b>
          <text>{{ formatTime(item.createTime) }}</text>
        </view>
        <text class="link">{{ viewingId === item.id && loadingDetail ? '解密中…' : '查看' }}</text>
      </view>
    </view>

    <view v-if="detail" class="section detail">
      <view class="section-title">病历内容</view>
      <view class="meta-line">
        <text>{{ typeLabel(detail.recordType) }}</text>
        <text>{{ formatTime(detail.createTime) }}</text>
      </view>
      <view class="integrity" :class="detail.integrityVerified ? 'ok' : 'warn'">
        {{ detail.integrityVerified ? '完整性校验通过' : '完整性校验异常，请联系医院' }}
      </view>

      <view v-if="parsedFields.length" class="fields">
        <view v-for="field in parsedFields" :key="field.label" class="field">
          <view class="field-label">{{ field.label }}</view>
          <view class="field-value">{{ field.value }}</view>
        </view>
      </view>
      <view v-else class="content-text">{{ detail.content || '暂无明文内容' }}</view>

      <view class="hash">摘要 {{ shortHash(detail.sm3Hash) }}</view>
      <button class="ghost" @click="detail = null">收起</button>
    </view>

    <view v-if="detailError" class="err">{{ detailError }}</view>

    <view class="section">
      <view class="section-title">医院授权</view>
      <view v-if="!auths.length" class="empty">暂无授权</view>
      <view v-for="item in auths.slice(0,5)" :key="item.id" class="row">
        <view class="row-main">
          <b>{{ item.hospitalName || ('医院 #' + item.hospitalId) }}</b>
          <text>{{ authStatus(item.status) }}</text>
        </view>
      </view>
    </view>

    <button class="cta" @click="goTrack">查看转诊进度</button>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { api } from '../../api'
import { useAuthStore } from '../../stores/auth'

const auth = useAuthStore()
const records = ref([])
const auths = ref([])
const referrals = ref([])
const loadError = ref('')
const detail = ref(null)
const detailError = ref('')
const viewingId = ref(null)
const loadingDetail = ref(false)

const FIELD_LABELS = {
  chiefComplaint: '主诉',
  presentIllness: '现病史',
  pastHistory: '既往史',
  examResult: '检查结果',
  medication: '用药方案',
  nursingAdvice: '护理建议',
  diagnosis: '诊断',
  advice: '医嘱'
}

const parsedFields = computed(() => {
  const raw = detail.value?.content
  if (!raw) return []
  try {
    const obj = typeof raw === 'string' ? JSON.parse(raw) : raw
    if (!obj || typeof obj !== 'object' || Array.isArray(obj)) return []
    return Object.keys(obj).map((key) => ({
      label: FIELD_LABELS[key] || key,
      value: String(obj[key] ?? '')
    })).filter((x) => x.value)
  } catch (_) {
    return []
  }
})

onShow(async () => {
  if (!auth.loggedIn) return uni.reLaunch({ url: '/pages/login/index' })
  detail.value = null
  detailError.value = ''
  try {
    const [r, a, f] = await Promise.all([
      api.myRecords().catch(() => []),
      api.myAuthorizations().catch(() => []),
      api.myReferrals().catch(() => [])
    ])
    records.value = r || []
    auths.value = a || []
    referrals.value = f || []
    loadError.value = ''
  } catch (e) {
    loadError.value = e?.message || '档案加载失败'
  }
})

function typeLabel(type) {
  return ({ OUTPATIENT: '门诊病历', INPATIENT: '住院病历', EMERGENCY: '急诊病历' })[type] || type || '病历'
}

function authStatus(status) {
  return ({ ACTIVE: '有效', REVOKED: '已撤销' })[status] || status || '有效'
}

function formatTime(value) {
  if (!value) return '已归档'
  return String(value).replace('T', ' ').slice(0, 19)
}

function shortHash(hash) {
  if (!hash) return '-'
  const s = String(hash)
  return s.length > 16 ? `${s.slice(0, 10)}…${s.slice(-6)}` : s
}

async function openRecord(item) {
  if (!item?.id) return
  viewingId.value = item.id
  loadingDetail.value = true
  detailError.value = ''
  try {
    detail.value = await api.viewMyRecord(item.id)
    uni.pageScrollTo({ scrollTop: 280, duration: 200 })
  } catch (e) {
    detail.value = null
    detailError.value = e?.message || '病历解密失败'
  } finally {
    loadingDetail.value = false
  }
}

function goTrack() { uni.navigateTo({ url: '/pages/care/track' }) }
</script>

<style scoped>
.hero {
  padding: 32rpx 28rpx; border-radius: 30rpx; margin-bottom: 20rpx; color: #f4fffc;
  background: linear-gradient(145deg, #123f43, #0f7a6e);
}
.kicker { font-size: 22rpx; color: rgba(244,255,252,.7); }
.name { margin-top: 10rpx; font-size: 40rpx; font-weight: 800; }
.sub { margin-top: 10rpx; font-size: 23rpx; line-height: 1.55; color: rgba(244,255,252,.72); }
.section {
  margin-bottom: 18rpx; padding: 26rpx; border-radius: 26rpx; background: #fbfefd;
  border: 1rpx solid rgba(23,94,84,.1);
}
.section-title { font-size: 28rpx; font-weight: 700; color: #17313a; margin-bottom: 18rpx; }
.stats { display:grid; grid-template-columns: repeat(3,1fr); gap: 12rpx; }
.stat {
  padding: 22rpx 10rpx; border-radius: 20rpx; text-align:center; background: #eef8f5;
}
.stat b { display:block; font-size: 36rpx; color: #0d7c70; }
.stat text { display:block; margin-top: 6rpx; font-size: 22rpx; color: #617982; }
.row {
  display:flex; justify-content:space-between; align-items:center; gap: 12rpx;
  padding: 18rpx 0; border-bottom: 1rpx solid rgba(23,94,84,.08);
}
.row:last-child { border-bottom: 0; }
.row-main { min-width: 0; flex: 1; }
.row b, .row text { display:block; }
.row b { font-size: 27rpx; color: #17313a; }
.row text { margin-top: 6rpx; font-size: 22rpx; color: #617982; }
.link { color: #087c6e; font-weight: 600; flex: none; }
.empty { color: #8da0a6; font-size: 24rpx; }
.err { margin-bottom: 16rpx; padding: 18rpx; border-radius: 18rpx; background: #fff1f2; color: #b91c1c; }
.cta { margin-top: 8rpx; background: #0d7c70; color: #f8fffd; border-radius: 20rpx; font-weight: 700; }
.detail { border-color: rgba(13,124,112,.22); box-shadow: 0 12rpx 28rpx rgba(20,78,70,.06); }
.meta-line { display:flex; justify-content:space-between; gap: 12rpx; color: #617982; font-size: 22rpx; margin-bottom: 14rpx; }
.integrity { padding: 12rpx 16rpx; border-radius: 14rpx; font-size: 22rpx; margin-bottom: 16rpx; }
.integrity.ok { background: #e8f7f2; color: #087c70; }
.integrity.warn { background: #fff1f2; color: #b91c1c; }
.content-text {
  white-space: pre-wrap; line-height: 1.75; color: #17313a; font-size: 27rpx;
  padding: 18rpx; border-radius: 18rpx; background: #f5faf8; border: 1rpx solid rgba(28,105,94,.1);
}
.fields { display:flex; flex-direction:column; gap: 14rpx; }
.field { padding: 16rpx 18rpx; border-radius: 16rpx; background: #f5faf8; }
.field-label { font-size: 22rpx; color: #617982; margin-bottom: 6rpx; }
.field-value { font-size: 27rpx; color: #17313a; line-height: 1.6; white-space: pre-wrap; }
.hash { margin: 16rpx 0; font-size: 20rpx; color: #8da0a6; word-break: break-all; }
.ghost {
  margin: 0; background: #dff3ee; color: #087c70; border-radius: 16rpx; font-weight: 600;
}
</style>
