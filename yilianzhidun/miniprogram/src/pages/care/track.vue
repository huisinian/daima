<template>
  <view class="page track">
    <view class="head">
      <view class="title">转诊进度</view>
      <view class="sub">从提交申请到医院接收，全程可查</view>
    </view>

    <view v-if="loadError" class="err">{{ loadError }}</view>

    <view v-if="!items.length && !loadError" class="empty">
      <b>暂无转诊记录</b>
      <text>可先完成 AI 分析，再由医生发起转诊申请。</text>
      <button @click="goEmergency">去 AI 分析</button>
    </view>

    <view v-for="item in items" :key="item.id" class="card" @click="openDetail(item)">
      <view class="card-top">
        <view>
          <view class="name">{{ item.toHospitalName || item.hospitalName || '接收医院待确认' }}</view>
          <view class="meta">单号 {{ item.orderNo || item.id }} · {{ item.referralType || '转诊' }}</view>
        </view>
        <view class="badge">{{ statusLabel(item.status) }}</view>
      </view>

      <view class="timeline">
        <view v-for="(step, idx) in stepsFor(item)" :key="step.key" class="step">
          <view class="rail">
            <view :class="['dot', step.state]"></view>
            <view v-if="idx < stepsFor(item).length - 1" :class="['line', step.state === 'done' && 'on']"></view>
          </view>
          <view class="step-body">
            <view class="step-title">{{ step.title }}</view>
            <view class="step-desc">{{ step.desc }}</view>
          </view>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { onShow } from '@dcloudio/uni-app'
import { ref } from 'vue'
import { api } from '../../api'
import { useAuthStore } from '../../stores/auth'

const auth = useAuthStore()
const items = ref([])
const loadError = ref('')

const FLOW = [
  { key: 'SUBMITTED', title: '提交申请', desc: '患者/医生已提交转诊申请' },
  { key: 'AI', title: 'AI 分析', desc: '完成辅助分诊与材料整理' },
  { key: 'DOCTOR', title: '医生确认', desc: '医务人员复核并确认转出' },
  { key: 'ACCEPT', title: '医院接收', desc: '接收医院确认接诊' }
]

onShow(async () => {
  if (!auth.loggedIn) return uni.reLaunch({ url: '/pages/login/index' })
  try {
    items.value = await api.myReferrals()
    loadError.value = ''
  } catch (e) {
    items.value = []
    loadError.value = e?.message || '加载失败，请确认后端已启动'
  }
})

function statusLabel(status) {
  return ({
    SUBMITTED: '已提交',
    HOSPITAL_APPROVED: '医院审核通过',
    DEPARTMENT_APPROVED: '科室通过',
    ACCEPTED: '已接收',
    IN_EXECUTION: '执行中',
    COMPLETED: '已完成',
    RETURNED: '已退回',
    CANCELLED: '已取消'
  })[status] || status || '处理中'
}

function stepsFor(item) {
  const status = item.status || 'SUBMITTED'
  const accepted = ['ACCEPTED', 'IN_EXECUTION', 'COMPLETED'].includes(status)
  const doctorDone = accepted || ['HOSPITAL_APPROVED', 'DEPARTMENT_APPROVED', 'REASSIGNED'].includes(status)
  const submitted = status !== 'CANCELLED'
  return FLOW.map((step, index) => {
    let state = 'todo'
    if (index === 0 && submitted) state = doctorDone || accepted ? 'done' : 'current'
    if (index === 1 && submitted) state = doctorDone || accepted ? 'done' : 'current'
    if (index === 2) state = accepted ? 'done' : (doctorDone ? 'current' : 'todo')
    if (index === 3) state = accepted ? (status === 'COMPLETED' ? 'done' : 'current') : 'todo'
    if (status === 'COMPLETED') state = 'done'
    return { ...step, state }
  })
}

function openDetail(item) {
  uni.navigateTo({ url: `/pages/referral/detail?id=${item.id}` })
}
function goEmergency() {
  uni.navigateTo({ url: '/pages/emergency/index?mode=patient' })
}
</script>

<style scoped>
.head { margin-bottom: 22rpx; }
.title { font-size: 40rpx; font-weight: 800; color: #102b34; }
.sub { margin-top: 8rpx; color: #617982; font-size: 24rpx; }
.err, .empty {
  padding: 28rpx; border-radius: 24rpx; background: #fbfefd; border: 1rpx solid rgba(23,94,84,.1);
}
.err { background: #fff1f2; color: #b91c1c; }
.empty b { display:block; font-size: 30rpx; color: #17313a; }
.empty text { display:block; margin: 10rpx 0 20rpx; color: #617982; font-size: 24rpx; line-height: 1.55; }
.empty button { background: #0d7c70; color: #f8fffd; border-radius: 18rpx; }
.card {
  margin-bottom: 18rpx; padding: 28rpx; border-radius: 28rpx; background: #fbfefd;
  border: 1rpx solid rgba(23,94,84,.1); box-shadow: 0 12rpx 28rpx rgba(20,78,70,.05);
}
.card-top { display:flex; justify-content:space-between; gap: 16rpx; margin-bottom: 24rpx; }
.name { font-size: 30rpx; font-weight: 700; color: #17313a; }
.meta { margin-top: 8rpx; font-size: 22rpx; color: #617982; }
.badge {
  align-self: flex-start; padding: 8rpx 14rpx; border-radius: 999rpx;
  background: #dff3ee; color: #087c70; font-size: 20rpx; font-weight: 600; white-space: nowrap;
}
.timeline { padding-left: 4rpx; }
.step { display:flex; gap: 18rpx; min-height: 110rpx; }
.rail { width: 28rpx; display:flex; flex-direction:column; align-items:center; }
.dot { width: 22rpx; height: 22rpx; border-radius: 50%; background: #d5e3e0; margin-top: 8rpx; }
.dot.done { background: #0d7c70; }
.dot.current { background: #e07a2f; box-shadow: 0 0 0 8rpx rgba(224,122,47,.12); }
.line { width: 4rpx; flex: 1; background: #dce8e5; margin: 6rpx 0; }
.line.on { background: #0d7c70; }
.step-title { font-size: 28rpx; font-weight: 700; color: #17313a; }
.step-desc { margin-top: 6rpx; font-size: 22rpx; color: #617982; line-height: 1.5; }
</style>
