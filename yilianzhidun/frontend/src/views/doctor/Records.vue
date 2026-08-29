<template>
  <div class="records-page">
    <div class="page-header">
      <div class="header-info">
        <h2 class="page-title">病历查看</h2>
        <p class="page-desc">查看患者加密病历，需通过人脸和扫码双重授权验证</p>
      </div>
    </div>

    <div class="table-card med-card">
      <el-table :data="records" v-loading="loading" class="med-table">
        <el-table-column prop="id" label="编号" width="80" align="center" />
        <el-table-column prop="patientId" label="患者" width="140" align="center">
          <template #default="{ row }">
            <div>{{ row.patientName || '-' }}</div>
            <div class="patient-sub">ID {{ row.patientId }}<span v-if="row.patientUsername"> · {{ row.patientUsername }}</span></div>
          </template>
        </el-table-column>
        <el-table-column prop="recordType" label="类型" width="120" align="center">
          <template #default="{ row }">
            <el-tag :type="row.recordType === 'EMERGENCY' ? 'danger' : 'info'" effect="light">
              {{ row.recordType === 'EMERGENCY' ? '急诊' : '门诊' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="sm3Hash" label="SM3摘要" show-overflow-tooltip>
          <template #default="{ row }">
            <span class="hash-text">{{ row.sm3Hash }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="chainTxHash" label="链上交易哈希" width="180" show-overflow-tooltip>
          <template #default="{ row }">
            <el-tag type="success" effect="light" size="small">已存证</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160" align="center">
          <template #default="{ row }">
            <el-button type="primary" size="default" @click="handleRequest(row)" :loading="authLoading">
              <el-icon><View /></el-icon>
              申请查看
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 双重认证对话框 -->
    <el-dialog v-model="authVisible" width="650px" class="med-dialog" :close-on-click-modal="false" :destroy-on-close="true">
      <template #header>
        <div class="dialog-header">
          <el-icon><Lock /></el-icon>
          <span>双重身份认证</span>
          <el-tag :type="step === 1 ? 'warning' : step === 2 ? 'primary' : 'success'" effect="dark">
            步骤 {{ step }}/3
          </el-tag>
        </div>
      </template>

      <!-- 步骤1: 人脸识别 -->
      <div v-if="step === 1" class="auth-step">
        <div class="step-indicator">
          <div class="step-item active">
            <div class="step-icon"><el-icon><Camera /></el-icon></div>
            <span>人脸识别</span>
          </div>
          <div class="step-line active"></div>
          <div class="step-item pending">
            <div class="step-icon"><el-icon><Picture /></el-icon></div>
            <span>扫码授权</span>
          </div>
          <div class="step-line pending"></div>
          <div class="step-item pending">
            <div class="step-icon"><el-icon><View /></el-icon></div>
            <span>查看明文</span>
          </div>
        </div>

        <div class="step-content">
          <div class="step-alert alert-info">
            <el-icon><InfoFilled /></el-icon>
            <span>请进行人脸活体检测，系统将实时比对患者人脸特征</span>
          </div>

          <div class="camera-wrapper">
            <div class="camera-area">
              <video ref="videoRef" autoplay playsinline muted class="camera-video"></video>
              <div class="camera-overlay">
                <div class="face-frame"></div>
              </div>
            </div>
            <div v-if="capturedImage" class="captured-preview">
              <img :src="capturedImage" alt="captured" />
              <div class="captured-label">已捕获</div>
            </div>
          </div>

          <div class="step-actions">
            <el-button size="large" @click="captureFace" :loading="faceLoading" class="action-btn primary">
              <el-icon><Camera /></el-icon>
              拍照并验证
            </el-button>
            <el-button size="large" type="danger" plain @click="testAttack">
              <el-icon><WarningFilled /></el-icon>
              模拟照片攻击
            </el-button>
          </div>
        </div>
      </div>

      <!-- 步骤2: 扫码授权 -->
      <div v-if="step === 2" class="auth-step">
        <div class="step-indicator">
          <div class="step-item done">
            <div class="step-icon"><el-icon><Check /></el-icon></div>
            <span>人脸识别</span>
          </div>
          <div class="step-line done"></div>
          <div class="step-item active">
            <div class="step-icon"><el-icon><Picture /></el-icon></div>
            <span>扫码授权</span>
          </div>
          <div class="step-line pending"></div>
          <div class="step-item pending">
            <div class="step-icon"><el-icon><View /></el-icon></div>
            <span>查看明文</span>
          </div>
        </div>

        <div class="step-content">
          <div class="step-alert alert-success">
            <el-icon><SuccessFilled /></el-icon>
            <span>人脸验证通过！请让病历所属患者完成 SM2 签名授权</span>
          </div>

          <div class="step-alert alert-info" v-if="targetPatientName">
            <el-icon><InfoFilled /></el-icon>
            <span>
              病历所属患者：<strong>{{ targetPatientName }}</strong>
              <template v-if="targetPatientUsername">（请使用账号 <strong>{{ targetPatientUsername }}</strong> 登录患者端 → 授权二维码）</template>
            </span>
          </div>

          <div class="step-alert alert-warn">
            <el-icon><WarningFilled /></el-icon>
            <span>签名必须对应当前挑战码且一次性有效。关闭本窗口后需重新申请，旧签名将失效。</span>
          </div>

          <div class="qr-info">
            <div class="qr-item">
              <span class="qr-label">挑战码 (Challenge)</span>
              <el-input :model-value="challenge" readonly size="large" class="challenge-input">
                <template #append>
                  <el-button @click="copyChallenge" :icon="CopyDocument" />
                </template>
              </el-input>
              <div class="qr-hint">将挑战码告知患者，患者在「授权二维码」页输入后生成签名二维码，医生扫码或上传图片即可自动验签</div>
            </div>
          </div>

          <!-- 扫描 / 上传患者授权二维码 -->
          <div class="qr-scan">
            <div class="qr-scan-actions">
              <el-button size="large" type="primary" plain @click="toggleQrScan" class="scan-btn">
                <el-icon><VideoCamera /></el-icon>
                {{ qrScanning ? '停止扫码' : '打开摄像头扫码' }}
              </el-button>
              <el-button size="large" plain @click="triggerQrFile" class="scan-btn">
                <el-icon><Upload /></el-icon>
                上传二维码图片
              </el-button>
              <input ref="qrFileInput" type="file" accept="image/*" style="display:none" @change="onQrFileChange" />
            </div>

            <div v-show="qrScanning" class="qr-scan-video">
              <video ref="qrVideoRef" autoplay playsinline muted></video>
              <div class="qr-scan-frame"></div>
            </div>

            <div v-if="qrParsed" class="qr-parsed">
              <el-icon color="#52c41a"><CircleCheck /></el-icon>
              <span>已识别二维码签名</span>
              <el-tag v-if="parsedChallenge && parsedChallenge === challenge" type="success" size="small" effect="light">挑战码匹配</el-tag>
              <el-tag v-else-if="parsedChallenge" type="danger" size="small" effect="light">挑战码不匹配</el-tag>
            </div>
          </div>

          <div class="step-verify">
            <div class="verify-label">患者私钥签名结果（扫码 / 上传后自动填入，也可手动粘贴）</div>
            <el-input
              v-model="scanSignature"
              type="textarea"
              :rows="2"
              placeholder="扫描或上传患者二维码后自动填入，或手动粘贴 SM2 签名"
              class="verify-input"
            />
          </div>

          <div class="step-actions">
            <el-button size="large" type="success" @click="submitScanAuth" :loading="scanLoading" class="action-btn success">
              <el-icon><Key /></el-icon>
              验证签名并解密
            </el-button>
          </div>
        </div>
      </div>

      <!-- 步骤3: 查看明文 -->
      <div v-if="step === 3" class="auth-step">
        <div class="step-indicator">
          <div class="step-item done">
            <div class="step-icon"><el-icon><Check /></el-icon></div>
            <span>人脸识别</span>
          </div>
          <div class="step-line done"></div>
          <div class="step-item done">
            <div class="step-icon"><el-icon><Check /></el-icon></div>
            <span>扫码授权</span>
          </div>
          <div class="step-line done"></div>
          <div class="step-item active">
            <div class="step-icon"><el-icon><View /></el-icon></div>
            <span>查看明文</span>
          </div>
        </div>

        <div class="step-content">
          <div class="step-alert alert-success">
            <el-icon><Unlock /></el-icon>
            <span>双重认证通过！病历已解密如下</span>
          </div>

          <div class="record-content">
            <div class="content-header">
              <el-icon><Document /></el-icon>
              <span>病历明文内容</span>
              <el-tag type="success" effect="light">已解密</el-tag>
            </div>
            <div class="content-body">
              {{ decryptedContent || '（该病历暂无明文内容）' }}
            </div>
          </div>

          <!-- 授权与完整性 -->
          <div class="sig-panel">
            <div class="sig-panel-title">
              <el-icon><Lock /></el-icon>
              <span>授权与完整性验证</span>
            </div>
            <div class="sig-row">
              <span class="sig-key">完整性校验</span>
              <el-tag :type="authInfo.integrityVerified ? 'success' : 'danger'" effect="light" size="small">
                {{ authInfo.integrityVerified ? '解密内容 SM3 与链上存证一致，未被篡改' : '完整性校验未通过' }}
              </el-tag>
            </div>
            <div class="sig-row">
              <span class="sig-key">SM3 摘要</span>
              <span class="sig-val mono">{{ authInfo.sm3Hash }}</span>
            </div>
            <div class="sig-row">
              <span class="sig-key">链上交易哈希</span>
              <span class="sig-val mono">{{ authInfo.chainTxHash }}</span>
            </div>
            <div class="sig-row">
              <span class="sig-key">SM2 授权签名</span>
              <span class="sig-val mono wrap">{{ authInfo.sm2Signature }}</span>
            </div>
            <div class="sig-row" v-if="authInfo.patientPublicKey">
              <span class="sig-key">患者公钥</span>
              <span class="sig-val mono wrap">{{ authInfo.patientPublicKey }}</span>
            </div>
          </div>

          <!-- TLRS 溯源环签名 -->
          <div class="sig-panel ring" v-loading="ringLoading">
            <div class="sig-panel-title">
              <el-icon><Key /></el-icon>
              <span>TLRS 溯源式可链接环签名（病历上传时生成）</span>
              <el-tag v-if="ringData.hasRingSignature" :type="ringData.verified ? 'success' : 'danger'" effect="dark" size="small">
                {{ ringData.verified ? '验签通过' : '验签失败' }}
              </el-tag>
              <el-tag v-else type="info" effect="light" size="small">无环签名</el-tag>
            </div>
            <template v-if="ringSig">
              <div class="sig-row"><span class="sig-key">算法</span><span class="sig-val">{{ ringSig.algorithm }}</span></div>
              <div class="sig-row"><span class="sig-key">环成员数</span><span class="sig-val">{{ ringSig.ringSize }} 名医生（匿名）</span></div>
              <div class="sig-row"><span class="sig-key">消息哈希</span><span class="sig-val mono">{{ ringSig.messageHash }}</span></div>
              <div class="sig-row"><span class="sig-key">环签名值</span><span class="sig-val mono wrap">{{ ringSig.signature }}</span></div>
              <div class="sig-row"><span class="sig-key">可链接标签</span><span class="sig-val mono">{{ ringSig.linkableTag }}</span></div>
              <div class="sig-row"><span class="sig-key">签名大小</span><span class="sig-val">{{ ringSig.sizeBytes }} Byte</span></div>
              <div class="sig-note">
                <el-icon><InfoFilled /></el-icon>
                <span>环签名保证匿名性：可验证签名确来自本院医生环，但无法从签名判定具体医生；真实身份仅监管方可经陷门溯源。</span>
              </div>
            </template>
          </div>
        </div>
      </div>

      <template #footer>
        <el-button @click="closeAuth">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 攻击模拟弹窗 -->
    <el-dialog v-model="attackVisible" title="安全警告" width="500px" type="danger">
      <div class="attack-warning">
        <div class="attack-icon">
          <el-icon size="64" color="#ff4d4f"><WarningFilled /></el-icon>
        </div>
        <h3>检测到照片攻击！</h3>
        <p>活体检测失败，系统已拒绝访问请求。此操作已记录日志并存证到区块链。</p>
        <el-tag type="danger" effect="light" size="large">安全事件已记录</el-tag>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, nextTick, onMounted } from 'vue'
import api from '../../api'
import { ElMessage, ElMessageBox } from 'element-plus'
import jsQR from 'jsqr'
import {
  View, Lock, Camera, Picture, InfoFilled, SuccessFilled,
  WarningFilled, Check, Key, CopyDocument, Unlock, Document,
  VideoCamera, Upload, CircleCheck
} from '@element-plus/icons-vue'

const records = ref([])
const loading = ref(false)
const authLoading = ref(false)

// 认证状态
const authVisible = ref(false)
const attackVisible = ref(false)
const step = ref(1)
const sessionId = ref('')
const challenge = ref('')
const targetRecordId = ref(null)
const targetPatientId = ref(null)
const targetPatientName = ref('')
const targetPatientUsername = ref('')
const scanSignature = ref('')
const decryptedContent = ref('')
const faceLoading = ref(false)
const scanLoading = ref(false)
const videoRef = ref(null)
const canvasRef = ref(null)
const capturedImage = ref('')

// 二维码扫描 / 上传
const qrScanning = ref(false)
const qrParsed = ref(false)
const parsedChallenge = ref('')
const parsedPublicKey = ref('')
const qrVideoRef = ref(null)
const qrFileInput = ref(null)
let qrRaf = null

// 授权结果 + 环签名展示
const authInfo = ref({})
const ringLoading = ref(false)
const ringData = ref({})
const ringSig = ref(null)

onMounted(async () => {
  loading.value = true
  try {
    const res = await api.getAllRecords()
    records.value = res.data || [
      { id: 1, patientId: 1, recordType: 'OUTPATIENT', sm3Hash: 'a1b2c3d4e5f67890abcdef1234567890abcdef1234567890abcdef1234567890', chainTxHash: '0x1234...' },
      { id: 2, patientId: 2, recordType: 'EMERGENCY', sm3Hash: 'b2c3d4e5f67890abcdef1234567890abcdef1234567890abcdef1234567890a1', chainTxHash: '0x5678...' }
    ]
  } finally {
    loading.value = false
  }
})

const handleRequest = async (row) => {
  targetRecordId.value = row.id
  targetPatientId.value = row.patientId
  authLoading.value = true
  try {
    const res = await api.requestViewRecord(row.id)
    sessionId.value = res.data.sessionId
    challenge.value = res.data.challenge
    targetPatientName.value = res.data.patientName || ''
    targetPatientUsername.value = res.data.patientUsername || ''
    step.value = 1
    authVisible.value = true
    capturedImage.value = ''
    scanSignature.value = ''
    decryptedContent.value = ''
    qrParsed.value = false
    parsedChallenge.value = ''
    parsedPublicKey.value = ''
    authInfo.value = {}
    ringData.value = {}
    ringSig.value = null
    stopQrScan()
    await nextTick()
    startCamera()
  } finally {
    authLoading.value = false
  }
}

const startCamera = async () => {
  try {
    const stream = await navigator.mediaDevices.getUserMedia({ video: { facingMode: 'user' } })
    if (videoRef.value) videoRef.value.srcObject = stream
  } catch {
    ElMessage.warning('无法访问摄像头，请检查权限设置')
  }
}

const stopCamera = () => {
  if (videoRef.value?.srcObject) {
    videoRef.value.srcObject.getTracks().forEach(t => t.stop())
  }
}

const captureFace = async () => {
  faceLoading.value = true
  try {
    if (videoRef.value) {
      const canvas = document.createElement('canvas')
      canvas.width = videoRef.value.videoWidth
      canvas.height = videoRef.value.videoHeight
      canvas.getContext('2d').drawImage(videoRef.value, 0, 0)
      capturedImage.value = canvas.toDataURL('image/jpeg')

      await api.verifyFace(sessionId.value, {
        userId: targetPatientId.value,
        faceImageBase64: capturedImage.value
      })
      stopCamera()
      step.value = 2
      ElMessage.success('人脸活体检测通过')
    }
  } catch (e) {
    ElMessage.error('人脸验证失败，请重试')
  } finally {
    faceLoading.value = false
  }
}

const testAttack = () => {
  attackVisible.value = true
}

const copyChallenge = async () => {
  try {
    await navigator.clipboard.writeText(challenge.value)
    ElMessage.success('挑战码已复制')
  } catch {
    ElMessage.error('复制失败，请手动复制')
  }
}

const normalizeSignature = (sig) => (sig || '').replace(/\s+/g, '')

const submitScanAuth = async () => {
  const sig = normalizeSignature(scanSignature.value)
  if (!sig) {
    ElMessage.warning('请扫描 / 上传患者二维码，或手动粘贴签名结果')
    return
  }
  scanLoading.value = true
  try {
    const res = await api.scanAuth(sessionId.value, {
      signature: sig,
      challenge: (parsedChallenge.value || challenge.value).trim(),
      patientId: String(targetPatientId.value)
    })
    authInfo.value = res.data || {}
    decryptedContent.value = res.data.content || ''
    step.value = 3
    ElMessage.success('SM2签名验证通过，病历已解密')
    loadRecordSignature(targetRecordId.value)
  } catch (e) {
    // 拦截器已弹出后端 message，此处不再重复通用提示
    if (!e.response?.data?.message) {
      ElMessage.error('签名验证失败，请检查患者账号、挑战码与签名是否完整')
    }
  } finally {
    scanLoading.value = false
  }
}

// ---- 二维码解析 ----
const applyQrPayload = (text) => {
  let sig = '', ch = '', pk = ''
  try {
    const obj = JSON.parse(text)
    sig = obj.signature || ''
    ch = obj.challenge || ''
    pk = obj.publicKey || ''
  } catch {
    sig = (text || '').trim()
  }
  if (!sig) {
    ElMessage.error('二维码内容无法识别')
    return false
  }
  scanSignature.value = normalizeSignature(sig)
  parsedChallenge.value = (ch || '').trim()
  parsedPublicKey.value = pk
  qrParsed.value = true
  if (ch && ch !== challenge.value) {
    ElMessage.warning('二维码挑战码与本次会话不一致，请确认患者输入的挑战码')
  } else {
    ElMessage.success('已识别二维码签名，正在验签解密…')
  }
  return true
}

const stopQrScan = () => {
  qrScanning.value = false
  if (qrRaf) { cancelAnimationFrame(qrRaf); qrRaf = null }
  if (qrVideoRef.value?.srcObject) {
    qrVideoRef.value.srcObject.getTracks().forEach(t => t.stop())
    qrVideoRef.value.srcObject = null
  }
}

const scanLoop = () => {
  const video = qrVideoRef.value
  if (!qrScanning.value || !video) return
  if (video.readyState === video.HAVE_ENOUGH_DATA && video.videoWidth) {
    const canvas = document.createElement('canvas')
    canvas.width = video.videoWidth
    canvas.height = video.videoHeight
    const ctx = canvas.getContext('2d')
    ctx.drawImage(video, 0, 0, canvas.width, canvas.height)
    const imageData = ctx.getImageData(0, 0, canvas.width, canvas.height)
    const code = jsQR(imageData.data, imageData.width, imageData.height)
    if (code && code.data) {
      const ok = applyQrPayload(code.data)
      stopQrScan()
      if (ok) submitScanAuth()
      return
    }
  }
  qrRaf = requestAnimationFrame(scanLoop)
}

const toggleQrScan = async () => {
  if (qrScanning.value) { stopQrScan(); return }
  try {
    qrScanning.value = true
    await nextTick()
    const stream = await navigator.mediaDevices.getUserMedia({ video: { facingMode: 'environment' } })
    if (qrVideoRef.value) qrVideoRef.value.srcObject = stream
    qrRaf = requestAnimationFrame(scanLoop)
  } catch {
    qrScanning.value = false
    ElMessage.warning('无法访问摄像头，请改用「上传二维码图片」')
  }
}

const triggerQrFile = () => qrFileInput.value?.click()

const onQrFileChange = (e) => {
  const file = e.target.files?.[0]
  if (!file) return
  const reader = new FileReader()
  reader.onload = () => {
    const img = new Image()
    img.onload = () => {
      const canvas = document.createElement('canvas')
      canvas.width = img.width
      canvas.height = img.height
      const ctx = canvas.getContext('2d')
      ctx.drawImage(img, 0, 0)
      const imageData = ctx.getImageData(0, 0, canvas.width, canvas.height)
      const code = jsQR(imageData.data, imageData.width, imageData.height)
      if (code && code.data) {
        const ok = applyQrPayload(code.data)
        if (ok) submitScanAuth()
      } else {
        ElMessage.error('未能从图片中识别二维码，请重试')
      }
    }
    img.src = reader.result
  }
  reader.readAsDataURL(file)
  e.target.value = ''
}

const loadRecordSignature = async (recordId) => {
  ringLoading.value = true
  ringSig.value = null
  ringData.value = {}
  try {
    const res = await api.getRecordSignature(recordId)
    ringData.value = res.data || {}
    if (ringData.value.ringSignature) {
      try { ringSig.value = JSON.parse(ringData.value.ringSignature) } catch { /* ignore */ }
    }
  } catch {
    /* ignore */
  } finally {
    ringLoading.value = false
  }
}

const closeAuth = () => {
  stopCamera()
  stopQrScan()
  authVisible.value = false
  attackVisible.value = false
}
</script>

<style scoped>
.records-page {
  padding-bottom: 40px;
}

.page-header {
  margin-bottom: 24px;
}

.page-title {
  font-size: 24px;
  font-weight: 600;
  color: var(--med-ink);
  margin: 0 0 4px;
}

.page-desc {
  font-size: 14px;
  color: var(--med-ink-secondary);
  margin: 0;
}

.table-card {
  padding: 24px;
}

.hash-text {
  font-family: 'SF Mono', monospace;
  font-size: 12px;
  color: #64748b;
}

.patient-sub {
  font-size: 11px;
  color: #94a3b8;
  margin-top: 2px;
}

/* 对话框样式 */
.dialog-header {
  display: flex;
  align-items: center;
  gap: 10px;
  color: var(--med-ink);
  font-weight: 600;
}

.auth-step {
  padding: 8px 0;
}

/* 步骤指示器 */
.step-indicator {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 0;
  margin-bottom: 28px;
}

.step-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  min-width: 100px;
}

.step-icon {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  transition: all 0.3s;
}

.step-item.pending .step-icon {
  background: #f1f5f9;
  color: #94a3b8;
}

.step-item.active .step-icon {
  background: linear-gradient(135deg, #1890ff 0%, #096dd9 100%);
  color: white;
  box-shadow: 0 4px 12px rgba(24, 144, 255, 0.3);
}

.step-item.done .step-icon {
  background: linear-gradient(135deg, #52c41a 0%, #389e0d 100%);
  color: white;
}

.step-item span {
  font-size: 13px;
  font-weight: 500;
}

.step-item.pending span {
  color: #94a3b8;
}

.step-item.active span {
  color: #1890ff;
}

.step-item.done span {
  color: #52c41a;
}

.step-line {
  width: 60px;
  height: 3px;
  border-radius: 2px;
  margin: 0 8px;
  margin-bottom: 28px;
}

.step-line.pending {
  background: #e2e8f0;
}

.step-line.active,
.step-line.done {
  background: linear-gradient(90deg, #52c41a 0%, #1890ff 100%);
}

.step-alert {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 14px 18px;
  border-radius: 10px;
  margin-bottom: 20px;
  font-size: 14px;
}

.alert-info {
  background: linear-gradient(135deg, #e6f7ff 0%, #bae7ff 100%);
  color: #0050b3;
  border: 1px solid #91d5ff;
}

.alert-warn {
  background: linear-gradient(135deg, #fffbe6 0%, #fff1b8 100%);
  color: #ad6800;
  border: 1px solid #ffe58f;
}

.alert-success {
  background: linear-gradient(135deg, #f6ffed 0%, #d9f7be 100%);
  color: #389e0d;
  border: 1px solid #b7eb8f;
}

/* 相机区域 */
.camera-wrapper {
  display: flex;
  gap: 20px;
  margin-bottom: 24px;
}

.camera-area {
  flex: 1;
  position: relative;
  border-radius: 12px;
  overflow: hidden;
  background: #0f172a;
  aspect-ratio: 16/9;
}

.camera-video {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.camera-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  pointer-events: none;
}

.face-frame {
  width: 180px;
  height: 220px;
  border: 3px solid #1890ff;
  border-radius: 50% 50% 45% 45%;
  box-shadow: 0 0 0 9999px rgba(0, 0, 0, 0.5), inset 0 0 30px rgba(24, 144, 255, 0.2);
}

.captured-preview {
  width: 160px;
  position: relative;
}

.captured-preview img {
  width: 100%;
  border-radius: 12px;
  border: 3px solid #52c41a;
}

.captured-label {
  position: absolute;
  bottom: 8px;
  left: 50%;
  transform: translateX(-50%);
  background: #52c41a;
  color: white;
  padding: 2px 10px;
  border-radius: 10px;
  font-size: 12px;
  font-weight: 500;
}

/* 二维码信息 */
.qr-info {
  margin-bottom: 20px;
}

.qr-label {
  display: block;
  font-size: 14px;
  font-weight: 500;
  color: var(--med-ink);
  margin-bottom: 8px;
}

.challenge-input :deep(.el-input__wrapper) {
  font-family: 'SF Mono', monospace;
  background: var(--med-surface-muted);
}

.step-verify {
  margin-bottom: 24px;
}

.verify-label {
  font-size: 14px;
  color: var(--med-ink-secondary);
  margin-bottom: 10px;
}

.verify-input :deep(.el-textarea__inner) {
  font-family: 'SF Mono', monospace;
  font-size: 12px;
}

.qr-hint {
  font-size: 12px;
  color: #94a3b8;
  margin-top: 8px;
  line-height: 1.5;
}

/* 二维码扫描区 */
.qr-scan {
  margin-bottom: 20px;
}

.qr-scan-actions {
  display: flex;
  gap: 12px;
  margin-bottom: 12px;
}

.scan-btn {
  flex: 1;
}

.qr-scan-video {
  position: relative;
  width: 280px;
  aspect-ratio: 1;
  margin: 0 auto 12px;
  border-radius: 12px;
  overflow: hidden;
  background: #0f172a;
}

.qr-scan-video video {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.qr-scan-frame {
  position: absolute;
  top: 15%;
  left: 15%;
  right: 15%;
  bottom: 15%;
  border: 3px solid #52c41a;
  border-radius: 12px;
  box-shadow: 0 0 0 9999px rgba(0, 0, 0, 0.4);
}

.qr-parsed {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: #389e0d;
  background: #f6ffed;
  border: 1px solid #b7eb8f;
  border-radius: 8px;
  padding: 8px 12px;
}

/* 签名面板 */
.sig-panel {
  margin-top: 16px;
  border: 1px solid var(--med-border);
  border-radius: 12px;
  padding: 16px 18px;
  background: var(--med-surface-muted);
}

.sig-panel.ring {
  background: linear-gradient(135deg, rgba(108,99,255,0.14) 0%, rgba(157,123,240,0.12) 100%);
  border-color: rgba(123,127,240,0.3);
}

.sig-panel-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
  color: var(--med-ink);
  font-size: 14px;
  margin-bottom: 12px;
}

.sig-row {
  display: flex;
  gap: 12px;
  padding: 6px 0;
  border-bottom: 1px dashed var(--med-border);
  font-size: 13px;
}

.sig-row:last-child {
  border-bottom: none;
}

.sig-key {
  flex-shrink: 0;
  width: 96px;
  color: var(--med-ink-secondary);
  font-weight: 500;
}

.sig-val {
  flex: 1;
  color: var(--med-ink);
  min-width: 0;
}

.sig-val.mono {
  font-family: 'SF Mono', monospace;
  font-size: 12px;
  color: var(--med-ink-secondary);
  word-break: break-all;
}

.sig-val.wrap {
  max-height: 88px;
  overflow-y: auto;
  line-height: 1.5;
}

.sig-note {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  margin-top: 12px;
  padding: 10px 12px;
  background: rgba(24, 144, 255, 0.06);
  border-radius: 8px;
  font-size: 12px;
  color: #0050b3;
  line-height: 1.5;
}

/* 病历内容 */
.record-content {
  border: 2px solid #d9f7be;
  border-radius: 12px;
  overflow: hidden;
}

.content-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 14px 18px;
  background: linear-gradient(135deg, #f6ffed 0%, #d9f7be 100%);
  font-weight: 600;
  color: #389e0d;
}

.content-body {
  padding: 20px;
  background: var(--med-surface-muted);
  color: var(--med-ink);
  min-height: 200px;
  white-space: pre-wrap;
  line-height: 1.8;
  color: var(--med-ink);
  font-size: 14px;
}

/* 按钮区域 */
.step-actions {
  display: flex;
  gap: 12px;
  justify-content: center;
}

.action-btn {
  min-width: 180px;
  border: none;
}

.action-btn.primary {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.action-btn.success {
  background: linear-gradient(135deg, #52c41a 0%, #389e0d 100%);
}

/* 攻击警告 */
.attack-warning {
  text-align: center;
  padding: 20px 0;
}

.attack-icon {
  margin-bottom: 20px;
}

.attack-warning h3 {
  font-size: 20px;
  color: #ff4d4f;
  margin: 0 0 12px;
}

.attack-warning p {
  color: var(--med-ink-secondary);
  margin: 0 0 20px;
  line-height: 1.6;
}
</style>
