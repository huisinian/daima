<template>
  <div>
    <h3>今日任务清单</h3>
    <p style="color:#909399">汇总待执行/待完成的医嘱任务，按优先级排列。</p>

    <el-row :gutter="16" style="margin-top:12px">
      <el-col :span="6" v-for="(item, i) in summaryCards" :key="i">
        <el-card shadow="hover">
          <div style="font-size:28px;font-weight:700;color:#a7abf6">{{ stats[item.key] ?? 0 }}</div>
          <div style="color:#909399;margin-top:4px">{{ item.label }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-card style="margin-top:16px">
      <template #header>
        <div style="display:flex;justify-content:space-between;align-items:center">
          <span>任务列表</span>
          <el-button size="small" @click="load" :loading="loading">刷新</el-button>
        </div>
      </template>
      <el-table :data="tasks" v-loading="loading" empty-text="暂无待办任务">
        <el-table-column prop="priority" label="优先级" width="90">
          <template #default="{ row }">
            <el-tag :type="row.priority === 'HIGH' ? 'danger' : 'info'" size="small">
              {{ row.priority === 'HIGH' ? '高' : '普通' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="title" label="任务类型" width="140" />
        <el-table-column prop="patientName" label="患者" width="100" />
        <el-table-column prop="bedNo" label="床位" width="80" />
        <el-table-column prop="content" label="内容" show-overflow-tooltip />
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="goInpatient">去处理</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import api from '../../api'

const router = useRouter()
const tasks = ref([])
const loading = ref(false)
const stats = reactive({ pendingOrders: 0, executedOrders: 0, todayNursing: 0, inpatients: 0 })

const summaryCards = [
  { key: 'pendingOrders', label: '待执行医嘱' },
  { key: 'executedOrders', label: '待确认完成' },
  { key: 'todayNursing', label: '今日护理记录' },
  { key: 'inpatients', label: '在院患者' }
]

const load = async () => {
  loading.value = true
  try {
    const [t, s] = await Promise.all([api.getNurseTasks(), api.getNurseStats()])
    tasks.value = t.data || []
    if (s.data) Object.assign(stats, s.data)
  } finally {
    loading.value = false
  }
}

const goInpatient = () => router.push('/nurse/inpatient')

onMounted(load)
</script>
