<template>
  <view class="page">
    <view class="head">
      <view class="title">上传检查报告</view>
      <view class="sub">材料将加密存证，可关联到转诊单或病历</view>
    </view>

    <view v-if="loadError" class="err">{{ loadError }}</view>

    <view class="card">
      <view class="label">关联对象</view>
      <view class="tabs">
        <view :class="['tab', ownerType==='REFERRAL_ORDER' && 'on']" @click="switchType('REFERRAL_ORDER')">转诊单</view>
        <view :class="['tab', ownerType==='MEDICAL_RECORD' && 'on']" @click="switchType('MEDICAL_RECORD')">病历</view>
      </view>
      <picker :range="owners" range-key="label" @change="onPick">
        <view class="picker">{{ selected?.label || '请选择要关联的业务单' }}</view>
      </picker>
      <button class="cta" :loading="uploading" :disabled="!selected" @click="chooseFile">选择 PDF / 图片并上传</button>
    </view>

    <view class="card">
      <view class="section">已上传材料</view>
      <view v-if="!files.length" class="empty">暂无附件，请先选择业务单后上传</view>
      <view v-for="file in files" :key="file.id" class="file">
        <view>
          <b>{{ file.originalName }}</b>
          <text>{{ formatSize(file.size) }} · {{ file.sm3Hash?.slice(0,10) }}…</text>
        </view>
        <button size="mini" @click="openFile(file)">查看</button>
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
const ownerType = ref('REFERRAL_ORDER')
const owners = ref([])
const selected = ref(null)
const files = ref([])
const uploading = ref(false)
const loadError = ref('')

onShow(async () => {
  if (!auth.loggedIn) return uni.reLaunch({ url: '/pages/login/index' })
  await loadOwners()
})

async function switchType(type) {
  ownerType.value = type
  selected.value = null
  files.value = []
  await loadOwners()
}

async function loadOwners() {
  loadError.value = ''
  try {
    if (ownerType.value === 'REFERRAL_ORDER') {
      const list = await api.myReferrals()
      owners.value = (list || []).map(x => ({
        id: x.id,
        label: `${x.orderNo || ('转诊#' + x.id)} · ${x.status || ''}`
      }))
    } else {
      const list = await api.myRecords()
      owners.value = (list || []).map(x => ({
        id: x.id,
        label: `${typeLabel(x.recordType)} #${x.id}`
      }))
    }
    if (!owners.value.length) loadError.value = ownerType.value === 'REFERRAL_ORDER' ? '暂无转诊单，可先完成转诊后再上传' : '暂无病历可关联'
  } catch (e) {
    owners.value = []
    loadError.value = e?.message || '加载失败'
  }
}

function typeLabel(t) {
  return ({ OUTPATIENT: '门诊', INPATIENT: '住院', EMERGENCY: '急诊' })[t] || t || '病历'
}

async function onPick(e) {
  selected.value = owners.value[Number(e.detail.value)]
  await loadFiles()
}

async function loadFiles() {
  if (!selected.value) return
  files.value = await api.attachments(ownerType.value, selected.value.id)
}

function chooseFile() {
  if (!selected.value) return
  uni.chooseMessageFile({
    count: 1,
    type: 'file',
    extension: ['pdf', 'jpg', 'jpeg', 'png', 'webp'],
    success: async (r) => {
      uploading.value = true
      try {
        await api.uploadAttachment(ownerType.value, selected.value.id, r.tempFiles[0].path)
        await loadFiles()
        uni.showToast({ title: '已加密上传' })
      } catch (e) {
        uni.showToast({ title: e?.message || '上传失败', icon: 'none' })
      } finally {
        uploading.value = false
      }
    }
  })
}

async function openFile(file) {
  try {
    const path = await api.downloadAttachment(file.id)
    uni.openDocument({ filePath: path, showMenu: false, fail: () => uni.previewImage({ urls: [path] }) })
  } catch (e) {
    uni.showToast({ title: e?.message || '无法打开', icon: 'none' })
  }
}

function formatSize(v) {
  const n = Number(v || 0)
  return n < 1024 ? `${n}B` : n < 1048576 ? `${(n / 1024).toFixed(1)}KB` : `${(n / 1048576).toFixed(1)}MB`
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
.label, .section { font-size: 28rpx; font-weight: 700; color: #17313a; margin-bottom: 16rpx; }
.tabs { display:flex; gap: 12rpx; margin-bottom: 16rpx; }
.tab {
  flex:1; min-height: 72rpx; border-radius: 16rpx; display:flex; align-items:center; justify-content:center;
  background: #eef7f4; color: #617982; font-size: 24rpx;
}
.tab.on { background: #0d7c70; color: #f8fffd; font-weight: 700; }
.picker {
  min-height: 88rpx; padding: 0 24rpx; border-radius: 18rpx; background: #f5faf8;
  border: 1rpx solid rgba(28,105,94,.13); display:flex; align-items:center; color: #17313a;
}
.cta { margin-top: 18rpx; background: #0d7c70; color: #f8fffd; border-radius: 18rpx; font-weight: 700; }
.empty { color: #8da0a6; font-size: 24rpx; }
.file {
  display:flex; justify-content:space-between; align-items:center; gap: 12rpx;
  padding: 16rpx 0; border-top: 1rpx solid rgba(23,94,84,.08);
}
.file b, .file text { display:block; }
.file b { color: #17313a; }
.file text { margin-top: 6rpx; font-size: 22rpx; color: #617982; }
.err { margin-bottom: 16rpx; padding: 18rpx; border-radius: 18rpx; background: #fff1f2; color: #b91c1c; }
</style>
