<template>
  <div>
    <h3>患者身份核对</h3>
    <p style="color:#909399">通过身份证号或患者ID查询住院患者信息，并协助完成人脸活体核验。</p>

    <el-card style="margin-top:16px;max-width:720px">
      <el-form :inline="true" @submit.prevent="search">
        <el-form-item label="身份证号">
          <el-input v-model="idCard" placeholder="18位身份证号" clearable style="width:220px" />
        </el-form-item>
        <el-form-item label="患者ID">
          <el-input v-model="patientIdInput" placeholder="patient表ID" clearable style="width:120px" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="searching" @click="search">查询</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-row :gutter="16" style="margin-top:16px" v-if="patient">
      <el-col :span="12">
        <el-card>
          <template #header><span>患者信息</span></template>
          <el-descriptions :column="1" border>
            <el-descriptions-item label="姓名">{{ patient.patientName }}</el-descriptions-item>
            <el-descriptions-item label="账号">{{ patient.username }}</el-descriptions-item>
            <el-descriptions-item label="性别">{{ patient.gender || '-' }}</el-descriptions-item>
            <el-descriptions-item label="身份证">{{ patient.idCard || '-' }}</el-descriptions-item>
            <el-descriptions-item label="出生日期">{{ patient.birthDate || '-' }}</el-descriptions-item>
            <el-descriptions-item label="人脸注册">
              <el-tag :type="patient.faceRegistered ? 'success' : 'warning'">
                {{ patient.faceRegistered ? '已注册' : '未注册' }}
              </el-tag>
            </el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-col>

      <el-col :span="12">
        <el-card>
          <template #header><span>协助人脸核验</span></template>
          <el-alert type="info" title="请让患者面向摄像头，护士协助完成活体检测" style="margin-bottom:12px" :closable="false" />
          <div style="text-align:center">
            <video ref="video" autoplay playsinline style="width:100%;max-width:320px;height:240px;background:#000;border-radius:8px"></video>
            <div style="margin-top:12px">
              <el-button type="primary" @click="capture" :disabled="!stream">拍照核验</el-button>
              <el-button @click="retry" v-if="capturedImage">重拍</el-button>
            </div>
          </div>
          <canvas ref="canvas" style="display:none"></canvas>
          <div v-if="capturedImage" style="text-align:center;margin-top:12px">
            <img :src="capturedImage" style="width:120px;height:90px;border-radius:4px;border:1px solid #dcdfe6" />
            <div style="margin-top:12px">
              <el-button type="success" :loading="verifying" @click="verify">提交核验</el-button>
            </div>
          </div>
          <el-result v-if="verifyResult" :icon="verifyResult.success ? 'success' : 'error'"
                     :title="verifyResult.message" style="margin-top:12px" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import api from '../../api'
import { ElMessage } from 'element-plus'

const idCard = ref('')
const patientIdInput = ref('')
const searching = ref(false)
const patient = ref(null)
const video = ref(null)
const canvas = ref(null)
let stream = null
const capturedImage = ref('')
const verifying = ref(false)
const verifyResult = ref(null)

onMounted(async () => {
  try {
    stream = await navigator.mediaDevices.getUserMedia({ video: { width: 640, height: 480 } })
    if (video.value) video.value.srcObject = stream
  } catch {
    ElMessage.warning('无法访问摄像头')
  }
})

onUnmounted(() => {
  if (stream) stream.getTracks().forEach(t => t.stop())
})

const search = async () => {
  if (!idCard.value.trim() && !patientIdInput.value.trim()) {
    ElMessage.warning('请输入身份证号或患者ID')
    return
  }
  searching.value = true
  verifyResult.value = null
  try {
    const params = {}
    if (idCard.value.trim()) params.idCard = idCard.value.trim()
    if (patientIdInput.value.trim()) params.patientId = patientIdInput.value.trim()
    const res = await api.lookupPatient(params)
    patient.value = res.data
    ElMessage.success('查询成功')
  } finally {
    searching.value = false
  }
}

const capture = () => {
  if (!video.value || !canvas.value) return
  const ctx = canvas.value.getContext('2d')
  canvas.value.width = video.value.videoWidth
  canvas.value.height = video.value.videoHeight
  ctx.drawImage(video.value, 0, 0)
  capturedImage.value = canvas.value.toDataURL('image/jpeg', 0.8)
}

const retry = () => { capturedImage.value = '' }

const verify = async () => {
  if (!patient.value) return
  verifying.value = true
  try {
    const res = await api.nurseVerifyFace({
      patientUserId: patient.value.userId,
      faceImageBase64: capturedImage.value
    })
    verifyResult.value = { success: true, message: res.data.message || '核验通过' }
    ElMessage.success('人脸核验通过')
  } catch (e) {
    verifyResult.value = { success: false, message: e.response?.data?.message || '核验失败' }
  } finally {
    verifying.value = false
  }
}
</script>
