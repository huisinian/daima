<template>
  <div>
    <h3>住院护理工作台</h3>
    <p style="color:#909399">查看住院患者、执行医嘱、录入护理记录与生命体征。</p>

    <el-row :gutter="16" style="margin-top:12px">
      <el-col :span="8">
        <el-card>
          <template #header><span>住院患者</span></template>
          <el-table :data="patients" v-loading="loading" height="520" @row-click="select" highlight-current-row>
            <el-table-column prop="patientName" label="患者" />
            <el-table-column prop="orderCount" label="医嘱" width="60" />
            <el-table-column prop="nursingCount" label="护理" width="60" />
          </el-table>
        </el-card>
      </el-col>

      <el-col :span="16">
        <el-card v-if="selected">
          <template #header>
            <div style="display:flex;justify-content:space-between;align-items:center">
              <span>{{ selected.patientName }} · 护理详情</span>
              <el-button type="primary" size="small" @click="nursingDialog = true">录入护理</el-button>
            </div>
          </template>

          <el-tabs v-model="tab">
            <el-tab-pane label="电子医嘱" name="orders">
              <el-table :data="orders" empty-text="暂无医嘱">
                <el-table-column prop="orderDate" label="日期" width="110" />
                <el-table-column prop="bedNo" label="床位" width="80" />
                <el-table-column prop="orderContent" label="医嘱内容" show-overflow-tooltip />
                <el-table-column prop="status" label="状态" width="90">
                  <template #default="{ row }">
                    <el-tag :type="statusType(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
                  </template>
                </el-table-column>
                <el-table-column prop="executorName" label="执行人" width="90" />
                <el-table-column label="操作" width="160" fixed="right">
                  <template #default="{ row }">
                    <el-button v-if="row.status === 'PENDING'" type="primary" link @click="doExecute(row)">执行</el-button>
                    <el-button v-if="row.status === 'EXECUTED'" type="success" link @click="doComplete(row)">完成</el-button>
                  </template>
                </el-table-column>
              </el-table>
            </el-tab-pane>
            <el-tab-pane label="护理记录" name="nursing">
              <el-table :data="nursing" empty-text="暂无护理记录">
                <el-table-column prop="recordTime" label="时间" width="170" />
                <el-table-column prop="bedNo" label="床位" width="80" />
                <el-table-column prop="temperature" label="体温" width="70" />
                <el-table-column prop="bloodPressure" label="血压" width="100" />
                <el-table-column prop="heartRate" label="心率" width="70" />
                <el-table-column prop="content" label="护理内容" show-overflow-tooltip />
                <el-table-column prop="nurseName" label="护士" width="90" />
              </el-table>
            </el-tab-pane>
          </el-tabs>
        </el-card>
        <el-empty v-else description="请选择左侧住院患者" />
      </el-col>
    </el-row>

    <el-dialog v-model="nursingDialog" title="录入护理记录" width="560px">
      <el-form :model="nursingForm" label-width="90px">
        <el-form-item label="床位号">
          <el-input v-model="nursingForm.bedNo" placeholder="如 A-08" />
        </el-form-item>
        <el-row :gutter="12">
          <el-col :span="8">
            <el-form-item label="体温(℃)">
              <el-input v-model="nursingForm.temperature" placeholder="36.5" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="血压">
              <el-input v-model="nursingForm.bloodPressure" placeholder="120/80" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="心率">
              <el-input v-model="nursingForm.heartRate" placeholder="78" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="护理内容">
          <el-input v-model="nursingForm.content" type="textarea" :rows="4" placeholder="护理措施、观察记录等" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="nursingDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitNursing">提交</el-button>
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
const nursingDialog = ref(false)
const saving = ref(false)
const nursingForm = reactive({
  bedNo: '', content: '', temperature: '', bloodPressure: '', heartRate: ''
})

const statusText = (s) => ({ PENDING: '待执行', EXECUTED: '已执行', COMPLETED: '已完成' }[s] || s)
const statusType = (s) => ({ PENDING: 'warning', EXECUTED: 'primary', COMPLETED: 'success' }[s] || 'info')

const load = async () => {
  loading.value = true
  try {
    const res = await api.getNurseInpatients()
    patients.value = res.data || []
  } finally {
    loading.value = false
  }
}

const select = async (row) => {
  selected.value = row
  const [o, n] = await Promise.all([
    api.getNurseOrders(row.patientId),
    api.getNurseNursingRecords(row.patientId)
  ])
  orders.value = o.data || []
  nursing.value = n.data || []
}

const doExecute = async (row) => {
  await api.executeOrder(row.id)
  ElMessage.success('医嘱已执行')
  await select(selected.value)
  await load()
}

const doComplete = async (row) => {
  await api.completeOrder(row.id)
  ElMessage.success('医嘱已完成')
  await select(selected.value)
  await load()
}

const submitNursing = async () => {
  if (!nursingForm.content.trim()) {
    ElMessage.warning('请输入护理内容')
    return
  }
  saving.value = true
  try {
    await api.createNursingRecord({
      patientId: selected.value.patientId,
      bedNo: nursingForm.bedNo,
      content: nursingForm.content,
      temperature: nursingForm.temperature,
      bloodPressure: nursingForm.bloodPressure,
      heartRate: nursingForm.heartRate
    })
    ElMessage.success('护理记录已录入')
    nursingDialog.value = false
    Object.assign(nursingForm, { bedNo: '', content: '', temperature: '', bloodPressure: '', heartRate: '' })
    await select(selected.value)
    await load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>
