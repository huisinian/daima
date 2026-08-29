<template>
  <div>
    <h3>全域用户管理</h3>
    <p style="color:#909399">统一管理各医院医生、护士、患者账号，查看科室医生公钥环指纹。</p>

    <div style="margin:12px 0;display:flex;gap:12px;align-items:center">
      <el-input v-model="keyword" placeholder="搜索姓名/用户名" style="width:220px" clearable />
      <el-select v-model="roleFilter" placeholder="全部角色" clearable style="width:140px">
        <el-option label="患者" value="PATIENT" />
        <el-option label="医生" value="DOCTOR" />
        <el-option label="护士" value="NURSE" />
        <el-option label="监管员" value="SUPERVISOR" />
      </el-select>
    </div>

    <el-table :data="filtered" v-loading="loading" empty-text="暂无用户">
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column prop="realName" label="姓名" width="120" />
      <el-table-column prop="username" label="用户名" width="140" />
      <el-table-column label="角色" width="100">
        <template #default="{ row }">
          <el-tag :type="roleColor(row.role)" size="small">{{ roleText(row.role) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="phone" label="手机号" width="140" />
      <el-table-column label="公钥指纹" show-overflow-tooltip>
        <template #default="{ row }">
          <span v-if="row.publicKeyFingerprint" style="font-family:monospace;font-size:12px">{{ row.publicKeyFingerprint }}</span>
          <span v-else style="color:#c0c4cc">无</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.enabled === 1 ? 'success' : 'danger'" size="small">{{ row.enabled === 1 ? '启用' : '禁用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="110">
        <template #default="{ row }">
          <el-button size="small" :type="row.enabled === 1 ? 'danger' : 'success'" link @click="toggle(row)">
            {{ row.enabled === 1 ? '禁用' : '启用' }}
          </el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import api from '../../api'
import { ElMessage } from 'element-plus'

const users = ref([])
const loading = ref(false)
const keyword = ref('')
const roleFilter = ref('')

const roleText = (r) => ({ PATIENT: '患者', DOCTOR: '医生', NURSE: '护士', SUPERVISOR: '监管员' }[r] || r)
const roleColor = (r) => ({ PATIENT: '', DOCTOR: 'success', NURSE: 'warning', SUPERVISOR: 'danger' }[r] || 'info')

const filtered = computed(() => users.value.filter(u => {
  const kw = keyword.value.trim()
  const matchKw = !kw || (u.realName && u.realName.includes(kw)) || (u.username && u.username.includes(kw))
  const matchRole = !roleFilter.value || u.role === roleFilter.value
  return matchKw && matchRole
}))

const load = async () => {
  loading.value = true
  try {
    const res = await api.getAllUsers()
    users.value = res.data || []
  } finally {
    loading.value = false
  }
}

const toggle = async (row) => {
  await api.toggleUser(row.id)
  ElMessage.success('操作成功')
  await load()
}

onMounted(load)
</script>
