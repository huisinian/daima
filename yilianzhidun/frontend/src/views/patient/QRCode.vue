<template>
  <div>
    <h3>生成授权二维码</h3>
    <p style="color:#909399">医生查看您的病历需此二维码进行 SM2 签名授权</p>
    <el-alert
      type="info"
      :closable="false"
      show-icon
      style="width:560px;margin-top:12px"
      title="签名说明"
      description="请使用当前登录的患者账号生成签名；挑战码须与医生对话框中显示的完全一致。医生重新申请查看后，旧签名将失效。"
    />
    <el-card style="width:560px;margin-top:20px;text-align:center">
      <div v-if="!qrData">
        <p>请输入医生提供的挑战码</p>
        <el-input v-model="challenge" placeholder="请输入医生提供的挑战码" style="margin-bottom:12px" />
        <el-button type="primary" @click="generateQR" :loading="loading">生成授权二维码</el-button>
      </div>
      <div v-else>
        <canvas ref="qrCanvas" style="width:280px;height:280px"></canvas>
        <p style="margin-top:12px;color:#67c23a">授权二维码已生成，请出示给医生扫描</p>

        <div class="sig-block" v-if="usedChallenge">
          <div class="sig-label">本次挑战码</div>
          <el-input :model-value="usedChallenge" readonly class="sig-input" />
        </div>

        <div class="sig-block">
          <div class="sig-label">SM2 签名（完整，可一键复制）</div>
          <el-input
            :model-value="signatureFull"
            type="textarea"
            :rows="3"
            readonly
            class="sig-input"
          />
          <el-button size="small" type="primary" plain @click="copySignature" style="margin-top:8px">
            <el-icon><CopyDocument /></el-icon>
            复制签名
          </el-button>
        </div>

        <el-button @click="resetQR" style="margin-top:12px">重新生成</el-button>
      </div>
    </el-card>
    <el-alert type="warning" title="安全提示" description="该二维码包含 SM2 数字签名，仅一次有效。请勿将二维码发送给不信任的第三方。" style="width:560px;margin-top:16px" />
  </div>
</template>

<script setup>
import { ref, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import { CopyDocument } from '@element-plus/icons-vue'
import api from '../../api'
import QRCode from 'qrcode'

const challenge = ref('')
const qrData = ref('')
const signatureFull = ref('')
const usedChallenge = ref('')
const qrCanvas = ref(null)
const loading = ref(false)

const generateQR = async () => {
  if (!challenge.value.trim()) {
    ElMessage.warning('请输入挑战码')
    return
  }
  loading.value = true
  try {
    const res = await api.signChallenge({ challenge: challenge.value.trim() })
    if (res.data) {
      const payload = JSON.stringify({
        signature: res.data.signature,
        publicKey: res.data.publicKey,
        challenge: res.data.challenge
      })
      qrData.value = payload
      signatureFull.value = res.data.signature || ''
      usedChallenge.value = res.data.challenge || challenge.value.trim()
      await nextTick()
      if (qrCanvas.value) {
        await QRCode.toCanvas(qrCanvas.value, payload, {
          width: 280,
          margin: 1,
          errorCorrectionLevel: 'M'
        })
      }
      ElMessage.success('授权二维码已生成')
    }
  } catch {
    ElMessage.error('签名失败，请重试')
  } finally {
    loading.value = false
  }
}

const copySignature = async () => {
  if (!signatureFull.value) return
  try {
    await navigator.clipboard.writeText(signatureFull.value)
    ElMessage.success('签名已复制到剪贴板')
  } catch {
    ElMessage.error('复制失败，请手动选中上方文本框复制')
  }
}

const resetQR = () => {
  qrData.value = ''
  signatureFull.value = ''
  usedChallenge.value = ''
  challenge.value = ''
}
</script>

<style scoped>
.sig-block {
  margin-top: 16px;
  text-align: left;
  padding: 0 8px;
}

.sig-label {
  font-size: 13px;
  font-weight: 500;
  color: rgba(255,255,255,0.78);
  margin-bottom: 8px;
}

.sig-input :deep(.el-textarea__inner) {
  font-family: 'SF Mono', 'Consolas', monospace;
  font-size: 12px;
  line-height: 1.5;
  word-break: break-all;
  color: rgba(255,255,255,0.85);
  background: rgba(255,255,255,0.05);
}
</style>
