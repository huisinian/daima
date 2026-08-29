<template>
  <view class="login-page">
    <view class="halo h1"></view><view class="halo h2"></view>
    <view class="identity"><image class="logo" src="/static/logo.png" mode="aspectFit" /><view><view class="brand">医链智盾</view><view class="subtitle">SM-BlockMed · 含患者端「医链急护」</view></view></view>
    <view class="welcome">欢迎登录<text>患者进入医链急护；医护进入协同工作台</text></view>
    <view class="card form">
      <view class="input-label">账号</view>
      <input v-model="form.username" class="input" placeholder="用户名" />
      <view class="input-label">密码</view>
      <input v-model="form.password" class="input" password placeholder="密码" />
      <button class="primary" :loading="loading" @click="login">登录</button>
      <button class="wechat" @click="wechatPreview">微信一键登录</button>
      <button class="ghost" @click="goRegister">没有账号？注册患者/医生</button>
      <view class="muted adapter">{{ adapter }}</view>
    </view>
    <view class="notice">登录即表示同意用户协议与隐私政策。当前开发版本不采集真实患者数据。</view>
  </view>
</template>
<script setup>
import { reactive, ref } from 'vue'
import { api } from '../../api'
import { useAuthStore } from '../../stores/auth'
import { adapterStatus, getWechatLoginCode } from '../../adapters/wechat'
const store=useAuthStore(),loading=ref(false),adapter=adapterStatus()
const form=reactive({username:'',password:''})
async function login(){if(!form.username||!form.password)return uni.showToast({title:'请输入账号和密码',icon:'none'});loading.value=true;try{store.setSession(await api.login(form));uni.switchTab({url:'/pages/workbench/index'})}finally{loading.value=false}}
async function wechatPreview(){const result=await getWechatLoginCode();uni.showModal({title:'微信登录适配层',content:`当前为${result.mode==='mock'?'模拟':'正式'}模式；取得正式 AppID 后连接服务端换取会话。`,showCancel:false})}
function goRegister(){uni.navigateTo({url:'/pages/register/index'})}
</script>
<style scoped>
.login-page{min-height:100vh;padding:100rpx 46rpx 50rpx;background:linear-gradient(160deg,#dcfff5,#efffff 52%,#fff8e9);box-sizing:border-box;position:relative;overflow:hidden}.halo{position:absolute;border-radius:50%;filter:blur(4rpx)}.h1{width:430rpx;height:430rpx;background:rgba(45,212,191,.22);right:-180rpx;top:-130rpx}.h2{width:300rpx;height:300rpx;background:rgba(251,191,36,.14);left:-170rpx;bottom:100rpx}.identity{position:relative;display:flex;align-items:center;gap:22rpx}.logo{width:116rpx;height:116rpx;border-radius:32rpx;box-shadow:0 15rpx 35rpx rgba(13,148,136,.16)}.brand{color:#123b45;font-size:48rpx;font-weight:900}.subtitle{color:#558087;font-size:24rpx;margin-top:5rpx}.welcome{position:relative;font-size:40rpx;font-weight:800;color:#173044;margin:60rpx 4rpx 28rpx}.welcome text{display:block;font-size:23rpx;font-weight:400;color:#6b8790;margin-top:10rpx}.form{position:relative;text-align:left;padding:36rpx}.input-label{font-size:23rpx;color:#42616b;margin:10rpx 4rpx}.input{height:92rpx;background:#f6fbfa;border:1px solid #d7eeea;border-radius:20rpx;padding:0 24rpx;margin-bottom:20rpx;box-sizing:border-box}.primary,.wechat,.ghost{margin-top:18rpx}.wechat{color:#0f766e;background:#ecfdf5;border:1px solid #99f6e4;border-radius:20rpx}.ghost{color:#42616b;background:#f7fcfb;border:1px solid #d7eeea;border-radius:20rpx}.adapter{text-align:center;margin-top:20rpx}.notice{position:relative;color:#648188;font-size:22rpx;text-align:center;line-height:1.65;margin-top:28rpx}
</style>
