<template>
  <div>
    <h3>TLRS 签名溯源审批</h3>
    <p style="color:#909399">溯源申请需双人交叉审批，通过后生成 5 小时时效临时凭证，凭证内可调用 Trace 陷门解密定位签名医生，单份审批仅可查询单条记录。</p>

    <el-card style="margin:12px 0">
      <template #header><span>提交溯源申请</span></template>
      <el-form :inline="true" :model="form">
        <el-form-item label="目标病历ID">
          <el-input-number v-model="form.targetRecordId" :min="1" />
        </el-form-item>
        <el-form-item label="审计/纠纷事由">
          <el-input v-model="form.reason" placeholder="请填写溯源事由" style="width:280px" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="submitting" @click="submit">提交申请</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card style="margin:12px 0">
      <template #header><span>溯源申请列表</span></template>
      <el-table :data="requests" v-loading="loading" empty-text="暂无申请">
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="applicantName" label="申请人" width="100" />
        <el-table-column prop="targetRecordId" label="病历ID" width="80" />
        <el-table-column prop="reason" label="事由" show-overflow-tooltip />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusColor(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="审批人" width="150">
          <template #default="{ row }">
            <div style="font-size:12px">
              <div>①{{ row.approver1 || '待审批' }}</div>
              <div>②{{ row.approver2 || '待审批' }}</div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="tracedDoctor" label="溯源结果" width="110">
          <template #default="{ row }">
            <el-tag v-if="row.tracedDoctor" type="danger" size="small">{{ row.tracedDoctor }}</el-tag>
            <span v-else style="color:#c0c4cc">-</span>
          </template>
        </el-table-column>
        <el-table-column label="凭证" width="160">
          <template #default="{ row }">
            <el-tag v-if="row.credentialValid" type="success" size="small">有效至 {{ shortTime(row.credentialExpireTime) }}</el-tag>
            <span v-else-if="row.status === 'APPROVED'" style="color:#f56c6c;font-size:12px">已失效/已用</span>
            <span v-else style="color:#c0c4cc">-</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180">
          <template #default="{ row }">
            <el-button v-if="row.status === 'PENDING'" size="small" type="primary" @click="approve(row)">审批通过</el-button>
            <el-button v-if="row.credentialValid" size="small" type="danger" @click="execute(row)">执行溯源</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-card style="margin:12px 0">
      <template #header><span>可链接性校验工具</span></template>
      <p style="color:#909399;font-size:13px">输入两组签名可链接标签(linkable tag)，自动判定是否为同一医生操作。</p>
      <el-input v-model="tag1" placeholder="签名标签 1" style="margin-bottom:8px" />
      <el-input v-model="tag2" placeholder="签名标签 2" style="margin-bottom:8px" />
      <el-button type="primary" :loading="checking" @click="checkLink">校验</el-button>
      <el-alert v-if="linkResult" :type="linkResult.sameSigner ? 'warning' : 'success'" :closable="false"
        style="margin-top:12px" :title="linkResult.message" />
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import api from '../../api'
import { ElMessage } from 'element-plus'

const form = reactive({ targetRecordId: 1, reason: '' })
const requests = ref([])
const loading = ref(false)
const submitting = ref(false)
const tag1 = ref('')
const tag2 = ref('')
const checking = ref(false)
const linkResult = ref(null)

const statusText = (s) => ({ PENDING: '待审批', APPROVED: '已通过', EXPIRED: '已过期', REJECTED: '已拒绝' }[s] || s)
const statusColor = (s) => ({ PENDING: 'warning', APPROVED: 'success', EXPIRED: 'info', REJECTED: 'danger' }[s] || '')
const shortTime = (t) => t ? String(t).replace('T', ' ').slice(5, 16) : ''

const load = async () => {
  loading.value = true
  try {
    const res = await api.getTraceRequests()
    requests.value = res.data || []
  } finally {
    loading.value = false
  }
}

const submit = async () => {
  if (!form.reason.trim()) {
    ElMessage.warning('请填写溯源事由')
    return
  }
  submitting.value = true
  try {
    await api.submitTraceRequest({ targetRecordId: form.targetRecordId, reason: form.reason })
    ElMessage.success('溯源申请已提交，等待双人交叉审批')
    form.reason = ''
    await load()
  } finally {
    submitting.value = false
  }
}

const approve = async (row) => {
  try {
    const res = await api.approveTraceRequest(row.id)
    ElMessage.success(res.data.message || '审批完成')
    await load()
  } catch {}
}

const execute = async (row) => {
  try {
    const res = await api.executeTrace(row.id)
    ElMessage.success(`溯源成功：签名医生 ${res.data.tracedDoctor}`)
    await load()
  } catch {}
}

const checkLink = async () => {
  if (!tag1.value || !tag2.value) {
    ElMessage.warning('请输入两组签名标签')
    return
  }
  checking.value = true
  try {
    const res = await api.checkLinkability({ tag1: tag1.value, tag2: tag2.value })
    linkResult.value = res.data
  } finally {
    checking.value = false
  }
}

onMounted(load)
</script>
