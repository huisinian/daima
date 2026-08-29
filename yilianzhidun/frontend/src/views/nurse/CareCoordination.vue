<template>
  <div>
    <h3>转诊与授权衔接</h3>
    <p style="color:#909399">只读查看住院患者的转诊进度与病历授权状态，便于护理交接。</p>

    <el-card style="margin-top:16px;max-width:720px">
      <el-form :inline="true">
        <el-form-item label="患者ID">
          <el-input v-model="patientId" placeholder="patient表ID" style="width:120px" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="loading" @click="load">查询</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-row :gutter="16" style="margin-top:16px" v-if="loaded">
      <el-col :span="12">
        <el-card>
          <template #header><span>转诊记录</span></template>
          <el-table :data="referrals" empty-text="暂无转诊">
            <el-table-column prop="orderNo" label="单号" width="160" show-overflow-tooltip />
            <el-table-column prop="referralType" label="类型" width="80">
              <template #default="{ row }">
                <el-tag :type="row.referralType === 'EMERGENCY' ? 'danger' : 'info'" size="small">
                  {{ row.referralType === 'EMERGENCY' ? '紧急' : '普通' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="90" />
            <el-table-column prop="toHospitalName" label="目标医院" show-overflow-tooltip />
            <el-table-column prop="createTime" label="时间" width="170" />
          </el-table>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card>
          <template #header><span>病历授权</span></template>
          <el-table :data="authorizations" empty-text="暂无授权">
            <el-table-column prop="hospitalName" label="授权医院" />
            <el-table-column prop="recordId" label="病历ID" width="80" />
            <el-table-column prop="status" label="状态" width="90">
              <template #default="{ row }">
                <el-tag :type="row.status === 'ACTIVE' ? 'success' : 'info'" size="small">{{ row.status }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createTime" label="时间" width="170" />
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import api from '../../api'
import { ElMessage } from 'element-plus'

const patientId = ref('2')
const loading = ref(false)
const loaded = ref(false)
const referrals = ref([])
const authorizations = ref([])

const load = async () => {
  if (!patientId.value.trim()) {
    ElMessage.warning('请输入患者ID')
    return
  }
  loading.value = true
  try {
    const [r, a] = await Promise.all([
      api.getNurseReferrals(patientId.value),
      api.getNurseAuthorizations(patientId.value)
    ])
    referrals.value = r.data || []
    authorizations.value = a.data || []
    loaded.value = true
  } finally {
    loading.value = false
  }
}
</script>
