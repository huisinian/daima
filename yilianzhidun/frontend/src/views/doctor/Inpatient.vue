<template>
  <div>
    <h3>住院管理</h3>
    <p style="color:#909399">为住院患者开具每日电子医嘱，查看护士护理记录。</p>

    <el-row :gutter="16" style="margin-top:12px">
      <el-col :span="8">
        <el-card>
          <template #header><span>住院患者</span></template>
          <el-table :data="patients" v-loading="loading" height="480" @row-click="select" highlight-current-row>
            <el-table-column prop="patientName" label="患者" />
            <el-table-column prop="orderCount" label="医嘱" width="70" />
            <el-table-column prop="nursingCount" label="护理" width="70" />
          </el-table>
        </el-card>
      </el-col>

      <el-col :span="16">
        <el-card v-if="selected">
          <template #header>
            <div style="display:flex;justify-content:space-between;align-items:center">
              <span>{{ selected.patientName }} · 住院详情</span>
              <el-button type="primary" size="small" @click="orderDialog = true">开具医嘱</el-button>
            </div>
          </template>

          <el-tabs v-model="tab">
            <el-tab-pane label="电子医嘱" name="orders">
              <el-table :data="orders" empty-text="暂无医嘱">
                <el-table-column prop="orderDate" label="日期" width="120" />
                <el-table-column prop="bedNo" label="床位" width="90" />
                <el-table-column prop="orderContent" label="医嘱内容" show-overflow-tooltip />
                <el-table-column prop="status" label="状态" width="90">
                  <template #default="{ row }">
                    <el-tag size="small" :type="row.status === 'COMPLETED' ? 'success' : row.status === 'EXECUTED' ? 'primary' : 'warning'">
                      {{ { PENDING: '待执行', EXECUTED: '已执行', COMPLETED: '已完成' }[row.status] || row.status }}
                    </el-tag>
                  </template>
                </el-table-column>
                <el-table-column prop="doctorName" label="医生" width="100" />
              </el-table>
            </el-tab-pane>
            <el-tab-pane label="护理记录" name="nursing">
              <el-table :data="nursing" empty-text="暂无护理记录">
                <el-table-column prop="recordTime" label="时间" width="170" />
                <el-table-column prop="bedNo" label="床位" width="90" />
                <el-table-column prop="content" label="护理内容" show-overflow-tooltip />
                <el-table-column prop="nurseName" label="护士" width="100" />
              </el-table>
            </el-tab-pane>
          </el-tabs>
        </el-card>
        <el-empty v-else description="请选择左侧住院患者" />
      </el-col>
    </el-row>

    <el-dialog v-model="orderDialog" title="开具住院医嘱" width="520px">
      <el-form :model="orderForm" label-width="80px">
        <el-form-item label="床位号">
          <el-input v-model="orderForm.bedNo" placeholder="如 A-08" />
        </el-form-item>
        <el-form-item label="医嘱内容">
          <el-input v-model="orderForm.content" type="textarea" :rows="4" placeholder="护理级别、饮食、用药、检查等" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="orderDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="createOrder">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import api from '../../api'
import { ElMessage } from 'element-plus'

const patients = ref([])
const loading = ref(false)
const selected = ref(null)
const tab = ref('orders')
const orders = ref([])
const nursing = ref([])
const orderDialog = ref(false)
const saving = ref(false)
const orderForm = reactive({ bedNo: '', content: '' })

const load = async () => {
  loading.value = true
  try {
    const res = await api.getInpatients()
    patients.value = res.data || []
  } finally {
    loading.value = false
  }
}

const select = async (row) => {
  selected.value = row
  const [o, n] = await Promise.all([
    api.getInpatientOrders(row.patientId),
    api.getNursingRecords(row.patientId)
  ])
  orders.value = o.data || []
  nursing.value = n.data || []
}

const createOrder = async () => {
  if (!orderForm.content.trim()) {
    ElMessage.warning('请输入医嘱内容')
    return
  }
  saving.value = true
  try {
    await api.createInpatientOrder({
      patientId: selected.value.patientId,
      bedNo: orderForm.bedNo,
      content: orderForm.content
    })
    ElMessage.success('医嘱已开具')
    orderDialog.value = false
    orderForm.content = ''
    await select(selected.value)
    await load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>
