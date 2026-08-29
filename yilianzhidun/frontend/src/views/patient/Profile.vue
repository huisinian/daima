<template>
  <div>
    <h3>个人中心</h3>

    <el-row :gutter="16" style="margin-top:12px">
      <el-col :span="10">
        <el-card>
          <template #header><span>账户信息</span></template>
          <el-descriptions :column="1" border>
            <el-descriptions-item label="姓名">{{ userStore.realName }}</el-descriptions-item>
            <el-descriptions-item label="用户名">{{ userStore.username }}</el-descriptions-item>
            <el-descriptions-item label="角色">患者</el-descriptions-item>
          </el-descriptions>
          <div style="margin-top:16px;display:flex;gap:10px">
            <el-button @click="$router.push('/patient/qrcode')">私钥二维码下载</el-button>
            <el-button @click="$router.push('/patient/face-register')">人脸信息管理</el-button>
          </div>
        </el-card>

        <el-card style="margin-top:16px">
          <template #header><span>修改登录密码</span></template>
          <el-form :model="pwd" :rules="rules" ref="pwdRef" label-width="90px">
            <el-form-item label="原密码" prop="oldPassword">
              <el-input v-model="pwd.oldPassword" type="password" show-password />
            </el-form-item>
            <el-form-item label="新密码" prop="newPassword">
              <el-input v-model="pwd.newPassword" type="password" show-password />
            </el-form-item>
            <el-form-item label="确认密码" prop="confirm">
              <el-input v-model="pwd.confirm" type="password" show-password />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="saving" @click="changePwd">保存修改</el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>

      <el-col :span="14">
        <el-card>
          <template #header><span>个人操作审计日志</span></template>
          <el-table :data="logs" v-loading="loading" height="520" empty-text="暂无日志">
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="operationType" label="操作类型" width="150" />
            <el-table-column prop="targetType" label="对象" width="150" />
            <el-table-column prop="chainTxHash" label="链上哈希" show-overflow-tooltip />
            <el-table-column prop="createTime" label="时间" width="170" />
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useUserStore } from '../../store/user'
import api from '../../api'
import { ElMessage } from 'element-plus'

const userStore = useUserStore()
const logs = ref([])
const loading = ref(false)
const saving = ref(false)
const pwdRef = ref(null)
const pwd = reactive({ oldPassword: '', newPassword: '', confirm: '' })

const rules = {
  oldPassword: [{ required: true, message: '请输入原密码' }],
  newPassword: [{ required: true, message: '请输入新密码' }, { min: 6, message: '不少于6位' }],
  confirm: [{ required: true, validator: (r, v, cb) => v === pwd.newPassword ? cb() : cb(new Error('两次密码不一致')) }]
}

onMounted(async () => {
  loading.value = true
  try {
    const res = await api.getMyLogs()
    logs.value = res.data || []
  } finally {
    loading.value = false
  }
})

const changePwd = async () => {
  const valid = await pwdRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    await api.changePassword({ oldPassword: pwd.oldPassword, newPassword: pwd.newPassword })
    ElMessage.success('密码修改成功')
    pwd.oldPassword = ''; pwd.newPassword = ''; pwd.confirm = ''
  } finally {
    saving.value = false
  }
}
</script>
