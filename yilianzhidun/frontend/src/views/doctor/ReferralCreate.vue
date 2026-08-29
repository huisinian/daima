<template>
  <div class="referral-create">
    <div class="page-header">
      <div class="header-info">
        <h2 class="page-title">发起转诊</h2>
        <p class="page-desc">为患者创建转诊申请，支持普通转诊和紧急转诊智能推荐</p>
      </div>
    </div>

    <el-row :gutter="24">
      <el-col :span="16">
        <div class="form-card med-card">
          <div class="card-title">
            <el-icon><EditPen /></el-icon>
            <span>转诊信息</span>
          </div>

          <el-form :model="form" :rules="rules" ref="formRef" class="referral-form">
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="患者ID" prop="patientId">
                  <el-input-number v-model="form.patientId" :min="1" size="large" style="width: 100%" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="转诊类型" prop="referralType">
                  <el-radio-group v-model="form.referralType" size="large">
                    <el-radio-button value="NORMAL">普通转诊</el-radio-button>
                    <el-radio-button value="EMERGENCY">紧急转诊</el-radio-button>
                  </el-radio-group>
                </el-form-item>
              </el-col>
            </el-row>

            <el-form-item label="接收医院" prop="toHospitalId" v-if="form.referralType === 'NORMAL'">
              <el-select v-model="form.toHospitalId" placeholder="请选择接收医院" size="large" style="width: 100%">
                <el-option v-for="h in hospitals" :key="h.id" :label="h.name" :value="h.id" />
              </el-select>
            </el-form-item>

            <!-- 紧急转诊：智能推荐医院选择 -->
            <div v-if="form.referralType === 'EMERGENCY'" class="emergency-section">
              <div class="section-label">
                <el-icon color="#faad14"><WarningFilled /></el-icon>
                <span>紧急转诊配置</span>
              </div>

              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="病情类别" prop="emergencyCategory">
                    <el-select v-model="form.emergencyCategory" placeholder="请选择病情类别" size="large" style="width: 100%" @change="onCategoryChange">
                      <el-option label="心血管急症" value="心血管" />
                      <el-option label="神经系统急症" value="神经内科" />
                      <el-option label="创伤骨科" value="骨科" />
                      <el-option label="呼吸内科急症" value="呼吸内科" />
                      <el-option label="消化内科急症" value="消化内科" />
                      <el-option label="儿科急症" value="儿科" />
                      <el-option label="肿瘤科急症" value="肿瘤科" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="GPS定位">
                    <el-button size="large" @click="getLocation" :loading="locLoading" style="width: 100%">
                      <el-icon><Location /></el-icon>
                      <span v-if="!form.gpsLatitude">获取当前位置</span>
                      <span v-else>已定位 (点击重获)</span>
                    </el-button>
                  </el-form-item>
                </el-col>
              </el-row>

              <div v-if="form.gpsLatitude" class="location-info">
                <el-icon color="#52c41a"><SuccessFilled /></el-icon>
                <span>位置已获取: 经度 {{ form.gpsLongitude.toFixed(4) }}, 纬度 {{ form.gpsLatitude.toFixed(4) }}</span>
              </div>

              <!-- 智能推荐按钮 -->
              <div class="recommend-btn-wrapper">
                <el-button
                  type="warning"
                  size="large"
                  :loading="recommendLoading"
                  :disabled="!form.emergencyCategory || !form.gpsLatitude"
                  @click="getRecommendations"
                  class="recommend-btn"
                >
                  <el-icon><MagicStick /></el-icon>
                  AI智能推荐医院 (R-NSGA-III算法)
                </el-button>
              </div>

              <!-- 推荐结果展示 -->
              <div v-if="schedule" class="recommend-results">
                <div class="results-header">
                  <div class="results-title">
                    <el-icon color="#faad14"><Trophy /></el-icon>
                    <span>智能推荐 Top 3 医院</span>
                  </div>
                  <el-tag type="info" effect="light">R-NSGA-III 多目标优化算法</el-tag>
                </div>

                <ScheduleResult :schedule="schedule" />

                <el-form-item label="选择接收医院" style="margin-top:16px">
                  <el-select v-model="form.toHospitalId" placeholder="从帕累托最优医院中选择" style="width:100%">
                    <el-option v-for="h in (schedule.recommended || [])" :key="h.id"
                      :label="`${h.name} (综合评分 ${h.score})`" :value="h.id" />
                  </el-select>
                </el-form-item>
              </div>
            </div>

            <el-form-item label="转诊原因" prop="reason">
              <el-input v-model="form.reason" type="textarea" :rows="3" placeholder="请详细描述转诊原因" size="large" />
            </el-form-item>

            <el-form-item label="诊断摘要">
              <el-input v-model="form.diagnosis" type="textarea" :rows="2" placeholder="请输入诊断摘要" size="large" />
            </el-form-item>

            <div class="form-actions">
              <el-button size="large" @click="$router.back()">取消</el-button>
              <el-button type="primary" size="large" @click="handleSubmit" :loading="submitting" class="submit-btn">
                提交转诊申请
              </el-button>
            </div>
          </el-form>
        </div>
      </el-col>

      <el-col :span="8">
        <!-- 右侧信息卡片 -->
        <div class="info-card med-card">
          <div class="card-title">
            <el-icon><InfoFilled /></el-icon>
            <span>转诊须知</span>
          </div>
          <div class="notice-list">
            <div class="notice-item">
              <el-icon color="#1890ff"><DocumentCopy /></el-icon>
              <div class="notice-content">
                <div class="notice-title">病历同步</div>
                <div class="notice-desc">患者加密病历将通过区块链同步至目标医院</div>
              </div>
            </div>
            <div class="notice-item">
              <el-icon color="#52c41a"><Lock /></el-icon>
              <div class="notice-content">
                <div class="notice-title">隐私保护</div>
                <div class="notice-desc">采用环签名技术保护医生身份隐私</div>
              </div>
            </div>
            <div class="notice-item">
              <el-icon color="#faad14"><Clock /></el-icon>
              <div class="notice-content">
                <div class="notice-title">时效保证</div>
                <div class="notice-desc">紧急转诊将优先处理，系统自动匹配最佳医院</div>
              </div>
            </div>
            <div class="notice-item">
              <el-icon color="#722ed1"><Link /></el-icon>
              <div class="notice-content">
                <div class="notice-title">链上存证</div>
                <div class="notice-desc">所有转诊操作将哈希上链，可追溯可审计</div>
              </div>
            </div>
          </div>
        </div>

        <div class="info-card med-card" style="margin-top: 20px;">
          <div class="card-title">
            <el-icon><Connection /></el-icon>
            <span>医院分布</span>
          </div>
          <div class="hospital-stats">
            <div v-for="h in hospitals" :key="h.id" class="stat-row">
              <span class="stat-name">{{ h.name }}</span>
              <span class="stat-count">{{ h.waitingCount || 0 }}人候诊</span>
            </div>
          </div>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import api from '../../api'
import { ElMessage } from 'element-plus'
import {
  EditPen, WarningFilled, Location, MagicStick, Trophy, Check,
  InfoFilled, DocumentCopy, Lock, Clock, Connection, SuccessFilled
} from '@element-plus/icons-vue'
import ScheduleResult from '../../components/ScheduleResult.vue'

const router = useRouter()
const hospitals = ref([])
const submitting = ref(false)
const locLoading = ref(false)
const recommendLoading = ref(false)
const schedule = ref(null)
const formRef = ref(null)

const form = reactive({
  patientId: 1,
  referralType: 'NORMAL',
  toHospitalId: null,
  reason: '',
  diagnosis: '',
  recordId: null,
  gpsLatitude: null,
  gpsLongitude: null,
  emergencyCategory: ''
})

const rules = {
  patientId: [{ required: true, message: '请输入患者ID', trigger: 'blur' }],
  referralType: [{ required: true, message: '请选择转诊类型', trigger: 'change' }],
  toHospitalId: [{ required: true, message: '请选择接收医院', trigger: 'change' }],
  reason: [{ required: true, message: '请输入转诊原因', trigger: 'blur' }],
  emergencyCategory: [
    { required: true, message: '请选择病情类别', trigger: 'change', validator: (rule, value, cb) => form.referralType === 'EMERGENCY' && !value ? cb(new Error()) : cb() }
  ]
}

onMounted(async () => {
  try {
    const res = await api.getHospitals()
    if (res.data && Array.isArray(res.data)) {
      hospitals.value = res.data
    }
  } catch {
    hospitals.value = [
      { id: 1, name: '市中心人民医院', level: '三甲', specialties: ['心血管', '神经内科', '骨科', '肿瘤科'], waitingCount: 45, cureRate: 0.953 },
      { id: 2, name: '市第二人民医院', level: '三乙', specialties: ['呼吸内科', '消化内科', '儿科'], waitingCount: 28, cureRate: 0.912 }
    ]
  }
})

const getLocation = () => {
  locLoading.value = true
  if (navigator.geolocation) {
    navigator.geolocation.getCurrentPosition(pos => {
      form.gpsLatitude = pos.coords.latitude
      form.gpsLongitude = pos.coords.longitude
      ElMessage.success('位置获取成功')
      locLoading.value = false
    }, () => {
      // fallback: use default location
      form.gpsLatitude = 30.5728
      form.gpsLongitude = 104.0668
      ElMessage.warning('无法获取精确位置，已使用默认位置')
      locLoading.value = false
    })
  } else {
    form.gpsLatitude = 30.5728
    form.gpsLongitude = 104.0668
    locLoading.value = false
  }
}

const onCategoryChange = () => {
  if (form.gpsLatitude) {
    getRecommendations()
  }
}

const getRecommendations = async () => {
  if (!form.emergencyCategory) {
    ElMessage.warning('请先选择病情类别')
    return
  }
  if (!form.gpsLatitude) {
    ElMessage.warning('请先获取GPS位置')
    return
  }

  recommendLoading.value = true
  try {
    const res = await api.previewReferral({
      referralType: 'EMERGENCY',
      patientId: form.patientId,
      emergencyCategory: form.emergencyCategory,
      gpsLatitude: form.gpsLatitude,
      gpsLongitude: form.gpsLongitude
    })
    schedule.value = res.data
    const rec = res.data.recommended || []
    if (rec.length > 0) {
      form.toHospitalId = rec[0].id
      ElMessage.success(`智能推荐完成，算法迭代 ${res.data.iterations} 次 / ${res.data.solveTimeMs}ms`)
    } else {
      ElMessage.warning('未找到匹配医院')
    }
  } finally {
    recommendLoading.value = false
  }
}

const handleSubmit = async () => {
  if (form.referralType === 'EMERGENCY' && !form.toHospitalId) {
    ElMessage.warning('请从推荐列表中选择接收医院')
    return
  }

  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    const res = await api.createReferral(form)
    ElMessage.success('转诊发起成功')
    if (res.data.qrCode) {
      ElMessage({ message: '转诊二维码已生成', type: 'success', duration: 2000 })
    }
    setTimeout(() => {
      router.push('/doctor/pending')
    }, 500)
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.referral-create {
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

.form-card {
  padding: 32px;
}

.card-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 18px;
  font-weight: 600;
  color: var(--med-ink);
  margin-bottom: 28px;
  padding-bottom: 16px;
  border-bottom: 2px solid var(--med-border);
}

.referral-form :deep(.el-form-item__label) {
  font-weight: 500;
  color: var(--med-ink);
}

/* 紧急转诊区域 */
.emergency-section {
  background: linear-gradient(135deg, #fffbeb 0%, #fef3c7 100%);
  border-radius: 12px;
  padding: 20px;
  margin-bottom: 20px;
  border: 1px solid #fcd34d;
}

.section-label {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
  color: #92400e;
  margin-bottom: 16px;
}

.location-info {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 14px;
  background: rgba(82, 196, 26, 0.1);
  border-radius: 8px;
  margin-bottom: 16px;
  font-size: 13px;
  color: #15803d;
}

.recommend-btn-wrapper {
  margin-bottom: 20px;
}

.recommend-btn {
  width: 100%;
  background: linear-gradient(135deg, #faad14 0%, #d48806 100%);
  border: none;
}

.recommend-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 24px rgba(250, 173, 20, 0.4);
}

/* 推荐结果 */
.recommend-results {
  background: var(--med-surface-muted);
  border: 1px solid var(--med-border);
  border-radius: 12px;
  padding: 20px;
}

.results-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.results-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
  color: var(--med-ink);
  font-size: 16px;
}

.hospital-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.hospital-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px;
  background: var(--med-surface-muted);
  border-radius: 12px;
  border: 2px solid transparent;
  cursor: pointer;
  transition: all 0.3s;
}

.hospital-card:hover {
  background: rgba(123,127,240,0.12);
  border-color: #7b7ff0;
}

.hospital-card.selected {
  background: linear-gradient(135deg, #e6f7ff 0%, #bae7ff 100%);
  border-color: #1890ff;
  box-shadow: 0 4px 12px rgba(24, 144, 255, 0.15);
}

.rank-badge {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 700;
  font-size: 16px;
  color: white;
  flex-shrink: 0;
}

.rank-1 { background: linear-gradient(135deg, #ffd700 0%, #ffb800 100%); }
.rank-2 { background: linear-gradient(135deg, #c0c0c0 0%, #a0a0a0 100%); }
.rank-3 { background: linear-gradient(135deg, #cd7f32 0%, #b87333 100%); }

.hospital-info {
  flex: 1;
}

.hospital-name {
  font-size: 16px;
  font-weight: 600;
  color: var(--med-ink);
  margin-bottom: 6px;
}

.hospital-tags {
  display: flex;
  gap: 6px;
}

.hospital-score {
  text-align: center;
  padding: 0 16px;
  border-left: 1px solid var(--med-border);
}

.score-value {
  font-size: 24px;
  font-weight: 700;
  color: #a7abf6;
}

.score-label {
  font-size: 12px;
  color: var(--med-ink-secondary);
}

.hospital-details {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding-left: 16px;
  border-left: 1px solid var(--med-border);
  min-width: 100px;
}

.detail-item {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  gap: 12px;
}

.detail-label {
  color: var(--med-ink-secondary);
}

.detail-value {
  color: var(--med-ink);
  font-weight: 500;
}

.detail-value.highlight {
  color: #52c41a;
}

.recommend-reason {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 12px;
  background: rgba(82, 196, 26, 0.1);
  border-radius: 8px;
  font-size: 12px;
  color: #15803d;
  margin-left: auto;
}

.form-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 32px;
  padding-top: 24px;
  border-top: 2px solid var(--med-border);
}

.submit-btn {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border: none;
  padding: 0 32px;
}

/* 右侧信息卡片 */
.info-card {
  padding: 24px;
}

.notice-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.notice-item {
  display: flex;
  gap: 12px;
  padding: 12px;
  background: var(--med-surface-muted);
  border-radius: 10px;
}

.notice-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--med-ink);
  margin-bottom: 2px;
}

.notice-desc {
  font-size: 12px;
  color: var(--med-ink-secondary);
  line-height: 1.5;
}

.hospital-stats {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.stat-row {
  display: flex;
  justify-content: space-between;
  padding: 10px 12px;
  background: var(--med-surface-muted);
  border-radius: 8px;
}

.stat-name {
  font-size: 13px;
  color: var(--med-ink);
}

.stat-count {
  font-size: 12px;
  color: var(--med-ink-secondary);
  font-weight: 500;
}
</style>
