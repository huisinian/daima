<template>
  <div class="nurse-audit-page">
    <h3>操作审计</h3>
    <p class="page-description">查看本人护理操作、医嘱执行、患者核验等审计记录。</p>

    <el-card class="audit-card" shadow="never">
      <el-table class="audit-table" :data="logs" v-loading="loading">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="operationType" label="操作类型" min-width="170">
          <template #default="{ row }">
            <el-tag size="small">{{ opLabel(row.operationType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="targetType" label="对象类型" min-width="150" />
        <el-table-column prop="targetId" label="对象ID" min-width="110" />
        <el-table-column prop="detail" label="操作说明" min-width="320" show-overflow-tooltip />
        <el-table-column prop="createTime" label="时间" min-width="210" />
        <template #empty>
          <div class="audit-empty">
            <el-empty :image-size="64" description="暂无护理操作记录" />
            <p>完成患者核验、护理记录或医嘱后，将自动生成审计记录。</p>
          </div>
        </template>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import api from '../../api'

const logs = ref([])
const loading = ref(false)

const opLabel = (t) => ({
  NURSE_FACE_VERIFY: '协助人脸核验',
  NURSING_RECORD: '录入护理记录',
  EXECUTE_ORDER: '执行医嘱',
  COMPLETE_ORDER: '完成医嘱'
}[t] || t)

onMounted(async () => {
  loading.value = true
  try {
    const res = await api.getMyLogs()
    logs.value = res.data || []
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.page-description {
  color: var(--el-text-color-secondary);
}

.audit-card {
  margin-top: 16px;
}

.audit-table {
  width: 100%;
}

.audit-empty {
  padding: 0 0 12px;
  color: var(--el-text-color-secondary);
  text-align: center;
}

.audit-empty :deep(.el-empty) {
  padding-bottom: 4px;
}

.audit-empty p {
  margin: 0;
}
</style>