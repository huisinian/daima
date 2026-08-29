<template>
  <div>
    <h3>我的病历</h3>
    <el-table :data="records" style="margin-top:16px" v-loading="loading" empty-text="暂无病历">
      <el-table-column prop="id" label="编号" width="80" />
      <el-table-column prop="recordType" label="类型" width="120" />
      <el-table-column prop="sm3Hash" label="SM3摘要" show-overflow-tooltip />
      <el-table-column prop="chainTxHash" label="链上交易哈希" show-overflow-tooltip width="200" />
      <el-table-column label="加密状态" width="100">
        <template #default>
          <el-tag type="success" size="small">SM4已加密</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="创建时间" width="180" />
    </el-table>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import api from '../../api'

const records = ref([])
const loading = ref(false)

onMounted(async () => {
  loading.value = true
  try {
    const res = await api.getPatientRecords()
    records.value = res.data || []
  } finally {
    loading.value = false
  }
})
</script>
