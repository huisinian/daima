<template>
  <div>
    <h3>链上交易记录</h3>
    <el-table :data="txs" style="margin-top:16px" v-loading="loading" empty-text="暂无交易记录">
      <el-table-column prop="txHash" label="交易哈希" show-overflow-tooltip width="240" />
      <el-table-column prop="type" label="类型" width="140">
        <template #default="{ row }">
          <el-tag :type="row.type === 'EHR_UPLOAD' ? 'primary' : 'success'" size="small">
            {{ row.type === 'EHR_UPLOAD' ? '病历存证' : '转诊记录' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="recordId" label="关联ID" width="100" v-if="false" />
      <el-table-column prop="sm3Hash" label="数据摘要" show-overflow-tooltip>
        <template #default="{ row }">
          {{ row.sm3Hash || row.orderNo || '-' }}
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="100" />
      <el-table-column prop="time" label="时间" width="180" />
    </el-table>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import api from '../../api'

const txs = ref([])
const loading = ref(false)

onMounted(async () => {
  loading.value = true
  try {
    const res = await api.getTransactions()
    txs.value = res.data || []
  } finally { loading.value = false }
})
</script>
