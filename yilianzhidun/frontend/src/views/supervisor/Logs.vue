<template>
  <div>
    <h3>操作日志</h3>
    <el-table :data="logs" style="margin-top:16px" v-loading="loading" empty-text="暂无操作日志">
      <el-table-column prop="id" label="日志ID" width="80" />
      <el-table-column prop="userName" label="操作人" width="120" />
      <el-table-column label="操作类型" width="150">
        <template #default="{ row }">
          <el-tag size="small">{{ row.operationType }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="targetType" label="对象类型" width="120" />
      <el-table-column prop="targetId" label="对象ID" width="80" />
      <el-table-column prop="chainTxHash" label="链上哈希" show-overflow-tooltip width="180" />
      <el-table-column label="环签名" width="100">
        <template #default="{ row }">
          <el-tag :type="row.hasRingSignature ? 'success' : 'info'" size="small">
            {{ row.hasRingSignature ? '已签名' : '未签名' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="时间" width="180" />
    </el-table>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import api from '../../api'

const logs = ref([])
const loading = ref(false)

onMounted(async () => {
  loading.value = true
  try {
    const res = await api.getLogs()
    logs.value = res.data || []
  } finally { loading.value = false }
})
</script>
