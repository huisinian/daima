<template>
  <view class="register-page">
    <view class="halo h1"></view>
    <view class="halo h2"></view>
    <view class="identity">
      <image class="logo" src="/static/logo.png" mode="aspectFit" />
      <view>
        <view class="brand">账号注册</view>
        <view class="subtitle">加入医链智盾可信转诊服务</view>
      </view>
    </view>

    <view class="card form">
      <view class="input-label">用户名</view>
      <input v-model="form.username" class="input" placeholder="设置登录用户名" />
      <view class="input-label">真实姓名</view>
      <input v-model="form.realName" class="input" placeholder="请输入真实姓名" />
      <view class="input-label">密码</view>
      <input v-model="form.password" class="input" password placeholder="至少 6 位" />
      <view class="input-label">确认密码</view>
      <input v-model="form.confirmPassword" class="input" password placeholder="再次输入密码" />
      <view class="input-label">手机号（选填）</view>
      <input v-model="form.phone" class="input" type="number" maxlength="11" placeholder="便于医院联系" />
      <view class="input-label">注册角色</view>
      <view class="role-row">
        <view :class="['role-chip', form.role==='PATIENT' && 'active']" @click="form.role='PATIENT'">患者</view>
        <view :class="['role-chip', form.role==='DOCTOR' && 'active']" @click="form.role='DOCTOR'">医生</view>
      </view>
      <button class="primary" :loading="loading" @click="submit">创建账户</button>
      <button class="ghost" @click="goLogin">已有账号，去登录</button>
    </view>
    <view class="notice">注册即表示同意用户协议与隐私政策。演示环境请使用虚构信息。</view>
  </view>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { api } from '../../api'

const loading = ref(false)
const form = reactive({
  username: '',
  realName: '',
  password: '',
  confirmPassword: '',
  phone: '',
  role: 'PATIENT'
})

async function submit() {
  if (!form.username || !form.realName || !form.password) {
    return uni.showToast({ title: '请完整填写必填项', icon: 'none' })
  }
  if (form.password.length < 6) {
    return uni.showToast({ title: '密码至少 6 位', icon: 'none' })
  }
  if (form.password !== form.confirmPassword) {
    return uni.showToast({ title: '两次密码不一致', icon: 'none' })
  }
  loading.value = true
  try {
    await api.register({
      username: form.username,
      realName: form.realName,
      password: form.password,
      phone: form.phone || undefined,
      role: form.role
    })
    uni.showToast({ title: '注册成功' })
    setTimeout(() => uni.redirectTo({ url: '/pages/login/index' }), 600)
  } catch (e) {
    uni.showToast({ title: e?.message || '注册失败', icon: 'none' })
  } finally {
    loading.value = false
  }
}

function goLogin() {
  uni.navigateBack({ fail: () => uni.redirectTo({ url: '/pages/login/index' }) })
}
</script>

<style scoped>
.register-page{min-height:100vh;padding:88rpx 46rpx 50rpx;background:linear-gradient(160deg,#dcfff5,#efffff 52%,#fff8e9);box-sizing:border-box;position:relative;overflow:hidden}
.halo{position:absolute;border-radius:50%;filter:blur(4rpx)}
.h1{width:430rpx;height:430rpx;background:rgba(45,212,191,.22);right:-180rpx;top:-130rpx}
.h2{width:300rpx;height:300rpx;background:rgba(251,191,36,.14);left:-170rpx;bottom:100rpx}
.identity{position:relative;display:flex;align-items:center;gap:22rpx;margin-bottom:36rpx}
.logo{width:100rpx;height:100rpx;border-radius:28rpx;box-shadow:0 15rpx 35rpx rgba(13,148,136,.16)}
.brand{color:#123b45;font-size:42rpx;font-weight:800}
.subtitle{color:#558087;font-size:24rpx;margin-top:6rpx}
.form{position:relative;padding:36rpx}
.input-label{font-size:23rpx;color:#42616b;margin:10rpx 4rpx}
.input{height:92rpx;background:#f6fbfa;border:1px solid #d7eeea;border-radius:20rpx;padding:0 24rpx;margin-bottom:18rpx;box-sizing:border-box}
.role-row{display:flex;gap:16rpx;margin:8rpx 0 24rpx}
.role-chip{flex:1;height:78rpx;border-radius:18rpx;border:1rpx solid #d7eeea;background:#f6fbfa;color:#42616b;display:flex;align-items:center;justify-content:center;font-weight:600}
.role-chip.active{background:#087c70;border-color:#087c70;color:#f4fffc}
.primary{margin-top:8rpx}
.ghost{margin-top:16rpx;background:#ecfdf5;color:#0f766e;border:1px solid #99f6e4;border-radius:20rpx}
.notice{position:relative;color:#648188;font-size:22rpx;text-align:center;line-height:1.65;margin-top:28rpx}
</style>
