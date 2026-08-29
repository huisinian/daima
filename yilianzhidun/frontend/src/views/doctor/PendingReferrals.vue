<template>
  <div>
    <h3>待接收转诊</h3>
    <el-table :data="referrals" style="margin-top:16px" v-loading="loading" empty-text="暂无待接收转诊">
      <el-table-column prop="orderNo" label="转诊单号" width="220" show-overflow-tooltip />
      <el-table-column prop="patientId" label="患者ID" width="100" />
      <el-table-column prop="referralType" label="类型" width="100">
        <template #default="{ row }">
          <el-tag :type="row.referralType === 'EMERGENCY' ? 'danger' : ''" size="small">
            {{ row.referralType === 'EMERGENCY' ? '紧急' : '普通' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="reason" label="转诊原因" show-overflow-tooltip />
      <el-table-column prop="chainTxHash" label="链上哈希" width="180" show-overflow-tooltip />
      <el-table-column label="操作" width="120">
        <template #default="{ row }">
          <el-button type="success" size="small" @click="handleAccept(row)">扫码接收</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 接收确认 -->
    <el-dialog v-model="acceptVisible" title="确认接收转诊" width="400px">
      <p>转诊单号: <b>{{ currentOrder?.orderNo }}</b></p>
      <p>患者ID: {{ currentOrder?.patientId }}</p>
      <p>接收后将更新链上状态，SM2签名确认。</p>
      <template #footer>
        <el-button @click="acceptVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmAccept" :loading="acceptLoading">确认接收</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import api from '../../api'
import { ElMessage } from 'element-plus'

const referrals = ref([])
const loading = ref(false)
const acceptVisible = ref(false)
const currentOrder = ref(null)
const acceptLoading = ref(false)

onMounted(async () => {
  loading.value = true
  try {
    const res = await api.getPendingReferrals()
    referrals.value = res.data || []
  } finally { loading.value = false }
})

const handleAccept = (row) => {
  currentOrder.value = row
  acceptVisible.value = true
}

const confirmAccept = async () => {
  acceptLoading.value = true
  try {
    await api.acceptReferral(currentOrder.value.orderNo)
    ElMessage.success('转诊已接收')
    acceptVisible.value = false
    // 刷新列表
    const res = await api.getPendingReferrals()
    referrals.value = res.data || []
  } finally { acceptLoading.value = false }
}
</script>
