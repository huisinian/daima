<template>
  <div>
    <h3>人脸注册</h3>
    <p style="color:#909399">注册您的人脸信息以启用双因子认证中的活体检测</p>
    <el-card style="max-width:600px;margin-top:16px">
      <div v-if="!registered">
        <el-alert type="info" title="请使用摄像头拍摄正面照进行人脸注册" style="margin-bottom:16px" />
        <div style="text-align:center">
          <video ref="video" autoplay playsinline style="width:320px;height:240px;background:#000;border-radius:8px"></video>
          <div style="margin-top:12px">
            <el-button type="primary" @click="capture" :disabled="!stream">
              <el-icon><Camera /></el-icon> 拍照注册
            </el-button>
            <el-button @click="retry" v-if="capturedImage">重新拍摄</el-button>
          </div>
        </div>
        <canvas ref="canvas" style="display:none"></canvas>
        <div v-if="capturedImage" style="text-align:center;margin-top:16px">
          <img :src="capturedImage" style="width:160px;height:120px;border-radius:4px;border:1px solid #dcdfe6" />
          <div style="margin-top:12px">
            <el-button type="success" @click="registerFace" :loading="registering">确认注册</el-button>
          </div>
        </div>
      </div>
      <div v-else style="text-align:center;padding:20px">
        <el-icon size="48" color="#67c23a"><CircleCheckFilled /></el-icon>
        <p style="font-size:18px;color:#67c23a;margin-top:12px">人脸注册成功!</p>
        <el-button @click="retryAll" style="margin-top:12px">重新注册</el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import api from '../../api'
import { ElMessage } from 'element-plus'

const video = ref(null)
const canvas = ref(null)
let stream = null
const capturedImage = ref('')
const registering = ref(false)
const registered = ref(false)

onMounted(async () => {
  try {
    stream = await navigator.mediaDevices.getUserMedia({ video: { width: 640, height: 480 } })
    if (video.value) video.value.srcObject = stream
  } catch {
    ElMessage.warning('无法访问摄像头，请确认已授权')
  }
})

onUnmounted(() => {
  if (stream) stream.getTracks().forEach(t => t.stop())
})

const capture = () => {
  if (!video.value || !canvas.value) return
  const ctx = canvas.value.getContext('2d')
  canvas.value.width = video.value.videoWidth
  canvas.value.height = video.value.videoHeight
  ctx.drawImage(video.value, 0, 0)
  capturedImage.value = canvas.value.toDataURL('image/jpeg', 0.8)
}

const registerFace = async () => {
  registering.value = true
  try {
    await api.registerFace({ faceImage: capturedImage.value })
    registered.value = true
    ElMessage.success('人脸注册成功')
  } catch { /* handled by interceptor */ } finally {
    registering.value = false
  }
}

const retry = () => { capturedImage.value = '' }
const retryAll = () => { registered.value = false; capturedImage.value = '' }
</script>
