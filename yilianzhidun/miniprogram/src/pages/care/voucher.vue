<template>
  <view class="page">
    <view class="head">
      <view class="title">转诊凭证</view>
      <view class="sub">普通转诊可凭链上交易哈希二维码前往转入医院</view>
    </view>

    <view v-if="loadError" class="err">{{ loadError }}</view>
    <view v-if="!items.length && !loadError" class="empty card">暂无转诊凭证</view>

    <view v-for="item in items" :key="item.id" class="card voucher">
      <view class="top">
        <view>
          <view class="order">{{ item.orderNo || ('转诊#' + item.id) }}</view>
          <view class="meta">{{ item.referralType || '转诊' }} · {{ item.status }}</view>
        </view>
        <view class="badge">{{ item.referralType === 'EMERGENCY' ? '紧急' : '普通' }}</view>
      </view>

      <image
        v-if="qrSrc(item)"
        class="qr"
        :src="qrSrc(item)"
        mode="aspectFit"
        show-menu-by-longpress
      />
      <view v-else class="qr-fallback">凭证生成中</view>

      <view class="hash-box">
        <view class="label">链上交易哈希</view>
        <view class="hash">{{ item.chainTxHash || item.txHash || '暂无上链哈希' }}</view>
      </view>
      <view class="actions">
        <button size="mini" @click="copyHash(item)">复制哈希</button>
        <button size="mini" class="solid" @click="openDetail(item)">查看进度</button>
      </view>
      <view class="tip">到院后出示此码；哈希可在监管端做完整性核验。</view>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { api } from '../../api'
import { useAuthStore } from '../../stores/auth'

const auth = useAuthStore()
const items = ref([])
const loadError = ref('')

onShow(async () => {
  if (!auth.loggedIn) return uni.reLaunch({ url: '/pages/login/index' })
  try {
    items.value = await api.myReferrals()
    loadError.value = ''
  } catch (e) {
    items.value = []
    loadError.value = e?.message || '加载失败'
  }
})

function qrSrc(item) {
  if (item.qrCode) {
    return item.qrCode.startsWith('data:') ? item.qrCode : `data:image/png;base64,${item.qrCode}`
  }
  const payload = item.chainTxHash || item.txHash || item.orderNo || String(item.id)
  if (!payload) return ''
  return `https://api.qrserver.com/v1/create-qr-code/?size=240x240&data=${encodeURIComponent(payload)}`
}

function copyHash(item) {
  const text = item.chainTxHash || item.txHash || item.orderNo || ''
  if (!text) return uni.showToast({ title: '暂无哈希', icon: 'none' })
  uni.setClipboardData({ data: String(text) })
}

function openDetail(item) {
  uni.navigateTo({ url: `/pages/referral/detail?id=${item.id}` })
}
</script>

<style scoped>
.head { margin-bottom: 20rpx; }
.title { font-size: 40rpx; font-weight: 800; color: #102b34; }
.sub { margin-top: 8rpx; color: #617982; font-size: 24rpx; line-height: 1.55; }
.card {
  margin-bottom: 18rpx; padding: 26rpx; border-radius: 26rpx; background: #fbfefd;
  border: 1rpx solid rgba(23,94,84,.1);
}
.voucher { text-align: center; }
.top { display:flex; justify-content:space-between; text-align:left; margin-bottom: 18rpx; }
.order { font-size: 30rpx; font-weight: 700; color: #17313a; }
.meta { margin-top: 6rpx; font-size: 22rpx; color: #617982; }
.badge {
  align-self: flex-start; padding: 8rpx 14rpx; border-radius: 999rpx;
  background: #dff3ee; color: #087c70; font-size: 20rpx; font-weight: 600;
}
.qr { width: 360rpx; height: 360rpx; margin: 10rpx auto; background: #fff; border-radius: 16rpx; }
.qr-fallback {
  width: 360rpx; height: 360rpx; margin: 10rpx auto; border-radius: 16rpx;
  background: #eef7f4; color: #617982; display:flex; align-items:center; justify-content:center;
}
.hash-box { text-align:left; margin-top: 12rpx; padding: 16rpx; border-radius: 16rpx; background: #f5faf8; }
.label { font-size: 22rpx; color: #617982; }
.hash { margin-top: 8rpx; font-size: 22rpx; color: #17313a; word-break: break-all; line-height: 1.5; }
.actions { display:flex; justify-content:center; gap: 14rpx; margin-top: 18rpx; }
.solid { background: #0d7c70; color: #f8fffd; }
.tip { margin-top: 14rpx; font-size: 22rpx; color: #8da0a6; line-height: 1.5; }
.empty { text-align:center; color: #8da0a6; }
.err { margin-bottom: 16rpx; padding: 18rpx; border-radius: 18rpx; background: #fff1f2; color: #b91c1c; }
</style>
