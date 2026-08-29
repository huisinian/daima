<template><view><view v-for="(item,i) in items" :key="item.id||i" class="card entry"><view class="entry-title">{{title(item)}}</view><view v-for="row in rows(item)" :key="row[0]" class="row"><text>{{row[0]}}</text><text>{{row[1]}}</text></view><view class="actions"><slot name="actions" :item="item"/></view></view><view v-if="!items.length" class="empty">{{empty}}</view></view></template>
<script setup>
defineProps({items:{type:Array,default:()=>[]},empty:{type:String,default:'暂无数据'}})
const labels={status:'状态',approvalStatus:'审批状态',realName:'姓名',username:'账号',name:'名称',code:'编码',orderNo:'业务单号',reason:'原因',diagnosis:'诊断',hospitalName:'医院',departmentName:'科室',recordType:'病历类型',createTime:'创建时间',operationType:'操作类型',value:'数值'}
function title(x){return x.orderNo||x.realName||x.name||x.title||x.hospitalName||`记录 #${x.id||'-'}`}
function rows(x){return Object.entries(x).filter(([k,v])=>labels[k]&&v!==null&&v!==undefined&&String(v)!==title(x)).slice(0,8).map(([k,v])=>[labels[k],format(v)])}
function format(v){if(typeof v==='boolean')return v?'是':'否';if(typeof v==='object')return JSON.stringify(v);return String(v)}
</script>
<style scoped>
.entry{position:relative;overflow:hidden}
.entry::before{content:"";position:absolute;left:0;top:28rpx;bottom:28rpx;width:5rpx;border-radius:0 8rpx 8rpx 0;background:#58c9b8}
.entry-title{font-size:31rpx;font-weight:700;line-height:1.35;color:#17313a;margin:0 0 16rpx 6rpx}
.row{display:flex;justify-content:space-between;align-items:flex-start;gap:26rpx;padding:12rpx 6rpx;color:#70858c;font-size:25rpx;line-height:1.5}
.row text:first-child{flex:none}
.row text:last-child{min-width:0;text-align:right;color:#2c4952;overflow-wrap:anywhere}
.actions{display:flex;flex-wrap:wrap;justify-content:flex-end;gap:12rpx;margin-top:18rpx;padding-top:18rpx;border-top:1rpx solid rgba(23,94,84,.09)}
.actions:empty{display:none}
.actions :deep(button){margin:0;color:#087c6e;background:#e9f8f4;border:1rpx solid rgba(19,155,137,.10)}
.empty{text-align:center;color:#8da0a6;padding:100rpx 0;font-size:26rpx}
</style>
