<template>
  <view class="page profile">
    <view class="hero">
      <view class="avatar">{{ name.slice(0,1) }}</view>
      <view>
        <view class="name">{{ name }}</view>
        <view class="meta">{{ auth.roleName }} · {{ auth.user?.username || '-' }}</view>
        <view class="brand-line">{{ brandLine }}</view>
      </view>
    </view>

    <view v-if="auth.role==='PATIENT'" class="section">
      <view class="item" @click="go('/pages/care/health')"><text>健康档案</text><i>›</i></view>
      <view class="item" @click="go('/pages/care/track')"><text>转诊进度</text><i>›</i></view>
      <view class="item" @click="go('/pages/care/voucher')"><text>转诊凭证二维码</text><i>›</i></view>
      <view class="item" @click="go('/pages/care/appoint')"><text>挂号预问诊</text><i>›</i></view>
      <view class="item" @click="go('/pages/care/upload')"><text>上传检查报告</text><i>›</i></view>
      <view class="item" @click="openModule('authorizations')"><text>授权管理</text><i>›</i></view>
      <view class="item" @click="openModule('qrcode')"><text>授权签名（私钥）</text><i>›</i></view>
      <view class="item" @click="openModule('face')"><text>人脸核验</text><i>›</i></view>
      <view class="item" @click="openModule('security')"><text>安全设置</text><i>›</i></view>
    </view>

    <view v-else class="section">
      <view class="item" @click="uniSwitch('/pages/workbench/index')"><text>工作台</text><i>›</i></view>
      <view class="item" @click="uniSwitch('/pages/tasks/index')"><text>业务待办</text><i>›</i></view>
      <view class="item" @click="openModule('my-logs')"><text>个人审计</text><i>›</i></view>
      <view class="item" @click="openModule('security')"><text>安全设置</text><i>›</i></view>
      <view v-if="auth.role==='DOCTOR'" class="item" @click="go('/pages/emergency/index')"><text>急救智能体</text><i>›</i></view>
      <view v-if="auth.role==='DOCTOR'" class="item" @click="openModule('records')"><text>病历双因子查看</text><i>›</i></view>
    </view>

    <view class="section tip">
      <b>品牌说明</b>
      <text>医链智盾是全场景可信转诊平台；医链急护是面向患者的急救转诊助手入口，共用同一套后端与安全能力。</text>
    </view>

    <button class="logout" @click="logout">退出登录</button>
  </view>
</template>

<script setup>
import { computed } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { useAuthStore } from '../../stores/auth'

const auth = useAuthStore()
const name = computed(() => auth.user?.realName || '用户')
const brandLine = computed(() => auth.role === 'PATIENT'
  ? '医链急护 · 医链智盾患者触达端'
  : '医链智盾 · 医护协同工作台')

onShow(() => {
  if (!auth.loggedIn) uni.reLaunch({ url: '/pages/login/index' })
})

function go(url) { uni.navigateTo({ url }) }
function uniSwitch(url) { uni.switchTab({ url }) }
function openModule(key) { uni.navigateTo({ url: `/pages/module/index?key=${key}` }) }
function logout() { auth.logout() }
</script>

<style scoped>
.hero {
  display:flex; gap: 20rpx; align-items:center; padding: 30rpx; border-radius: 28rpx; margin-bottom: 20rpx;
  background: linear-gradient(145deg, #123f43, #0f7a6e); color: #f4fffc;
}
.avatar {
  width: 96rpx; height: 96rpx; border-radius: 28rpx; background: rgba(244,255,252,.16);
  display:flex; align-items:center; justify-content:center; font-size: 40rpx; font-weight: 800;
}
.name { font-size: 36rpx; font-weight: 800; }
.meta { margin-top: 6rpx; font-size: 22rpx; color: rgba(244,255,252,.72); }
.brand-line { margin-top: 10rpx; font-size: 20rpx; color: rgba(244,255,252,.6); }
.section {
  background: #fbfefd; border: 1rpx solid rgba(23,94,84,.1); border-radius: 24rpx; overflow: hidden; margin-bottom: 18rpx;
}
.item {
  min-height: 96rpx; padding: 0 28rpx; display:flex; justify-content:space-between; align-items:center;
  border-bottom: 1rpx solid rgba(23,94,84,.08); color: #17313a; font-size: 28rpx;
}
.item:last-child { border-bottom: 0; }
.item i { color: #087c6e; font-style: normal; font-size: 36rpx; }
.tip { padding: 24rpx 28rpx; }
.tip b { display:block; margin-bottom: 10rpx; color: #17313a; }
.tip text { display:block; color: #617982; font-size: 23rpx; line-height: 1.65; }
.logout { margin-top: 12rpx; background: #fff1f2; color: #b91c1c; border-radius: 20rpx; font-weight: 600; }
</style>
