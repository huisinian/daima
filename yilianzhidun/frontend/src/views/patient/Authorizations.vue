<template>
  <div>
    <h3>病历授权管理</h3>
    <p style="color:#909399">向指定医院开放病历访问权限，可随时撤销，所有授权/撤销均上链存证。</p>

    <el-card style="margin:16px 0;max-width:720px">
      <template #header>
        <span>新增授权</span>
      </template>
      <el-form :inline="true" :model="form">
        <el-form-item label="目标医院">
          <el-select v-model="form.hospitalId" placeholder="选择医院" style="width:220px">
            <el-option v-for="h in hospitals" :key="h.id" :label="h.name" :value="h.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="指定病历(可选)">
          <el-select v-model="form.recordId" placeholder="全部病历" clearable style="width:180px">
            <el-option v-for="r in records" :key="r.id" :label="`#${r.id} ${r.recordType}`" :value="r.id" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="granting" @click="grant">授权并上链</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-table :data="list" v-loading="loading" empty-text="暂无授权记录">
      <el-table-column prop="id" label="编号" width="80" />
      <el-table-column prop="hospitalName" label="授权医院" width="200" />
      <el-table-column label="授权范围" width="140">
        <template #default="{ row }">{{ row.recordId ? '病历 #' + row.recordId : '全部病历' }}</template>
      </el-table-column>
      <el-table-column label="状态" width="110">
        <template #default="{ row }">
          <el-tag :type="row.status === 'ACTIVE' ? 'success' : 'info'" size="small">
            {{ row.status === 'ACTIVE' ? '已授权' : '已撤销' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="chainTxHash" label="链上交易哈希" show-overflow-tooltip />
      <el-table-column prop="createTime" label="时间" width="180" />
      <el-table-column label="操作" width="120">
        <template #default="{ row }">
          <el-button v-if="row.status === 'ACTIVE'" type="danger" size="small" link @click="revoke(row)">撤销授权</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import api from '../../api'
import { ElMessage, ElMessageBox } from 'element-plus'

const list = ref([])
const hospitals = ref([])
const records = ref([])
const loading = ref(false)
const granting = ref(false)
const form = reactive({ hospitalId: null, recordId: null })

const loadList = async () => {
  loading.value = true
  try {
    const res = await api.getMyAuthorizations()
    list.value = res.data || []
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  await loadList()
  try {
    const h = await api.getHospitals()
    hospitals.value = h.data || []
  } catch {}
  try {
    const r = await api.getPatientRecords()
    records.value = r.data || []
  } catch {}
})

const grant = async () => {
  if (!form.hospitalId) {
    ElMessage.warning('请选择目标医院')
    return
  }
  granting.value = true
  try {
    await api.createAuthorization({ hospitalId: form.hospitalId, recordId: form.recordId })
    ElMessage.success('授权成功，已上链存证')
    form.hospitalId = null
    form.recordId = null
    await loadList()
  } finally {
    granting.value = false
  }
}

const revoke = async (row) => {
  try {
    await ElMessageBox.confirm(`确认撤销对「${row.hospitalName}」的授权？`, '撤销授权', { type: 'warning' })
  } catch { return }
  try {
    await api.revokeAuthorization(row.id)
    ElMessage.success('已撤销授权，撤销记录已上链')
    await loadList()
  } catch {}
}
</script>
