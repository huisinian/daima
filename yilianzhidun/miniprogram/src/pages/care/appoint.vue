<template>
  <view class="page">
    <view class="head">
      <view class="title">挂号预问诊</view>
      <view class="sub">先问 AI，再选科室提交预约意向（演示）</view>
    </view>

    <view class="card chat">
      <view v-if="!messages.length" class="empty">描述症状，例如「头晕三天伴胸闷」，获取科室建议</view>
      <view v-for="(m,i) in messages" :key="i" :class="['msg', m.role]">
        <view class="bubble">{{ m.content }}</view>
      </view>
      <textarea v-model="question" maxlength="500" placeholder="输入症状或不适"/>
      <view class="btn-row">
        <button size="mini" @click="clearChat">清空</button>
        <button class="primary" :loading="asking" @click="ask">询问 AI</button>
      </view>
    </view>

    <view class="card">
      <view class="section">提交预约意向</view>
      <picker :range="hospitals" range-key="name" @change="onHospital">
        <view class="picker">{{ hospital?.name || '选择医院' }}</view>
      </picker>
      <input v-model="department" class="input" placeholder="意向科室（如 心内科）"/>
      <input v-model="doctorName" class="input" placeholder="意向医生（可选）"/>
      <textarea v-model="symptom" class="area" placeholder="预约备注 / 主诉摘要"/>
      <button class="cta" @click="submit">提交预约意向</button>
    </view>

    <view class="card">
      <view class="section">我的预约意向</view>
      <view v-if="!bookings.length" class="empty">暂无本地预约记录</view>
      <view v-for="item in bookings" :key="item.id" class="booking">
        <b>{{ item.hospitalName }} · {{ item.department }}</b>
        <text>{{ item.doctorName || '医生待分配' }} · {{ item.time }}</text>
        <text class="code">预约码 {{ item.code }}</text>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { api } from '../../api'
import { useAuthStore } from '../../stores/auth'

const auth = useAuthStore()
const messages = ref([])
const question = ref('')
const asking = ref(false)
const hospitals = ref([])
const hospital = ref(null)
const department = ref('')
const doctorName = ref('')
const symptom = ref('')
const bookings = ref([])

onShow(async () => {
  if (!auth.loggedIn) return uni.reLaunch({ url: '/pages/login/index' })
  bookings.value = uni.getStorageSync('care_bookings') || []
  try { hospitals.value = await api.hospitals() } catch (_) { hospitals.value = [] }
})

async function ask() {
  const q = question.value.trim()
  if (!q) return uni.showToast({ title: '请先描述症状', icon: 'none' })
  messages.value.push({ role: 'user', content: q })
  question.value = ''
  asking.value = true
  try {
    const history = messages.value.map(m => ({ role: m.role, content: m.content }))
    const res = await api.aiChat(history)
    const answer = res.answer || res.draft || String(res)
    messages.value.push({ role: 'assistant', content: answer })
    if (!symptom.value) symptom.value = q
    const hint = answer.match(/(心内|神经|呼吸|消化|急诊|骨科|内分泌|普外)[^，。,\s]{0,6}/)
    if (hint && !department.value) department.value = hint[0]
  } catch (e) {
    messages.value.push({ role: 'assistant', content: e?.message || '暂时无法回答' })
  } finally {
    asking.value = false
  }
}

function clearChat() { messages.value = [] }

function onHospital(e) {
  hospital.value = hospitals.value[Number(e.detail.value)]
}

function submit() {
  if (!hospital.value || !department.value.trim()) {
    return uni.showToast({ title: '请选择医院并填写科室', icon: 'none' })
  }
  const item = {
    id: Date.now(),
    hospitalName: hospital.value.name,
    department: department.value.trim(),
    doctorName: doctorName.value.trim(),
    symptom: symptom.value.trim(),
    code: `YH${String(Date.now()).slice(-8)}`,
    time: new Date().toISOString().replace('T', ' ').slice(0, 19)
  }
  bookings.value = [item, ...bookings.value].slice(0, 20)
  uni.setStorageSync('care_bookings', bookings.value)
  uni.showToast({ title: '预约意向已提交' })
}
</script>

<style scoped>
.head { margin-bottom: 20rpx; }
.title { font-size: 40rpx; font-weight: 800; color: #102b34; }
.sub { margin-top: 8rpx; color: #617982; font-size: 24rpx; }
.card {
  margin-bottom: 18rpx; padding: 26rpx; border-radius: 26rpx; background: #fbfefd;
  border: 1rpx solid rgba(23,94,84,.1);
}
.section { font-size: 28rpx; font-weight: 700; color: #17313a; margin-bottom: 16rpx; }
.empty { color: #8da0a6; font-size: 24rpx; margin-bottom: 12rpx; }
.msg { display:flex; margin-bottom: 14rpx; }
.msg.user { justify-content:flex-end; }
.bubble {
  max-width: 86%; padding: 16rpx 20rpx; border-radius: 18rpx; line-height: 1.55; font-size: 25rpx;
}
.msg.user .bubble { background: #0d7c70; color: #f8fffd; }
.msg.assistant .bubble { background: #eef7f4; color: #17313a; }
textarea, .area, .input, .picker {
  width: 100%; box-sizing: border-box; margin-top: 12rpx; background: #f5faf8;
  border: 1rpx solid rgba(28,105,94,.13); border-radius: 16rpx; color: #17313a; font-size: 26rpx;
}
textarea, .area { min-height: 140rpx; padding: 18rpx; }
.input, .picker { min-height: 84rpx; padding: 0 20rpx; display:flex; align-items:center; }
.btn-row { display:flex; justify-content:flex-end; gap: 12rpx; margin-top: 12rpx; }
.primary, .cta { background: #0d7c70; color: #f8fffd; border-radius: 16rpx; font-weight: 700; }
.cta { margin-top: 16rpx; }
.booking { padding: 16rpx 0; border-top: 1rpx solid rgba(23,94,84,.08); }
.booking b, .booking text { display:block; }
.booking b { color: #17313a; }
.booking text { margin-top: 6rpx; color: #617982; font-size: 22rpx; }
.code { color: #087c70 !important; font-weight: 600; }
</style>
