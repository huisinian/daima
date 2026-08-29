<template>
  <view class="page">
    <CareHome />
  </view>
</template>
<script setup>
import { onShow } from '@dcloudio/uni-app'
import { useAuthStore } from '../../stores/auth'
import CareHome from '../../components/CareHome.vue'
const auth = useAuthStore()
onShow(() => {
  if (!auth.loggedIn) uni.reLaunch({ url: '/pages/login/index' })
})
</script>
