<template>
  <view class="page">
    <view class="title">转诊详情</view>
    <view class="card state-card"><view class="muted">当前状态</view><view class="status">{{currentStatus}}</view><view v-if="needSupplement" class="supplement-tip">接收机构要求补充材料，请上传清晰的 PDF 或检查图片后再联系转诊医生重新提交。</view></view>
    <view class="card">
      <view class="section-row"><view><view class="section">转诊材料</view><view class="muted">全程加密存储，单个文件不超过 20MB</view></view><button size="mini" class="upload" :loading="uploading" @click="chooseFile">上传材料</button></view>
      <view v-if="!attachments.length" class="empty">暂无附件</view>
      <view v-for="file in attachments" :key="file.id" class="file-row">
        <view class="file-icon">{{file.contentType==='application/pdf'?'PDF':'图'}}</view>
        <view class="file-info"><view class="file-name">{{file.originalName}}</view><view class="muted">{{formatSize(file.size)}} · 完整性摘要 {{file.sm3Hash?.slice(0,10)}}…</view></view>
        <button size="mini" @click="openFile(file)">查看</button>
        <button v-if="file.uploaderId===auth.user?.userId" size="mini" class="delete" @click="removeFile(file)">删除</button>
      </view>
    </view>
    <view class="card"><view class="section">流程记录</view><view v-for="h in history" :key="h.id" class="timeline"><view class="dot"></view><view><b>{{h.toStatus}}</b><view class="muted">{{h.action}} · {{h.createTime}}</view><view v-if="h.reason">{{h.reason}}</view></view></view></view>
  </view>
</template>
<script setup>
import {computed,onMounted,ref} from 'vue';import {onLoad} from '@dcloudio/uni-app';import {api} from '../../api';import {useAuthStore} from '../../stores/auth'
const id=ref(),history=ref([]),attachments=ref([]),uploading=ref(false),auth=useAuthStore()
const currentStatus=computed(()=>history.value.at(-1)?.toStatus||'加载中');const needSupplement=computed(()=>['SUPPLEMENT_REQUIRED','RETURNED'].includes(currentStatus.value))
onLoad(q=>id.value=q.id);onMounted(load)
async function load(){[history.value,attachments.value]=await Promise.all([api.referralHistory(id.value),api.attachments('REFERRAL_ORDER',id.value)])}
function chooseFile(){uni.chooseMessageFile({count:1,type:'file',extension:['pdf','jpg','jpeg','png','webp'],success:async r=>{uploading.value=true;try{await api.uploadAttachment('REFERRAL_ORDER',id.value,r.tempFiles[0].path);await load();uni.showToast({title:'材料已加密上传'})}finally{uploading.value=false}}})}
async function openFile(file){try{const path=await api.downloadAttachment(file.id);uni.openDocument({filePath:path,showMenu:false,fail:()=>uni.previewImage({urls:[path]})})}catch(e){uni.showToast({title:e.message||'无法打开文件',icon:'none'})}}
async function removeFile(file){const r=await uni.showModal({title:'删除材料',content:'删除后无法恢复，是否继续？'});if(r.confirm){await api.deleteAttachment(file.id);await load()}}
function formatSize(v){const n=Number(v||0);return n<1024?`${n}B`:n<1048576?`${(n/1024).toFixed(1)}KB`:`${(n/1048576).toFixed(1)}MB`}
</script>
<style scoped>
.state-card{background:linear-gradient(135deg,#ecfdf5,#ecfeff)}.status{font-size:44rpx;font-weight:800;color:#0f766e;margin-top:12rpx}.supplement-tip{margin-top:20rpx;padding:18rpx;border-radius:14rpx;background:#fff7ed;color:#9a3412;line-height:1.6}.section{font-weight:700}.section-row{display:flex;align-items:center;justify-content:space-between;margin-bottom:22rpx}.upload{background:#14b8a6;color:#fff}.empty{text-align:center;color:#94a3b8;padding:30rpx}.file-row{display:flex;align-items:center;gap:14rpx;padding:20rpx 0;border-top:1px solid #edf2f7}.file-icon{width:58rpx;height:58rpx;border-radius:15rpx;background:#ccfbf1;color:#0f766e;display:flex;align-items:center;justify-content:center;font-size:20rpx;font-weight:700}.file-info{flex:1;min-width:0}.file-name{white-space:nowrap;overflow:hidden;text-overflow:ellipsis}.delete{color:#b91c1c}.timeline{display:flex;gap:18rpx;padding-bottom:30rpx}.dot{width:20rpx;height:20rpx;border-radius:50%;background:#14b8a6;margin-top:10rpx;flex:none}.timeline .muted{margin:8rpx 0}
</style>
