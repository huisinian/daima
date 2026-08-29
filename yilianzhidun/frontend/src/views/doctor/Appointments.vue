<template>
  <div>
    <h3>当日预约与叫号</h3>
    <p style="color:#909399">查看当日预约患者，一键叫号接诊。</p>

    <el-alert v-if="current" :closable="false" type="success" style="margin:12px 0">
      正在就诊：<b>{{ current.patientName }}</b>（{{ current.dept }} · 队列号 {{ current.queueNo }}）
    </el-alert>

    <el-table :data="list" v-loading="loading" empty-text="今日暂无预约">
      <el-table-column prop="queueNo" label="队列号" width="90" />
      <el-table-column prop="patientName" label="患者" width="140" />
      <el-table-column prop="dept" label="科室" width="150" />
      <el-table-column prop="timeSlot" label="时段" width="110" />
      <el-table-column label="状态" width="120">
        <template #default="{ row }">
          <el-tag :type="statusColor(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="220">
        <template #default="{ row }">
          <el-button v-if="row.status !== 'DONE'" type="primary" size="small" @click="call(row)">叫号</el-button>
          <el-button v-if="row.status === 'CALLED'" type="success" size="small" @click="finish(row)">完成接诊</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import api from '../../api'
import { ElMessage } from 'element-plus'

const list = ref([])
const loading = ref(false)

const current = computed(() => list.value.find(a => a.status === 'CALLED'))
const statusText = (s) => ({ WAITING: '候诊', CALLED: '叫号中', DONE: '已完成' }[s] || s)
const statusColor = (s) => ({ WAITING: 'warning', CALLED: 'success', DONE: 'info' }[s] || '')

const load = async () => {
  loading.value = true
  try {
    const res = await api.getTodayAppointments()
    list.value = res.data || []
  } finally {
    loading.value = false
  }
}

const call = async (row) => {
  await api.callAppointment(row.id)
  ElMessage.success(`已叫号：${row.patientName}`)
  await load()
}

const finish = async (row) => {
  await api.finishAppointment(row.id)
  ElMessage.success('接诊完成')
  await load()
}

onMounted(load)
</script>
