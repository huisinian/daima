<template>
  <div>
    <h3>转诊记录</h3>
    <el-table :data="referrals" style="margin-top:16px" v-loading="loading" empty-text="暂无转诊记录">
      <el-table-column prop="orderNo" label="转诊单号" width="200" show-overflow-tooltip />
      <el-table-column prop="referralType" label="类型" width="100">
        <template #default="{ row }">
          <el-tag :type="row.referralType === 'EMERGENCY' ? 'danger' : ''" size="small">
            {{ row.referralType === 'EMERGENCY' ? '紧急' : '普通' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusColor(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="reason" label="转诊原因" show-overflow-tooltip />
      <el-table-column prop="chainTxHash" label="链上哈希" show-overflow-tooltip width="180" />
      <el-table-column prop="createTime" label="创建时间" width="170" />
      <el-table-column label="操作" width="180">
        <template #default="{ row }">
          <el-button v-if="row.referralType === 'EMERGENCY' && row.recommendHospitals" size="small" link type="warning" @click="showSchedule(row)">
            急诊智能推荐
          </el-button>
          <el-button v-if="row.qrCode" size="small" link type="primary" @click="showQr(row)">转诊二维码</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="scheduleVisible" title="R-NSGA-III 急诊接诊医院推荐" width="860px">
      <ScheduleResult :schedule="currentSchedule" />
    </el-dialog>

    <el-dialog v-model="qrVisible" title="转诊二维码" width="360px">
      <div style="text-align:center">
        <img v-if="currentQr" :src="currentQr" style="width:260px;height:260px" />
        <p style="color:#909399;font-size:13px">至转入医院出示此二维码调取加密病历</p>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import api from '../../api'
import { ElMessage } from 'element-plus'
import ScheduleResult from '../../components/ScheduleResult.vue'
import { getStatusPresentation } from '../../utils/presentation'

const referrals = ref([])
const loading = ref(false)
const scheduleVisible = ref(false)
const currentSchedule = ref(null)
const qrVisible = ref(false)
const currentQr = ref('')

const statusText = status => getStatusPresentation(status).label
const statusColor = status => ({
  success: 'success',
  warning: 'warning',
  danger: 'danger',
  info: 'primary',
  neutral: 'info'
}[getStatusPresentation(status).tone] || 'info')

const showSchedule = (row) => {
  try {
    currentSchedule.value = typeof row.recommendHospitals === 'string'
      ? JSON.parse(row.recommendHospitals)
      : row.recommendHospitals
    scheduleVisible.value = true
  } catch {
    ElMessage.warning('推荐数据解析失败')
  }
}

const showQr = (row) => {
  currentQr.value = row.qrCode
  qrVisible.value = true
}

onMounted(async () => {
  loading.value = true
  try {
    const res = await api.getMyReferrals()
    referrals.value = res.data || []
  } finally {
    loading.value = false
  }
})
</script>
