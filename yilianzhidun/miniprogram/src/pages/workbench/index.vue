<template>
  <view class="page home">
    <CareHome v-if="store.role==='PATIENT'" />
    <template v-else>
      <view v-if="loadError" class="load-error">{{ loadError }}</view>
      <view class="topbar"><view><view class="brand">医链智盾</view><view class="location"><text class="location-dot"></text>{{hospitalLabel}}</view></view><view class="avatar">{{store.user?.realName?.slice(0,1)||'医'}}</view></view>
      <view class="command-card">
       <view class="command-copy"><view class="role-pill">{{store.roleName}}工作台</view><view class="hello">您好，{{store.user?.realName||'用户'}}</view><view class="command-sub">今天的协同事项与关键业务，都在这里安全完成。</view><view class="hero-actions"><button class="hero-primary" @click="open(primary[0].key)">{{primary[0].title}}</button><button class="hero-secondary" @click="open('tasks')">查看待办</button></view></view>
       <view class="command-art"><view class="art-orbit"></view><image src="/static/logo.png" mode="aspectFit"/></view>
      </view>
      <view class="search" @click="open('records')"><text class="search-glyph">⌕</text><text class="placeholder">搜索转诊单、病历或业务功能</text><text class="search-btn">搜索</text></view>
      <view class="section-head"><b>快捷服务</b><text @click="open('my-logs')">操作记录 ›</text></view>
      <view class="feature-grid"><view v-for="item in features" :key="item[1]" class="feature" @click="open(item[1])"><view class="feature-icon"><image :src="iconFor(item[1])" mode="aspectFit"/></view><view>{{item[0]}}</view></view></view>
      <view class="section-head"><b>今日业务</b><text @click="open('tasks')">查看全部 ›</text></view>
      <view class="overview-grid"><view class="overview-main" @click="open('tasks')"><view class="overview-label">待处理事项</view><b>{{tasks.length}}</b><view class="overview-foot"><text>进入业务队列</text><i>→</i></view></view><view class="overview-side urgent-tile"><text>紧急转诊</text><b>{{urgent}}</b><small>需优先响应</small></view><view class="overview-side overdue-tile"><text>超时事项</text><b>{{overdue}}</b><small>需及时跟进</small></view></view>
      <view class="section-head"><b>常用协同</b><text>按权限展示</text></view>
      <view class="service-grid">
       <view class="service mint" @click="open(primary[0].key)"><view><b>{{primary[0].title}}</b><text>{{primary[0].desc}}</text><button size="mini">立即处理</button></view><image class="service-art" :src="iconFor(primary[0].key)" mode="aspectFit"/></view>
       <view class="service amber" @click="open(primary[1].key)"><view><b>{{primary[1].title}}</b><text>{{primary[1].desc}}</text><button size="mini">进入服务</button></view><image class="service-art" :src="iconFor(primary[1].key)" mode="aspectFit"/></view>
      </view>
      <view class="trust"><view class="shield">✓</view><view><b>可信医疗数据保护</b><text>权限隔离 · 加密存储 · 全程审计</text></view></view>
    </template>
  </view>
</template>
<script setup>
import{computed,onMounted,ref}from'vue'
import{onShow}from'@dcloudio/uni-app'
import{useAuthStore}from'../../stores/auth'
import{WORKBENCH}from'../../config/roles'
import{api}from'../../api'
import CareHome from '../../components/CareHome.vue'

const store=useAuthStore(),tasks=ref([]),features=computed(()=>(WORKBENCH[store.role]||[]).slice(0,8)),loadError=ref('')
const urgent=computed(()=>tasks.value.filter(x=>x.referralType==='EMERGENCY').length),overdue=computed(()=>tasks.value.filter(x=>x.status==='TIMED_OUT').length)
const hospitalLabel=computed(()=>store.user?.hospitalName||({PATIENT:'可信转诊服务',SUPERVISOR:'医疗监管中心'}[store.role]||'所属医疗机构'))
const iconMap={'emergency-assistant':'ai',referrals:'referral',tasks:'referral',reception:'referral','create-referral':'referral',coordination:'referral',records:'records','record-upload':'records',authorizations:'records',security:'records',ai:'ai',face:'ai',verify:'ai',qrcode:'qrcode',ring:'qrcode',blockchain:'qrcode',transactions:'qrcode',appointments:'appointment','doctor-inpatient':'inpatient',inpatient:'inpatient',staff:'organization',departments:'organization',hospital:'organization',hospitals:'organization',assignment:'organization',capacity:'organization',users:'organization','my-logs':'audit',monitor:'audit',audit:'audit',alerts:'audit',statistics:'audit',trace:'audit',appoint:'ai',upload:'records',voucher:'qrcode'}
const iconFor=key=>`/static/icons/${iconMap[key]||'records'}.png`
const primary=computed(()=>store.role==='DOCTOR'?[{title:'急救智能体',desc:'分诊分析、医院推荐与交接报告',key:'emergency-assistant'},{title:'发起转诊',desc:'智能推荐并提交申请',key:'create-referral'}]:store.role==='NURSE'?[{title:'急救协同',desc:'协同分诊与医院推荐',key:'emergency-assistant'},{title:'护理任务',desc:'查看护理待办',key:'tasks'}]:[{title:'业务待办',desc:'按状态机安全流转',key:'tasks'},{title:'数据与审计',desc:'查看权限范围内记录',key:'my-logs'}])

onShow(()=>{
  if(!store.loggedIn)return uni.reLaunch({url:'/pages/login/index'})
  store.refreshTabBar()
  if(store.role==='PATIENT') uni.setNavigationBarTitle({title:'医链急护'})
  else uni.setNavigationBarTitle({title:'工作台'})
})

onMounted(async()=>{
  if(!store.loggedIn)return uni.reLaunch({url:'/pages/login/index'})
  if(store.role==='PATIENT') return
  try{tasks.value=await loadTasks();loadError.value=''}catch(e){tasks.value=[];loadError.value=e?.message||'业务数据加载失败，请确认本地后端已启动'}
})
function loadTasks(){if(store.role==='NURSE')return api.nurseTasks();if(store.role==='SUPERVISOR')return api.traceRequests();return api.pendingReferrals()}
function open(key){
  if(['tasks','referrals'].includes(key)) return uni.switchTab({url:'/pages/tasks/index'})
  if(key==='emergency-assistant') return uni.navigateTo({url:'/pages/emergency/index'})
  if(key==='appoint') return uni.navigateTo({url:'/pages/care/appoint'})
  if(key==='upload') return uni.navigateTo({url:'/pages/care/upload'})
  if(key==='voucher') return uni.navigateTo({url:'/pages/care/voucher'})
  uni.navigateTo({url:`/pages/module/index?key=${key}`})
}
</script>
<style scoped>
.home{padding-top:22rpx}.topbar{display:flex;justify-content:space-between;align-items:center;margin-bottom:26rpx}.brand{font-size:40rpx;font-weight:700;line-height:1.2;letter-spacing:-.02em;color:#102b34}.location{display:flex;align-items:center;gap:9rpx;font-size:23rpx;color:#617982;margin-top:9rpx}.location-dot{width:12rpx;height:12rpx;border-radius:50%;background:#24b6a1;box-shadow:0 0 0 6rpx rgba(36,182,161,.12)}.avatar{width:78rpx;height:78rpx;border:1rpx solid rgba(19,155,137,.14);border-radius:25rpx;background:#e1f7f1;display:flex;align-items:center;justify-content:center;color:#075d53;font-weight:700;box-shadow:0 8rpx 20rpx rgba(15,139,122,.10)}
.command-card{position:relative;min-height:330rpx;padding:34rpx;border-radius:34rpx;background:linear-gradient(145deg,#0c5f59 0%,#08796e 62%,#159d8c 100%);color:#f4fffc;display:flex;overflow:hidden;box-shadow:0 24rpx 46rpx rgba(7,95,87,.22)}.command-card::before{content:"";position:absolute;width:300rpx;height:300rpx;border:1rpx solid rgba(232,255,250,.10);border-radius:50%;right:-110rpx;top:-140rpx}.command-copy{position:relative;z-index:2;width:74%;min-width:0}.role-pill{display:inline-flex;align-items:center;height:44rpx;padding:0 17rpx;border:1rpx solid rgba(240,255,251,.22);border-radius:99rpx;background:rgba(237,255,251,.10);font-size:22rpx;font-weight:500}.command-card .hello{margin-top:24rpx;font-size:42rpx;font-weight:700;color:#f7fffd;line-height:1.22;overflow-wrap:anywhere}.command-sub{max-width:430rpx;margin-top:12rpx;color:rgba(241,255,251,.75);font-size:24rpx;line-height:1.55}.hero-actions{display:flex;gap:12rpx;margin-top:26rpx}.hero-actions button{min-height:64rpx;line-height:64rpx;margin:0;padding:0 22rpx;border-radius:17rpx;font-size:23rpx}.hero-primary{background:#f1fffb;color:#08675f}.hero-secondary{background:rgba(242,255,252,.10);color:#effffb;border:1rpx solid rgba(242,255,252,.20)}.command-art{position:absolute;right:-6rpx;bottom:4rpx;width:205rpx;height:205rpx;display:flex;align-items:center;justify-content:center}.command-art image{position:relative;z-index:2;width:132rpx;height:132rpx;border-radius:32rpx;box-shadow:0 14rpx 35rpx rgba(3,52,48,.22)}.art-orbit{position:absolute;width:178rpx;height:178rpx;border:1rpx solid rgba(224,255,248,.18);border-radius:50%;box-shadow:0 0 0 22rpx rgba(224,255,248,.04),0 0 0 48rpx rgba(224,255,248,.025)}
.search{min-height:88rpx;margin-top:24rpx;padding:0 12rpx 0 22rpx;border-radius:24rpx;background:#fbfefd;border:1rpx solid rgba(19,155,137,.16);display:flex;align-items:center;gap:14rpx;box-shadow:0 8rpx 24rpx rgba(20,78,70,.05)}.search-glyph{font-size:34rpx;color:#159e8c;transform:translateY(-2rpx)}.placeholder{flex:1;color:#81969c;font-size:25rpx}.search-btn{padding:13rpx 26rpx;border-radius:18rpx;background:#169e8c;color:#f8fffd;font-weight:600}
.section-head{display:flex;justify-content:space-between;align-items:center;margin:34rpx 4rpx 20rpx}.section-head b{font-size:32rpx;font-weight:700;color:#17313a}.section-head text{font-size:24rpx;color:#087c6e;font-weight:500}.feature-grid{display:grid;grid-template-columns:repeat(4,1fr);gap:28rpx 12rpx;background:#fbfefd;padding:30rpx 14rpx;border:1rpx solid rgba(23,94,84,.08);border-radius:28rpx;box-shadow:0 12rpx 32rpx rgba(20,78,70,.05)}.feature{text-align:center;font-size:24rpx;font-weight:500;color:#334f57;line-height:1.35}.feature:active{opacity:.72;transform:scale(.97)}.feature-icon{width:104rpx;height:104rpx;margin:0 auto 10rpx;display:flex;align-items:center;justify-content:center}.feature-icon image{width:100%;height:100%}
.overview-grid{display:grid;grid-template-columns:1.35fr .92fr;grid-template-rows:1fr 1fr;gap:16rpx}.overview-main{grid-row:1/3;min-height:260rpx;padding:28rpx;border-radius:28rpx;background:#173c42;color:#effffb;display:flex;flex-direction:column;box-shadow:0 16rpx 32rpx rgba(18,59,64,.15)}.overview-label{font-size:24rpx;color:rgba(239,255,251,.68)}.overview-main>b{margin-top:18rpx;font-size:76rpx;font-weight:700;line-height:1;font-variant-numeric:tabular-nums}.overview-foot{margin-top:auto;display:flex;align-items:center;justify-content:space-between;font-size:23rpx;color:rgba(239,255,251,.78)}.overview-foot i{width:48rpx;height:48rpx;border-radius:16rpx;background:rgba(239,255,251,.10);display:flex;align-items:center;justify-content:center;font-style:normal;font-size:28rpx}.overview-side{min-height:122rpx;padding:20rpx 22rpx;border:1rpx solid rgba(23,94,84,.08);border-radius:24rpx;display:grid;grid-template-columns:1fr auto;align-items:center;box-sizing:border-box}.overview-side text{font-size:23rpx;color:#536e75}.overview-side b{font-size:38rpx;font-weight:700;line-height:1;font-variant-numeric:tabular-nums}.overview-side small{grid-column:1/3;margin-top:2rpx;font-size:20rpx;color:#7d9095}.urgent-tile{background:#fdf0dc}.urgent-tile b{color:#a66018}.overdue-tile{background:#e5f5f1}.overdue-tile b{color:#087c6e}
.service-grid{display:grid;grid-template-columns:1fr 1fr;gap:18rpx}.service{min-height:210rpx;border:1rpx solid rgba(23,94,84,.07);border-radius:28rpx;padding:24rpx;display:flex;position:relative;overflow:hidden}.service b,.service text{display:block}.service b{font-size:30rpx;font-weight:700}.service text{font-size:22rpx;margin:8rpx 0 18rpx;color:#587078;max-width:180rpx}.service button{margin:0;border:0;background:rgba(251,255,253,.82);font-size:20rpx}.mint{background:linear-gradient(135deg,#c9f2e8,#e3f7f2)}.amber{background:linear-gradient(135deg,#f9e8ca,#fdf5e5)}.service-art{position:absolute;right:4rpx;bottom:4rpx;width:118rpx;height:118rpx;opacity:.96}.trust{display:flex;align-items:center;gap:18rpx;margin-top:24rpx;background:#e5f6f2;border:1rpx solid rgba(19,155,137,.08);border-radius:22rpx;padding:22rpx;color:#176b62}.trust .shield{width:56rpx;height:56rpx;border-radius:18rpx;background:#2cb7a4;color:#f7fffd;display:flex;align-items:center;justify-content:center}.trust b,.trust text{display:block}.trust b{font-weight:700}.trust text{font-size:22rpx;margin-top:5rpx;color:#567b7d}
.load-error{padding:20rpx 22rpx;border-radius:18rpx;background:#fff1f2;color:#b91c1c;font-size:24rpx;line-height:1.55;margin-bottom:20rpx}
</style>
