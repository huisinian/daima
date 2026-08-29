<template>
  <div>
    <h2>医院组织审批</h2>
    <el-alert title="审批操作仅作用于当前登录账号的数据范围，所有变更均由服务端再次校验。" type="info" :closable="false" />

    <el-card v-if="role === 'SUPERVISOR'" class="section">
      <template #header>已审批医院与人员角色分配</template>
      <el-table :data="hospitals">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="name" label="医院" />
        <el-table-column prop="level" label="等级" width="120" />
        <el-table-column prop="status" label="状态" width="120" />
        <el-table-column label="审批" width="180">
          <template #default="{ row }">
            <el-button v-if="row.status === 'PENDING'" type="success" size="small" @click="approveHospital(row, true)">通过</el-button>
            <el-button v-if="row.status === 'PENDING'" type="danger" size="small" @click="approveHospital(row, false)">拒绝</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-form :inline="true" :model="assignment" class="inline-form">
        <el-form-item label="用户ID"><el-input-number v-model="assignment.userId" :min="1" /></el-form-item>
        <el-form-item label="医院"><el-select v-model="assignment.hospitalId" style="width:220px"><el-option v-for="h in hospitals" :key="h.id" :label="h.name" :value="h.id" /></el-select></el-form-item>
        <el-form-item label="角色"><el-select v-model="assignment.role" style="width:180px"><el-option v-for="r in roles" :key="r" :label="r" :value="r" /></el-select></el-form-item>
        <el-button type="primary" @click="assign">提交待审批</el-button>
      </el-form>
    </el-card>

    <template v-if="role === 'HOSPITAL_ADMIN'">
      <el-card class="section">
        <template #header>创建科室</template>
        <el-form :inline="true" :model="department">
          <el-form-item label="编码"><el-input v-model="department.code" /></el-form-item>
          <el-form-item label="名称"><el-input v-model="department.name" /></el-form-item>
          <el-button type="primary" @click="createDept">提交</el-button>
        </el-form>
        <el-table :data="departments">
          <el-table-column prop="code" label="编码" />
          <el-table-column prop="name" label="科室" />
          <el-table-column prop="status" label="状态" />
          <el-table-column label="操作" width="180"><template #default="{ row }"><el-button v-if="row.status==='PENDING'" type="success" size="small" @click="approveDept(row,true)">通过</el-button><el-button v-if="row.status==='PENDING'" type="danger" size="small" @click="approveDept(row,false)">拒绝</el-button></template></el-table-column>
        </el-table>
      </el-card>
      <el-card class="section">
        <template #header>待审批人员</template>
        <el-table :data="staff" v-loading="loading">
          <el-table-column prop="id" label="用户ID" width="100" />
          <el-table-column prop="realName" label="姓名" />
          <el-table-column prop="role" label="角色" />
          <el-table-column label="操作" width="180">
            <template #default="{ row }">
              <el-button type="success" size="small" @click="approve(row, true)">通过</el-button>
              <el-button type="danger" size="small" @click="approve(row, false)">拒绝</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-card>
    </template>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../../api'

const role = JSON.parse(localStorage.getItem('user') || '{}').role
const hospitals = ref([])
const departments = ref([])
const staff = ref([])
const loading = ref(false)
const roles = ['HOSPITAL_ADMIN', 'DEPARTMENT_ADMIN', 'DOCTOR', 'NURSE']
const assignment = reactive({ userId: 1, hospitalId: null, role: 'DOCTOR' })
const department = reactive({ code: '', name: '' })

async function load() {
  hospitals.value = (await (role === 'SUPERVISOR' ? api.getAllHospitals() : api.getApprovedHospitals())).data || []
  if (role === 'HOSPITAL_ADMIN') {
    loading.value = true
    try {
      staff.value = (await api.getPendingStaff()).data || []
      departments.value = (await api.getAllDepartments()).data || []
    } finally { loading.value = false }
  }
}
async function assign() {
  await api.assignStaff(assignment.userId, { hospitalId: assignment.hospitalId, role: assignment.role })
  ElMessage.success('已提交至医院审批')
}
async function approveHospital(row, approved) {
  await api.approveHospital(row.id, approved); ElMessage.success('医院审批完成'); await load()
}
async function createDept() {
  await api.createDepartment(department)
  ElMessage.success('科室已提交审批')
  department.code = ''; department.name = ''; await load()
}
async function approveDept(row, approved) { await api.approveDepartment(row.id, approved); ElMessage.success('科室审批完成'); await load() }
async function approve(row, approved) {
  await api.approveStaff(row.id, { approved, departmentId: null })
  ElMessage.success('审批完成'); await load()
}
onMounted(load)
</script>

<style scoped>.section{margin-top:18px}.inline-form{margin-top:20px}</style>
