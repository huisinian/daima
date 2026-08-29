<template>
  <view class="care">
    <view class="hero">
      <view class="brand-row">
        <view class="mark">急</view>
        <view>
          <view class="brand">医链急护</view>
          <view class="tagline">医链智盾 · 患者侧急救转诊助手</view>
        </view>
      </view>
      <view class="hero-title">不舒服，先问清楚再行动</view>
      <view class="hero-sub">辅助识别风险、整理材料、跟踪转诊进度。急症请立即拨打 120。</view>
      <button class="sos" @click="go('/pages/emergency/index?mode=patient')">紧急求助 · 立即分析</button>
    </view>

    <view class="grid">
      <view class="tile coral" @click="go('/pages/emergency/index?mode=patient')">
        <view class="tile-kicker">优先</view>
        <view class="tile-title">紧急求助</view>
        <view class="tile-desc">高危症状快速分诊</view>
      </view>
      <view class="tile teal" @click="go('/pages/care/appoint')">
        <view class="tile-kicker">智能</view>
        <view class="tile-title">AI 分析</view>
        <view class="tile-desc">预问诊与科室建议</view>
      </view>
      <view class="tile sand" @click="go('/pages/care/upload')">
        <view class="tile-kicker">材料</view>
        <view class="tile-title">上传报告</view>
        <view class="tile-desc">检查单与影像附件</view>
      </view>
      <view class="tile ink" @click="go('/pages/care/track')">
        <view class="tile-kicker">进度</view>
        <view class="tile-title">转诊查询</view>
        <view class="tile-desc">申请到医院接收全程</view>
      </view>
    </view>

    <view class="card" @click="go('/pages/care/health')">
      <view>
        <view class="card-title">个人健康档案</view>
        <view class="card-desc">病历摘要、授权与历史转诊</view>
      </view>
      <text class="arrow">›</text>
    </view>

    <view class="card" @click="go('/pages/care/voucher')">
      <view>
        <view class="card-title">转诊凭证二维码</view>
        <view class="card-desc">普通转诊哈希码，到院出示</view>
      </view>
      <text class="arrow">›</text>
    </view>

    <view class="card" @click="goProfile">
      <view>
        <view class="card-title">我的</view>
        <view class="card-desc">账号、授权签名、人脸与安全设置</view>
      </view>
      <text class="arrow">›</text>
    </view>

    <view class="note">AI 结果仅供辅助，不构成诊断。胸痛、呼吸困难、意识障碍请立即拨打 120。底部也可点「我的」。</view>
  </view>
</template>

<script setup>
function go(url) { uni.navigateTo({ url }) }
function goProfile() { uni.switchTab({ url: '/pages/profile/index' }) }
</script>

<style scoped>
.care { padding-bottom: 24rpx; }
.hero {
  padding: 34rpx 30rpx 32rpx; border-radius: 34rpx; color: #f4fffc; margin-bottom: 22rpx;
  background: linear-gradient(150deg, #0b3f42 0%, #0d6b62 52%, #1aa28d 100%);
  box-shadow: 0 22rpx 40rpx rgba(8,70,66,.2);
}
.brand-row { display:flex; gap: 16rpx; align-items:center; }
.mark {
  width: 72rpx; height: 72rpx; border-radius: 22rpx; background: #f1fffb; color: #0b5f58;
  display:flex; align-items:center; justify-content:center; font-size: 34rpx; font-weight: 800;
}
.brand { font-size: 34rpx; font-weight: 800; letter-spacing: -.02em; }
.tagline { margin-top: 4rpx; font-size: 22rpx; color: rgba(244,255,252,.7); }
.hero-title { margin-top: 28rpx; font-size: 42rpx; font-weight: 800; line-height: 1.25; }
.hero-sub { margin-top: 12rpx; font-size: 24rpx; line-height: 1.65; color: rgba(244,255,252,.74); }
.sos {
  margin-top: 28rpx; min-height: 88rpx; border-radius: 22rpx; font-weight: 700; color: #7a1d1a;
  background: #ffe8e4; box-shadow: 0 12rpx 24rpx rgba(0,0,0,.12);
}
.grid { display:grid; grid-template-columns: 1fr 1fr; gap: 16rpx; }
.tile {
  min-height: 210rpx; padding: 24rpx; border-radius: 28rpx; color: #17313a;
  border: 1rpx solid rgba(23,94,84,.08); box-shadow: 0 12rpx 28rpx rgba(20,78,70,.05);
}
.tile-kicker { font-size: 20rpx; color: #617982; margin-bottom: 18rpx; }
.tile-title { font-size: 34rpx; font-weight: 800; }
.tile-desc { margin-top: 10rpx; font-size: 22rpx; color: #536e75; line-height: 1.45; }
.coral { background: linear-gradient(160deg, #ffe7e2, #fff6f3); }
.teal { background: linear-gradient(160deg, #d7f4ee, #eefaf7); }
.sand { background: linear-gradient(160deg, #f8e9cf, #fdf6e8); }
.ink { background: linear-gradient(160deg, #dce8ea, #f2f7f7); }
.card {
  margin-top: 18rpx; padding: 28rpx; border-radius: 26rpx; background: #fbfefd;
  border: 1rpx solid rgba(23,94,84,.1); display:flex; justify-content:space-between; align-items:center;
}
.card-title { font-size: 30rpx; font-weight: 700; color: #17313a; }
.card-desc { margin-top: 8rpx; font-size: 22rpx; color: #617982; }
.arrow { font-size: 42rpx; color: #087c6e; }
.note { margin-top: 20rpx; padding: 18rpx 20rpx; border-radius: 18rpx; background: #edf3f2; color: #617982; font-size: 22rpx; line-height: 1.6; }
</style>
