<template>
  <view class="page">
    <view v-if="loadError" class="load-error">{{ loadError }}</view>
    <view class="task-head"><view><view class="title">{{ store.role==='PATIENT'?'我的转诊':'业务待办' }}</view><view class="muted">严格状态流转 · 操作全程审计</view></view><view class="count">{{visible.length}}</view></view>
    <view class="filters"><text v-for="s in filters" :key="s" :class="{active:filter===s}" @click="filter=s">{{s}}</text></view>
    <view v-if="loading" class="empty">加载中…</view>
    <view v-for="item in visible" :key="item.id" class="card order" @click="detail(item)">
      <view class="row"><b>{{item.orderNo||item.title||('任务 #'+item.id)}}</b><text class="tag">{{statusName(item.status)}}</text></view>
      <view class="muted" v-if="item.patientId">患者 {{item.patientId}} · {{item.referralType||'业务任务'}}</view>
      <view class="reason">{{item.reason||item.content||item.description||'请进入对应工作模块处理'}}</view>
      <view class="actions" @click.stop><button v-for="a in actions(item)" :key="a[0]" size="mini" @click="act(item,a[0])">{{a[1]}}</button></view>
    </view>
    <view v-if="!loading&&!visible.length" class="empty">暂无待办</view>
  </view>
</template>
<script setup>
import { computed, onMounted, ref } from 'vue'
import { api } from '../../api'
import { useAuthStore } from '../../stores/auth'
import { TASK_ACTIONS } from '../../config/roles'
const store=useAuthStore(),list=ref([]),loading=ref(false),filter=ref('全部'),filters=['全部','紧急','超时'],loadError=ref('')
const visible=computed(()=>filter.value==='全部'?list.value:filter.value==='紧急'?list.value.filter(x=>x.referralType==='EMERGENCY'):list.value.filter(x=>x.status==='TIMED_OUT'))
const actions=item=>TASK_ACTIONS[store.role]?.[item.status]||[]
async function load(){loading.value=true;loadError.value='';try{if(store.role==='PATIENT')list.value=await api.myReferrals();else if(store.role==='NURSE')list.value=await api.nurseTasks();else if(store.role==='SUPERVISOR')list.value=await api.traceRequests();else list.value=await api.pendingReferrals()}catch(e){list.value=[];loadError.value=e?.message||'业务数据加载失败，请确认本地后端已启动'}finally{loading.value=false}}
const statusNames={SUBMITTED:'待医院审核',HOSPITAL_APPROVED:'待科室审核',DEPARTMENT_APPROVED:'待接收',ACCEPTED:'已接收',IN_EXECUTION:'执行中',RETURNED:'已退回',SUPPLEMENT_REQUIRED:'待补材料',REASSIGNED:'已改派',COMPLETED:'已完成',CANCELLED:'已取消',TIMED_OUT:'已超时'}
const statusName=s=>statusNames[s]||s
async function act(item,action){let reason='';if(['RETURN','REQUEST_SUPPLEMENT'].includes(action)){const r=await uni.showModal({title:'处理原因',editable:true,placeholderText:'请输入具体原因'});if(!r.confirm||!r.content)return;reason=r.content}else{const r=await uni.showModal({title:'确认业务操作',content:`确定执行“${(actions(item).find(x=>x[0]===action)||[])[1]||action}”吗？该操作将写入审计记录。`});if(!r.confirm)return}await api.referralAction(item.id,{action,reason});uni.showToast({title:'处理成功'});await load()}
function detail(item){if(item.orderNo)uni.navigateTo({url:`/pages/referral/detail?id=${item.id}`});else uni.showToast({title:'请进入对应业务模块处理',icon:'none'})}
onMounted(load)
</script>
<style scoped>
.task-head{display:flex;justify-content:space-between;align-items:center;margin-bottom:26rpx}.task-head .title{margin-bottom:6rpx}.count{min-width:68rpx;height:68rpx;padding:0 12rpx;box-sizing:border-box;border-radius:22rpx;background:#dff5ef;color:#087c6e;font-size:31rpx;font-weight:700;display:flex;align-items:center;justify-content:center}.filters{display:flex;gap:14rpx;margin-bottom:24rpx}.filters text{min-height:58rpx;padding:0 24rpx;border:1rpx solid rgba(23,94,84,.08);border-radius:99rpx;background:#fbfefd;color:#587078;display:flex;align-items:center;font-size:25rpx;font-weight:500}.filters .active{background:#159e8c;color:#f8fffd;border-color:#159e8c;box-shadow:0 8rpx 18rpx rgba(15,139,122,.15)}.order{position:relative;overflow:hidden}.order::before{content:"";position:absolute;left:0;top:26rpx;bottom:26rpx;width:5rpx;background:#55c9b7;border-radius:0 8rpx 8rpx 0}.row{display:flex;justify-content:space-between;align-items:center;gap:18rpx}.row b{font-size:30rpx;font-weight:700;line-height:1.4;color:#17313a;overflow-wrap:anywhere}.reason{margin:18rpx 0;line-height:1.65;color:#405d64}.actions{display:flex;flex-wrap:wrap;gap:12rpx;justify-content:flex-end;border-top:1rpx solid rgba(23,94,84,.09);padding-top:18rpx}.actions button{margin:0;color:#087c6e;background:#e9f8f4;border:1rpx solid rgba(19,155,137,.10)}.empty{text-align:center;color:#8da0a6;padding:100rpx 0}
.load-error{padding:20rpx 22rpx;border-radius:18rpx;background:#fff1f2;color:#b91c1c;font-size:24rpx;line-height:1.55;margin-bottom:20rpx}
</style>
